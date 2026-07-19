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

**Implemented and verified on-device as of 2026-07-18** — list screen,
note editor (Cancel/Delete/Save row, Title, body, newest-first list,
live search), and the ported Voice-to-text/Keyboard chooser all match this
spec; verified in both light and dark theme on an emulator (build →
install → screenshot → compare loop from
[implementation-map.md](implementation-map.md)). Checklist notes still open
in the untouched legacy `TasksFragment` UI via a new minimal
`ChecklistActivity` host, per decision #2.

Not yet checked: 200% system font size (dark theme and default-scale light
theme are both verified; the largest accessibility font size is not).
