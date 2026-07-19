package org.fossify.notes.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Icon
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.checkWhatsNew
import org.fossify.commons.extensions.convertToBitmap
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.shortcutManager
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.models.Release
import org.fossify.notes.BuildConfig
import org.fossify.notes.R
import org.fossify.notes.adapters.NotesListAdapter
import org.fossify.notes.databases.NotesDatabase
import org.fossify.notes.databinding.ActivityMainBinding
import org.fossify.notes.extensions.config
import org.fossify.notes.helpers.NOTE_ID
import org.fossify.notes.helpers.NotesHelper
import org.fossify.notes.helpers.OPEN_NOTE_ID
import org.fossify.notes.helpers.SHARED_TEXT
import org.fossify.notes.helpers.SHORTCUT_NEW_TEXT_NOTE
import org.fossify.notes.models.Note
import org.fossify.notes.models.NoteType

class MainActivity : SimpleActivity() {
    private var allNotes = listOf<Note>()
    private var adapter: NotesListAdapter? = null

    private val binding by viewBinding(ActivityMainBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        appLaunched(BuildConfig.APPLICATION_ID)
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.notesList))

        setupRecyclerView()
        setupSearch()
        setupNewNoteButton()
        checkWhatsNewDialog()

        val openNoteId = intent.getLongExtra(OPEN_NOTE_ID, -1L)
        if (openNoteId != -1L) {
            openNoteById(openNoteId)
        }

        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.mainAppbar)
        binding.mainToolbar.title = getString(R.string.notes_header_title)
        updateTextColors(binding.notesList)
        val primaryColor = getProperPrimaryColor()
        val onPrimaryColor = primaryColor.getContrastColor()
        binding.newNoteButton.apply {
            background.applyColorFilter(primaryColor)
            binding.newNoteIcon.applyColorFilter(onPrimaryColor)
            binding.newNoteLabel.setTextColor(onPrimaryColor)
        }
        binding.notesPlaceholder.setTextColor(getProperTextColor())
        binding.searchIcon.applyColorFilter(getColor(R.color.search_bar_text))
        updateTopBarColors(binding.mainAppbar, getProperBackgroundColor())
        checkShortcuts()
        refreshNotes()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            NotesDatabase.destroyInstance()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val openNoteId = intent.getLongExtra(OPEN_NOTE_ID, -1L)
        if (openNoteId != -1L) {
            openNoteById(openNoteId)
        }
        handleIntent(intent)
    }

    private fun setupRecyclerView() {
        adapter = NotesListAdapter(this, emptyList()) { note ->
            openNote(note)
        }
        binding.notesList.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
    }

    private fun setupSearch() {
        binding.searchNotesQuery.addTextChangedListener {
            filterNotes(it?.toString().orEmpty())
        }
    }

    private fun setupNewNoteButton() {
        binding.newNoteButton.setOnClickListener {
            startActivity(Intent(this, NoteEditorActivity::class.java))
        }
    }

    private fun refreshNotes() {
        NotesHelper(this).getNotes { notes ->
            allNotes = notes
            filterNotes(binding.searchNotesQuery.text?.toString().orEmpty())
        }
    }

    private fun filterNotes(query: String) {
        val filtered = if (query.isBlank()) {
            allNotes
        } else {
            allNotes.filter {
                it.title.contains(query, true) || it.value.contains(query, true)
            }
        }

        adapter?.updateNotes(filtered)
        binding.notesList.beVisibleIf(filtered.isNotEmpty())
        binding.notesPlaceholder.beVisibleIf(filtered.isEmpty())
    }

    private fun openNote(note: Note) {
        val noteId = note.id ?: return
        if (note.type == NoteType.TYPE_CHECKLIST) {
            Intent(this, ChecklistActivity::class.java).apply {
                putExtra(NOTE_ID, noteId)
                startActivity(this)
            }
        } else {
            Intent(this, NoteEditorActivity::class.java).apply {
                putExtra(NOTE_ID, noteId)
                startActivity(this)
            }
        }
    }

    private fun openNoteById(id: Long) {
        NotesHelper(this).getNoteWithId(id) { note ->
            if (note != null) {
                openNote(note)
            }
        }
    }

    private fun handleIntent(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrEmpty()) {
                Intent(this, NoteEditorActivity::class.java).apply {
                    putExtra(SHARED_TEXT, sharedText)
                    startActivity(this)
                }
            }
            intent.action = null
        }
    }

    @SuppressLint("NewApi")
    private fun checkShortcuts() {
        val appIconColor = config.appIconColor
        if (config.lastHandledShortcutColor != appIconColor) {
            try {
                shortcutManager.dynamicShortcuts = listOf(getNewTextNoteShortcut(appIconColor))
                config.lastHandledShortcutColor = appIconColor
            } catch (_: Exception) {
            }
        }
    }

    @SuppressLint("NewApi")
    private fun getNewTextNoteShortcut(appIconColor: Int): ShortcutInfo {
        val shortLabel = getString(R.string.text_note)
        val longLabel = getString(R.string.new_text_note)
        val drawable = AppCompatResources.getDrawable(this, org.fossify.commons.R.drawable.shortcut_plus)
        (drawable as LayerDrawable).findDrawableByLayerId(R.id.shortcut_plus_background).applyColorFilter(appIconColor)
        val bmp = drawable.convertToBitmap()

        val intent = Intent(this, NoteEditorActivity::class.java)
        intent.action = Intent.ACTION_VIEW
        return ShortcutInfo.Builder(this, SHORTCUT_NEW_TEXT_NOTE)
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(Icon.createWithBitmap(bmp))
            .setIntent(intent)
            .build()
    }

    private fun checkWhatsNewDialog() {
        arrayListOf<Release>().apply {
            checkWhatsNew(this, BuildConfig.VERSION_CODE)
        }
    }
}
