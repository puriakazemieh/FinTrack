package com.kazemieh.notes.ui

import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.formatCalendarDayAndMonth
import fintrack.core.designsystem.generated.resources.reminder
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Note
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.designsystem.component.surface.WidgetEmptyState
import com.kazemieh.designsystem.component.surface.WidgetRecord
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.calendar_locked
import fintrack.core.designsystem.generated.resources.notes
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
    val displayNotes = state.notes.sortedByDescending { it.isPinned }


    WidgetCard(
        dashboard = true,
        title = stringResource(Res.string.notes),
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
                    val date = (note.reminderTime?.takeUnless { note.isLocked } ?: note.updatedAt).takeIf { it > 0 }
                    val subtitle = date?.let { localizedDigits(formatCalendarDayAndMonth(it, LocalCalendarSystem.current)) }.orEmpty()
                    WidgetRecord(
                        title = if (note.isLocked) locked else note.title.ifBlank { note.content },
                        subtitle = if (note.reminderTime != null && !note.isLocked && subtitle.isNotEmpty()) {
                            stringResource(Res.string.reminder) + " • " + subtitle
                        } else subtitle,
                        trailingChevron = true,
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
