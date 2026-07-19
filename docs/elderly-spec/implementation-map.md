# Implementation Map

How the spec lands in the existing Fossify Notes codebase
(`app/src/main/kotlin/org/fossify/notes/`). This is a pointer map, not a
task plan. All product decisions are in [decisions.md](decisions.md).

## Build & verify loop (decision #15)

Every redesigned screen is verified visually, not just by compiling:
build → install on emulator → screenshot the screen in each specced state →
compare side-by-side with the matching image in `wireframes/` → adjust →
repeat until it matches the sketch's structure and the
[design principles](design-principles.md). Also re-screenshot at 200%
system font size and in dark theme before calling a screen done.

## Notes list

| Spec | Existing code | Change |
| --- | --- | --- |
| List of big note rows | `activities/MainActivity.kt`, `activity_main.xml`, `adapters/NotesPagerAdapter.kt` | Replace the ViewPager + `PagerTabStrip` with a `MyRecyclerView` of note rows + fixed "+ New Note" pill. Row layout: start from `open_note_item.xml` / `adapters/OpenNoteAdapter.kt` (the old open-note dialog grid — title + preview + lock icon already exist there), scaled up per spec, plus the timestamp |
| Search filters the list | `openSearch()`/`searchTextChanged()` in `MainActivity.kt` (in-note find, commons `search_bar` include) | Repurpose the bar UI; the query now filters `mNotes` by title + content instead of highlighting inside one note |
| Open / new-note dialogs gone | `dialogs/OpenNoteDialog.kt`, `dialogs/NewNoteDialog.kt`, `config.showNotePicker` | Delete both flows; "+ New Note" and row taps launch the editor activity directly |

## Note editor

| Spec | Existing code | Change |
| --- | --- | --- |
| Full-screen editor | `fragments/TextFragment.kt`, `fragment_text.xml`, `note_view_static.xml` | New `NoteEditorActivity` (title `MyEditText` + body `MyEditText` + fixed button row + input-mode include). The fragment's save/undo plumbing mostly retires; keep `NotesHelper.insertOrUpdateNote` for persistence |
| Cancel/Delete/Save row | `dialogs/DeleteNoteDialog.kt`, menu items in `menu/menu.xml` | Buttons in the activity layout; Delete keeps a confirm step (reuse the delete-dialog strings). Toolbar menu goes away (decision #11/#13) |
| Explicit save | `config.autosaveNotes` | Autosave setting no longer applies to the editor (decision #10) |
| Input modes | — (nothing exists in Notes) | Port from Messages per [input-modes.md](input-modes.md); add `RECORD_AUDIO` to `AndroidManifest.xml` — the one exception to the no-new-permissions rule, already shipped in Messages |
| Locked notes | commons `SecurityDialog`, `Note.isLocked()`, `fragments/NoteFragment.kt` | Unlock check runs on editor open; internals unchanged (decision #13) |

## Data (the one schema change)

| Spec | Existing code | Change |
| --- | --- | --- |
| Last-modified timestamp, newest-first order | `models/Note.kt`, `databases/NotesDatabase.kt` (Room v4, schemas in `app/schemas`), `interfaces/NotesDao.kt`, `helpers/NotesHelper.kt` | Add `modifiedAt` column; migration 4→5 (default 0 ⇒ pre-existing notes sort last with a dateless row); stamp on every save in `insertOrUpdateNote`; new `getNotes()` ordering `modifiedAt DESC` (current query orders by title) |
| Optional title | `NotesDao.getNoteIdWithTitle…`, title validation in `MainActivity`/`NewNoteDialog` | Drop the unique/non-empty checks; list row falls back to first words of body (decision #4) |

## Untouched in v1 (decision #13)

`SettingsActivity`, widgets (`WidgetConfigureActivity`, `WidgetAdapter`),
import/export & file-linked notes (`Note.path`, `helpers/NotesHelper`
import/export), checklist editor (`fragments/TasksFragment.kt`,
`adapters/TasksAdapter.kt` — existing checklists still open here,
decision #2), locking internals.

## Android permissions

One new permission: `RECORD_AUDIO`, required by the ported voice-to-text
chooser (same as Messages). Nothing else changes.
