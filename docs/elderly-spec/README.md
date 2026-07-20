# Elderly-Friendly Notes — Spec Overview

Redesign of Fossify Notes for elderly users, based on hand-drawn wireframes
(local copies in `wireframes/`, untracked; originals in
`~/Downloads/notes-wireframes` — only the two
`Screenshot 2026-07-18 …` files are source material; the `.jpeg` files in
that folder are not relevant).

## Goal

Turn Notes into two plain full-screen surfaces — a notes **list** and a note
**editor** — usable by someone with reduced vision, reduced fine-motor
control, and low tolerance for hidden or ambiguous UI. Big rows, big labeled
buttons, no dialogs, no gestures — while staying on the Fossify Commons
design system so it still looks like Fossify Notes. Same program as the
sibling redesigns (Clock, Messages, Contacts, Phone); the shared rules live
in the Clock spec's
[design-principles.md](../../../Clock/docs/elderly-spec/design-principles.md)
and are restated for Notes in [design-principles.md](design-principles.md).

**This fork's UI is replaced outright** (no "simple mode" toggle, no separate
flavor) — same call as Clock decision #1.

The editor's input area reuses the **Voice to text / Keyboard** two-button
chooser already built for the Messages app — ported, not reinvented
([input-modes.md](input-modes.md)).

## Spec files

| File | Covers |
| --- | --- |
| [design-principles.md](design-principles.md) | Type scale, touch targets, labeling, navigation rules for both screens |
| [notes-list.md](notes-list.md) | Main screen: search, note rows (title / preview / timestamp), + New Note |
| [note-editor.md](note-editor.md) | Full-screen editor: fixed Cancel-or-Delete / Save row, Title, body |
| [input-modes.md](input-modes.md) | Voice-to-text / Keyboard chooser, ported from Messages (pointer doc) |
| [implementation-map.md](implementation-map.md) | How the spec maps onto the existing Fossify Notes code, plus the build/verify loop |
| [decisions.md](decisions.md) | All resolved product decisions and the few items deferred |

## Scope

**V1:** the notes list screen, the note editor (text notes), the input-mode
chooser, the last-modified timestamp (needs a small DB migration).

**Later (unchanged in v1):** Settings screen, widgets, import/export,
note locking internals, file-linked ("open file") notes, the checklist
editor's own UI (existing checklists still open in it — decision #2).

## Status

**v1 implemented and verified on-device 2026-07-18** — list screen,
note editor (Cancel/Delete/Save row, Title, body, newest-first list,
live search), and the ported Voice-to-text/Keyboard chooser all matched
the wireframes; verified in light theme, dark theme, and at 200% system
font size on an emulator (build → install → screenshot → compare loop from
[implementation-map.md](implementation-map.md)). Checklist notes still open
in the untouched legacy `TasksFragment` UI via a new minimal
`ChecklistActivity` host, per decision #2.

**v2 polish pass, 2026-07-19** (decisions #19–25), from a live review of the
v1 build — all verified on-device: block saving a fully empty note; divider
lines between list rows; search bar switched from outlined to filled with
darker-contrast text; "+ New Note" inverted to filled (the one clearly
primary action on the list screen); header bug fixed (was leaking the
debug-build launcher label, "Notes_debug", into the in-app toolbar instead
of reading "Notes"); Cancel/Save switched from pills to shorter rounded
rectangles closer to the header, Save now uses a checkmark icon; and the
Title field is now visually "sandwiched" between a divider below the
button row and a divider above the body, setting it apart from the
free-form note text.

Both passes are committed (`6e769629`). Not yet checked: RTL layout, and
real speech-to-text transcription quality (the input-mode chooser's UI
flow is verified; actual on-device `SpeechRecognizer` output was not
exercised with a live microphone).

**Small fix, 2026-07-19:** list row vertical padding increased from
`normal_margin` (12dp) to a dedicated `note_row_vertical_padding` (18dp),
giving more breathing room between note rows, closer to the sibling
Messages app's list spacing.
