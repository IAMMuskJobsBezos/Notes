# Notes List (main screen)

Wireframe: [`notes-list`](wireframes/notes-list.png).

Replaces the current ViewPager-of-tabs main screen: notes become a scrolling
list of big rows, one per note. This is the launch screen.

## Layout, top to bottom

1. Header "Notes" — plain static app-bar label, no back arrow, no menu
   (see [design-principles.md](design-principles.md)).
2. **Search bar** — outlined pill, magnifier icon + "Search notes"
   placeholder. Typing filters the list live, matching against note
   **titles and content** (case-insensitive). Clearing restores the full
   list. This replaces in-note find on this screen; there is no
   find-within-note in v1 (decision #7).
3. **Note rows**, one full-width row per note, thin divider between rows,
   each containing:
   - **Title**, very large ("Shopping"). A note with no title shows the
     first words of its body instead (decision #4).
   - **Preview line** below the title: the beginning of the note body on
     one line, ellipsized ("Milk, eggs, money, m…"). A **locked** note
     shows no preview — just the title and a lock icon (content stays
     hidden until unlocked inside the editor).
   - **Timestamp**, right-aligned at the end of the preview line — last
     modified, formatted smart-short (decision #6):
     - today → time, "10:11 AM" (follows the system 12/24-hour setting)
     - yesterday → "Yesterday"
     - older → short date, "2/2/35"
4. **"+ New Note"** full-width pill button, fixed at the bottom (does not
   scroll with the list). Opens the [editor](note-editor.md) with an empty
   note — no new-note dialog, no note-type question: always a text note
   (decision #2).

Below that is only the system navigation bar (the "Back / Home" strip in
the sketch) — no in-app bottom nav.

## Order & behavior

- Rows sorted by **last modified, newest first** (decision #5). No
  user-facing sort options.
- Tapping anywhere on a row opens that note in the [editor](note-editor.md).
  Locked notes go through the existing unlock step first (see
  [note-editor.md](note-editor.md)).
- Existing **checklist** notes appear in the list like any other note
  (preview from their items) and open in the current checklist UI,
  unchanged in v1 (decision #2).
- No swipe-to-delete, no long-press menus. Deletion happens inside the
  editor (decision #9).
- Empty state (no notes at all): just the search bar and the "+ New Note"
  button. The auto-created "General note" on first launch is dropped —
  a fresh install starts with an empty list (decision #12).
