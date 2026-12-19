<div align="center">
  <img src="assets/plain-notes-app-icon.svg" alt="Plain Notes icon" height="64" />
  <h1>plain-notes</h1>
  <p>Offline-first Android app for tasks, Markdown notes, and scheduled reminders — the second app in the Plain Suite.</p>
  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-4A7C64?style=flat-square" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square" alt="Kotlin 2.0.21" />
    <img src="https://img.shields.io/badge/Offline-No%20Internet%20Permission-242725?style=flat-square" alt="Offline Only" />
    <img src="https://img.shields.io/badge/version-0.1.1-84B59F?style=flat-square" alt="Version 0.1.1" />
  </p>
</div>

## Quick Start

### Prerequisites
- JDK 17
- Android SDK (`compileSdk = 35`, `minSdk = 26`) with `ANDROID_HOME` configured, or Android Studio
- An Android device (API 26+) or emulator for installation

### Build & Install
```bash
# 1. Clone the repository
git clone https://github.com/htetoowai219/plain-notes.git
cd plain-notes

# 2. Build the debug APK (or signed release APK if keystore.properties is configured)
./gradlew assembleDebug
# ./gradlew assembleRelease

# 3. Install onto a connected Android device or emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

You can also install the signed release APK (`plain-notes-v0.1.1.apk`) directly from the [v0.1.1 release](https://github.com/htetoowai219/plain-notes/releases/tag/v0.1.1).

## Key Features
- **Tasks, Reordering & 24h Auto-Clear:** Keep an active task list alongside a `Crossed · Clears in 24h` section with filled Matcha checkboxes and strikethrough text. Grab the trailing three-line handle to drag-and-drop tasks into any order (persisted to Room and reflected in the widget). Swipe right to archive, swipe left to delete, or long-press for quick actions. When enabled, a periodic `WorkManager` job permanently clears completed tasks older than 24 hours.
- **Notes & Single-Level Folders:** Starts with a concise welcome guide on first launch, filters notes across `All` or custom folder pills, searches inline across titles and Markdown bodies, and arranges pinned and recent notes in a 2-column grid with `JetBrains Mono` timestamps.
- **Distraction-Free Markdown Editor & Images:** Edit on a full-bleed canvas with borderless titles, subtle Matcha syntax tinting on `#` headings, `- [ ]` checklists, and image links, an interactive rendered `Preview` mode, inline photo attachments (stored locally with EXIF orientation normalization), and an above-keyboard formatting toolbar (`H`, `B`, `I`, `- [ ]`, `</>`, Image) with 50-step Undo/Redo history.
- **Per-Note PDF & Image Export:** Export any individual note directly from the editor's top-right three-dot menu as a paginated `.pdf` document or a full-length `.png` image (including checklists, code blocks, and embedded images).
- **Exact & Repeating Reminders:** Schedule one-time or repeating (`Daily`, `Weekly`, `Monthly`) alerts backed by `AlarmManager` exact alarms and a `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` receiver so schedules survive reboots.
- **Home-Screen To-Do Widget (4x2):** A resizable Jetpack Glance widget reads directly from Room so checking off a task updates the database immediately, and tapping `+` deep-links straight into the quick-add task sheet.
- **Theme, Archive, Export & Import:** Switch between `Dark`, `Light`, and `System` appearance in Settings. Restore or permanently delete archived tasks, notes, and reminders from a unified Archive screen. Export all active notes (and bundled note images) as `.md` files grouped into folder directories inside a `.zip` archive, or import `.zip` archives and `.md` files back into Room via Android's Storage Access Framework with `Keep both`, `Skip existing`, or `Update existing` conflict handling.

## Design & Architecture

Plain Notes shares the **Plain Suite — Matcha Design System** with **Plain Timer**, switching between **Mineral Gray Dark Mode** (`#1C1E1D` / `#242725` / `#84B59F`), **Milk & Matcha Light Mode** (`#F6F4EF` / `#FDFCFA` / `#4A7C64`), and automatic `System` polarity. Every surface stays flat (`0.dp` elevation, zero gradients, zero emojis) using tonal layering, `1.dp` hairline borders, `1.5dp` stroke vector icons, `Inter`, and `JetBrains Mono` with tabular numerals.

```text
Compose UI (Tasks / Notes / Editor / Reminders / Archive / Settings)
   │
   ├──> Repositories & Exporters ──> Room SQLite (tasks, folders, notes, reminders)
   │                        ├──> Local Image Store (files/note_images/) & PDF/PNG Renderer
   │                        ├──> Jetpack Glance 4x2 Widget (live toggle + quick-add)
   │                        ├──> WorkManager (24h completed task cleanup)
   │                        └──> AlarmManager + BootReceiver (exact reminder alerts)
   │
   └──> Preferences DataStore (Dark / Light / System theme, 24h auto-clear)
```

<details>
<summary>Tech Stack & Project Structure</summary>

### Stack
- **UI:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.10.01`), Navigation Compose `2.8.4`, Android 12+ `core-splashscreen`
- **Persistence:** Room `2.6.1` (KSP), Preferences DataStore `1.1.1`
- **Background & Home Screen:** WorkManager `2.10.0`, `AlarmManager`, Jetpack Glance `1.1.1`

### Structure
```text
app/src/main/java/com/plainsuite/plainnotes/
├── alarm/             # ReminderScheduler, ReminderAlarmReceiver, BootCompletedReceiver
├── data/
│   ├── export/        # NoteDocumentExporter (PDF & PNG rendering)
│   ├── local/         # Room entities, DAOs, converters, PlainNotesDatabase (v2)
│   ├── media/         # NoteImageManager (local image storage & EXIF normalization)
│   ├── preferences/   # PreferencesRepository & ThemeMode (DataStore)
│   └── repository/    # TaskRepository, NoteRepository, ReminderRepository
├── ui/
│   ├── archive/       # ArchiveScreen & ArchiveViewModel
│   ├── components/    # PlainIcons (1.5dp vectors) and flat PlainComponents
│   ├── editor/        # NoteEditorScreen, NoteEditorViewModel, MarkdownHelper
│   ├── navigation/    # PlainNavHost & 3-tab bottom bar
│   ├── notes/         # NotesScreen & NotesViewModel
│   ├── reminders/     # RemindersScreen & RemindersViewModel
│   ├── settings/      # SettingsScreen & SettingsViewModel
│   ├── tasks/         # TasksScreen & TasksViewModel
│   └── theme/         # PlainColors, PlainTypography, PlainSpacing, PlainTheme
├── util/              # DateTimeFormatters
├── widget/            # PlainTasksWidget (Glance 4x2) & Receiver
├── worker/            # TaskAutoClearWorker
├── MainActivity.kt
└── PlainNotesApplication.kt
```

</details>
