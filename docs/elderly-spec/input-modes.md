# Input Modes: Voice to text / Keyboard

This is a **port, not a redesign** (decision #16): reuse the input-mode
chooser already built and verified in the Messages app
(`~/StudioProjects/Messages`, commit `294d005c` "Simplify Messages for
elderly UX…"). This doc is a pointer map to that implementation plus the
Notes-specific deltas. Don't re-derive behavior from scratch — read the
Messages source.

## Behavior (summary)

Three states, one enum — `InputMode { IDLE, KEYBOARD, LISTENING }`:

- **IDLE** (default): two big side-by-side outlined buttons at the bottom
  of the editor — "🎤 Voice to text" and "⌨ Keyboard" — as drawn in the
  [wireframe](wireframes/note-editor.png).
- **KEYBOARD**: tapping "Keyboard" (or focusing a text field) focuses the
  body and raises the IME; a slim outlined "Voice" pill floats above the
  keyboard (big/centered while the body is empty, small/right-aligned once
  text exists). When the IME is dismissed the area returns to IDLE.
- **LISTENING**: tapping "Voice to text" (or the Voice pill) starts inline
  speech recognition — a "Keyboard" exit pill, a big "Listening… Speak
  clearly" label, and a large filled "Stop" button. Recognized text is
  **appended to the note body** (space-separated, cursor to end), then the
  screen drops into KEYBOARD mode. Errors return silently to KEYBOARD;
  "no recognizer on device" toasts up-front.

Recognition uses the inline `android.speech.SpeechRecognizer` service (the
app draws its own Listening UI), **not** the Google full-screen
`RecognizerIntent` dialog. Buttons give press feedback by swapping
outline ↔ fill.

## Notes-specific deltas

- Dictation target is the **note body only** — never the Title (decision
  #3). The Title is keyboard-typed; focusing it behaves like tapping
  "Keyboard".
- The chooser sits at the bottom of the editor, below the body field
  (in Messages it sits above the conversation input).

## Source map (Messages repo)

| What | Where |
| --- | --- |
| All logic (states, clicks, speech, press feedback) | `app/src/main/kotlin/org/fossify/messages/activities/ThreadActivity.kt` — enum/fields ~187–190; `setupInputModeArea()` ~929–988; press helpers ~990–1040; mode switching ~1042–1088; voice flow ~1171–1236; recognizer cleanup in `onDestroy` |
| Chooser layout (all three states, one ConstraintLayout) | `app/src/main/res/layout/layout_thread_input_mode.xml`, included in `activity_thread.xml` as `input_mode_holder` |
| Button backgrounds | `res/drawable/button_rounded_rect_background{,_filled}.xml`, `button_rounded_background{,_outline}.xml` |
| Keyboard icon | `res/drawable/ic_keyboard_vector.xml` (app-local) |
| Strings | `voice_to_text_button`, `keyboard_button`, `voice_button`, `listening_speak_clearly`, `stop_button`, `voice_input_unavailable` in `res/values/strings.xml` |
| Pill icon size | `new_conversation_icon_size` = 28dp in `res/values/dimens.xml` |
| Permission | `RECORD_AUDIO` in `AndroidManifest.xml` |

## What to copy into Notes vs. what Commons provides

**Copy** (app-local in Messages): the chooser layout, the four
`button_rounded_*` drawables, `ic_keyboard_vector.xml`, the six strings,
the 28dp pill-icon dimen, the `ThreadActivity` code regions above (rename
ids/strings sensibly), and add `RECORD_AUDIO` to the Notes manifest.

**Already available via Fossify Commons** (Notes depends on commons 6.1.6):
`ic_microphone_vector`, `ic_stop_vector`, `MyTextView`,
`handlePermission(PERMISSION_RECORD_AUDIO)`, `hideKeyboard()`/
`showKeyboard()`, `getProper*Color()`/`getContrastColor()`, and the text/
icon dimens (`extra_big_text_size`, `big_text_size`,
`list_icon_size_large`, margins).
