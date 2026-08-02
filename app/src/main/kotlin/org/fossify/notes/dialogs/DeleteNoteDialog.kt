package org.fossify.notes.dialogs

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.notes.R
import org.fossify.notes.activities.SimpleActivity
import org.fossify.notes.databinding.DialogDeleteNoteBinding
import org.fossify.notes.models.Note

class DeleteNoteDialog(val activity: SimpleActivity, val note: Note, val callback: (deleteFile: Boolean) -> Unit) {
    var dialog: AlertDialog? = null

    init {
        val message = String.format(activity.getString(R.string.delete_note_prompt_message), note.title)
        val binding = DialogDeleteNoteBinding.inflate(activity.layoutInflater).apply {
            if (note.path.isNotEmpty()) {
                deleteNoteCheckbox.text = String.format(activity.getString(R.string.delete_file_itself), note.path)
                deleteNoteCheckboxHolder.beVisible()
                deleteNoteCheckboxHolder.setOnClickListener {
                    deleteNoteCheckbox.toggle()
                }
            }
            deleteNoteDescription.text = message
        }

        // Press-inverted fill/outline pill buttons, matching showEmergencyCallDialog()'s
        // "Call 911?" dialog rather than the OS's stock AlertDialog buttons.
        val primaryColor = activity.getProperPrimaryColor()
        val contrastColor = primaryColor.getContrastColor()
        val density = activity.resources.displayMetrics.density

        fun pill(fillColor: Int, strokeColor: Int?) = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12 * density
            setColor(fillColor)
            if (strokeColor != null) {
                setStroke((2 * density).toInt(), strokeColor)
            }
        }

        fun pressedColorStateList(pressed: Int, default: Int) = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()),
            intArrayOf(pressed, default)
        )

        val outlined = { pill(Color.WHITE, primaryColor) }
        val filled = { pill(primaryColor, null) }

        binding.deleteNoteNegative.background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), filled())
            addState(intArrayOf(), outlined())
        }
        binding.deleteNoteNegative.setTextColor(pressedColorStateList(pressed = contrastColor, default = primaryColor))

        binding.deleteNotePositive.background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), outlined())
            addState(intArrayOf(), filled())
        }
        binding.deleteNotePositive.setTextColor(pressedColorStateList(pressed = primaryColor, default = contrastColor))

        activity.getAlertDialogBuilder().apply {
            activity.setupDialogStuff(binding.root, this) { alertDialog ->
                dialog = alertDialog
                binding.deleteNoteNegative.setOnClickListener {
                    dialog?.dismiss()
                }
                binding.deleteNotePositive.setOnClickListener {
                    dialogConfirmed(binding.deleteNoteCheckbox.isChecked)
                }
            }
        }
    }

    private fun dialogConfirmed(deleteFile: Boolean) {
        callback(deleteFile && note.path.isNotEmpty())
        dialog?.dismiss()
    }
}
