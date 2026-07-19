# Design Principles (both screens)

Same program as the Clock redesign — the canonical write-up is
[Clock's design-principles.md](../../../Clock/docs/elderly-spec/design-principles.md).
This file restates only what applies to Notes (two screens, no tabs, no time
pickers) plus the Notes-specific rules. These override current app styling
wherever the two conflict.

## Typography

- Note row titles are the dominant list element — very large, ~30–36sp
  ("Shopping", "To Do" in the sketch). Preview line and timestamp ~20sp.
- Editor Title field large (~30sp); body text large (~22sp+). The app's
  existing user-scalable font size (`getPercentageFontSize()`,
  `config.fontSizePercentage`) keeps working on top of these floors.
- All other text ≥ 18sp. Nothing smaller than 18sp anywhere.
- Respect the Android system font-size setting; layouts must not clip at the
  largest accessibility sizes (test at 200%).

## Touch targets

- Minimum touch target 56dp; note rows are full-width and tall (title +
  preview stacked, generous padding).
- Primary action buttons are full-width (or half-width when paired) pill
  buttons ~64dp tall: "+ New Note", "Cancel"/"Save", "Delete"/"Save".
- Paired buttons sit side by side with a clear gap; destructive/leaving
  action on the **left**, confirming action on the **right** — matching
  every sibling app.

## Buttons say what they do

- Every button has an icon **and** a text label: "+ New Note", "✗ Cancel",
  "🗑 Delete", "✓ Save", "🎤 Voice to text", "⌨ Keyboard". No icon-only
  actions anywhere in the redesigned screens.

## Navigation

- **Header is a plain static label reading "Notes" on both screens** — never
  a back arrow, never a per-screen title, no overflow menu (Settings/About
  become unreachable from the main screen in v1, same tradeoff as Clock
  decision #16). The system back gesture/button is the way to leave the
  editor without saving.
- Editing happens on a **full screen**, not floating dialogs: no
  new-note dialog, no open-note dialog, no long-press or swipe actions.
- The bottom of both wireframes shows only the system navigation bar —
  Notes has no in-app bottom nav (unlike Clock's four tabs).

## Color & contrast

- High contrast text (≥ 7:1 for body text where feasible); color is never
  the only signal — buttons are always also labeled in words.
- Keep Fossify's light/dark theming; layouts must meet the contrast bar in
  both themes.
- **Stay on Fossify Commons**: reuse Commons theming, views (`MyTextView`,
  `MyEditText`, `MyRecyclerView`), and color helpers (`getProper*Color`)
  wherever possible — scaled up, not replaced. The app must still read as
  Fossify Notes.

## Language

- Plain words, sentence case, no jargon. Relative timestamps where they
  help: "Yesterday", "10:11 AM" (see [notes-list.md](notes-list.md)).
