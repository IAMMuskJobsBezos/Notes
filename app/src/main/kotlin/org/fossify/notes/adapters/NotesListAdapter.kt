package org.fossify.notes.adapters

import android.graphics.Paint
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.notes.R
import org.fossify.notes.databinding.ItemNoteBinding
import org.fossify.notes.extensions.formatNoteTimestamp
import org.fossify.notes.extensions.getPreviewText
import org.fossify.notes.models.Note

class NotesListAdapter(
    private val activity: BaseSimpleActivity,
    private var notes: List<Note>,
    private val itemClick: (Note) -> Unit,
) : RecyclerView.Adapter<NotesListAdapter.ViewHolder>() {

    // Measures how much of a title-less note's body fits on the title line (bold, larger
    // text size) so the rest can continue - not repeat - on the preview line below.
    private val titlePaint: Paint by lazy {
        Paint().apply {
            textSize = activity.resources.getDimension(R.dimen.note_list_title_text_size)
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    private val availableTitleWidthPx: Float by lazy {
        val metrics = activity.resources.displayMetrics
        val activityMargin = activity.resources.getDimension(org.fossify.commons.R.dimen.activity_margin)
        val normalMargin = activity.resources.getDimension(org.fossify.commons.R.dimen.normal_margin)
        metrics.widthPixels - (2 * activityMargin) - normalMargin
    }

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

    private fun splitBodyForTitle(body: String, maxWidthPx: Float): Pair<String, String> {
        val fitCount = titlePaint.breakText(body, true, maxWidthPx, null)
        if (fitCount >= body.length) {
            return body to ""
        }

        var breakIndex = fitCount
        if (breakIndex > 0 && !body[breakIndex].isWhitespace()) {
            val lastSpace = body.lastIndexOf(' ', breakIndex - 1)
            if (lastSpace > 0) {
                breakIndex = lastSpace
            }
        }

        val titlePart = body.substring(0, breakIndex).trim()
        val continuation = body.substring(breakIndex).trim()
        return if (titlePart.isBlank()) body to "" else titlePart to continuation
    }

    inner class ViewHolder(private val binding: ItemNoteBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(note: Note) {
            val textColor = activity.getProperTextColor()
            val locked = note.isLocked()

            binding.apply {
                when {
                    locked -> {
                        noteItemTitle.text = note.title.ifBlank { activity.getString(R.string.text_note) }
                        noteItemPreview.text = ""
                    }

                    note.title.isNotBlank() -> {
                        noteItemTitle.text = note.title
                        noteItemPreview.text = note.getPreviewText(activity)
                    }

                    else -> {
                        val body = note.getPreviewText(activity)
                        if (body.isBlank()) {
                            noteItemTitle.text = activity.getString(R.string.text_note)
                            noteItemPreview.text = ""
                        } else {
                            val (titlePart, continuation) = splitBodyForTitle(body, availableTitleWidthPx)
                            noteItemTitle.text = titlePart
                            noteItemPreview.text = continuation
                        }
                    }
                }

                noteItemTitle.setTextColor(textColor)

                noteItemLockIcon.beVisibleIf(locked)
                noteItemLockIcon.applyColorFilter(textColor)

                noteItemPreview.beVisibleIf(!locked && noteItemPreview.text.isNotBlank())
                noteItemPreview.setTextColor(textColor.adjustAlpha(0.7f))

                noteItemTimestamp.text = note.modifiedAt.formatNoteTimestamp(activity)
                noteItemTimestamp.setTextColor(textColor.adjustAlpha(0.7f))

                root.setOnClickListener { itemClick(note) }
            }
        }
    }
}
