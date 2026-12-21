package com.kazemieh.notes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.Note
import com.kazemieh.domain.usecase.DeleteNoteUseCase
import com.kazemieh.domain.usecase.ObserveNotesUseCase
import com.kazemieh.domain.usecase.ToggleNoteLockUseCase
import com.kazemieh.domain.usecase.ToggleNotePinUseCase
import com.kazemieh.domain.usecase.UpdateNoteUseCase
import com.kazemieh.notes.ui.edit.toggleCheckboxLine
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class NoteSortOrder {
    PINNED_RECENT,
    TITLE,
    COLOR
}

data class NotesState(
    val notes: List<Note> = emptyList(),
    val filteredNotes: List<Note> = emptyList(),
    val sortOrder: NoteSortOrder = NoteSortOrder.PINNED_RECENT,
    val isLoading: Boolean = false,
    val searchQuery: String = ""
)

sealed interface NotesIntent {
    data class OnSearchQueryChanged(val query: String) : NotesIntent
    data class OnChangeSortOrder(val sortOrder: NoteSortOrder) : NotesIntent
    data class OnTogglePin(val note: Note) : NotesIntent
    data class OnToggleLock(val note: Note) : NotesIntent
    data class OnDeleteNote(val id: Long) : NotesIntent
    data class OnToggleCheckbox(val note: Note, val lineIndex: Int) : NotesIntent
}

sealed interface NotesEffect {
    data class ShowMessage(val message: String) : NotesEffect
}

class NotesViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val observeNotes: ObserveNotesUseCase,
    private val deleteNote: DeleteNoteUseCase,
    private val togglePin: ToggleNotePinUseCase,
    private val toggleLock: ToggleNoteLockUseCase,
    private val updateNote: UpdateNoteUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(NotesState())
    val state = _state.asStateFlow()

    private val _effect = Channel<NotesEffect>()
    val effect = _effect.receiveAsFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _sortOrder = MutableStateFlow(NoteSortOrder.PINNED_RECENT)

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.NoteListViewed)
        _state.update { it.copy(isLoading = true) }
        observeNotes()
            .combine(_searchQuery) { notes, query ->
                val filtered = notes.filter {
                    it.title.contains(query, ignoreCase = true) ||
                            it.content.contains(query, ignoreCase = true)
                }
                notes to filtered
            }
            .combine(_sortOrder) { (all, filtered), sortOrder ->
                val sorted = when (sortOrder) {
                    NoteSortOrder.PINNED_RECENT -> filtered.sortedWith(
                        compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }.thenByDescending { it.id }
                    )
                    NoteSortOrder.TITLE -> filtered.sortedWith(
                        compareByDescending<Note> { it.isPinned }
                            .thenBy { it.title.ifBlank { it.content }.lowercase() }
                            .thenByDescending { it.id }
                    )
                    NoteSortOrder.COLOR -> filtered.sortedWith(
                        compareByDescending<Note> { it.isPinned }.thenBy { it.color }.thenByDescending { it.updatedAt }
                    )
                }
                Triple(all, sorted, sortOrder)
            }
            .onEach { (all, filtered, sortOrder) ->
                _state.update {
                    it.copy(
                        notes = all,
                        filteredNotes = filtered,
                        sortOrder = sortOrder,
                        isLoading = false,
                        searchQuery = _searchQuery.value
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: NotesIntent) {
        when (intent) {
            is NotesIntent.OnSearchQueryChanged -> {
                _searchQuery.value = intent.query
            }
            is NotesIntent.OnChangeSortOrder -> {
                _sortOrder.value = intent.sortOrder
            }
            is NotesIntent.OnTogglePin -> {
                viewModelScope.launch {
                    togglePin(intent.note.id, !intent.note.isPinned)
                }
            }
            is NotesIntent.OnToggleLock -> {
                viewModelScope.launch {
                    toggleLock(intent.note.id, !intent.note.isLocked)
                }
            }
            is NotesIntent.OnDeleteNote -> {
                viewModelScope.launch {
                    deleteNote(intent.id)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NoteDeleted)
                }
            }
            is NotesIntent.OnToggleCheckbox -> {
                viewModelScope.launch {
                    val newContent = toggleCheckboxLine(intent.note.content, intent.lineIndex)
                    updateNote(intent.note.copy(content = newContent))
                }
            }
        }
    }
}
