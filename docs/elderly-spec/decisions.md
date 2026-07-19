# Decisions

Resolved 2026-07-18 with Emmett (wireframe brief + interactive Q&A).
Numbering is local to Notes; where a decision mirrors a Clock decision the
Clock number is noted.

| # | Question | Decision |
| --- | --- | --- |
| 1 | Distribution | **Replace the UI in this fork.** No mode toggle, no separate flavor. Divergence from upstream Fossify is accepted. (Clock #1) |
| 2 | Note types | **Text notes only.** "+ New Note" always creates a text note; the Text-vs-Checklist chooser is removed. Existing checklist notes still appear in the list and open in the current checklist UI, so no data is lost. |
| 3 | Voice dictation target | **Body only**, exactly like Messages. The Title is keyboard-typed. |
| 4 | Title rule | **Optional.** Save works with an empty title; the list row falls back to the first words of the body. The current unique/non-empty title validation is dropped. |
| 5 | List order | **Newest modified first.** Requires the new `modifiedAt` column (Room migration 4→5) — the entity has no timestamp today. No user-facing sort options. |
| 6 | Timestamp format | Smart-short, right-aligned on the row: today → time ("10:11 AM", follows system 12/24h), yesterday → "Yesterday", older → short date ("2/2/35"). |
| 7 | Search | The list-screen search bar **filters notes live by title + content**. The old find-within-a-note feature is gone in v1. |
| 8 | Editor button row | **Fixed directly below the header, always visible, never moves** — identical position for new and existing notes. Both buttons **outlined in their respective colors on a white (background) fill**, never filled solid. Interpretation to confirm during the build loop: Cancel/Delete outlined **red**, Save outlined **green**. |
| 9 | Deletion | Left button slot becomes **"Delete" when editing an existing note** (Cancel only for new notes), with a confirm step. No swipe/long-press deletion anywhere. (Clock #6-revised) |
| 10 | Save model | **Explicit save.** Nothing persists until Save; Cancel and system back discard silently (no "unsaved changes" prompt). Autosave does not apply in the new editor. |
| 11 | Header navigation | Static label **"Notes"** on both screens; no back arrow, no overflow menu. Settings/About unreachable from the main screen in v1. (Clock #16) |
| 12 | First launch | **No auto-created "General note".** A fresh install shows an empty list — the old auto-note only existed because the ViewPager needed a page. *(Default taken, not explicitly discussed.)* |
| 13 | V1 scope | **Untouched:** Settings, widgets, import/export, file-linked notes, locking internals (unlock flow still runs before showing a locked note), checklist editor UI. Old toolbar extras (share, print, rename, lock/unlock, undo/redo) have no home in the new editor yet — revisit with the Settings pass. |
| 14 | Wireframe images | Kept **untracked** (`.gitignore`); spec text is what's committed. Only the two `Screenshot 2026-07-18 …` files are source material. (Clock #4) |
| 15 | Build process | Iterative: build → emulator screenshot → compare to wireframes → adjust, per screen; re-check dark theme + 200% font before calling a screen done. (Clock #15) |
| 16 | Input-mode chooser | **Port from Messages as-is** (`ThreadActivity` + `layout_thread_input_mode.xml`, commit `294d005c`), including the Keyboard/Listening states, inline `SpeechRecognizer`, and press feedback. Notes-specific deltas only — see [input-modes.md](input-modes.md). |
| 17 | System file-viewer registration | **Dropped.** The old `ACTION_VIEW` intent-filter (registering Notes as a system-wide `text/*` file opener, backed by `importUri`/`checkFile`/`openPath`) relied entirely on the gutted `MainActivity` import machinery. Not shown in any wireframe; cut for v1 rather than rebuilt. `ACTION_SEND` (share text *into* Notes) is kept. |
| 18 | Share-to-note simplified | Sharing text into Notes (`ACTION_SEND`, `text/plain`) **always creates a new note** prefilled with the shared text, opened directly in the editor. The old "pick an existing note to append to" chooser (`RadioGroupDialog` over all notes) is dropped along with the dialog-based flows it depended on. |
| 19 | Empty-note save | **Blocked.** Save requires the title or the body to be non-blank; tapping Save on a fully empty note toasts "Write something before saving" and stays on the editor. Revises the earlier "optional title" framing (#4) — optional title, not an optional *note*. |
| 20 | List row separators | Thin low-contrast divider (`divider_grey`/`divider_height`, the Commons-wide tokens — same ones used by Clock's Add City rows) between every list row, reaching the true screen edge on both sides. Row content keeps its own start/end padding rather than the row root, so the divider isn't inset. |
| 21 | Search bar style | **Filled, not outlined** — solid neutral fill (`search_bar_fill`, light/dark variants), no stroke border. Placeholder/typed text uses a dedicated darker `search_bar_text` color instead of a low-contrast hint gray, for elderly readability. |
| 22 | New Note button style | **Filled** (solid primary-color pill, contrast-colored icon/text) — the inverse of the outlined style used everywhere else, to make it read as the one clearly primary action on the list screen. |
| 23 | Editor button row style (revises #8) | Cancel/Delete/Save are **rounded rectangles, not pills** (reuses the same `button_rounded_rect_background` shape as the input-mode chooser's idle buttons), a shorter `editor_button_height` (48dp, down from the initial 64dp — still ≥48dp minimum touch target though under the general 56dp floor in design-principles.md, a deliberate exception for this control), and sit closer to the header (reduced top margin). Save's icon is a checkmark (`ic_check_vector`), not a floppy disk. |
| 24 | Title field "sandwiched" between dividers | A thin divider directly below the button row (above Title) and another directly below Title (above the body) — visually isolating the Title field as its own zone, distinct from the free-form body text. |
| 25 | Header string source | `app_launcher_name` has a debug-build-only override (`Notes_debug`, for distinguishing installs on the launcher) that leaked into the in-app header. Screen headers now use a dedicated `notes_header_title` string (always "Notes") instead. |

## Still open (later)

- Where (if anywhere) share / print / rename / lock-unlock / export
  resurface — deferred to the Settings pass (#13).
- Button color interpretation (#8): red Cancel-Delete / green Save is the
  working reading of "outlined in their respective colors" — confirm on
  the first editor screenshot.
- Settings & widgets redesign (post-v1).
- Whether checklist notes eventually get their own elderly editor or are
  migrated to text (#2 keeps them readable but frozen).
