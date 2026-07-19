package org.fossify.notes.interfaces

interface NoteHostActivity {
    fun noteSavedSuccessfully(title: String)

    fun tryExportNoteValueToFile(
        path: String,
        title: String,
        content: String,
        showSuccessToasts: Boolean,
        callback: ((success: Boolean) -> Unit)? = null,
    )
}
