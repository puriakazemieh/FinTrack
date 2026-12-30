package com.kazemieh.notes.ui

import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.WidgetRecord
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.kazemieh.common.model.Note
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.designsystem.component.surface.WidgetEmptyState
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.notes
import fintrack.core.designsystem.generated.resources.calendar_locked
import fintrack.core.designsystem.generated.resources.notes_empty
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NotesWidget(
    modifier: Modifier = Modifier,
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    onAdd: () -> Unit = {},
    onEditNote: (Note) -> Unit = {},
    viewModel: NotesViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pinnedNotes = state.notes.filter { it.isPinned }
    // Pinned notes lead; fall back to the most recent when nothing is pinned.
    val displayNotes = if (pinnedNotes.isNotEmpty()) pinnedNotes else state.notes

    WidgetCard(
        title = stringResource(Res.string.notes),
        count = state.notes.size.takeIf { it > 0 },
        onMore = onMore,
        onMenu = onMenu,
        onAdd = onAdd,
        modifier = modifier
    ) {
        if (state.notes.isEmpty()) {
            WidgetEmptyState(
                icon = DesignIcons.Notebook,
                text = stringResource(Res.string.notes_empty)
            )
        } else {
            Column {
                displayNotes.take(2).forEach { note ->
                    val locked = stringResource(Res.string.calendar_locked)
                    WidgetRecord(
                        title = if (note.isLocked) locked else note.title.ifBlank { note.content },
                        subtitle = if (note.isLocked || note.title.isBlank()) "" else note.content,
                        icon = when {
                            note.isLocked -> DesignIcons.Lock
                            note.isPinned -> DesignIcons.Pin
                            else -> DesignIcons.Notebook
                        },
                        modifier = Modifier.clickable { onEditNote(note) }
                    )
                }
            }
        }
    }
}
