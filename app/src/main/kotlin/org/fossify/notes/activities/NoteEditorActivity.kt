package org.fossify.notes.activities

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.MotionEvent
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.insetsController
import org.fossify.commons.extensions.onTextChangeListener
import org.fossify.commons.extensions.value
import org.fossify.commons.extensions.viewBinding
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
    private enum class InputMode { IDLE, KEYBOARD }

    private var note: Note? = null
    private var isNewNote = true
    private var inputMode = InputMode.IDLE

    private val binding by viewBinding(ActivityNoteEditorBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        // Plain adjustResize (still set in the manifest) is a dead letter once edge-to-edge is
        // enabled - the system stops resizing the window for the IME at all, so without this the
        // keyboard just overlays the bottom of the screen and permanently hides whatever note
        // text/cursor sits behind it. Padding the bottom-most row (the voice/keyboard chooser)
        // by the IME height is what actually reclaims that space: it pushes the chooser row up
        // above the keyboard, and since editor_body's ScrollView sits above it with weight="1" in
        // a fixed-height column, the ScrollView's viewport shrinks to match - the same pattern as
        // Messages' ThreadActivity padding its own bottom input-mode row.
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.noteInputMode.root))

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
        updateTopBarColors(binding.editorAppbar, getColor(R.color.eb_surface_page))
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
        binding.editorCancelDeleteIcon.setImageResource(if (isNewNote) org.fossify.commons.R.drawable.ic_cross_vector else org.fossify.commons.R.drawable.ic_delete_vector)
        binding.editorCancelDeleteLabel.text = getString(if (isNewNote) org.fossify.commons.R.string.cancel else org.fossify.commons.R.string.delete)
        binding.editorCancelDeleteIcon.applyColorFilter(getColor(R.color.eb_byzantium))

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

    // Save is fully non-tappable (not just dimmed) while the note is empty - the handoff's
    // disabled PillButton spec. Icon/label stay white per the "never gray" rule; only the fill
    // swaps to the muted-lavender disabled background.
    private fun updateSaveButtonState() {
        val isEmpty = binding.editorTitle.value.isBlank() && binding.editorBody.value.isBlank()
        binding.editorSaveButton.isEnabled = !isEmpty
        binding.editorSaveButton.background = AppCompatResources.getDrawable(
            this,
            if (isEmpty) R.drawable.eb_bg_pill_disabled else R.drawable.eb_bg_pill_filled
        )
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

        // Save is unreachable while both fields are blank (see updateSaveButtonState) - this
        // is just a defensive backstop, not a user-facing path.
        if (title.isBlank() && body.isBlank()) {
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
        // Idle-state colors (byzantium outline/text) are already baked into the ChoiceCard
        // layout XML - fixed ElderBerry palette, not the dynamic Commons theme color.
        val byzantium = getColor(R.color.eb_byzantium)
        val white = getColor(R.color.eb_white)

        inputModeVoiceButton.setOnClickListener { showElderVoiceListening() }
        inputModeKeyboardButton.setOnClickListener { showKeyboardMode() }

        setupOutlineToFillPress(inputModeVoiceButton, inputModeVoiceIcon, inputModeVoiceLabel, byzantium, white)
        setupOutlineToFillPress(inputModeKeyboardButton, inputModeKeyboardIcon, inputModeKeyboardLabel, byzantium, white)

        binding.editorBody.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                setInputMode(InputMode.KEYBOARD)
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            // The actual IME visibility is the only reliable source of truth for which state
            // to show - relying solely on editorBody's own focus-change callback left the idle
            // chooser on screen at the same time as the real keyboard whenever focus landed on
            // it without a hasFocus transition firing (e.g. the title field taking focus first,
            // or focus already being on the body from a prior state) - both toggles below just
            // keep inputMode following what's actually visible, in either direction.
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            if (imeVisible && inputMode != InputMode.KEYBOARD) {
                setInputMode(InputMode.KEYBOARD)
            } else if (!imeVisible && inputMode == InputMode.KEYBOARD) {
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
        outlineRes: Int = R.drawable.eb_bg_choice_card,
        filledRes: Int = R.drawable.eb_bg_choice_card_filled,
    ) {
        button.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.background = AppCompatResources.getDrawable(this, filledRes)
                    icon.applyColorFilter(contrastColor)
                    label.setTextColor(contrastColor)
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.background = AppCompatResources.getDrawable(this, outlineRes)
                    icon.applyColorFilter(primaryColor)
                    label.setTextColor(primaryColor)
                }
            }
            false
        }
    }

    private fun setInputMode(mode: InputMode) {
        inputMode = mode
        binding.noteInputMode.apply {
            inputModeIdleHolder.beVisibleIf(mode == InputMode.IDLE)
        }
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
    //
    // setPrivateImeOptions() alone only updates the View; if editorBody already had focus (the
    // common case here, since it's the note body) nothing re-triggers onCreateInputConnection, so
    // HeliBoard's already-bound input session never sees the new value and onStartInputView never
    // re-fires - this is why the button intermittently just raised the plain keyboard. Per
    // View.setPrivateImeOptions's own docs, InputMethodManager.restartInput() must be called
    // afterward to force the current IME to re-read it.
    private fun showElderVoiceListening() {
        binding.editorBody.privateImeOptions = IME_OPTION_SWITCH_TO_VOICE_SHORTCUT
        showKeyboardMode()
        val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.restartInput(binding.editorBody)
    }

    companion object {
        // Must match LatinIME.IME_OPTION_SWITCH_TO_VOICE_SHORTCUT in the HeliBoard module.
        private const val IME_OPTION_SWITCH_TO_VOICE_SHORTCUT = "switchToVoiceShortcut"
    }
}
