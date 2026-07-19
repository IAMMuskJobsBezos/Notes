package org.fossify.notes.activities

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.handleDeletePasswordProtection
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.notes.R
import org.fossify.notes.databinding.ActivityChecklistBinding
import org.fossify.notes.dialogs.DeleteNoteDialog
import org.fossify.notes.dialogs.SortChecklistDialog
import org.fossify.notes.extensions.checklistToPlainText
import org.fossify.notes.extensions.config
import org.fossify.notes.extensions.notesDB
import org.fossify.notes.extensions.widgetsDB
import org.fossify.notes.fragments.TasksFragment
import org.fossify.notes.helpers.NOTE_ID
import org.fossify.notes.helpers.NotesHelper
import org.fossify.notes.interfaces.NoteHostActivity
import org.fossify.notes.models.Note
import java.io.File
import java.nio.charset.Charset

class ChecklistActivity : SimpleActivity(), NoteHostActivity {
    private var noteId = 0L
    private var currentNote: Note? = null

    private val binding by viewBinding(ActivityChecklistBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge()

        noteId = intent.getLongExtra(NOTE_ID, 0L)
        binding.checklistToolbar.setNavigationOnClickListener { finish() }
        binding.checklistToolbar.inflateMenu(R.menu.menu_checklist)
        binding.checklistToolbar.setOnMenuItemClickListener { onMenuItemSelected(it) }

        if (savedInstanceState == null) {
            val fragment = TasksFragment().apply {
                arguments = Bundle().apply { putLong(NOTE_ID, noteId) }
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.checklist_fragment_holder, fragment)
                .commit()
        }

        NotesHelper(this).getNoteWithId(noteId) {
            currentNote = it
            binding.checklistToolbar.title = it?.title
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.checklistAppbar)
        binding.checklistToolbar.title = currentNote?.title
        updateTopBarColors(binding.checklistAppbar, getProperBackgroundColor())
    }

    private fun onMenuItemSelected(item: MenuItem): Boolean {
        val fragment = supportFragmentManager.findFragmentById(R.id.checklist_fragment_holder) as? TasksFragment
        when (item.itemId) {
            R.id.remove_done_items -> fragment?.removeCheckedItems()
            R.id.uncheck_all_items -> fragment?.uncheckAllItems()
            R.id.sort_checklist -> SortChecklistDialog(this, noteId) { fragment?.saveAndReload() }
            R.id.share -> shareChecklist()
            R.id.delete_note -> displayDeleteNotePrompt()
            else -> return false
        }
        return true
    }

    private fun shareChecklist() {
        val note = currentNote ?: return
        val text = note.value.checklistToPlainText(config.moveDoneChecklistItems) ?: note.value
        if (text.isEmpty()) {
            toast(R.string.cannot_share_empty_text)
            return
        }

        android.content.Intent().apply {
            action = android.content.Intent.ACTION_SEND
            putExtra(android.content.Intent.EXTRA_SUBJECT, note.title)
            putExtra(android.content.Intent.EXTRA_TEXT, text)
            type = "text/plain"
            startActivity(android.content.Intent.createChooser(this, getString(org.fossify.commons.R.string.share_via)))
        }
    }

    private fun displayDeleteNotePrompt() {
        val note = currentNote ?: return
        DeleteNoteDialog(this, note) { deleteFile ->
            if (config.isDeletePasswordProtectionOn) {
                handleDeletePasswordProtection {
                    deleteNote(note, deleteFile)
                }
            } else {
                deleteNote(note, deleteFile)
            }
        }
    }

    private fun deleteNote(note: Note, deleteFile: Boolean) {
        org.fossify.commons.helpers.ensureBackgroundThread {
            notesDB.deleteNote(note)
            widgetsDB.deleteNoteWidgets(note.id!!)
            if (deleteFile && note.path.isNotEmpty()) {
                File(note.path).delete()
            }
            runOnUiThread { finish() }
        }
    }

    override fun noteSavedSuccessfully(title: String) {
        if (config.displaySuccess) {
            toast(String.format(getString(R.string.note_saved_successfully), title))
        }
    }

    override fun tryExportNoteValueToFile(
        path: String,
        title: String,
        content: String,
        showSuccessToasts: Boolean,
        callback: ((success: Boolean) -> Unit)?,
    ) {
        try {
            if (path.startsWith("content://")) {
                contentResolver.openOutputStream(android.net.Uri.parse(path), "rwt")?.bufferedWriter()?.use { out ->
                    out.write(content)
                }
            } else {
                File(path).writeText(content, Charset.forName("UTF-8"))
            }
            if (showSuccessToasts) {
                toast(String.format(getString(R.string.note_exported_successfully), title))
            }
            callback?.invoke(true)
        } catch (e: Exception) {
            showErrorToast(e)
            callback?.invoke(false)
        }
    }
}
