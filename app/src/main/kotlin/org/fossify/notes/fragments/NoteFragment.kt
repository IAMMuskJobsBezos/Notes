package org.fossify.notes.fragments

import androidx.fragment.app.Fragment
import org.fossify.notes.extensions.config
import org.fossify.notes.helpers.NotesHelper
import org.fossify.notes.interfaces.NoteHostActivity
import org.fossify.notes.models.Note

abstract class NoteFragment : Fragment() {
    protected var note: Note? = null

    protected fun saveNoteValue(note: Note, content: String?, callback: ((note: Note) -> Unit)? = null) {
        if (note.path.isEmpty()) {
            note.modifiedAt = System.currentTimeMillis()
            NotesHelper(requireActivity()).insertOrUpdateNote(note) {
                (activity as? NoteHostActivity)?.noteSavedSuccessfully(note.title)
                callback?.invoke(note)
            }
        } else {
            if (content != null) {
                val displaySuccess = activity?.config?.displaySuccess ?: false
                (activity as? NoteHostActivity)?.tryExportNoteValueToFile(note.path, note.title, content, displaySuccess) {
                    callback?.invoke(note)
                }
            }
        }
    }

    fun updateNoteValue(value: String) {
        note?.value = value
    }

    fun updateNotePath(path: String) {
        note?.path = path
    }
}
