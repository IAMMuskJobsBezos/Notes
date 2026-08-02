package org.fossify.notes.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.MotionEvent
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.insetsController
import org.fossify.commons.extensions.onTextChangeListener
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.value
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.PERMISSION_RECORD_AUDIO
import org.fossify.commons.helpers.PROTECTION_NONE
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.notes.R
import org.fossify.notes.databinding.ActivityNoteEditorBinding
import org.fossify.notes.extensions.notesDB
import org.fossify.notes.extensions.updateWidgets
import org.fossify.notes.extensions.widgetsDB
import org.fossify.notes.helpers.NOTE_ID
import org.fossify.notes.helpers.NotesHelper
import org.fossify.notes.dialogs.DeleteNoteDialog
import org.fossify.notes.helpers.SHARED_TEXT
import org.fossify.notes.models.Note
import java.io.File
import org.fossify.notes.models.NoteType

class NoteEditorActivity : SimpleActivity() {
    private enum class InputMode { IDLE, KEYBOARD, LISTENING }

    private var note: Note? = null
    private var isNewNote = true
    private var inputMode = InputMode.IDLE
    private var isVoicePillCompact = false
    private var speechRecognizer: SpeechRecognizer? = null

    private val binding by viewBinding(ActivityNoteEditorBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge()

        setupInputModeArea()

        val noteId = intent.getLongExtra(NOTE_ID, 0L)
        if (noteId != 0L) {
            isNewNote = false
            loadNote(noteId)
        } else {
            isNewNote = true
            binding.editorBody.setText(intent.getStringExtra(SHARED_TEXT).orEmpty())
            setupButtonRow()
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.editorAppbar)
        binding.editorToolbar.title = getString(R.string.notes_header_title)
        updateTopBarColors(binding.editorAppbar, getProperBackgroundColor())
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    override fun onBackPressedCompat(): Boolean {
        cancelAndFinish()
        return true
    }

    private fun loadNote(noteId: Long) {
        NotesHelper(this).getNoteWithId(noteId) { storedNote ->
            if (storedNote == null || isFinishing || isDestroyed) {
                finish()
                return@getNoteWithId
            }

            showNote(storedNote)
        }
    }

    private fun showNote(storedNote: Note) {
        note = storedNote
        binding.editorTitle.setText(storedNote.title)
        binding.editorBody.setText(storedNote.getNoteStoredValue(this).orEmpty())
        setupButtonRow()
    }

    private fun setupButtonRow() {
        val cancelDeleteColor = getColor(R.color.editor_cancel_delete_color)
        val saveColor = getColor(R.color.editor_save_color)

        binding.editorCancelDeleteIcon.setImageResource(if (isNewNote) org.fossify.commons.R.drawable.ic_cross_vector else org.fossify.commons.R.drawable.ic_delete_vector)
        binding.editorCancelDeleteLabel.text = getString(if (isNewNote) org.fossify.commons.R.string.cancel else org.fossify.commons.R.string.delete)

        tintOutlineButton(binding.editorCancelDeleteButton, binding.editorCancelDeleteIcon, binding.editorCancelDeleteLabel, cancelDeleteColor)
        tintOutlineButton(binding.editorSaveButton, binding.editorSaveIcon, binding.editorSaveLabel, saveColor)

        binding.editorCancelDeleteButton.setOnClickListener {
            if (isNewNote) {
                cancelAndFinish()
            } else {
                confirmDeleteNote()
            }
        }

        binding.editorSaveButton.setOnClickListener {
            saveNoteAndFinish()
        }

        binding.editorTitle.onTextChangeListener { updateSaveButtonState() }
        binding.editorBody.onTextChangeListener { updateSaveButtonState() }
        updateSaveButtonState()
    }

    private fun updateSaveButtonState() {
        val isEmpty = binding.editorTitle.value.isBlank() && binding.editorBody.value.isBlank()
        binding.editorSaveButton.alpha = if (isEmpty) 0.4f else 1f
    }

    private fun tintOutlineButton(button: android.view.View, icon: ImageView, label: TextView, color: Int) {
        button.background.applyColorFilter(color)
        icon.applyColorFilter(color)
        label.setTextColor(color)
    }

    private fun cancelAndFinish() {
        finish()
    }

    private fun confirmDeleteNote() {
        val currentNote = note ?: return
        DeleteNoteDialog(this, currentNote) { deleteFile ->
            deleteNoteAndFinish(deleteFile)
        }
    }

    private fun deleteNoteAndFinish(deleteFile: Boolean) {
        val currentNote = note ?: return
        ensureBackgroundThread {
            notesDB.deleteNote(currentNote)
            widgetsDB.deleteNoteWidgets(currentNote.id!!)
            if (deleteFile && currentNote.path.isNotEmpty()) {
                File(currentNote.path).delete()
            }
            runOnUiThread { finish() }
        }
    }

    private fun saveNoteAndFinish() {
        val title = binding.editorTitle.value
        val body = binding.editorBody.value

        if (title.isBlank() && body.isBlank()) {
            toast(R.string.cannot_save_empty_note)
            return
        }

        val noteToSave = (note ?: Note(
            id = null,
            title = "",
            value = "",
            type = NoteType.TYPE_TEXT,
            path = "",
            protectionType = PROTECTION_NONE,
            protectionHash = ""
        )).apply {
            this.title = title
            this.value = body
            this.modifiedAt = System.currentTimeMillis()
        }

        NotesHelper(this).insertOrUpdateNote(noteToSave) {
            updateWidgets()
            finish()
        }
    }

    private fun setupInputModeArea() = binding.noteInputMode.apply {
        val properPrimaryColor = getProperPrimaryColor()
        val contrastColor = properPrimaryColor.getContrastColor()

        listOf(inputModeVoiceButton, inputModeKeyboardButton, inputModeVoicePill, inputModeListeningKeyboardPill).forEach {
            it.background.applyColorFilter(properPrimaryColor)
        }
        listOf(inputModeVoiceIcon, inputModeKeyboardIcon, inputModeVoicePillIcon, inputModeListeningKeyboardIcon).forEach {
            it.applyColorFilter(properPrimaryColor)
        }
        listOf(inputModeVoiceLabel, inputModeKeyboardLabel, inputModeVoicePillLabel, inputModeListeningKeyboardLabel).forEach {
            it.setTextColor(properPrimaryColor)
        }

        inputModeStopButton.background.applyColorFilter(properPrimaryColor)
        inputModeStopIcon.applyColorFilter(contrastColor)
        inputModeStopLabel.setTextColor(contrastColor)

        inputModeListeningLabel.setTextColor(getProperTextColor())

        inputModeVoiceButton.setOnClickListener { showElderVoiceListening() }
        inputModeKeyboardButton.setOnClickListener { showKeyboardMode() }
        inputModeVoicePill.setOnClickListener { startListening() }
        inputModeListeningKeyboardPill.setOnClickListener { stopListening() }
        inputModeStopButton.setOnClickListener { stopListening() }

        setupOutlineToFillPress(inputModeVoiceButton, inputModeVoiceIcon, inputModeVoiceLabel, properPrimaryColor, contrastColor)
        setupOutlineToFillPress(inputModeKeyboardButton, inputModeKeyboardIcon, inputModeKeyboardLabel, properPrimaryColor, contrastColor)
        setupOutlineToFillPress(
            inputModeVoicePill, inputModeVoicePillIcon, inputModeVoicePillLabel, properPrimaryColor, contrastColor,
            outlineRes = R.drawable.button_rounded_background_outline, filledRes = R.drawable.button_rounded_background
        )
        setupOutlineToFillPress(
            inputModeListeningKeyboardPill, inputModeListeningKeyboardIcon, inputModeListeningKeyboardLabel, properPrimaryColor, contrastColor,
            outlineRes = R.drawable.button_rounded_background_outline, filledRes = R.drawable.button_rounded_background
        )

        setupFillToOutlinePress(inputModeStopButton, inputModeStopIcon, inputModeStopLabel, properPrimaryColor, contrastColor)

        binding.editorBody.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && inputMode != InputMode.LISTENING) {
                setInputMode(InputMode.KEYBOARD)
            }
        }

        binding.editorBody.onTextChangeListener {
            updateVoicePillLayout(hasText = it.isNotEmpty())
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            if (!imeVisible && inputMode == InputMode.KEYBOARD) {
                setInputMode(InputMode.IDLE)
            }
            if (imeVisible) {
                binding.editorBody.privateImeOptions = null
            }
            insets
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOutlineToFillPress(
        button: android.view.View,
        icon: ImageView,
        label: TextView,
        primaryColor: Int,
        contrastColor: Int,
        outlineRes: Int = R.drawable.button_rounded_rect_background,
        filledRes: Int = R.drawable.button_rounded_rect_background_filled,
    ) {
        button.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.background = AppCompatResources.getDrawable(this, filledRes)
                    v.background.applyColorFilter(primaryColor)
                    icon.applyColorFilter(contrastColor)
                    label.setTextColor(contrastColor)
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.background = AppCompatResources.getDrawable(this, outlineRes)
                    v.background.applyColorFilter(primaryColor)
                    icon.applyColorFilter(primaryColor)
                    label.setTextColor(primaryColor)
                }
            }
            false
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupFillToOutlinePress(button: android.view.View, icon: ImageView, label: TextView, primaryColor: Int, contrastColor: Int) {
        button.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.background = AppCompatResources.getDrawable(this, R.drawable.button_rounded_rect_background)
                    v.background.applyColorFilter(primaryColor)
                    icon.applyColorFilter(primaryColor)
                    label.setTextColor(primaryColor)
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.background = AppCompatResources.getDrawable(this, R.drawable.button_rounded_rect_background_filled)
                    v.background.applyColorFilter(primaryColor)
                    icon.applyColorFilter(contrastColor)
                    label.setTextColor(contrastColor)
                }
            }
            false
        }
    }

    private fun setInputMode(mode: InputMode) {
        inputMode = mode
        binding.noteInputMode.apply {
            inputModeIdleHolder.beVisibleIf(mode == InputMode.IDLE)
            inputModeVoicePill.beVisibleIf(mode == InputMode.KEYBOARD)
            inputModeListeningHolder.beVisibleIf(mode == InputMode.LISTENING)
        }
        if (mode == InputMode.KEYBOARD) {
            updateVoicePillLayout(hasText = binding.editorBody.value.isNotEmpty())
        }
    }

    private fun updateVoicePillLayout(hasText: Boolean) = binding.noteInputMode.apply {
        if (isVoicePillCompact == hasText) {
            return@apply
        }
        isVoicePillCompact = hasText

        with(ConstraintSet()) {
            clone(root)
            if (hasText) {
                clear(inputModeVoicePill.id, ConstraintSet.START)
                connect(inputModeVoicePill.id, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
            } else {
                connect(inputModeVoicePill.id, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                connect(inputModeVoicePill.id, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
            }
            applyTo(root)
        }

        val horizontalPaddingRes = if (hasText) org.fossify.commons.R.dimen.normal_margin else org.fossify.commons.R.dimen.activity_margin
        val verticalPaddingRes = if (hasText) org.fossify.commons.R.dimen.tiny_margin else org.fossify.commons.R.dimen.normal_margin
        val extraHorizontalPadding = (6 * resources.displayMetrics.density).toInt()
        val horizontalPadding = resources.getDimensionPixelSize(horizontalPaddingRes) + extraHorizontalPadding
        val verticalPadding = resources.getDimensionPixelSize(verticalPaddingRes)
        inputModeVoicePill.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
    }

    private fun showKeyboardMode() {
        setInputMode(InputMode.KEYBOARD)
        binding.editorBody.requestFocus()
        window.insetsController(binding.editorBody).show(WindowInsetsCompat.Type.ime())
    }

    // A regular Activity can't force-switch the system IME directly - InputMethodManager.setInputMethod()
    // is ignored unless called from within an already-bound IME's own privileged token (confirmed via
    // logcat: "setInputMethod is ignored. Call it within attachToken()..."). So instead this sets a
    // one-shot marker HeliBoard's LatinIME reads off EditorInfo.privateImeOptions
    // (IME_OPTION_SWITCH_TO_VOICE_SHORTCUT in LatinIME.java) and acts on itself once bound, exactly
    // mirroring what happens when the user taps HeliBoard's own mic key. Cleared once the IME becomes
    // visible (see setupInputModeArea's insets listener) so returning here later via ElderVoice's
    // "Keyboard" button doesn't immediately bounce back into voice mode.
    private fun showElderVoiceListening() {
        binding.editorBody.privateImeOptions = IME_OPTION_SWITCH_TO_VOICE_SHORTCUT
        showKeyboardMode()
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast(R.string.voice_input_unavailable)
            return
        }

        handlePermission(PERMISSION_RECORD_AUDIO) { granted ->
            if (granted) {
                hideKeyboard()
                setInputMode(InputMode.LISTENING)
                createSpeechRecognizerIfNeeded().startListening(getSpeechRecognizerIntent())
            }
        }
    }

    private fun stopListening() {
        speechRecognizer?.stopListening()
        showKeyboardMode()
    }

    private fun getSpeechRecognizerIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
    }

    private fun createSpeechRecognizerIfNeeded(): SpeechRecognizer {
        speechRecognizer?.let { return it }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                appendRecognizedText(matches?.firstOrNull())
                if (inputMode == InputMode.LISTENING) {
                    showKeyboardMode()
                }
            }

            override fun onError(error: Int) {
                if (inputMode == InputMode.LISTENING) {
                    showKeyboardMode()
                }
            }

            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        speechRecognizer = recognizer
        return recognizer
    }

    private fun appendRecognizedText(text: String?) {
        if (text.isNullOrEmpty()) {
            return
        }

        val field = binding.editorBody
        val existing = field.value
        val combined = if (existing.isEmpty()) text else "$existing $text"
        field.setText(combined)
        field.setSelection(combined.length)
    }

    companion object {
        // Must match LatinIME.IME_OPTION_SWITCH_TO_VOICE_SHORTCUT in the HeliBoard module.
        private const val IME_OPTION_SWITCH_TO_VOICE_SHORTCUT = "switchToVoiceShortcut"
    }
}
