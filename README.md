# DroidNotes

DroidNotes is an offline-first Android notes app built with Jetpack Compose. Notes are written in
Markdown and rendered natively — no WebView — with LaTeX math, inline charts, diagrams, tables,
tasks, wikilinks, tags, citations, and a knowledge graph. Everything is stored locally on the
device; the app declares no network permissions.

- **Package / application ID:** `com.droidnotes`
- **Version:** 1.0 (`versionCode` 1, `versionName` "1.0")
- **Minimum Android:** API 26 (Android 8.0); **target SDK:** 35; **compile SDK:** 36.1
- **License:** no license file is included in this repository.

---

## Download Release

- **Download from releases:** [releases](https://github.com/Blend973/droidnotes/releases/)

To verify a downloaded APK on Linux/macOS:

```bash
sha256sum app-release.apk       # Linux
shasum -a 256 app-release.apk   # macOS
```

Or build from source in **Building from source** below.

---

## Bug Report

1. Search [existing issues](https://github.com/Blend973/droidnotes/issues) first.
2. **[Open a bug report](https://github.com/Blend973/droidnotes/issues/new?labels=bug)** with a
   clear title and reproducible steps.

Include:

- **Expected vs. actual behavior**; screenshots / short reproduction Markdown if relevant.
- **Steps to reproduce**; whether it happens on a new note, existing note, preview, split view,
  template, chart/diagram/math block, export, or graph.
- **DroidNotes version:** release `v1.0` / `1.0`, or source commit / branch; install source
  (release APK or local build).
- **Environment:** Android version, device / emulator, API level, relevant app settings.
- **Logs / crash trace**; build environment (JDK 17, Android SDK, Gradle command) for build
  failures.
- **Frequency / workarounds** if known.

Do not paste passwords, keystore secrets, private keys, or private note contents. Redact personal
information from screenshots, logs, notes, exports, and crash reports. Security vulnerabilities
should not be reported in a public bug report; contact the repository owner privately if a private
reporting channel is available.

---

## Features

### Notes library

- Note list with title, content preview snippet, tags, word count, last-updated time, and note
  count; previews and word counts can be toggled in settings.
- **Search:** quick title filter, plus a *keyword search mode* scanning title and content.
  Keyword results show per-line matching snippets, match counts, and per-note match groups (up to
  40 lines per note); results can open a note scrolled to a match. Search is debounced.
- **Sorting:** recently modified, newest created, title A–Z, title Z–A, longest first. Bookmarked
  notes always sort first. Sort choice persists.
- **Bookmarks:** per-note bookmark toggle; "bookmarked only" filter.
- **Tags:** `#tag` tokens are extracted from note content (code blocks excluded); tag chips filter
  the library; tags propagate to graph nodes. Tag syntax: `#letter…`, letters/digits/`_`/`-`,
  up to 32 chars, lowercased.
- **Multi-select:** select mode, select all visible, batch delete, batch export.
- **Create:** blank note, or create from a template; titles auto-derive from the first heading or
  first non-empty line when left blank/"Untitled Note".
- **Import:** one or more `.md` / `.txt` (plain-text) files; title comes from the file name, or
  the first heading/line if the provider gives no name.

### Markdown editor

- **Layout modes:** *Edit*, *Preview*, and *Split* (wide screens); default layout configurable;
  responsive navigation (bottom bar / side rail); adaptive split on wide windows.
- **Source editor:** raw Markdown with syntax highlighting (headings, code, LaTeX, links), line
  numbers (toggle), configurable font size, line spacing, tab width (2/4), scroll indicators,
  *go to line*, snippet insertion.
- **Undo / redo:** fine-grained operation history (typing coalescing, 500-entry / 2 MB budgets);
  discard edits reverts the session to its baseline; unsaved-changes prompt when auto-save is off.
- **Auto-save:** debounced (600 ms) auto-save while typing plus flush on exit; manual save;
  saving / saved status; auto-save on/off in settings. Bookmark toggle; delete note.
- **Find & replace:** in-note find bar; replace bar; next/previous match; replace current; replace
  all; match counts; matching-block highlighting in preview; jump-to-match navigation (also used
  when opening from keyword search).
- **Formatting toolbar** (reorderable; order persisted): undo, redo, tab, bullet list, numbered
  list, indent, unindent, quote, move line up/down, delete line, delete paragraph, H1, H2, bold,
  italic, highlight (`==…==`), inline code, code block, task, table, inline math, math block,
  link, `[[wikilink]]` picker, citation, chart, diagram, image, go to line.
- **Wikilinks:** `[[Note Title]]` or `[[Target|Display text]]`; open an existing note by title
  (case-insensitive) or create a new note titled with the target; wikilinks between notes are
  indexed. `[[…]]` insertion picker lists all note titles.
- **Tasks:** `- [ ]` / `- [x]` task lists; checkboxes toggle directly in preview (source line
  rewritten); completed items render struck through.
- **Images:** pick an image; pasted/selected images are downscaled (max 1600 px), re-encoded as
  JPEG (quality 85, alpha flattened onto a dark canvas), content-hash named, stored app-private;
  Markdown reference `![alt](local://images/img_….jpg)`; orphaned image files are garbage
  collected; images render in preview.
- **Smart paste:** clipboard image → saved image; clipboard HTML rich text → converted to
  Markdown; plain text → inserted. *Copy as Markdown*; *Copy as Rich Text (HTML)*.
- **Block-scope editing:** in *Preview* or *Split*, rendered blocks that support scoped editing
  show an **Edit** button; clicking the rendered block or the button opens a block dialog instead
  of requiring raw Markdown changes. **Cancel** discards dialog changes; **Apply …** replaces only
  the original source line range (including quote-prefix handling); the rest of the note is
  untouched. Current supported blocks are **tables**, **charts**, **diagrams**, and **LaTeX
  blocks**; other elements
  (headings, ordinary paragraphs, lists, code blocks, images, quotes, rules, citations, trees,
  inline math, etc.) are edited in raw Markdown. Rendered **tasks** have direct checkbox toggling;
  wikilinks, tags, citations, external links, and tasks also respond in preview where listed above.
  - **Tables — `Edit Table Scope`:** scrollable grid; edit header cells and body cells; preserve /
    normalize incoming cells; `|` escaping and newline flattening on serialization; trim cells;
    add row; remove last row; add column; remove last column; per-column alignment cycling
    *LEFT → CENTER → RIGHT* (serialized `:---`, `:---:`, `---:`); output normalized Markdown
    table; scope size shown; minimum one column; last-column removal protects one column; blank
    headers get `Column N` / `Col N`; extra/missing cells are padded or trimmed. **Apply Table**.
  - **Charts — `Edit Chart Scope`:** live rendered chart preview; chart-type chips
    (`BAR`, `LINE`, `PIE`, `SCATTER`); optional title; editable data series; per-row **label**;
    numeric **value**; invalid / blank numeric rows omitted from live preview / output; default
    starter point when empty; **+ Add Point**; per-point remove (keeps at least one row); per-point
    **color swatch**; **Pick Point Color** dialog with saturation/brightness picker; hue spectrum;
    editable `#RRGGBB` hex; live color preview; quick-pick swatches; `Select Color`; labels have
    commas replaced for safe serialization; output ` ```chart ` block with `type`, `title`, `data`,
    `label, value, colorHex`; `xValue` can come from numeric labels for scatter charts; **Apply
    Chart**. Chart type can be switched without rebuilding data.
  - **Diagrams — `Edit Diagram Scope`:** draggable interactive canvas; live rendering; scope
    node/edge counts; **Arrange Nodes & Arrows** mode; **Link Nodes** mode; drag nodes to reorder
    placement; snap-free normalized `@pos` coordinates (clamped); drag arrow **bend handles** to
    curve Bézier arrows (clamped `@edge` curve offsets); select nodes; hover/tap hints; live
    linking preview; **tap source → target**; **drag source → target**; create edges; avoid
    duplicate directional edges; no self-links; **+ Node** standalone node; **+ Add Edge**; edit
    every edge's **From**, **To**, **Label**; remove edges; remove nodes; node rename preserves
    positions; node deletion removes incident edges; at least one node must remain; curve offsets
    are remapped / retained where applicable; standalone vs connected node tracking; selected-node
    **Flip Dir**; selected-node **Del Node**; quick-link chips to connect selected/active node with
    other nodes in either
    direction (`Link previous -> node` / `Link node -> node`, shown with actual node names);
    default source/target scaffolding for empty diagrams; output ` ```diagram ` block with
    `A -> B`, `A -> B : label`, `@node`, `@pos`, `@edge`; **Apply Diagram**.
  - **LaTeX — `Edit Math Block`:** full-expression editing; live rendered math; tappable rendered
    cursor positions; cursor display; structure-aware cursor stops; **← / →** cursor movement;
    **⌫** backspace / selected-range deletion; **atomic deletion** of commands, templates, empty
    slots, closing structures, combining marks, and surrogate pairs; **AC** clear all; **⌨**
    raw-keyboard toggle; raw multiline keyboard input; insert snippets at cursor / replace
    selection; placeholder slots with automatic cursor placement; **Apply Math** writes `$$ … $$`.
    **Math palette categories:** `123 / Calc`, `Structures`, `Greek`, `Operators`, `Sets &
    Logic`, `Functions`. Constructs include fractions (`\frac`, `\dfrac`, `\tfrac`), binomials,
    square roots, `\sqrt[n]`, superscripts, subscripts, combined scripts, `\sum`, `\prod`, `\int`,
    `\iint`, `\iiint`, `\oint`, `lim`, `\binom`, `pmatrix`, `bmatrix`, `cases`, vectors/accents
    (`vec`, `hat`, `bar`, `tilde`, `dot`, `ddot`, overline variants where supported), Greek,
    relations, arrows, logic/set symbols, `\text`/`\mathrm`, `\mathbf`, `\mathbb`, `\mathcal`,
    trig/functions, inverse/hyperbolic functions, `ln`, `log`, `exp`, `det`, `gcd`, `max`, `min`,
    `mod`, floors, ceilings, norms, inner products, paired delimiters, and common operators.
- **Counters:** live line / word / character counts; session-change indicator.
- **Metrics rendering:** inline LaTeX and chart rendering toggles; LaTeX rendering; chart/diagram
  rendering.

### Rich Markdown rendering

**Blocks:** headings (1–6); paragraphs; fenced code blocks with language; `$$…$$` LaTeX blocks;
chart blocks; diagram blocks; tables (with per-column `:---`, `:---:`, `---:` alignment); blockquotes; bullet lists; ordered lists (with start number); task lists; images; horizontal
rules; citation definitions (`[^id]: …`); preformatted ASCII-art / tree blocks (box-drawing
characters preserved verbatim).

**Inline:** bold `**…**`, italic `*…*`, bold-italic `***…***`, strikethrough `~~…~~`,
highlight `==…==`, inline code, inline LaTeX `$…$`, external links, `[[wikilinks]]`, citation
references `[^id]`, `#tags`, inline images. Citation references jump to their definitions;
external links open in a browser; tags filter the library.

### LaTeX math

- Inline `$…$` and block `$$…$$`; rendered natively with a built-in LaTeX engine (fractions,
  roots, superscripts/subscripts, Greek letters, operators, big operators, matrices, `pmatrix`,
  `cases`, accents, `\text`, spacing, `\frac`, `\sqrt`, `\sum`, `\int`, `\lim`, `\begin…\end`,
  etc. — rendering is a best-effort native subset, no TeX installation or WebView required).
- Interactive block editor with symbol palette; readable-string fallback for export.

### Charts

````markdown
```chart
type: bar          # bar (default) | line | pie | donut | scatter
title: Focus Hours
data:
Build, 4.5
Review, 1.0
Docs, 1.0, #A78BFA    # optional per-point color
```
````

- **Types:** `bar`, `line`, `pie` (`donut` alias), `scatter`; optional `title`; `data:` rows
  `label, value[, colorHex]` (or `label: value`); scatter points can use numeric labels as X
  values; `xValue`, `colorHex` supported; default color palette; rendered on native Canvas.
- Chart color picker in the chart block editor.

### Diagrams

````markdown
```diagram
Client UI -> ViewModel : StateFlow
ViewModel -> Parser : Dispatchers.Default
A -> B
@node StandaloneNode
@pos A = 0.3, 0.4      # normalized node positions
@edge 0 = 0.1, -0.1    # per-edge curve offsets
```
````

- `A -> B`, `A -> B : label`; standalone `@node`; `@pos`; `@edge`; rendered natively; block
  editor for visual arrangement.

### Knowledge graph

- Nodes: notes, *ghost notes* (wikilinks pointing at notes that don't exist yet), tags; edges
  from `[[wikilinks]]` and `#tags`; case-insensitive title matching; duplicate edges removed;
  bookmarked notes marked.
- **Layout:** deterministic initial circle + force-directed relaxation (repulsion, spring
  attraction, centering, damping, collision avoidance); adaptive iteration counts; responsive.
- **Interaction:** pan, pinch zoom, tap node; node inspector with connection count; *Open* a
  note; *Create* a ghost note; toggle tag nodes; filter/highlight by title or `#tag`; reset view
  / auto-fit; header with note & connection counts; empty-state guidance.
- Tapping a `#tag` in a note opens the library filtered by that tag.

### Templates

Built-in templates (categories shown in the picker), plus a full syntax guide:

| Template | Category |
| --- | --- |
| Blank Note | Core |
| Technical Spec / ADR | Engineering |
| Research & LaTeX Paper | Academic |
| Cornell Study Notes | Study |
| Meeting Minutes | Work |
| Daily Engineering Log | Journal |
| Data & Chart Report | Analytics |
| Project Task Board | Productivity |
| Markdown, LaTeX & Graph Guide | Reference |

### Export & sharing

- **Single note:** export as Markdown (`.md`, raw source), standalone HTML (`.html`, styled),
  or multi-page PDF (`.pdf`, A4, rendered headings, lists, tables, code, quotes, images,
  chart/diagram summaries, LaTeX readable text, citations; images embedded/scaled where
  possible; safe file name; collision-free naming).
- **Batch export (multi-select):** export selected notes, one file per note, into a chosen
  folder; formats Markdown / HTML / PDF; name sanitization; `(1)`, `(2)`, … suffixes on name
  collisions; case-insensitive collision checks; failed notes counted and partial outputs
  removed; results reported (succeeded / failed).
- **Copy as Markdown** / **Copy as Rich Text (HTML)**.

### Settings

- **Markdown typography:** editor font size (12–24 sp), preview font size (12–24 sp), line
  spacing (1.1×–2.0×), tab indentation (2/4 spaces).
- **Editor & auto-save:** default layout (Edit / Preview / Split on wide); auto-save toggle
  (confirmation dialog); editor line numbers; scrollbars.
- **Notes list:** note preview; word count in library.
- **Editor counters:** line / word / character counts.
- **Rendering engine:** render LaTeX; render charts & diagrams.
- Preferences are persisted (Jetpack DataStore); per-key defaults documented in
  `PreferencesRepository`.

### Design

- OLED monochrome theme: pure `#000000` background, white / gray ink, hairline `#262626`
  outlines; dark color scheme only; no animations ("zero-animation instant switching");
  edge-to-edge; Inter + JetBrains Mono fonts; Material 3 components; responsive navigation;
  always-on dark bars.

---

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose (BOM 2024.09.00), Material 3, Compose Navigation |
| Architecture | Single-activity; MVVM (`ViewModel` + `StateFlow`); `DroidNotesApp` application class |
| Local DB | Room 2.7.0 (SQLite); FTS4 shadow table; KSP (`room-compiler`); migrations |
| Preferences | Jetpack DataStore Preferences |
| Async | Kotlin Coroutines (`Dispatchers.Default/IO`, Flow); incremental/debounced pipeline |
| Serialization | kotlinx-serialization-json (AST disk cache) |
| Markdown | Hand-written block/inline parser + Compose renderer; disk-cached AST; syntax spans;
incremental highlighting |
| Math | Built-in LaTeX → Compose math renderer (`LatexEngine`); no WebView |
| Charts / diagrams | `ChartEngine` Canvas renderers; diagram graph layout; interactive editors |
| Export | `NoteExporter`: Markdown / HTML (`HtmlClipboardConverter`) / PDF (`PdfDocument`);
  SAF (`DocumentsContract`, `OpenDocumentTree`, `CreateDocument`, `OpenDocument`);
  clipboard HTML↔Markdown (`HtmlClipboardConverter`) |
| Build | Gradle 9.9.3 (wrapper); Android Gradle Plugin 9.1.1; JDK 17; `compileSdk` 36.1;
  `buildToolsVersion` 37.0.0; Java 11 source/target compatibility |
| Testing | JUnit4; Robolectric; kotlinx-coroutines-test; AndroidX Test; instrumented JUnit4 test |
| Release hardening | R8 full-mode `minifyEnabled` + `shrinkResources`; ProGuard rules; release signing;
  reproducible resource shrinking settings (`isCrunchPngs = false`); `dependenciesInfo` tuning |

---

## Requirements

- **JDK 17** (CI uses Temurin 17; Gradle requires 17+)
- **Android SDK** with **compile SDK 36** (API 36, minor 1) and **Build Tools 37.0.0**;
  `ANDROID_HOME` / `ANDROID_SDK_ROOT` set, or `sdk.dir=/path/to/sdk` in `local.properties`
  (`local.properties` is git-ignored; `android.builder.sdkDownload=false`)
- Android device / emulator with **API 26+** to run
- Network access is needed only to download Gradle / dependencies on first build; the app itself
  is fully offline and declares no Android permissions.

---

## Building from source

```bash
git clone https://github.com/Blend973/droidnotes.git
cd droidnotes
```

### Debug build

The debug build type signs with a project-local keystore at `<repo>/debug.keystore`
(alias `androiddebugkey`, password `android`; git-ignored). Create it once:

```bash
keytool -genkeypair -v \
  -keystore debug.keystore \
  -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass android -keypass android \
  -dname "CN=Android Debug,O=Android,C=US"
```

```bash
./gradlew assembleDebug          # APK → app/build/outputs/apk/debug/
./gradlew installDebug           # build + install on a connected device / emulator
```

(On Windows use `gradlew.bat`.)

### Release build

Release builds enable R8 minification + resource shrinking and are signed with key alias
`upload`. Supply signing material via environment variables:

```bash
export KEYSTORE_PATH=/path/to/release-keystore.jks   # default: <repo>/droidnotes-upload-key.jks
export STORE_PASSWORD=…
export KEY_PASSWORD=…

./gradlew assembleRelease        # APK → app/build/outputs/apk/release/
```

Generate a new keystore with:

```bash
keytool -genkeypair -v -keystore release-keystore.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Keystores (`*.jks`, `*.keystore`, `debug.keystore`, `.env`, `local.properties`) are
git-ignored. Never commit keystore secrets.

### Tests

```bash
./gradlew testDebugUnitTest        # JVM unit tests (JUnit4 + Robolectric + coroutines-test)
./gradlew test                     # all unit tests
./gradlew connectedDebugAndroidTest  # instrumented tests on an emulator/device
./gradlew clean
```

Current automated tests: `MarkdownEngineTest` (blocks, inlines, tables, tasks, LaTeX, charts,
diagrams, citations, HTML conversion), `DroidNotesRobolectricTest` (app name, Room persistence,
FTS, deletion), `DroidNotesInstrumentedTest` (package name). Instrumented tests need the debug
keystore above.

---

## Project structure

```
DroidNotes/
├── app/
│   ├── build.gradle.kts              # app module: SDK, signing, build types, dependencies
│   ├── proguard-rules.pro            # R8 rules
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # single launcher activity; no permissions
│       │   ├── java/com/droidnotes/
│       │   │   ├── DroidNotesApp.kt  # Application: DB, repositories, caches, orphan cleanup
│       │   │   ├── MainActivity.kt   # edge-to-edge; DroidNotesTheme + app shell
│       │   │   ├── data/
│       │   │   │   ├── db/           # Room: NoteEntity, NoteDao, AppDatabase (v3 + migrations)
│       │   │   │   ├── prefs/        # EditorPreferences + PreferencesRepository (DataStore)
│       │   │   │   ├── repo/         # NotesRepository: CRUD, search, tags, links, images,
│       │   │   │   │                 #   templates, orphan cleanup, stats, title derivation
│       │   │   │   └── templates/    # NoteTemplates + syntax guide
│       │   │   ├── document/         # (reserved)
│       │   │   ├── export/           # NoteExporter: MD/HTML/PDF, import, batch, SAF, naming
│       │   │   ├── markdown/         # MarkdownParser, MarkdownAst, MarkdownRenderer,
│       │   │   │   ├── incremental/  #   LatexEngine, ChartEngine, HtmlClipboardConverter,
│       │   │   │   └── …             #   MarkdownAstDiskCache, DecodedBitmapDiskCache
│       │   │   └── ui/
│       │   │       ├── components/   # OLED widgets, scroll indicators, focus handling
│       │   │       ├── editor/       # EditorScreen + EditorViewModel, MarkdownTextOps,
│       │   │       │                 #   BlockScopeEditorDialog, ChartColorPicker,
│       │   │       │                 #   DiagramInteractiveEditor, MathObjectPalette
│       │   │       ├── graph/        # GraphScreen + GraphViewModel (force-directed graph)
│       │   │       ├── library/      # LibraryScreen + LibraryViewModel
│       │   │       ├── navigation/   # DroidNotesAppShell, routes, adaptive nav
│       │   │       ├── settings/     # SettingsScreen + SettingsViewModel
│       │   │       └── theme/        # OLED monochrome theme, Inter/JetBrains Mono, shapes
│       │   └── res/                  # strings, themes, colors, fonts, icons, backup rules
│       ├── test/                     # JVM / Robolectric tests
│       └── androidTest/              # instrumented tests
├── build.gradle.kts                  # root plugins
├── settings.gradle.kts               # repositories; single :app module
├── gradle/libs.versions.toml         # version catalog
├── gradle.properties                 # Gradle / Kotlin / Android build tuning
└── gradlew / gradlew.bat             # Gradle wrapper
```

---

## Data & storage

- **Database:** SQLite `droidnotes.db` (Room, version 3; migrations 1→2, 2→3).
  - `notes`: `id`, `title`, `content`, `isBookmarked`, `templateId`, `tagsCsv`, `lineCount`,
    `wordCount`, `charCount`, `createdAt`, `updatedAt`; indexes on title / `updatedAt` /
    `isBookmarked`.
  - `notes_fts`: FTS4 shadow (`title`, `content`); full-text prefix search with `LIKE` fallback;
    `searchNotes*` queries ordered bookmarked-first, most-recently-updated.
  - `note_links`: `(sourceNoteId, targetTitle)` wikilink edges; cascade delete; rebuilt on save.
  - `note_images`: `(noteId, imageName)` references; cascade delete; tracks which notes use
    which images; backfilled in migration 2→3.
- **Search helper:** `LocalImageRefs` extracts `local://images/…` references; tags / wikilinks /
  citations derived from content at save time.
- **Media:** app-private `filesDir/images`; `local://images/<name>` URIs; JPEG; content-hash
  names; reference-counted deletion; orphan sweep (files older than 1 h, with a safety valve
  when the index is empty); caches in `cacheDir` (`markdown_ast`, `decoded_images`) are
  disposable; note data & media intentionally live in `filesDir`, not `filesDir`-external or
  cache, so clearing cache preserves notes.
- **Preferences:** DataStore `droidnotes_prefs` (typography, view mode, auto-save, counters,
  rendering toggles, tool order, sort order).
- **Backup:** `allowBackup="true"` with `backup_rules.xml` / `data_extraction_rules.xml`.
- **Sample content:** templates; repository `createFromTemplate`; syntax-guide note.

---

## Supported Markdown reference

````markdown
# H1  ## H2  ### H3  #### H4  ##### H5  ###### H6

**bold**  *italic*  ***bold italic***  ~~strikethrough~~  ==highlight==  `inline code`

[link](https://example.com)   [[Note Title]]   [[Target|Display]]   #tag   [^1]

![alt](local://images/img_….jpg)

- bullet        1. ordered       > quote
- [ ] task      - [x] done       ---

| Col | Left | Center | Right |
| --- | :--- | :---:  | ---:  |
| a   | b    | c      | d     |

```kotlin
code block
```

$inline math$   $$ block math $$

[^1]: Citation definition
````

Chart and diagram blocks are documented in **Charts** and **Diagrams** above.
