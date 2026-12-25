package com.droidnotes.ui.editor

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.droidnotes.R
import com.droidnotes.export.ExportFormat
import com.droidnotes.export.launchShareIntent
import com.droidnotes.export.safeFileName
import com.droidnotes.markdown.MarkdownBlock
import com.droidnotes.markdown.MarkdownPreview
import com.droidnotes.markdown.MarkdownSyntaxVisualTransformation
import com.droidnotes.ui.components.HorizontalScrollIndicator
import com.droidnotes.ui.components.NoIndication
import com.droidnotes.ui.components.OledConfirmDialog
import com.droidnotes.ui.components.OledPopupMenu
import com.droidnotes.ui.components.OledPopupMenuItem
import com.droidnotes.ui.components.dropFocusOnBack
import com.droidnotes.ui.components.trackFocusBounds
import com.droidnotes.ui.components.VerticalScrollIndicator
import com.droidnotes.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val CURSOR_MARKER = "⟦cursor⟧"

private data class EditorInlineSearchHighlight(
    val query: String = "",
    val matches: List<Int> = emptyList(),
    val activeMatchStart: Int = -1,
    val content: String = "",
)

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit,
    onOpenNote: (String) -> Unit,
    onFilterByTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Keep the last valid highlight while the ViewModel calculates matches for
    // the latest query. Clear immediately when the query is cleared or content
    // changes, but don't flash the editor between empty and populated results.
    var inlineSearchHighlight by remember(state.noteId) {
        mutableStateOf(EditorInlineSearchHighlight())
    }

    LaunchedEffect(
        state.noteId,
        state.findQuery,
        state.findMatches,
        state.findMatchesQuery,
        state.findMatchesContent,
        state.contentField.text,
        state.activeMatchIndex,
    ) {
        val query = state.findQuery.trim()

        when {
            query.isEmpty() -> {
                inlineSearchHighlight = EditorInlineSearchHighlight()
            }

            state.findMatchesQuery == query &&
                state.findMatchesContent == state.contentField.text -> {
                inlineSearchHighlight = EditorInlineSearchHighlight(
                    query = query,
                    matches = state.findMatches,
                    activeMatchStart =
                        state.findMatches.getOrNull(state.activeMatchIndex) ?: -1,
                    content = state.contentField.text,
                )
            }

            inlineSearchHighlight.content != state.contentField.text -> {
                inlineSearchHighlight = EditorInlineSearchHighlight()
            }
        }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showMoreMenu by remember { mutableStateOf(false) }
    // Arranging Markdown tools is toggled from the top overflow (⋮) menu, so
    // the flag is hoisted here instead of living inside MarkdownFormattingBar.
    var arrangeMarkdownTools by remember { mutableStateOf(false) }
    var showWikiPicker by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<MarkdownBlock?>(null) }
    var confirmDiscardDialog by remember { mutableStateOf(false) }
    var confirmDeleteDialog by remember { mutableStateOf(false) }
    var confirmExitUnsavedDialog by remember { mutableStateOf(false) }
    var showGoToLineDialog by remember { mutableStateOf(false) }
    var goToLineInput by remember { mutableStateOf("") }
    var showShareDialog by remember { mutableStateOf(false) }
    var shareSelectionSnapshot by remember { mutableStateOf("") }
    var shareSelectedOnly by remember { mutableStateOf(false) }
    val sel = state.contentField.selection
    val selectedEditorText = if (!sel.collapsed && sel.min >= 0 && sel.max <= state.contentField.text.length) {
        state.contentField.text.substring(sel.min, sel.max)
    } else {
        ""
    }
    val goToLineMaxDigits = (state.contentField.text.length + 1).toString().length
    val editorFocusRequester = remember { FocusRequester() }
    val findFocusRequester = remember { FocusRequester() }
    val replaceFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var isFindFocused by remember { mutableStateOf(false) }

    // Editing/find stays immediate, but preview highlighting is debounced so typing in the
    // find bar doesn't rebuild AnnotatedString for every table cell on every keystroke.
    var previewFindQuery by remember { mutableStateOf(state.findQuery) }
    LaunchedEffect(state.findQuery) {
        if (state.findQuery.isEmpty()) {
            previewFindQuery = ""
        } else {
            delay(120L)
            previewFindQuery = state.findQuery
        }
    }

    // Hoisted scroll states keyed on noteId so switching Edit <-> Preview preserves exact scroll position!
    val editorScrollState = rememberScrollState()
    val previewListState = rememberLazyListState()
    var editorTextLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    val clipboardManager = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.insertPickedImage(uri)
    }

    val exportMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri: Uri? -> if (uri != null) viewModel.exportMarkdown(uri) }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri: Uri? -> if (uri != null) viewModel.exportHtml(uri) }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? -> if (uri != null) viewModel.exportPdf(uri) }

    val safeFilenameBase = remember(state.title) { safeFileName(state.title) }

    fun requestNavigateBack() {
        if (state.preferences.autoSaveEnabled) {
            scope.launch {
                viewModel.flushSaveNow()
                onNavigateBack()
            }
        } else if (state.hasUnsavedChanges) {
            confirmExitUnsavedDialog = true
        } else {
            onNavigateBack()
        }
    }

    fun jumpToLine(requestedLine: Int) {
        val text = state.contentField.text
        val targetLine = requestedLine.coerceAtLeast(1)
        var lineStart = 0
        var actualLine = 1
        while (actualLine < targetLine) {
            val newline = text.indexOf('\n', lineStart)
            if (newline < 0) break
            lineStart = newline + 1
            actualLine++
        }
        val actualTargetLine = actualLine

        viewModel.onContentChange(state.contentField.copy(selection = TextRange(lineStart)))
        showGoToLineDialog = false
        scope.launch {
            withFrameNanos { }
            editorFocusRequester.requestFocus()
            editorTextLayout
                ?.takeIf { it.layoutInput.text.text == text && lineStart <= it.layoutInput.text.length }
                ?.let { layout ->
                    val lineTop = layout.getLineTop(layout.getLineForOffset(lineStart)).toInt()
                    editorScrollState.scrollTo((lineTop - 80).coerceIn(0, editorScrollState.maxValue))
                }

            val blocks = state.parsedDocument.blocks
            if (blocks.isNotEmpty()) {
                val blockIndex = blocks.indexOfLast { it.lineIndex <= actualTargetLine - 1 }.coerceAtLeast(0)
                previewListState.scrollToItem(blockIndex)
            }
        }
    }

    // Immediate auto-save flush on lifecycle pause/stop (only when auto-save is enabled)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.flushSaveIfAutoSaveEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.flushSaveIfAutoSaveEnabled()
        }
    }

    BackHandler {
        when {
            showWikiPicker -> showWikiPicker = false
            editingBlock != null -> editingBlock = null
            showMoreMenu -> showMoreMenu = false
            isFindFocused -> {
                focusManager.clearFocus(force = true)
                keyboard?.hide()
            }
            else -> requestNavigateBack()
        }
    }

    // Scroll to active Find match in Editor and/or Preview whenever user steps Up/Down, updates query, or opens with keyword
    LaunchedEffect(state.findNavigationSeq, editorTextLayout) {
        if (state.findNavigationSeq <= 0) return@LaunchedEffect
        val matchIdx = state.activeMatchIndex
        if (matchIdx < 0) return@LaunchedEffect

        val charOffset = state.findMatches.getOrNull(matchIdx)
        val layout = editorTextLayout
        if (charOffset != null && layout != null && charOffset <= layout.layoutInput.text.length) {
            val line = layout.getLineForOffset(charOffset)
            val lineTop = layout.getLineTop(line).toInt()
            val targetScroll = (lineTop - 120).coerceIn(0, editorScrollState.maxValue)
            editorScrollState.scrollTo(targetScroll)
        }

        val blocks = state.parsedDocument.blocks
        if (charOffset != null && blocks.isNotEmpty()) {
            val sourceLine = state.contentField.text.take(charOffset).count { it == '\n' }
            val blockIndex = blocks.indexOfLast { it.lineIndex <= sourceLine }.coerceAtLeast(0)
            previewListState.scrollToItem(blockIndex)
        }
    }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2000L)
            viewModel.clearBanner()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isWide = maxWidth >= 700.dp
            val effectiveMode = if (!isWide && state.activePaneMode == ActivePaneMode.SPLIT) {
                ActivePaneMode.EDIT
            } else {
                state.activePaneMode
            }

            // The formatting bar is not composed in Preview, so an in-progress
            // arrange session (and its unsaved local order) cannot survive the
            // switch; reset the hoisted flag instead of resuming it later.
            LaunchedEffect(effectiveMode) {
                if (effectiveMode == ActivePaneMode.PREVIEW) {
                    arrangeMarkdownTools = false
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = ::requestNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("editor_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = Color.White,
                        )
                    }

                    // Editable Title
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.title.isEmpty()) {
                            Text(
                                text = "Untitled Note",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = state.title,
                            onValueChange = viewModel::onTitleChange,
                            singleLine = true,
                            cursorBrush = SolidColor(Color.White),
                            textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .trackFocusBounds()
                                .testTag("editor_title_input"),
                        )
                    }

                    // Save status badge
                    val statusLabel = when (state.saveStatus) {
                        SaveStatus.SAVING -> stringResource(R.string.status_saving)
                        SaveStatus.UNSAVED -> "UNSAVED"
                        SaveStatus.SAVED -> stringResource(R.string.status_saved)
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.saveStatus == SaveStatus.SAVED) Color(0xFF737373) else Color.White,
                        modifier = Modifier
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("editor_save_status"),
                    )

                    if (!state.preferences.autoSaveEnabled && state.hasUnsavedChanges) {
                        IconButton(
                            onClick = viewModel::saveManually,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("editor_manual_save_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = "Save note",
                                tint = Color.White,
                            )
                        }
                    }

                    if (state.hasSessionChanges) {
                        IconButton(
                            onClick = { confirmDiscardDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("editor_discard_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Undo,
                                contentDescription = "Discard edits",
                                tint = Color.White,
                            )
                        }
                    }

                    IconButton(
                        onClick = viewModel::toggleFindBar,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("editor_find_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.action_find_in_note),
                            tint = if (state.showFindBar) Color.White else Color(0xFFA3A3A3),
                        )
                    }

                    IconButton(
                        onClick = viewModel::toggleBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("editor_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (state.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.action_bookmark),
                            tint = if (state.isBookmarked) Color.White else Color(0xFFA3A3A3),
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("editor_more_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.action_more_options),
                                tint = Color.White,
                            )
                        }
                        OledPopupMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                        ) {
                            if (state.hasSessionChanges) {
                                OledPopupMenuItem(
                                    text = "Discard Edits",
                                    onClick = {
                                        showMoreMenu = false
                                        confirmDiscardDialog = true
                                    },
                                    testTag = "menu_discard_edits",
                                )
                            }
                            OledPopupMenuItem(
                                text = "Copy as Markdown",
                                onClick = {
                                    showMoreMenu = false
                                    viewModel.copyAsMarkdown(clipboardManager)
                                },
                                testTag = "menu_copy_markdown",
                            )
                            OledPopupMenuItem(
                                text = "Copy as Rich Text (HTML)",
                                onClick = {
                                    showMoreMenu = false
                                    viewModel.copyAsRichHtml(clipboardManager)
                                },
                                testTag = "menu_copy_rich",
                            )
                            OledPopupMenuItem(
                                text = "Smart Paste (Image / Rich)",
                                onClick = {
                                    showMoreMenu = false
                                    viewModel.handleSmartPaste(clipboardManager, context.contentResolver)
                                },
                                testTag = "menu_smart_paste",
                            )
                            if (effectiveMode != ActivePaneMode.PREVIEW) {
                                OledPopupMenuItem(
                                    text = if (arrangeMarkdownTools) {
                                        "Done Arranging Tools"
                                    } else {
                                        "Arrange Markdown Tools"
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        arrangeMarkdownTools = !arrangeMarkdownTools
                                    },
                                    testTag = "menu_arrange_tools",
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            OledPopupMenuItem(
                                text = "Share…",
                                onClick = {
                                    showMoreMenu = false
                                    shareSelectionSnapshot = selectedEditorText
                                    shareSelectedOnly = selectedEditorText.isNotEmpty()
                                    showShareDialog = true
                                },
                                testTag = "menu_share_note",
                            )
                            OledPopupMenuItem(
                                text = "Export Markdown (.md)",
                                onClick = {
                                    showMoreMenu = false
                                    exportMdLauncher.launch("$safeFilenameBase.md")
                                },
                                testTag = "menu_export_md",
                            )
                            OledPopupMenuItem(
                                text = "Export HTML (.html)",
                                onClick = {
                                    showMoreMenu = false
                                    exportHtmlLauncher.launch("$safeFilenameBase.html")
                                },
                                testTag = "menu_export_html",
                            )
                            OledPopupMenuItem(
                                text = "Export PDF (.pdf)",
                                onClick = {
                                    showMoreMenu = false
                                    exportPdfLauncher.launch("$safeFilenameBase.pdf")
                                },
                                testTag = "menu_export_pdf",
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            OledPopupMenuItem(
                                text = "Delete Note",
                                onClick = {
                                    showMoreMenu = false
                                    confirmDeleteDialog = true
                                },
                                testTag = "menu_delete_note",
                            )
                        }
                    }
                }

                // Mode Switcher & Configurable Metrics Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModeChip(
                            label = "Edit",
                            selected = effectiveMode == ActivePaneMode.EDIT,
                            onClick = { viewModel.setPaneMode(ActivePaneMode.EDIT) },
                            testTag = "mode_edit_chip",
                        )
                        ModeChip(
                            label = "Preview",
                            selected = effectiveMode == ActivePaneMode.PREVIEW,
                            onClick = { viewModel.setPaneMode(ActivePaneMode.PREVIEW) },
                            testTag = "mode_preview_chip",
                        )
                        if (isWide) {
                            ModeChip(
                                label = "Split",
                                selected = effectiveMode == ActivePaneMode.SPLIT,
                                onClick = { viewModel.setPaneMode(ActivePaneMode.SPLIT) },
                                testTag = "mode_split_chip",
                            )
                        }
                    }

                    if (effectiveMode != ActivePaneMode.PREVIEW && selectedEditorText.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .background(Color(0xFF141414), RoundedCornerShape(4.dp))
                                .border(1.dp, Color.White, RoundedCornerShape(4.dp))
                                .clickable {
                                    shareSelectionSnapshot = selectedEditorText
                                    shareSelectedOnly = true
                                    showShareDialog = true
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("editor_share_selection_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share selected text",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    } else {
                        val metricsParts = buildList {
                            if (state.preferences.showLineCount) add("${state.lineCount}L")
                            if (state.preferences.showWordCount) add("${state.wordCount}W")
                            if (state.preferences.showCharCount) add("${state.charCount}C")
                        }
                        if (metricsParts.isNotEmpty()) {
                            Text(
                                text = metricsParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("editor_metrics_text"),
                            )
                        }
                    }
                }

                // Find & Highlight Bar
                if (state.showFindBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A0A0A))
                            .border(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.findQuery.isEmpty()) {
                                Text(
                                    text = "Find & highlight in note…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = state.findQuery,
                                onValueChange = viewModel::onFindQueryChange,
                                singleLine = true,
                                cursorBrush = SolidColor(Color.White),
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(findFocusRequester)
                                    .trackFocusBounds()
                                    .dropFocusOnBack(
                                        registerBackHandler = false,
                                        onFocusChange = { isFindFocused = it },
                                    )
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown) {
                                            when (event.key) {
                                                Key.DirectionDown, Key.Enter -> {
                                                    viewModel.stepFindMatch(1)
                                                    true
                                                }
                                                Key.DirectionUp -> {
                                                    viewModel.stepFindMatch(-1)
                                                    true
                                                }
                                                else -> false
                                            }
                                        } else false
                                    }
                                    .testTag("find_in_note_input"),
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.onFindQueryChange("")
                                findFocusRequester.requestFocus()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("find_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear find query",
                                tint = Color.White,
                            )
                        }
                        val countLabel = if (state.findMatches.isEmpty()) {
                            "0/0"
                        } else {
                            "${state.activeMatchIndex + 1}/${state.findMatches.size}"
                        }
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(
                            onClick = { viewModel.stepFindMatch(-1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("find_prev_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowUp,
                                contentDescription = "Previous match",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.stepFindMatch(1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("find_next_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Next match",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = viewModel::toggleReplaceBar,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_replace_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FindReplace,
                                contentDescription = "Toggle replace",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = viewModel::toggleFindBar,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close find",
                                tint = Color.White,
                            )
                        }
                    }
                    if (state.showReplaceBar) {
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (state.replaceQuery.isEmpty()) {
                                    Text(
                                        text = "Replace with…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                BasicTextField(
                                    value = state.replaceQuery,
                                    onValueChange = viewModel::onReplaceQueryChange,
                                    singleLine = true,
                                    cursorBrush = SolidColor(Color.White),
                                    textStyle = TextStyle(
                                        color = Color.White,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 13.sp,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(replaceFocusRequester)
                                        .trackFocusBounds()
                                        .testTag("replace_in_note_input"),
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.onReplaceQueryChange("")
                                    replaceFocusRequester.requestFocus()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("replace_clear_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear replacement",
                                    tint = Color.White,
                                )
                            }
                            Text(
                                text = "One",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier
                                    .clickable(enabled = state.findMatches.isNotEmpty() && state.findMatchesQuery == state.findQuery.trim() && state.findMatchesContent == state.contentField.text) {
                                        viewModel.replaceCurrent()
                                        findFocusRequester.requestFocus()
                                    }
                                    .then(if (state.findMatches.isNotEmpty() && state.findMatchesQuery == state.findQuery.trim() && state.findMatchesContent == state.contentField.text) Modifier else Modifier.alpha(0.38f))
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("replace_current_button"),
                            )
                            Text(
                                text = "All",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier
                                    .clickable(enabled = state.findMatches.isNotEmpty() && state.findMatchesQuery == state.findQuery.trim() && state.findMatchesContent == state.contentField.text) {
                                        viewModel.replaceAll()
                                        findFocusRequester.requestFocus()
                                    }
                                    .then(if (state.findMatches.isNotEmpty() && state.findMatchesQuery == state.findQuery.trim() && state.findMatchesContent == state.contentField.text) Modifier else Modifier.alpha(0.38f))
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("replace_all_button"),
                            )
                        }
                    }
                    }
                }

                state.statusBanner?.let { banner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.Black,
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)

                // Main Content Area (Edit / Preview / Side-by-Side Split)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (effectiveMode) {
                        ActivePaneMode.EDIT -> RawMarkdownEditorPane(
                            state = state,
                            searchHighlight = inlineSearchHighlight,
                            scrollState = editorScrollState,
                            focusRequester = editorFocusRequester,
                            textLayout = editorTextLayout,
                            onTextLayout = { editorTextLayout = it },
                            onContentChange = viewModel::onContentChange,
                            modifier = Modifier.fillMaxSize(),
                        )
                        ActivePaneMode.PREVIEW -> MarkdownPreview(
                            document = state.parsedDocument,
                            preferences = state.preferences,
                            searchQuery = previewFindQuery,
                            resolveImageFile = viewModel::resolveImageFile,
                            onToggleTask = viewModel::toggleTaskAtLine,
                            onWikiLinkClick = { target ->
                                viewModel.openOrCreateWikiLink(target, onOpenNote)
                            },
                            onTagClick = { tag ->
                                scope.launch {
                                    if (state.preferences.autoSaveEnabled) {
                                        viewModel.flushSaveNow()
                                    }
                                    onFilterByTag(tag)
                                }
                            },
                            listState = previewListState,
                            showScrollbar = state.preferences.showScrollbars,
                            onEditBlock = { editingBlock = it },
                            modifier = Modifier.fillMaxSize(),
                        )
                        ActivePaneMode.SPLIT -> Row(modifier = Modifier.fillMaxSize()) {
                            RawMarkdownEditorPane(
                                state = state,
                                searchHighlight = inlineSearchHighlight,
                                scrollState = editorScrollState,
                                focusRequester = editorFocusRequester,
                                textLayout = editorTextLayout,
                                onTextLayout = { editorTextLayout = it },
                                onContentChange = viewModel::onContentChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                            MarkdownPreview(
                                document = state.parsedDocument,
                                preferences = state.preferences,
                                searchQuery = previewFindQuery,
                                resolveImageFile = viewModel::resolveImageFile,
                                onToggleTask = viewModel::toggleTaskAtLine,
                                onWikiLinkClick = { target ->
                                    viewModel.openOrCreateWikiLink(target, onOpenNote)
                                },
                                onTagClick = { tag ->
                                    scope.launch {
                                        if (state.preferences.autoSaveEnabled) {
                                            viewModel.flushSaveNow()
                                        }
                                        onFilterByTag(tag)
                                    }
                                },
                                listState = previewListState,
                                showScrollbar = state.preferences.showScrollbars,
                                onEditBlock = { editingBlock = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }

                // Markdown Formatting Toolbar (uniform padding & spacing across every tool)
                if (effectiveMode != ActivePaneMode.PREVIEW) {
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                    MarkdownFormattingBar(
                        tabSpaces = " ".repeat(state.preferences.tabSize),
                        canUndo = state.canUndo,
                        canRedo = state.canRedo,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onAddBulletItem = viewModel::addBulletItem,
                        onAddNumberedItem = viewModel::addNumberedItem,
                        onIndent = viewModel::indentListItem,
                        onUnindent = viewModel::unindentListItem,
                        onAddQuoteItem = viewModel::addQuoteItem,
                        onMoveLineUp = viewModel::moveLineUp,
                        onMoveLineDown = viewModel::moveLineDown,
                        onRemoveLine = viewModel::removeLine,
                        onDeleteParagraph = viewModel::deleteParagraph,
                        onInsertSnippet = { snippet, marker -> viewModel.insertSnippetAtCursor(snippet, marker) },
                        onWrapSelection = { pre, suf, ph -> viewModel.wrapSelection(pre, suf, ph) },
                        onOpenWikiPicker = { showWikiPicker = true },
                        onPickImage = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onJumpToLine = {
                            goToLineInput = ""
                            showGoToLineDialog = true
                        },
                        showScrollbars = state.preferences.showScrollbars,
                        toolOrder = state.preferences.markdownToolOrder,
                        onToolOrderChange = viewModel::setMarkdownToolOrder,
                        arrangeTools = arrangeMarkdownTools,
                    )
                }
            }
        }
    }

    if (showWikiPicker) {
        Dialog(
            onDismissRequest = { showWikiPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                color = Color(0xFF0A0A0A),
                contentColor = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 460.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Link Note [[Wikilink]]", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        IconButton(
                            onClick = { showWikiPicker = false },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(state.allNoteTitles) { noteTitle ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Black, RoundedCornerShape(6.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                                    .clickable {
                                        showWikiPicker = false
                                        viewModel.insertSnippetAtCursor("[[$noteTitle]]")
                                    }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = "[[$noteTitle]]",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingBlock?.let { activeBlock ->
        BlockScopeEditorDialog(
            block = activeBlock,
            onDismiss = { editingBlock = null },
            onApply = { startLine, endLine, updatedMarkdown ->
                editingBlock = null
                viewModel.applyScopedBlockEdit(startLine, endLine, updatedMarkdown)
            },
        )
    }

    if (showGoToLineDialog) {
        GoToLineDialog(
            value = goToLineInput,
            maxDigits = goToLineMaxDigits,
            onValueChange = { goToLineInput = it },
            onDismiss = { showGoToLineDialog = false },
            onConfirm = {
                goToLineInput.toIntOrNull()?.let(::jumpToLine)
            },
        )
    }

    if (confirmDiscardDialog) {
        OledConfirmDialog(
            title = "Discard Edits?",
            message = "Revert this note to how it was when you opened it, discarding all edits from this session?",
            confirmLabel = "Discard",
            onConfirm = {
                confirmDiscardDialog = false
                viewModel.discardEdits()
            },
            onDismiss = { confirmDiscardDialog = false },
            confirmTag = "confirm_discard_edits",
            dismissTag = "cancel_discard_edits",
        )
    }

    if (confirmExitUnsavedDialog) {
        OledConfirmDialog(
            title = "Unsaved Changes",
            message = "Auto-save is off and you have unsaved edits. Save before leaving?",
            confirmLabel = "Save & Exit",
            secondaryActionLabel = "Discard",
            onConfirm = {
                confirmExitUnsavedDialog = false
                scope.launch {
                    viewModel.flushSaveNow(updateBaseline = true)
                    onNavigateBack()
                }
            },
            onSecondaryAction = {
                confirmExitUnsavedDialog = false
                viewModel.discardEdits { onNavigateBack() }
            },
            onDismiss = { confirmExitUnsavedDialog = false },
            confirmTag = "confirm_save_and_exit",
            dismissTag = "cancel_exit_editor",
        )
    }

    if (confirmDeleteDialog) {
        OledConfirmDialog(
            title = "Delete Note?",
            message = "Permanently delete \"${state.title.ifBlank { "this note" }}\"? This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmDeleteDialog = false
                viewModel.deleteCurrentNote(onNavigateBack)
            },
            onDismiss = { confirmDeleteDialog = false },
            confirmTag = "confirm_delete_editor_note",
            dismissTag = "cancel_delete_editor_note",
        )
    }

    if (showShareDialog) {
        val hasSelection = shareSelectionSnapshot.isNotEmpty()
        val effectiveSelectedOnly = hasSelection && shareSelectedOnly
        val targetContent = if (effectiveSelectedOnly) shareSelectionSnapshot else state.contentField.text
        val targetTitle = state.title.ifBlank { "Note" }
        val fileNameOverride = if (effectiveSelectedOnly) "${safeFilenameBase}_selection" else safeFilenameBase
        ShareNoteDialog(
            hasSelection = hasSelection,
            selectedOnly = effectiveSelectedOnly,
            onSelectScope = { shareSelectedOnly = it },
            onShareText = {
                showShareDialog = false
                viewModel.shareText(targetTitle, targetContent) { intent ->
                    if (!launchShareIntent(context, intent)) {
                        viewModel.showBanner("No app available to share")
                    }
                }
            },
            onShareFormat = { format ->
                showShareDialog = false
                viewModel.shareFile(targetTitle, targetContent, format, fileNameOverride) { intent ->
                    if (!launchShareIntent(context, intent)) {
                        viewModel.showBanner("No app available to share")
                    }
                }
            },
            onDismiss = { showShareDialog = false },
        )
    }
}

@Composable
private fun ShareNoteDialog(
    hasSelection: Boolean,
    selectedOnly: Boolean,
    onSelectScope: (Boolean) -> Unit,
    onShareText: () -> Unit,
    onShareFormat: (ExportFormat) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Color(0xFF0A0A0A),
            contentColor = Color.White,
            border = BorderStroke(1.dp, Color.White),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Share", style = MaterialTheme.typography.titleMedium, color = Color.White)
                if (hasSelection) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModeChip(
                            label = "Selected text",
                            selected = selectedOnly,
                            onClick = { onSelectScope(true) },
                            testTag = "share_scope_selection",
                        )
                        ModeChip(
                            label = "Whole note",
                            selected = !selectedOnly,
                            onClick = { onSelectScope(false) },
                            testTag = "share_scope_note",
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                ShareOptionRow("Plain text", "share_format_text", onShareText)
                ShareOptionRow("Markdown (.md)", "share_format_md") { onShareFormat(ExportFormat.MARKDOWN) }
                ShareOptionRow("HTML (.html)", "share_format_html") { onShareFormat(ExportFormat.HTML) }
                ShareOptionRow("PDF (.pdf)", "share_format_pdf") { onShareFormat(ExportFormat.PDF) }
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("share_dialog_cancel"),
                    ) {
                        Text("Cancel", color = Color(0xFFD4D4D4))
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareOptionRow(
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .background(Color(0xFF141414), RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        Icon(
            imageVector = Icons.Outlined.Share,
            contentDescription = label,
            tint = Color(0xFFA3A3A3),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun GoToLineDialog(
    value: String,
    maxDigits: Int,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val isValid = value.toIntOrNull()?.let { it > 0 } == true
    val inputFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { inputFocusRequester.requestFocus() }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0A0A0A),
            contentColor = Color.White,
            border = BorderStroke(1.dp, Color.White),
            shape = RoundedCornerShape(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            ) {
                Text("Go to line", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Enter a line number. Numbers past the end jump to the last line.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                BasicTextField(
                    value = value,
                    onValueChange = { candidate ->
                        if (candidate.length <= maxDigits && candidate.all(Char::isDigit)) {
                            onValueChange(candidate)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    cursorBrush = SolidColor(Color.White),
                    textStyle = TextStyle(
                        color = Color.White,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 16.sp,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester)
                        .background(Color.Black, RoundedCornerShape(4.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("go_to_line_input"),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("go_to_line_cancel"),
                    ) {
                        Text("Cancel", color = Color(0xFFD4D4D4))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        enabled = isValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color(0xFF404040),
                            disabledContentColor = Color(0xFF888888),
                        ),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("go_to_line_confirm"),
                    ) {
                        Text("Go")
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        color = if (selected) Color.White else Color(0xFF0A0A0A),
        contentColor = if (selected) Color.Black else Color(0xFFA3A3A3),
        border = BorderStroke(1.dp, if (selected) Color.White else MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(5.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun RawMarkdownEditorPane(
    state: EditorUiState,
    searchHighlight: EditorInlineSearchHighlight,
    scrollState: ScrollState,
    focusRequester: FocusRequester,
    textLayout: TextLayoutResult?,
    onTextLayout: (TextLayoutResult) -> Unit,
    onContentChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentSyntaxSpans = state.syntaxSpans.takeIf {
        state.syntaxSpansContent == state.contentField.text
    }.orEmpty()
    // Search highlighting is drawn separately. Keep this transformation stable
    // while the find query and its asynchronous results change.
    val visualTransformation = remember(currentSyntaxSpans) {
        MarkdownSyntaxVisualTransformation(currentSyntaxSpans, "")
    }
    val fontSize = state.preferences.editorFontSizeSp.sp
    val lineHeight = (state.preferences.editorFontSizeSp * state.preferences.lineSpacingMultiplier).sp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier.background(Color.Black),
    ) {
        val viewportHeightPx = with(density) { maxHeight.toPx() }

        // Only follow the caret when it is at the absolute start or end of the document.
        // Use immediate scroll jumps; caret boundary navigation must not animate.
        LaunchedEffect(state.contentField.selection.min, textLayout, viewportHeightPx) {
            val layout = textLayout ?: return@LaunchedEffect
            val caret = state.contentField.selection.min
            val textLength = state.contentField.text.length
            if (caret == 0) {
                if (scrollState.value != 0) scrollState.scrollTo(0)
            } else if (caret >= textLength && textLength > 0) {
                val lastLine = (layout.lineCount - 1).coerceAtLeast(0)
                val bottom = layout.getLineBottom(lastLine)
                val target = (bottom - viewportHeightPx + 80f)
                    .coerceIn(0f, scrollState.maxValue.toFloat())
                    .toInt()
                if (kotlin.math.abs(target - scrollState.value) > 4) {
                    scrollState.scrollTo(target)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(vertical = 12.dp),
        ) {
            if (state.preferences.showLineNumbers) {
                EditorLineNumberGutter(
                    textLayout = textLayout,
                    scrollState = scrollState,
                    viewportHeightPx = viewportHeightPx,
                    gutterFontSize = (state.preferences.editorFontSizeSp - 2f).coerceAtLeast(10f).sp,
                    lineHeight = lineHeight,
                    topPaddingPx = with(density) { 12.dp.toPx() },
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        end = 14.dp,
                        start = if (state.preferences.showLineNumbers) 0.dp else 14.dp,
                    )
                    .drawBehind {
                        val layout = textLayout
                        val highlight = searchHighlight

                        // The offsets are valid only for the exact content snapshot
                        // used when the ViewModel calculated them.
                        if (
                            layout != null &&
                            highlight.query.isNotEmpty() &&
                            highlight.content == layout.layoutInput.text.text
                        ) {
                            val textLength = layout.layoutInput.text.length
                            val inactiveColor = Color.White.copy(alpha = 0x40 / 255f)
                            val activeColor = Color.White.copy(alpha = 0x66 / 255f)

                            highlight.matches.forEach { matchStart ->
                                if (matchStart < 0 || matchStart >= textLength) {
                                    return@forEach
                                }

                                val matchEnd = (matchStart + highlight.query.length)
                                    .coerceAtMost(textLength)
                                val color = if (
                                    matchStart == highlight.activeMatchStart
                                ) activeColor else inactiveColor

                                // Draw one background rectangle per character.
                                // This naturally handles wrapped and multi-line matches.
                                for (offset in matchStart until matchEnd) {
                                    val bounds = layout.getBoundingBox(offset)
                                    if (bounds.width > 0f && bounds.height > 0f) {
                                        drawRect(
                                            color = color,
                                            topLeft = Offset(bounds.left, bounds.top),
                                            size = Size(bounds.width, bounds.height),
                                        )
                                    }
                                }
                            }
                        }
                    },
            ) {
                if (state.contentField.text.isEmpty()) {
                    Text(
                        text = "Write Markdown, \$LaTeX\$, [[wikilinks]], tables, or ```chart blocks…",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            color = Color(0xFF525252),
                        ),
                    )
                }
                BasicTextField(
                    value = state.contentField,
                    onValueChange = onContentChange,
                    onTextLayout = onTextLayout,
                    visualTransformation = visualTransformation,
                    cursorBrush = SolidColor(Color.White),
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        color = Color(0xFFF5F5F5),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .trackFocusBounds()
                        .testTag("editor_markdown_input"),
                )
            }
        }

        if (state.preferences.showScrollbars && scrollState.maxValue > 0) {
            VerticalScrollIndicator(
                progress = { scrollState.value.toFloat() / scrollState.maxValue },
                thumbFraction = {
                    scrollState.viewportSize.toFloat() /
                        (scrollState.viewportSize + scrollState.maxValue).coerceAtLeast(1)
                },
                isScrolling = { scrollState.isScrollInProgress },
                onScrollToFraction = { fraction ->
                    scrollState.scrollTo((scrollState.maxValue * fraction).toInt())
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(18.dp)
                    .padding(end = 4.dp),
                testTag = "editor_scrollbar",
            )
        }
    }
}

@Composable
private fun EditorLineNumberGutter(
    textLayout: TextLayoutResult?,
    scrollState: ScrollState,
    viewportHeightPx: Float,
    gutterFontSize: TextUnit,
    lineHeight: TextUnit,
    topPaddingPx: Float,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 256)
    val gutterTextStyle = remember(gutterFontSize) {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = gutterFontSize,
            color = Color(0xFF525252),
        )
    }

    // Store newline offsets once. Looking up a visual line's logical number is
    // then O(log n), without rebuilding a map for every visual line on each edit.
    val newlineOffsets = remember(textLayout?.layoutInput?.text) {
        val text = textLayout?.layoutInput?.text?.text.orEmpty()
        IntArray(text.count { it == '\n' }).also { offsets ->
            var next = 0
            text.forEachIndexed { index, char ->
                if (char == '\n') offsets[next++] = index
            }
        }
    }

    val totalLogicalLines = (newlineOffsets.size + 1).coerceAtLeast(1)
    val digitCount = totalLogicalLines.toString().length.coerceAtLeast(2)
    val digitsWidthPx = remember(gutterTextStyle, digitCount) {
        textMeasurer.measure("8".repeat(digitCount), style = gutterTextStyle).size.width
    }
    // Canvas onDraw can run every frame while scrolling. Cache the measured line-number
    // layouts instead of re-measuring them on each draw.
    val gutterLayoutCache = remember(gutterTextStyle, totalLogicalLines) {
        mutableMapOf<Int, TextLayoutResult>()
    }
    val startPadDp = 10.dp
    val endPadDp = 10.dp
    val gutterWidthDp = with(density) { digitsWidthPx.toDp() } + startPadDp + endPadDp
    val gutterHeightDp = if (textLayout != null && textLayout.lineCount > 0) {
        val lastBottom = textLayout.getLineBottom(textLayout.lineCount - 1)
        val totalHeightPx = maxOf(textLayout.size.height.toFloat(), lastBottom)
        with(density) { totalHeightPx.toDp() }
    } else {
        with(density) { lineHeight.toDp() }
    }

    Canvas(
        modifier = Modifier
            .width(gutterWidthDp)
            .height(gutterHeightDp)
            .testTag("editor_line_number_gutter"),
    ) {
        val startPadPx = startPadDp.toPx()
        val endPadPx = endPadDp.toPx()
        val layout = textLayout
        if (layout == null || layout.lineCount <= 0) {
            val measured = textMeasurer.measure("1", style = gutterTextStyle)
            val x = (size.width - endPadPx - measured.size.width).coerceAtLeast(startPadPx)
            drawText(textLayoutResult = measured, topLeft = Offset(x, 0f))
            return@Canvas
        }

        val totalLines = layout.lineCount
        // Wrapped continuation lines share a logical line; only number logical line starts.
        val laidOutText = layout.layoutInput.text.text
        val firstVis: Int
        val lastVis: Int
        if (viewportHeightPx > 0f && totalLines > 1) {
            val bufferPx = 320f
            val visibleTop = (scrollState.value - topPaddingPx - bufferPx).coerceAtLeast(0f)
            val visibleBottom = (scrollState.value - topPaddingPx + viewportHeightPx + bufferPx).coerceAtLeast(visibleTop)
            firstVis = layout.getLineForVerticalPosition(visibleTop).coerceIn(0, totalLines - 1)
            lastVis = layout.getLineForVerticalPosition(visibleBottom).coerceIn(firstVis, totalLines - 1)
        } else {
            firstVis = 0
            lastVis = totalLines - 1
        }

        fun logicalLineNumber(charOffset: Int): Int {
            var low = 0
            var high = newlineOffsets.size
            while (low < high) {
                val mid = (low + high) ushr 1
                if (newlineOffsets[mid] < charOffset) low = mid + 1 else high = mid
            }
            return low + 1
        }

        for (v in firstVis..lastVis) {
            val lineStart = layout.getLineStart(v)
            val isLogicalLineStart = lineStart == 0 ||
                (lineStart - 1 < laidOutText.length && laidOutText[lineStart - 1] == '\n')
            if (!isLogicalLineStart) continue
            val logicalNum = logicalLineNumber(lineStart)
            val measured = gutterLayoutCache.getOrPut(logicalNum) {
                textMeasurer.measure(
                    text = logicalNum.toString(),
                    style = gutterTextStyle,
                )
            }
            val x = (size.width - endPadPx - measured.size.width).coerceAtLeast(startPadPx)
            val lineTop = layout.getLineTop(v)
            val maxTop = (layout.getLineBottom(v) - measured.size.height).coerceAtLeast(lineTop)
            val y = (layout.getLineBaseline(v) - measured.firstBaseline).coerceIn(lineTop, maxTop)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(x, y),
            )
        }
    }
}

private data class MarkdownTool(
    val id: String,
    val label: String,
    val onClick: () -> Unit,
    val bold: Boolean = false,
    val enabled: Boolean = true,
)

@Composable
private fun MarkdownFormattingBar(
    tabSpaces: String,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddBulletItem: () -> Unit,
    onAddNumberedItem: () -> Unit,
    onIndent: () -> Unit,
    onUnindent: () -> Unit,
    onAddQuoteItem: () -> Unit,
    onMoveLineUp: () -> Unit,
    onMoveLineDown: () -> Unit,
    onRemoveLine: () -> Unit,
    onDeleteParagraph: () -> Unit,
    onInsertSnippet: (String, String?) -> Unit,
    onWrapSelection: (String, String, String) -> Unit,
    onOpenWikiPicker: () -> Unit,
    onPickImage: () -> Unit,
    onJumpToLine: () -> Unit,
    showScrollbars: Boolean,
    toolOrder: List<String>,
    onToolOrderChange: (List<String>) -> Unit,
    // Hoisted from EditorScreen: toggled via the top overflow (⋮) menu item
    // ("Arrange Markdown Tools" / "Done Arranging Tools").
    arrangeTools: Boolean,
) {
    val scrollState = rememberScrollState()
    // Explicit MutableState objects (not delegated vars) for everything the
    // drag gesture and the auto-scroll/settle effects read and write: the
    // objects are stable, so handlers captured by pointerInput/effects
    // always see current values instead of a composition-time snapshot.
    val localOrderState = remember(toolOrder) { mutableStateOf(toolOrder) }
    val currentToolOrderState = rememberUpdatedState(toolOrder)
    val currentOrder = localOrderState.value
    val draggedIdState = remember { mutableStateOf<String?>(null) }
    val isDragActiveState = remember { mutableStateOf(false) }
    val dragOverlayLeftPxState = remember { mutableStateOf(0f) }
    val dragPointerXState = remember { mutableStateOf(0f) }
    val dragGrabOffsetPxState = remember { mutableStateOf(0f) }
    val dragItemWidthPxState = remember { mutableStateOf(0f) }
    val viewportWidthPxState = remember { mutableStateOf(0f) }
    // Separate per-mode content bounds (leftInContentPx to widthPx) so toggling
    // arrange mode can anchor on the exact tool currently visible at the left
    // edge instead of jumping back to index 0 or losing the previous mode's layout.
    val normalItemBounds = remember { mutableMapOf<String, Pair<Float, Float>>() }
    val arrangeItemBounds = remember { mutableMapOf<String, Pair<Float, Float>>() }
    val wasArrangingState = remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val contentPaddingStartPx = with(density) { 10.dp.toPx() }
    val scrollbarStripHeightPx = with(density) { 8.dp.toPx() }
    val toolbarItemSpacingPx = with(density) { 8.dp.toPx() }
    val autoScrollEdgePx = with(density) { 56.dp.toPx() }
    val autoScrollMaxDeltaPx = with(density) { 16.dp.toPx() }
    val showScrollbarsState = rememberUpdatedState(showScrollbars)

    // Enter/leave arrange mode (toggled from the top overflow menu): entering
    // restarts from the persisted order; leaving persists the local order and
    // clears any in-flight drag. Both transitions preserve the scroll anchor so
    // the toolbar stays right where the user was viewing it.
    LaunchedEffect(arrangeTools) {
        val currentScroll = scrollState.value.toFloat()
        val anchor: Pair<String, Float>? = when {
            arrangeTools && !wasArrangingState.value -> {
                val entry = normalItemBounds.entries
                    .filter { (_, span) -> span.first + span.second > currentScroll }
                    .minByOrNull { (_, span) -> span.first }
                entry?.let { it.key to (currentScroll - it.value.first) }
            }
            !arrangeTools && wasArrangingState.value -> {
                val entry = arrangeItemBounds.entries
                    .filter { (_, span) -> span.first + span.second > currentScroll }
                    .minByOrNull { (_, span) -> span.first }
                entry?.let { it.key to (currentScroll - it.value.first) }
            }
            else -> null
        }

        if (arrangeTools) {
            localOrderState.value = currentToolOrderState.value
            wasArrangingState.value = true
        } else if (wasArrangingState.value) {
            wasArrangingState.value = false
            onToolOrderChange(localOrderState.value)
            draggedIdState.value = null
            isDragActiveState.value = false
        }

        if (anchor != null) {
            val (anchorId, relativeOffset) = anchor
            val targetBounds = if (arrangeTools) arrangeItemBounds else normalItemBounds
            withFrameNanos { }
            targetBounds[anchorId]?.let { (targetLeft, _) ->
                val targetScroll = (targetLeft + relativeOffset)
                    .roundToInt()
                    .coerceIn(0, scrollState.maxValue)
                scrollState.scrollTo(targetScroll)
            }
        }
    }

    val tools = remember(tabSpaces, canUndo, canRedo, onUndo, onRedo, onAddBulletItem, onAddNumberedItem,
        onIndent, onUnindent, onAddQuoteItem, onMoveLineUp, onMoveLineDown, onRemoveLine,
        onDeleteParagraph, onInsertSnippet, onWrapSelection, onOpenWikiPicker, onPickImage, onJumpToLine) {
        listOf(
            MarkdownTool("undo", "Undo", onUndo, enabled = canUndo),
            MarkdownTool("redo", "Redo", onRedo, enabled = canRedo),
            MarkdownTool("tab", "Tab", { onInsertSnippet(tabSpaces, null) }),
            MarkdownTool("bullet", "• List", onAddBulletItem),
            MarkdownTool("numbered", "1. List", onAddNumberedItem),
            MarkdownTool("indent", "Indent", onIndent),
            MarkdownTool("unindent", "Unindent", onUnindent),
            MarkdownTool("quote", "> Quote", onAddQuoteItem),
            MarkdownTool("move_up", "↑ Line", onMoveLineUp),
            MarkdownTool("move_down", "↓ Line", onMoveLineDown),
            MarkdownTool("delete_line", "Del Line", onRemoveLine),
            MarkdownTool("delete_paragraph", "Del ¶", onDeleteParagraph),
            MarkdownTool("heading1", "H1", { onInsertSnippet("\n# ", null) }),
            MarkdownTool("heading2", "H2", { onInsertSnippet("\n## ", null) }),
            MarkdownTool("bold", "B", { onWrapSelection("**", "**", "") }, bold = true),
            MarkdownTool("italic", "I", { onWrapSelection("*", "*", "") }),
            MarkdownTool("highlight", "==", { onWrapSelection("==", "==", "") }),
            MarkdownTool("inline_code", "`Code`", { onWrapSelection("`", "`", "") }),
            MarkdownTool("code_block", "```", { onInsertSnippet("\n```\n${CURSOR_MARKER}\n```\n", CURSOR_MARKER) }),
            MarkdownTool("task", "Task", { onInsertSnippet("\n- [ ] ", null) }),
            MarkdownTool("table", "Table", { onInsertSnippet("\n| ${CURSOR_MARKER} |  |\n| --- | --- |\n", CURSOR_MARKER) }),
            MarkdownTool("math_inline", "\$Math\$", { onWrapSelection("\$", "\$", "") }),
            MarkdownTool("math_block", "\$\$Block\$\$", { onInsertSnippet("\n\$\$\n${CURSOR_MARKER}\n\$\$\n", CURSOR_MARKER) }),
            MarkdownTool("link", "Link", { onWrapSelection("[", "]()", "") }),
            MarkdownTool("wiki", "[[Wiki]]", { onOpenWikiPicker() }),
            MarkdownTool("citation", "[^Cite]", { onInsertSnippet("[^1]\n\n[^1]: ${CURSOR_MARKER}", CURSOR_MARKER) }),
            MarkdownTool("chart", "Chart", { onInsertSnippet("\n```chart\n${CURSOR_MARKER}\n```\n", CURSOR_MARKER) }),
            MarkdownTool("diagram", "Diagram", { onInsertSnippet("\n```diagram\n${CURSOR_MARKER}\n```\n", CURSOR_MARKER) }),
            MarkdownTool("go_to_line", "Go to line", onJumpToLine),
        )
    }
    val imageTool = remember(onPickImage) { MarkdownTool("image", "Image", onPickImage) }
    val allTools = remember(tools, imageTool) { tools + imageTool }
    val toolsById = remember(allTools) { allTools.associateBy(MarkdownTool::id) }
    val orderedTools = remember(allTools, currentOrder) {
        val defaults = allTools.map(MarkdownTool::id)
        val validOrder = currentOrder.filter { it in toolsById }
        (validOrder + defaults.filterNot { it in validOrder }).mapNotNull(toolsById::get)
    }

    // --- Drag-to-arrange machinery (arrange mode only; see ToolbarReorder.kt) ---
    // All of these read/write the stable MutableState objects above, never a
    // composition-captured copy of the order, so the long-lived gesture
    // detector and effects cannot act on a stale order mid-drag.
    val allToolsState = rememberUpdatedState(allTools)

    fun effectiveOrderIds(): List<String> {
        val defaults = allToolsState.value.map(MarkdownTool::id)
        val defaultIds = defaults.toSet()
        val valid = localOrderState.value.filter { it in defaultIds }.distinct()
        return valid + defaults.filterNot { it in valid }
    }

    fun visibleToolbarBounds(): List<ToolbarItemBounds> {
        val scrollX = scrollState.value.toFloat()
        val ids = effectiveOrderIds()
        return ids.mapIndexedNotNull { index, id ->
            arrangeItemBounds[id]?.let { (leftInContent, sizePx) ->
                ToolbarItemBounds(
                    id = id,
                    index = index,
                    offsetPx = leftInContent - scrollX,
                    sizePx = sizePx,
                )
            }
        }
    }

    fun moveDraggedItemIfNeeded() {
        val draggedId = draggedIdState.value ?: return
        val ids = effectiveOrderIds()
        val fromIndex = ids.indexOf(draggedId)
        if (fromIndex < 0) return

        // Wait until the Row has laid out the latest order: in a Row with spacing,
        // every laid-out item must appear strictly to the right of its predecessor.
        var prevRight = Float.NEGATIVE_INFINITY
        for (id in ids) {
            val (left, width) = arrangeItemBounds[id] ?: return
            if (left < prevRight - 1f) return
            prevRight = left + width
        }

        val bounds = visibleToolbarBounds()
        if (bounds.size != ids.size) return

        val visualCenterPx =
            dragPointerXState.value -
                dragGrabOffsetPxState.value +
                dragItemWidthPxState.value / 2f

        val target = toolbarDragTarget(
            itemBounds = bounds,
            draggedId = draggedId,
            draggedIndex = fromIndex,
            draggedVisualCenterPx = visualCenterPx,
        ) ?: return

        val toIndex = ids.indexOf(target.id)
        if (toIndex < 0 || fromIndex == toIndex) return

        localOrderState.value = moveToolbarItem(ids, draggedId, toIndex)
    }

    fun startToolbarDrag(pointerXPx: Float) {
        val bounds = visibleToolbarBounds()
        if (bounds.isEmpty()) return
        val hit = bounds.firstOrNull {
            pointerXPx >= it.offsetPx && pointerXPx <= it.offsetPx + it.sizePx
        } ?: bounds.firstOrNull {
            pointerXPx >= it.offsetPx - toolbarItemSpacingPx / 2f &&
                pointerXPx <= it.offsetPx + it.sizePx + toolbarItemSpacingPx / 2f
        } ?: return

        draggedIdState.value = hit.id
        isDragActiveState.value = true
        dragGrabOffsetPxState.value = (pointerXPx - hit.offsetPx).coerceIn(0f, hit.sizePx)
        dragItemWidthPxState.value = hit.sizePx
        dragPointerXState.value = pointerXPx
        dragOverlayLeftPxState.value = hit.offsetPx
    }

    fun dragToolbarItemTo(pointerXPx: Float) {
        if (draggedIdState.value == null) return
        dragPointerXState.value = pointerXPx
        dragOverlayLeftPxState.value = pointerXPx - dragGrabOffsetPxState.value
        moveDraggedItemIfNeeded()
    }

    fun endToolbarDrag() {
        isDragActiveState.value = false
    }

    // Edge auto-scroll while dragging, so tools beyond the viewport are
    // reachable. Because the dragged chip is rendered as a viewport-coordinate
    // overlay glued to the pointer, scrolling never shifts or drops it.
    LaunchedEffect(draggedIdState.value) {
        if (draggedIdState.value == null) return@LaunchedEffect
        while (draggedIdState.value != null) {
            withFrameNanos {}
            if (!isDragActiveState.value) break
            val visualLeftPx = dragPointerXState.value - dragGrabOffsetPxState.value
            val deltaPx = toolbarAutoScrollDeltaPx(
                visualLeftPx = visualLeftPx,
                visualRightPx = visualLeftPx + dragItemWidthPxState.value,
                pointerXPx = dragPointerXState.value,
                viewportWidthPx = viewportWidthPxState.value,
                edgeZonePx = autoScrollEdgePx,
                maxDeltaPx = autoScrollMaxDeltaPx,
            )
            if (deltaPx != 0f) {
                val consumedPx = scrollState.scrollBy(deltaPx)
                if (consumedPx != 0f) {
                    moveDraggedItemIfNeeded()
                }
            }
        }
    }

    // On release, ease the floating overlay chip directly into its final slot.
    LaunchedEffect(draggedIdState.value, isDragActiveState.value) {
        val settledId = draggedIdState.value ?: return@LaunchedEffect
        if (isDragActiveState.value) return@LaunchedEffect
        withFrameNanos { }
        val startLeftPx = dragOverlayLeftPxState.value
        val targetLeftPx = arrangeItemBounds[settledId]
            ?.let { (leftInContent, _) -> leftInContent - scrollState.value.toFloat() }
            ?: startLeftPx
        val distancePx = targetLeftPx - startLeftPx
        if (abs(distancePx) > 0.5f) {
            var startNanos = -1L
            var done = false
            while (!done) {
                dragOverlayLeftPxState.value = withFrameNanos { frameNanos ->
                    if (startNanos < 0L) startNanos = frameNanos
                    val progress = ((frameNanos - startNanos).toDouble() / 1_000_000.0 / 150.0)
                        .coerceIn(0.0, 1.0)
                    val eased = 1.0 - (1.0 - progress) * (1.0 - progress)
                    if (progress >= 1.0) {
                        done = true
                        targetLeftPx
                    } else {
                        (startLeftPx + distancePx * eased).toFloat()
                    }
                }
            }
        }
        draggedIdState.value = null
    }

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0A0A)),
        ) {
            // Height restored to the pre-header layout (before the 30dp
            // scrollbar/Arrange header row was added): 48dp chips + 2dp
            // vertical padding = 52dp total. The scrollbar overlays the 8dp
            // strip above the visual chips (2dp row padding + 6dp chip
            // padding) instead of occupying its own row above the tools.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { viewportWidthPxState.value = it.width.toFloat() },
            ) {
                // Both normal and arrange modes share a non-lazy Row + scrollState so
                // items are never recycled/cancelled mid-drag near edges, view position
                // is preserved across mode toggles, and the scrollbar behaves identically.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(arrangeTools) {
                            if (!arrangeTools) return@pointerInput
                            awaitEachGesture {
                                // Observe on Initial pass so neither horizontalScroll nor child
                                // modifiers can swallow the down event before long-press fires.
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial,
                                )
                                // Leave the top 8.dp scrollbar strip to HorizontalScrollIndicator.
                                if (showScrollbarsState.value &&
                                    scrollState.maxValue > 0 &&
                                    down.position.y < scrollbarStripHeightPx
                                ) {
                                    return@awaitEachGesture
                                }
                                val startPosition = down.position
                                var currentPosition = startPosition
                                val touchSlop = viewConfiguration.touchSlop
                                val timedOutForLongPress = withTimeoutOrNull(
                                    viewConfiguration.longPressTimeoutMillis,
                                ) {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: return@withTimeoutOrNull false
                                        if (!change.pressed) return@withTimeoutOrNull false
                                        currentPosition = change.position
                                        if ((currentPosition - startPosition).getDistance() > touchSlop) {
                                            return@withTimeoutOrNull false
                                        }
                                    }
                                    @Suppress("UNREACHABLE_CODE")
                                    false
                                } == null
                                if (!timedOutForLongPress) return@awaitEachGesture

                                startToolbarDrag(currentPosition.x)
                                if (draggedIdState.value == null) return@awaitEachGesture
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            change?.consume()
                                            break
                                        }
                                        // Consume on Initial pass so horizontalScroll never steals
                                        // drag events from the held chip.
                                        change.consume()
                                        dragToolbarItemTo(change.position.x)
                                    }
                                } finally {
                                    endToolbarDrag()
                                }
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState)
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        orderedTools.forEach { tool ->
                            key(tool.id) {
                                val itemModifier = Modifier.onGloballyPositioned { coords ->
                                    if (!coords.isAttached) return@onGloballyPositioned
                                    val span = (contentPaddingStartPx + coords.positionInParent().x) to coords.size.width.toFloat()
                                    if (arrangeTools) {
                                        arrangeItemBounds[tool.id] = span
                                    } else {
                                        normalItemBounds[tool.id] = span
                                    }
                                }
                                if (!arrangeTools) {
                                    Box(modifier = itemModifier) {
                                        if (tool.id == imageTool.id) {
                                            ToolbarIconChip(
                                                icon = Icons.Outlined.Image,
                                                contentDescription = "Insert image",
                                                testTag = "toolbar_pick_image",
                                                onClick = tool.onClick,
                                            )
                                        } else {
                                            ToolbarChip(tool.label, bold = tool.bold, enabled = tool.enabled, onClick = tool.onClick)
                                        }
                                    }
                                } else {
                                    val isDragged = tool.id == draggedIdState.value
                                    ReorderableToolbarChip(
                                        tool = tool,
                                        modifier = itemModifier.alpha(if (isDragged) 0f else 1f),
                                    )
                                }
                            }
                        }
                    }
                }

                val draggedTool = draggedIdState.value?.let { toolsById[it] }
                if (arrangeTools && draggedTool != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .graphicsLayer {
                                translationX = dragOverlayLeftPxState.value
                                alpha = 0.92f
                            },
                    ) {
                        ReorderableToolbarChip(tool = draggedTool)
                    }
                }

                if (showScrollbars && scrollState.maxValue > 0) {
                    HorizontalScrollIndicator(
                        progress = { scrollState.value.toFloat() / scrollState.maxValue.coerceAtLeast(1) },
                        thumbFraction = {
                            scrollState.viewportSize.toFloat() /
                                (scrollState.viewportSize + scrollState.maxValue).coerceAtLeast(1)
                        },
                        isScrolling = { scrollState.isScrollInProgress || draggedIdState.value != null },
                        onScrollToFraction = { fraction ->
                            scrollState.scrollTo((fraction * scrollState.maxValue).toInt())
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(8.dp)
                            .padding(horizontal = 10.dp),
                        testTag = "markdown_tools_scrollbar",
                    )
                }
            }
        }
    }
}

@Composable
private fun ReorderableToolbarChip(
    tool: MarkdownTool,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("⠿", style = MaterialTheme.typography.labelMedium, color = Color.White)
        ToolbarChip(tool.label, bold = tool.bold, enabled = true, onClick = null)
    }
}

@Composable
private fun ToolbarChip(
    label: String,
    bold: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .defaultMinSize(minWidth = 48.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        enabled = enabled,
                        interactionSource = null,
                        indication = NoIndication,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(36.dp)
                .defaultMinSize(minWidth = 48.dp)
                .background(Color(0xFF141414), RoundedCornerShape(4.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (enabled) Color.White else Color(0xFF525252),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ToolbarIconChip(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .defaultMinSize(minWidth = 48.dp)
            .clickable(
                interactionSource = null,
                indication = NoIndication,
                onClick = onClick,
            )
            .padding(vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(36.dp)
                .defaultMinSize(minWidth = 48.dp)
                .background(Color(0xFF141414), RoundedCornerShape(4.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
