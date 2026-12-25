package com.droidnotes.ui.library

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.droidnotes.data.db.NoteEntity
import com.droidnotes.data.db.SortOrder
import com.droidnotes.data.prefs.PreferencesRepository
import com.droidnotes.data.repo.NotesRepository
import com.droidnotes.data.templates.NoteTemplate
import com.droidnotes.data.templates.NoteTemplates
import com.droidnotes.export.ExportFormat
import com.droidnotes.export.NoteExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

data class KeywordMatchLine(
    val lineNumber: Int,
    val lineText: String,
    val charOffset: Int,
)

data class NoteKeywordMatchGroup(
    val note: NoteEntity,
    val matchCount: Int,
    val lineMatches: List<KeywordMatchLine>,
    val tags: List<String>,
)

data class NoteSummaryItem(
    val note: NoteEntity,
    val snippet: String,
    val tags: List<String>,
)

data class LibraryUiState(
    val notes: List<NoteSummaryItem> = emptyList(),
    val keywordResults: List<NoteKeywordMatchGroup> = emptyList(),
    val totalKeywordMatches: Int = 0,
    val keywordSearchMode: Boolean = false,
    val allTags: List<String> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.UPDATED_DESC,
    val bookmarkedOnly: Boolean = false,
    val selectedTag: String? = null,
    val isSelectionMode: Boolean = false,
    val selectedNoteIds: Set<String> = emptySet(),
    val showNotePreview: Boolean = true,
    val showLibraryWordCount: Boolean = true,
    val statusMessage: String? = null,
    val isLoading: Boolean = true,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val repository: NotesRepository,
    private val preferencesRepository: PreferencesRepository,
    private val exporter: NoteExporter,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val keywordSearchMode = MutableStateFlow(false)
    private val sortOrderOverride = MutableStateFlow<SortOrder?>(null)
    private val bookmarkedOnly = MutableStateFlow(false)
    private val selectedTag = MutableStateFlow<String?>(null)
    private val isSelectionMode = MutableStateFlow(false)
    private val selectedNoteIds = MutableStateFlow<Set<String>>(emptySet())
    private val statusMessage = MutableStateFlow<String?>(null)

    // Preserve the debounce while typing, but restore the library immediately
    // when the query is cleared.
    private val debouncedSearchQuery = searchQuery.debounce { query ->
        if (query.isBlank()) 0L else 120L
    }

    /** Single shared query: the library previously observed the same full table twice. */
    private val allNotesFlow = repository.observeAllNotes()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private data class ComputedLibraryContent(
        val notes: List<NoteSummaryItem>,
        val visibleIds: Set<String>,
        val keywordResults: List<NoteKeywordMatchGroup>,
        val totalKeywordMatches: Int,
        val keywordSearchMode: Boolean,
        val allTags: List<String>,
        val query: String,
        val sortOrder: SortOrder,
        val bookmarkedOnly: Boolean,
        val selectedTag: String?,
        val showNotePreview: Boolean,
        val showLibraryWordCount: Boolean,
    )

    private val filterParamsFlow = combine(
        debouncedSearchQuery,
        keywordSearchMode,
        sortOrderOverride,
        bookmarkedOnly,
        selectedTag,
    ) { q, kwMode, sort, bm, tag ->
        FilterParams(q, kwMode, sort, bm, tag)
    }

    private val contentFlow = combine(
        allNotesFlow,
        preferencesRepository.preferences,
        filterParamsFlow,
    ) { allNotes, prefs, params ->
        Triple(allNotes, prefs, params)
    }.flatMapLatest { (allNotes, prefs, params) ->
        // File search filters note titles only; keyword search is handled
        // in-memory over file content only in sourceNotes below.
        val trimmedQuery = params.query.trim()
        val matchedNotes: Flow<List<NoteEntity>?> =
            if (trimmedQuery.isEmpty() || params.keywordSearchMode) {
                flowOf(null)
            } else {
                flowOf(allNotes.filter { note ->
                    note.title.contains(trimmedQuery, ignoreCase = true)
                })
            }

        combine(matchedNotes, flowOf(Unit)) { matched, _ ->
            val activeSort = params.sort ?: prefs.defaultSortOrder
            val allTags = allNotes.flatMap { it.tagList() }.distinct().sorted()
            val trimmedQuery = params.query.trim()

            val sourceNotes = when {
                params.keywordSearchMode && trimmedQuery.isNotEmpty() -> allNotes.filter { note ->
                    note.content.contains(trimmedQuery, ignoreCase = true)
                }
                trimmedQuery.isEmpty() -> allNotes
                else -> matched.orEmpty()
            }

            val filtered = sourceNotes.asSequence()
                .filter { !params.bookmarkedOnly || it.isBookmarked }
                .filter { params.selectedTag == null || params.selectedTag in it.tagList() }
                .toList()

            val sorted = sortNotes(filtered, activeSort)

            val items = sorted.map { note ->
                NoteSummaryItem(
                    note = note,
                    snippet = if (prefs.showNotePreview) extractSnippet(note.content, trimmedQuery) else "",
                    tags = note.tagList(),
                )
            }

            val keywordGroups = if (params.keywordSearchMode && trimmedQuery.isNotEmpty()) {
                sorted.mapNotNull { note ->
                    buildKeywordMatchGroup(note, trimmedQuery)
                }
            } else {
                emptyList()
            }

            ComputedLibraryContent(
                notes = items,
                visibleIds = items.mapTo(HashSet(items.size)) { it.note.id },
                keywordResults = keywordGroups,
                totalKeywordMatches = keywordGroups.sumOf { it.matchCount },
                keywordSearchMode = params.keywordSearchMode,
                allTags = allTags,
                query = params.query,
                sortOrder = activeSort,
                bookmarkedOnly = params.bookmarkedOnly,
                selectedTag = params.selectedTag,
                showNotePreview = prefs.showNotePreview,
                showLibraryWordCount = prefs.showLibraryWordCount,
            )
        }
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<LibraryUiState> = combine(
        contentFlow,
        searchQuery,
        isSelectionMode,
        selectedNoteIds,
        statusMessage,
    ) { content, rawQuery, selMode, selIds, msg ->
        val validSelection = if (selIds.isEmpty()) emptySet() else selIds.intersect(content.visibleIds)
        LibraryUiState(
            notes = content.notes,
            keywordResults = content.keywordResults,
            totalKeywordMatches = content.totalKeywordMatches,
            keywordSearchMode = content.keywordSearchMode,
            allTags = content.allTags,
            searchQuery = rawQuery,
            sortOrder = content.sortOrder,
            bookmarkedOnly = content.bookmarkedOnly,
            selectedTag = content.selectedTag,
            isSelectionMode = selMode,
            selectedNoteIds = validSelection,
            showNotePreview = content.showNotePreview,
            showLibraryWordCount = content.showLibraryWordCount,
            statusMessage = msg,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun toggleKeywordSearchMode() {
        keywordSearchMode.value = !keywordSearchMode.value
    }

    fun onSortOrderSelected(sort: SortOrder) {
        sortOrderOverride.value = sort
        viewModelScope.launch {
            preferencesRepository.updateDefaultSortOrder(sort)
        }
    }

    fun toggleBookmarkedFilter() {
        bookmarkedOnly.value = !bookmarkedOnly.value
    }

    fun selectTag(tag: String?) {
        selectedTag.value = if (selectedTag.value == tag) null else tag
    }

    fun enterSelectionMode(initialNoteId: String? = null) {
        isSelectionMode.value = true
        if (initialNoteId != null) {
            selectedNoteIds.update { it + initialNoteId }
        }
    }

    fun toggleNoteSelection(noteId: String) {
        selectedNoteIds.update { current ->
            if (noteId in current) current - noteId else current + noteId
        }
    }

    fun selectAllVisible() {
        val visibleIds = uiState.value.notes.map { it.note.id }.toSet()
        if (visibleIds.isEmpty()) return
        isSelectionMode.value = true
        selectedNoteIds.update { current ->
            if (current.size == visibleIds.size && current.containsAll(visibleIds)) {
                emptySet()
            } else {
                visibleIds
            }
        }
    }

    fun clearSelection() {
        isSelectionMode.value = false
        selectedNoteIds.value = emptySet()
    }

    fun deleteSelectedNotes() {
        val ids = selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deleteNotes(ids)
            clearSelection()
            statusMessage.value = "Deleted ${ids.size} note(s)"
        }
    }

    fun toggleBookmark(note: NoteEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(note.id, note.isBookmarked)
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            repository.deleteNote(id)
            statusMessage.value = "Note deleted"
        }
    }

    fun createBlankNote(onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val created = repository.createNote(title = "Untitled Note", content = "")
            onCreated(created.id)
        }
    }

    fun createFromTemplate(template: NoteTemplate, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val created = repository.createFromTemplate(template)
            onCreated(created.id)
        }
    }

    fun loadSyntaxGuide(onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val existing = repository.findNoteByTitle(NoteTemplates.syntaxGuideTemplate.defaultTitle)
            if (existing != null) {
                onCreated(existing.id)
            } else {
                val created = repository.createFromTemplate(NoteTemplates.syntaxGuideTemplate)
                onCreated(created.id)
            }
        }
    }

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = exporter.importMarkdownOrText(uris)
            imported.forEach { (title, content) ->
                repository.createNote(title = title, content = content)
            }
            statusMessage.value = if (imported.isEmpty()) {
                "No readable Markdown or text files found"
            } else {
                "Imported ${imported.size} note(s)"
            }
        }
    }

    /** Exports each selected note as its own file inside the folder the user picked. */
    fun exportSelectedToTree(treeUri: Uri, format: ExportFormat) {
        val ids = selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val notes = ids.mapNotNull { repository.getNoteById(it) }
                .sortedBy { it.title.lowercase() }
                .map { it.title to it.content }
            if (notes.isEmpty()) return@launch
            val result = exporter.exportNotesToTree(treeUri, notes, format)
            statusMessage.value = when {
                result.failed == 0 -> "Exported ${result.succeeded} note(s)"
                result.succeeded == 0 -> "Export failed (${result.failed} note(s))"
                else -> "Exported ${result.succeeded}; failed ${result.failed} note(s)"
            }
        }
    }

    fun shareSelectedAsText(onReady: (Intent) -> Unit) {
        val ids = selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val notes = ids.mapNotNull { repository.getNoteById(it) }
                .let { sortNotes(it, uiState.value.sortOrder) }
            if (notes.isEmpty()) return@launch
            onReady(exporter.buildShareNotesTextIntent(notes.map { it.title to it.content }))
        }
    }

    fun shareSelectedFiles(format: ExportFormat, onReady: (Intent) -> Unit) {
        val ids = selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val notes = ids.mapNotNull { repository.getNoteById(it) }
                .let { sortNotes(it, uiState.value.sortOrder) }
                .map { it.title to it.content }
            if (notes.isEmpty()) return@launch
            exporter.prepareSharedFiles(notes, format)
                .onSuccess { uris ->
                    val subject = if (notes.size == 1) notes.first().first.ifBlank { "Note" } else "${notes.size} notes"
                    onReady(exporter.buildShareFilesIntent(uris, format, subject))
                }
                .onFailure {
                    statusMessage.value = "Share failed"
                }
        }
    }

    fun showStatusMessage(message: String) {
        statusMessage.value = message
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    private fun sortNotes(notes: List<NoteEntity>, sortOrder: SortOrder): List<NoteEntity> {
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.SECONDARY
        }
        val titleOrder = Comparator<String> { a, b -> collator.compare(a, b) }
        val baseComparator: Comparator<NoteEntity> = when (sortOrder) {
            SortOrder.UPDATED_DESC -> compareByDescending<NoteEntity> { it.updatedAt }
                .thenBy(titleOrder) { it.title }
                .thenBy { it.id }
            SortOrder.CREATED_DESC -> compareByDescending<NoteEntity> { it.createdAt }
                .thenBy(titleOrder) { it.title }
                .thenBy { it.id }
            SortOrder.TITLE_ASC -> compareBy<NoteEntity, String>(titleOrder) { it.title }
                .thenBy { it.title }
                .thenBy { it.id }
            SortOrder.TITLE_DESC -> compareByDescending<NoteEntity, String>(titleOrder) { it.title }
                .thenByDescending { it.title }
                .thenBy { it.id }
            SortOrder.WORDS_DESC -> compareByDescending<NoteEntity> { it.wordCount }
                .thenByDescending { it.updatedAt }
                .thenBy(titleOrder) { it.title }
                .thenBy { it.id }
        }
        return notes.sortedWith(
            compareByDescending<NoteEntity> { it.isBookmarked }
                .then(baseComparator)
        )
    }

    private fun buildKeywordMatchGroup(note: NoteEntity, query: String): NoteKeywordMatchGroup? {
        var totalCount = 0

        val linesList = mutableListOf<KeywordMatchLine>()
        val content = note.content
        var lineStart = 0
        var lineNumber = 1
        while (lineStart <= content.length) {
            val nl = content.indexOf('\n', lineStart)
            val lineEnd = if (nl == -1) content.length else nl
            val line = content.substring(lineStart, lineEnd)

            var matchInLine = line.indexOf(query, 0, ignoreCase = true)
            if (matchInLine >= 0) {
                var firstMatchIdx = matchInLine
                while (matchInLine >= 0) {
                    totalCount++
                    matchInLine = line.indexOf(query, matchInLine + query.length.coerceAtLeast(1), ignoreCase = true)
                }
                if (linesList.size < 40) {
                    val snippet = if (line.length <= 140) {
                        line.trim()
                    } else {
                        val s = (firstMatchIdx - 36).coerceAtLeast(0)
                        val e = (firstMatchIdx + query.length + 72).coerceAtMost(line.length)
                        val pre = if (s > 0) "…" else ""
                        val suf = if (e < line.length) "…" else ""
                        pre + line.substring(s, e).trim() + suf
                    }
                    linesList.add(
                        KeywordMatchLine(
                            lineNumber = lineNumber,
                            lineText = snippet.ifEmpty { line.trim() },
                            charOffset = lineStart + firstMatchIdx,
                        )
                    )
                }
            }
            if (nl == -1) break
            lineStart = nl + 1
            lineNumber++
        }

        if (totalCount == 0) return null
        return NoteKeywordMatchGroup(
            note = note,
            matchCount = totalCount,
            lineMatches = linesList,
            tags = note.tagList(),
        )
    }

    private fun extractSnippet(content: String, trimmedQuery: String): String {
        if (content.isBlank()) return "Empty note"
        if (trimmedQuery.isEmpty()) {
            val head = collapseWhitespace(content.take(NOTE_PREVIEW_MAX_CHARS * 3))
            if (head.isEmpty()) return "Empty note"
            return if (head.length > NOTE_PREVIEW_MAX_CHARS) {
                head.take(NOTE_PREVIEW_MAX_CHARS).trimEnd() + "…"
            } else {
                head
            }
        }
        val idx = content.indexOf(trimmedQuery, ignoreCase = true)
        if (idx < 0) {
            val head = collapseWhitespace(content.take(NOTE_PREVIEW_MAX_CHARS * 3))
            if (head.isEmpty()) return "Empty note"
            return if (head.length > NOTE_PREVIEW_MAX_CHARS) {
                head.take(NOTE_PREVIEW_MAX_CHARS).trimEnd() + "…"
            } else {
                head
            }
        }
        val lead = (NOTE_PREVIEW_MAX_CHARS / 3).coerceAtLeast(24)
        val start = (idx - lead).coerceAtLeast(0)
        val end = (start + NOTE_PREVIEW_MAX_CHARS + 32).coerceAtMost(content.length)
        val collapsed = collapseWhitespace(content.substring(start, end))
        val trimmed = if (collapsed.length > NOTE_PREVIEW_MAX_CHARS) {
            collapsed.take(NOTE_PREVIEW_MAX_CHARS).trimEnd()
        } else {
            collapsed
        }
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < content.length || collapsed.length > NOTE_PREVIEW_MAX_CHARS) "…" else ""
        return prefix + trimmed + suffix
    }

    private companion object {
        const val NOTE_PREVIEW_MAX_CHARS = 100
    }

    private fun collapseWhitespace(raw: String): String {
        val sb = StringBuilder(raw.length)
        var prevWs = true
        for (i in raw.indices) {
            val ch = raw[i]
            if (ch.isWhitespace()) {
                if (!prevWs) {
                    sb.append(' ')
                    prevWs = true
                }
            } else {
                sb.append(ch)
                prevWs = false
            }
        }
        if (sb.isNotEmpty() && sb[sb.lastIndex] == ' ') {
            sb.setLength(sb.length - 1)
        }
        return sb.toString()
    }

    private data class FilterParams(
        val query: String,
        val keywordSearchMode: Boolean,
        val sort: SortOrder?,
        val bookmarkedOnly: Boolean,
        val selectedTag: String?,
    )

    class Factory(
        private val repository: NotesRepository,
        private val preferencesRepository: PreferencesRepository,
        private val exporter: NoteExporter,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(repository, preferencesRepository, exporter) as T
        }
    }
}
