package com.kazemieh.notes.ui.edit

import fintrack.core.designsystem.generated.resources.entity_delete_failed
import com.kazemieh.domain.usecase.DeleteNoteUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.Note
import com.kazemieh.common.model.Tag
import com.kazemieh.domain.usecase.AddNoteUseCase
import com.kazemieh.domain.usecase.GetNoteByIdUseCase
import com.kazemieh.domain.usecase.UpdateNoteUseCase
import com.kazemieh.domain.usecase.ObserveTagsUseCase
import com.kazemieh.domain.usecase.ToggleNotePinUseCase
import com.kazemieh.domain.usecase.ToggleNoteLockUseCase
import com.kazemieh.domain.notification.NotificationScheduler
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.designsystem.component.model.UiText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.note_not_found
import fintrack.core.designsystem.generated.resources.note_load_failed
import fintrack.core.designsystem.generated.resources.notes
import fintrack.core.designsystem.generated.resources.notif_note_private
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString

data class NoteEditState(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val color: Long = 0L, // 0 means default theme color
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val isUnlockRequired: Boolean = false,
    val reminderTime: Long? = null,
    val selectedTags: List<Tag> = emptyList(),
    val allTags: List<Tag> = emptyList(),
    val isLoading: Boolean = false,
    val isUnavailable: Boolean = false,
    val loadError: UiText? = null
)

sealed interface NoteEditIntent {
    data class LoadNote(val id: Long) : NoteEditIntent
    data class OnTitleChanged(val title: String) : NoteEditIntent
    data class OnContentChanged(val content: String) : NoteEditIntent
    data class OnColorChanged(val color: Long) : NoteEditIntent
    data class OnTagsChanged(val tags: List<Tag>) : NoteEditIntent
    data class OnReminderChanged(val time: Long?) : NoteEditIntent
    data object OnTogglePin : NoteEditIntent
    data object OnToggleLock : NoteEditIntent
    data object UnlockNote : NoteEditIntent
    data object OnSave : NoteEditIntent
    data object OnDelete : NoteEditIntent
}

sealed interface NoteEditEffect {
    data object SaveSuccess : NoteEditEffect
    data object DeleteSuccess : NoteEditEffect
    data class ShowError(val message: String) : NoteEditEffect
}

class NoteEditViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val getNoteById: GetNoteByIdUseCase,
    private val addNote: AddNoteUseCase,
    private val updateNote: UpdateNoteUseCase,
    private val observeTags: ObserveTagsUseCase,
    private val notificationScheduler: NotificationScheduler,
    private val togglePinUseCase: ToggleNotePinUseCase,
    private val toggleLockUseCase: ToggleNoteLockUseCase,
    private val deleteNoteUseCase: DeleteNoteUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(NoteEditState())
    val state = _state.asStateFlow()

    private var loadGeneration = 0L
    private var loadJob: Job? = null
    private var pendingLockedNote: Note? = null
    private var initialSnapshot: NoteEditSnapshot = NoteEditSnapshot()

    private data class NoteEditSnapshot(
        val title: String = "",
        val content: String = "",
        val color: Long = 0L,
        val isPinned: Boolean = false,
        val isLocked: Boolean = false,
        val reminderTime: Long? = null,
        val tagIds: Set<Long?> = emptySet()
    )

    fun hasUnsavedChanges(): Boolean {
        val current = _state.value
        if (current.isLoading || current.isUnavailable || current.isUnlockRequired) return false
        return NoteEditSnapshot(
            title = current.title,
            content = current.content,
            color = current.color,
            isPinned = current.isPinned,
            isLocked = current.isLocked,
            reminderTime = current.reminderTime,
            tagIds = current.selectedTags.map { it.id }.toSet()
        ) != initialSnapshot
    }
    private val _effect = Channel<Pair<Long, NoteEditEffect>>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow().mapNotNull { (generation, effect) ->
        effect.takeIf { generation == loadGeneration }
    }

    init {
        viewModelScope.launch {
            observeTags().onEach { tags ->
                _state.update { it.copy(allTags = tags) }
            }.launchIn(this)
        }
    }

    fun onIntent(intent: NoteEditIntent) {
        if (intent !is NoteEditIntent.LoadNote && (_state.value.isLoading || _state.value.isUnavailable)) return
        if (intent !is NoteEditIntent.LoadNote && intent !is NoteEditIntent.UnlockNote && _state.value.isUnlockRequired) return
        when (intent) {
            is NoteEditIntent.LoadNote -> loadNote(intent.id)
            is NoteEditIntent.OnTitleChanged -> _state.update { it.copy(title = intent.title) }
            is NoteEditIntent.OnContentChanged -> _state.update { it.copy(content = intent.content) }
            is NoteEditIntent.OnColorChanged -> _state.update { it.copy(color = intent.color) }
            is NoteEditIntent.OnTagsChanged -> _state.update { it.copy(selectedTags = intent.tags) }
            is NoteEditIntent.OnReminderChanged -> _state.update { it.copy(reminderTime = intent.time) }
            NoteEditIntent.OnTogglePin -> togglePin()
            NoteEditIntent.OnToggleLock -> toggleLock()
            NoteEditIntent.UnlockNote -> unlockNote()
            NoteEditIntent.OnSave -> saveNote()
            NoteEditIntent.OnDelete -> deleteNote()
        }
    }

    private fun loadNote(id: Long) {
        val generation = ++loadGeneration
        loadJob?.cancel()
        pendingLockedNote = null
        if (id == 0L) {
            initialSnapshot = NoteEditSnapshot()
            // A reused dashboard editor must not retain a previous notification's record.
            if (_state.value.id != 0L) _state.update { NoteEditState(allTags = it.allTags) }
            return
        }
        _state.update { NoteEditState(id = id, allTags = it.allTags, isLoading = true) }
        loadJob = viewModelScope.launch {
            try {
                val note = if (id > 0) getNoteById(id) else null
                if (generation != loadGeneration) return@launch
                if (note != null) {
                    if (note.isLocked) {
                        pendingLockedNote = note
                        _state.update {
                            it.copy(
                                id = note.id,
                                title = "",
                                content = "",
                                isLocked = true,
                                isUnlockRequired = true,
                                reminderTime = null,
                                selectedTags = emptyList(),
                                isLoading = false
                            )
                        }
                    } else {
                        initialSnapshot = NoteEditSnapshot(
                            title = note.title,
                            content = note.content,
                            color = note.color,
                            isPinned = note.isPinned,
                            isLocked = false,
                            reminderTime = note.reminderTime,
                            tagIds = note.tags.map { it.id }.toSet()
                        )
                        _state.update {
                            it.copy(
                                id = note.id,
                                title = note.title,
                                content = note.content,
                                color = note.color,
                                isPinned = note.isPinned,
                                isLocked = false,
                                isUnlockRequired = false,
                                reminderTime = note.reminderTime,
                                selectedTags = note.tags,
                                isLoading = false
                            )
                        }
                    }
                } else {
                    _state.update { it.copy(isLoading = false, isUnavailable = true,
                        loadError = UiText.StringResourceText(Res.string.note_not_found)) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == loadGeneration) _state.update { it.copy(isLoading = false,
                    isUnavailable = true, loadError = UiText.StringResourceText(Res.string.note_load_failed)) }
            }
        }
    }

    private fun unlockNote() {
        val note = pendingLockedNote ?: return
        pendingLockedNote = null
        initialSnapshot = NoteEditSnapshot(
            title = note.title,
            content = note.content,
            color = note.color,
            isPinned = note.isPinned,
            isLocked = note.isLocked,
            reminderTime = note.reminderTime,
            tagIds = note.tags.map { it.id }.toSet()
        )
        _state.update {
            it.copy(
                id = note.id,
                title = note.title,
                content = note.content,
                color = note.color,
                isPinned = note.isPinned,
                isLocked = note.isLocked,
                isUnlockRequired = false,
                reminderTime = note.reminderTime,
                selectedTags = note.tags,
                isLoading = false
            )
        }
    }

    private fun togglePin() {
        val current = _state.value.isPinned
        _state.update { it.copy(isPinned = !current) }
        if (_state.value.id != 0L) {
            initialSnapshot = initialSnapshot.copy(isPinned = !current)
            viewModelScope.launch {
                togglePinUseCase(_state.value.id, !current)
            }
        }
    }

    private fun toggleLock() {
        val current = _state.value.isLocked
        _state.update { it.copy(isLocked = !current) }
        if (_state.value.id != 0L) {
            initialSnapshot = initialSnapshot.copy(isLocked = !current)
            viewModelScope.launch {
                toggleLockUseCase(_state.value.id, !current)
            }
        }
    }

    private fun deleteNote() {
        val id = _state.value.id.takeIf { it > 0L } ?: return
        val generation = loadGeneration
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            try {
                deleteNoteUseCase(id)
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NoteDeleted)
                if (generation == loadGeneration) _effect.send(generation to NoteEditEffect.DeleteSuccess)
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                if (generation == loadGeneration) {
                    _state.update {
                        it.copy(isLoading = false, loadError = UiText.StringResourceText(Res.string.entity_delete_failed))
                    }
                }
            }
        }
    }

    private fun saveNote() {
        val current = _state.value
        val generation = loadGeneration
        viewModelScope.launch {
            val note = Note(
                id = current.id,
                title = current.title,
                content = current.content,
                color = current.color,
                isPinned = current.isPinned,
                isLocked = current.isLocked,
                reminderTime = current.reminderTime,
                tags = current.selectedTags
            )
            val noteId = if (note.id == 0L) {
                val id = addNote(note)
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NoteCreated)
                id
            } else { 
                updateNote(note)
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NoteUpdated)
                note.id 
            }
            val reminderMessage = if (current.isLocked) {
                getString(Res.string.notif_note_private)
            } else {
                current.title.ifBlank { current.content }
            }
            syncReminder(noteId, current.reminderTime, reminderMessage)
            if (generation == loadGeneration) _effect.send(generation to NoteEditEffect.SaveSuccess)
        }
    }

    private suspend fun syncReminder(noteId: Long, reminderTime: Long?, message: String) {
        val reminderId = "note_$noteId"
        if (reminderTime == null) {
            notificationScheduler.cancelReminder(reminderId)
            return
        }
        notificationScheduler.scheduleReminder(
            id = reminderId,
            title = getString(Res.string.notes),
            message = message,
            scheduledTime = Instant.fromEpochMilliseconds(reminderTime)
                .toLocalDateTime(TimeZone.currentSystemDefault()),
            channelId = NotificationManager.CHANNEL_NOTE,
            extraId = noteId
        )
    }
}
