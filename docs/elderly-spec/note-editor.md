# Note Editor (full screen)

Wireframe: [`note-editor`](wireframes/note-editor.png) — plus one element
specified verbally and **not depicted in the sketch**: the fixed
Cancel-or-Delete / Save button row directly below the header.

One screen for both new and existing text notes. Replaces the new-note
dialog, the open-note dialog, and per-tab editing.

## Layout, top to bottom

1. Header "Notes" — static, same as the list screen; no back arrow
   (see [design-principles.md](design-principles.md)).
2. **Action button row — fixed, always visible, never moves or scrolls**,
   regardless of keyboard, scrolling, or note state. Two half-width pill
   buttons, **outlined in their respective colors on a white (background)
   fill** — never filled solid:
   - **Left slot is context-dependent** (same pattern as Clock decision
     #6-revised):
     - **New note** ⇒ "✗ Cancel" — discards everything, returns to the list.
     - **Existing note** ⇒ "🗑 Delete" — with a confirm step ("Delete this
       note? Yes / No"), then returns to the list. There is no other delete
       affordance anywhere.
   - **Right slot: "✓ Save"**, always present. Persists title + body, stamps
     the last-modified time, returns to the list.
   - Colors: Cancel and Delete outlined/labeled **red**, Save **green**
     (decision #8 — flagged interpretation, confirm against taste during
     the build loop).
3. **Title** field — single line, large, placeholder "Title". Optional: a
   note may be saved with no title (decision #4); no unique-title rule, no
   "please name your note" dialogs.
4. **Body** field — placeholder "Enter note here…", fills the remaining
   space, scrolls internally when long.
5. **Input-mode area** at the bottom — the two big **Voice to text /
   Keyboard** buttons ported from Messages, with the same Keyboard and
   Listening states. See [input-modes.md](input-modes.md). Dictated text
   goes to the **body only** (decision #3).

## Behavior

- **Explicit save model** (decision #10): nothing is written until Save is
  tapped. Autosave does not apply in this editor. System back = leave
  without saving, same as Cancel (no "unsaved changes" interrogation).
- Opening from "+ New Note": empty title + body, input area in its idle
  two-button state.
- Opening an existing note: fields prefilled, Delete replaces Cancel; the
  button row itself stays in exactly the same place.
- **Locked notes**: the existing unlock step (biometric/PIN via commons
  `SecurityDialog`) runs before content is shown, unchanged in v1
  (decision #13).
- Formatting extras from the old toolbar (share, print, export, rename,
  lock/unlock toggles, undo/redo) are **not** in this screen in v1 —
  see decision #13 for where they stand.
