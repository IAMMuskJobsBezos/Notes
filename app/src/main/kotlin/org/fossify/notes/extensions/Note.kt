package org.fossify.notes.extensions

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.notes.models.Note
import org.fossify.notes.models.NoteType
import org.fossify.notes.models.Task

fun Note.getPreviewText(context: Context): String {
    val storedValue = getNoteStoredValue(context) ?: return ""
    return when (type) {
        NoteType.TYPE_TEXT -> storedValue.replace("\n", " ").trim()
        NoteType.TYPE_CHECKLIST -> {
            try {
                val taskType = object : TypeToken<List<Task>>() {}.type
                val tasks = Gson().fromJson<List<Task>>(storedValue, taskType) ?: emptyList()
                tasks.joinToString(", ") { it.title }
            } catch (_: Exception) {
                ""
            }
        }
    }
}
