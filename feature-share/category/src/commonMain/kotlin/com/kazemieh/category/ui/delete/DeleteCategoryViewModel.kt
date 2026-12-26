package com.kazemieh.category.ui.delete


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.Category
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.domain.usecase.DeleteCategoryUseCase
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.category_choose
import fintrack.core.designsystem.generated.resources.error_category_move_invalid
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeleteCategoryViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val deleteCategoryUseCase: DeleteCategoryUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(DeleteCategoryState())
    val state: StateFlow<DeleteCategoryState> = _state.asStateFlow()

    private val _effect = Channel<DeleteCategoryEffect>()
    val effect = _effect.receiveAsFlow()

    fun onIntent(intent: DeleteCategoryIntent) {
        when (intent) {
            is DeleteCategoryIntent.SetData -> _state.update { it.copy(category = intent.category) }

            DeleteCategoryIntent.Submit -> deleteCategory()
            DeleteCategoryIntent.DeleteAllTransaction -> _state.update {
                it.copy(
                    isDeleteAllData = true,
                    moveCategory = null,
                    isCategoryError = false
                )
            }

            DeleteCategoryIntent.MoveAllTransaction -> _state.update { it.copy(isDeleteAllData = false) }
            DeleteCategoryIntent.Dismiss -> viewModelScope.launch {
                _state.update { DeleteCategoryState() }
                _effect.send(DeleteCategoryEffect.OnDismiss)
            }

            DeleteCategoryIntent.ShowAllCategoryList -> _state.update {
                it.copy(isCategoryListShow = true)
            }

            DeleteCategoryIntent.DismissCategoryList -> _state.update {
                it.copy(isCategoryListShow = false)
            }

            is DeleteCategoryIntent.SetMoveCategory -> _state.update {
                val isSameCategory = it.category?.id != null && intent.category?.id == it.category.id
                if (isSameCategory) {
                    it.copy(isCategoryListShow = false, isCategoryError = true)
                } else {
                    it.copy(
                        moveCategory = intent.category,
                        isCategoryListShow = false,
                        isCategoryError = false
                    )
                }
            }
        }
    }

    private fun deleteCategory() {
        viewModelScope.launch {
            val current = _state.value
            val moveTarget = if (current.isDeleteAllData) null else current.moveCategory
            val isError = !current.isDeleteAllData && (moveTarget == null || moveTarget.id == current.category?.id)
            if (isError) {
                _state.update { it.copy(isCategoryError = true) }
                SnackbarController.showMessage(UiText.StringResourceText(Res.string.category_choose))
                return@launch
            }
            current.category?.let { deleteCategory ->
                runCatching {
                    deleteCategoryUseCase(deleteCategory, moveTarget)
                }.onSuccess {
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.CategoryDeleted)
                    _effect.send(DeleteCategoryEffect.DeletedTransaction)
                }.onFailure {
                    _state.update { it.copy(isCategoryError = true) }
                    SnackbarController.showMessage(UiText.StringResourceText(Res.string.error_category_move_invalid))
                }
            }
        }
    }

}

sealed interface DeleteCategoryIntent {
    data object Submit : DeleteCategoryIntent
    data object DeleteAllTransaction : DeleteCategoryIntent
    data object ShowAllCategoryList : DeleteCategoryIntent
    data object DismissCategoryList : DeleteCategoryIntent
    data object Dismiss : DeleteCategoryIntent
    data object MoveAllTransaction : DeleteCategoryIntent
    data class SetData(val category: Category? = null) : DeleteCategoryIntent
    data class SetMoveCategory(val category: Category? = null) : DeleteCategoryIntent
}

data class DeleteCategoryState(
    val category: Category? = null,
    val moveCategory: Category? = null,
    val isCategoryError: Boolean = false,
    val isCategoryListShow: Boolean = false,
    val isDeleteAllData: Boolean = true
)

sealed interface DeleteCategoryEffect {
    object DeletedTransaction : DeleteCategoryEffect
    data object OnDismiss : DeleteCategoryEffect
}
