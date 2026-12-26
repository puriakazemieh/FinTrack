package com.kazemieh.financialsource.ui.delete


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.Source
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.domain.usecase.DeleteSourceUseCase
import com.kazemieh.domain.usecase.ObserveSourceUseCase
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.error_source_move_invalid
import fintrack.core.designsystem.generated.resources.source_choose
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeleteSourceViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val deleteSourceUseCase: DeleteSourceUseCase,
    private val observeSourceUseCase: ObserveSourceUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(DeleteSourceState())
    val state: StateFlow<DeleteSourceState> = _state.asStateFlow()

    private val _effect = Channel<DeleteSourceEffect>()
    val effect = _effect.receiveAsFlow()

    fun onIntent(intent: DeleteSourceIntent) {
        when (intent) {
            is DeleteSourceIntent.SetData -> getDefaultData(intent.source)

            DeleteSourceIntent.Submit -> deleteSource()
            DeleteSourceIntent.DeleteAllTransaction -> _state.update {
                it.copy(
                    isDeleteAllData = true,
                    moveSource = null,
                    isSourceError = false
                )
            }

            DeleteSourceIntent.MoveAllTransaction -> _state.update { it.copy(isDeleteAllData = false) }
            DeleteSourceIntent.Dismiss -> viewModelScope.launch {
                _state.update { DeleteSourceState() }
                _effect.send(DeleteSourceEffect.OnDismiss)
            }

            DeleteSourceIntent.ShowAllSourceList -> _state.update {
                it.copy(isSourceListShow = true)
            }

            DeleteSourceIntent.DismissSourceList -> _state.update {
                it.copy(isSourceListShow = false)
            }

            is DeleteSourceIntent.SetMoveSource -> _state.update {
                val isSameSource = it.source?.id != null && intent.source?.id == it.source.id
                if (isSameSource) {
                    it.copy(isSourceListShow = false, isSourceError = true)
                } else {
                    it.copy(
                        moveSource = intent.source,
                        isSourceListShow = false,
                        isSourceError = false
                    )
                }
            }
        }
    }

    private fun getDefaultData(selectedSource: Source?) {
        if (selectedSource == null) return
        viewModelScope.launch {
            observeSourceUseCase(selectedSource.id ?: 0).collect { source ->
                _state.update {
                    it.copy(source = source)
                }
            }
        }
    }

    private fun deleteSource() {
        viewModelScope.launch {
            val current = _state.value
            val moveTarget = if (current.isDeleteAllData) null else current.moveSource
            val isError = !current.isDeleteAllData && (moveTarget == null || moveTarget.id == current.source?.id)
            if (isError) {
                _state.update { it.copy(isSourceError = true) }
                SnackbarController.showMessage(UiText.StringResourceText(Res.string.source_choose))
                return@launch
            }
            current.source?.let { deleteSource ->
                runCatching {
                    deleteSourceUseCase(deleteSource, moveTarget)
                }.onSuccess {
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.SourceDeleted)
                    _effect.send(DeleteSourceEffect.DeletedTransaction)
                }.onFailure {
                    _state.update { it.copy(isSourceError = true) }
                    SnackbarController.showMessage(UiText.StringResourceText(Res.string.error_source_move_invalid))
                }
            }
        }
    }

}

sealed interface DeleteSourceIntent {
    data object Submit : DeleteSourceIntent
    data object DeleteAllTransaction : DeleteSourceIntent
    data object ShowAllSourceList : DeleteSourceIntent
    data object DismissSourceList : DeleteSourceIntent
    data object Dismiss : DeleteSourceIntent
    data object MoveAllTransaction : DeleteSourceIntent
    data class SetData(val source: Source? = null) : DeleteSourceIntent
    data class SetMoveSource(val source: Source? = null) : DeleteSourceIntent
}


data class DeleteSourceState(
    val source: Source? = null,
    val moveSource: Source? = null,
    val isSourceError: Boolean = false,
    val isSourceListShow: Boolean = false,
    val isDeleteAllData: Boolean = true
)

sealed interface DeleteSourceEffect {
    object DeletedTransaction : DeleteSourceEffect
    data object OnDismiss : DeleteSourceEffect
}
