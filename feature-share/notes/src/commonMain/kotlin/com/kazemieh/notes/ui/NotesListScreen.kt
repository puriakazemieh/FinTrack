package com.kazemieh.notes.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Note
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.ListAddButton
import com.kazemieh.designsystem.component.surface.SearchBar
import com.kazemieh.notes.ui.NotesIntent
import com.kazemieh.notes.ui.NotesViewModel
import com.kazemieh.notes.ui.edit.MarkdownRenderer
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.hint_search_in
import fintrack.core.designsystem.generated.resources.list_create_note
import fintrack.core.designsystem.generated.resources.note_sort_color
import fintrack.core.designsystem.generated.resources.note_sort_recent
import fintrack.core.designsystem.generated.resources.note_sort_title
import fintrack.core.designsystem.generated.resources.notes
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    viewModel: NotesViewModel = koinViewModel(),
    onAddNote: () -> Unit,
    onEditNote: (Long) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var noteToDelete by remember { mutableStateOf<Note?>(null) }

    var showSort by rememberSaveable { mutableStateOf(false) }
    FintrackScreen(
        trailingContent = {
            IconButton(onClick = { showSort = !showSort }) {
                Icon(DesignIcons.Ellipsis, stringResource(Res.string.notes_order))
            }
        },
        title = stringResource(Res.string.notes),
        onBack = onBack
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                SearchBar(
                    query = state.searchQuery,
                    onQueryChange = { viewModel.onIntent(NotesIntent.OnSearchQueryChanged(it)) },
                    placeholder = stringResource(Res.string.hint_search_in, stringResource(Res.string.notes)),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )

                if (showSort) Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val surfaceColors = LocalFintrackColors.current
                    listOf(
                        NoteSortOrder.PINNED_RECENT to Res.string.note_sort_recent,
                        NoteSortOrder.TITLE to Res.string.note_sort_title,
                        NoteSortOrder.COLOR to Res.string.note_sort_color
                    ).forEach { (order, labelRes) ->
                        val selected = state.sortOrder == order
                        Chip(
                            active = selected,
                            filledSelection = true,
                            onClick = { viewModel.onIntent(NotesIntent.OnChangeSortOrder(order)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            FintrackLabelSmallText(
                                text = stringResource(labelRes),
                                color = if (selected) surfaceColors.onAction else surfaceColors.text2,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (state.filteredNotes.isEmpty()) item { EmptyList() }
                    val groups = if (state.sortOrder == NoteSortOrder.PINNED_RECENT) {
                        state.filteredNotes.groupBy { it.isPinned }
                    } else mapOf(false to state.filteredNotes)
                    listOf(true, false).forEach { pinned ->
                        val notes = groups[pinned].orEmpty()
                        if (notes.isNotEmpty() && (pinned || groups.containsKey(true))) {
                            item {
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween) {
                                    FintrackTitleSmallText(stringResource(
                                        if (pinned) Res.string.notes_pinned_title else Res.string.notes_other_title
                                    ))
                                    if (!pinned) FintrackLabelSmallText(stringResource(Res.string.note_sort_recent),
                                        color = LocalFintrackColors.current.accent)
                                }
                            }
                        }
                        items(notes, key = { it.id }) { note ->
                            NoteCard(
                                note = note,
                                onClick = { onEditNote(note.id) },
                                onLongClick = { noteToDelete = note },
                                onToggleCheckbox = { lineIndex ->
                                    viewModel.onIntent(NotesIntent.OnToggleCheckbox(note, lineIndex))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            ListAddButton(
                label = stringResource(Res.string.list_create_note),
                onClick = onAddNote,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    noteToDelete?.let { note ->
        DeleteBottomSheet(
            itemName = if (note.isLocked) stringResource(Res.string.calendar_locked) else note.title.ifEmpty { note.content.take(20) },
            dismissClicked = { noteToDelete = null },
            confirmClicked = {
                viewModel.onIntent(NotesIntent.OnDeleteNote(note.id))
                noteToDelete = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: Note,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleCheckbox: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    // Handling both ARGB (lower 32 bits) and Packed ULong (upper 32 bits) for backward compatibility
    val accentColor = if (note.color != 0L) {
        val colorULong = note.color.toULong()
        if (colorULong <= 0xFFFFFFFFuL) {
            Color(note.color.toInt())
        } else {
            Color(colorULong)
        }
    } else {
        surfaceColors.text3
    }

    val onCardColor = surfaceColors.text

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (note.isPinned) MaterialTheme.colorScheme.primaryContainer else surfaceColors.cardSurface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(16.dp)
    ) {

        IconButton(
            onClick = onLongClick, // Opens delete sheet
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(44.dp)
        ) {
            Icon(
                imageVector = DesignIcons.Trash2,
                contentDescription = stringResource(Res.string.delete),
                tint = surfaceColors.text2,
                modifier = Modifier.size(16.dp)
            )
        }

        Column {
            if (!note.isLocked && note.color != 0L) {
                Box(Modifier.width(24.dp).height(4.dp).background(accentColor, RoundedCornerShape(2.dp)))
                Spacer(Modifier.height(6.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (note.isLocked || note.title.isNotEmpty()) {
                    FintrackTitleSmallText(
                        text = if (note.isLocked) stringResource(Res.string.calendar_locked) else note.title,
                        color = onCardColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (note.isPinned && !note.isLocked) {
                        Icon(
                            imageVector = DesignIcons.Pin,
                            contentDescription = null,
                            tint = surfaceColors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    if (note.isLocked) {
                        Icon(
                            imageVector = DesignIcons.Lock,
                            contentDescription = null,
                            tint = surfaceColors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (!note.isLocked) {
                if (note.title.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                // Render the note body as formatted markdown instead of raw syntax.
                MarkdownRenderer(
                    text = note.content,
                    onToggleCheckbox = onToggleCheckbox,
                    interactive = true,
                    textColor = onCardColor
                )
            }

            if (!note.isLocked && note.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    note.tags.take(2).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(surfaceColors.cardSurface)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            FintrackLabelSmallText(
                                text = "#${tag.name}",
                                color = onCardColor
                            )
                        }
                    }
                }
            }
        }
    }
}
