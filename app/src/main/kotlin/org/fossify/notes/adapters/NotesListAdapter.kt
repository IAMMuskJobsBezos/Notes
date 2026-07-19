package org.fossify.notes.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.notes.databinding.ItemNoteBinding
import org.fossify.notes.extensions.displayTitle
import org.fossify.notes.extensions.formatNoteTimestamp
import org.fossify.notes.extensions.getPreviewText
import org.fossify.notes.models.Note

class NotesListAdapter(
    private val activity: BaseSimpleActivity,
    private var notes: List<Note>,
    private val itemClick: (Note) -> Unit,
) : RecyclerView.Adapter<NotesListAdapter.ViewHolder>() {

    fun updateNotes(newNotes: List<Note>) {
        notes = newNotes
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(notes[position])
    }

    override fun getItemCount() = notes.size

    inner class ViewHolder(private val binding: ItemNoteBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(note: Note) {
            val textColor = activity.getProperTextColor()
            binding.apply {
                noteItemTitle.text = note.displayTitle(activity)
                noteItemTitle.setTextColor(textColor)

                noteItemLockIcon.beVisibleIf(note.isLocked())
                noteItemLockIcon.applyColorFilter(textColor)

                noteItemPreview.beVisibleIf(!note.isLocked())
                noteItemPreview.text = if (note.isLocked()) "" else note.getPreviewText(activity)
                noteItemPreview.setTextColor(textColor.adjustAlpha(0.7f))

                noteItemTimestamp.text = note.modifiedAt.formatNoteTimestamp(activity)
                noteItemTimestamp.setTextColor(textColor.adjustAlpha(0.7f))

                root.setOnClickListener { itemClick(note) }
            }
        }
    }
}
