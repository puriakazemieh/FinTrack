package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.record_more
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

class RecordDetailsState internal constructor(
    val list: LazyListState,
    internal val open: MutableState<Boolean>
) {
    val expanded: Boolean get() = open.value
    fun reveal() { open.value = true }
}

@Composable
fun rememberRecordDetails(
    list: LazyListState = rememberLazyListState(),
    record: Any? = null
): RecordDetailsState {
    val open = rememberSaveable(record) { mutableStateOf(false) }
    return remember(list, open, record) { RecordDetailsState(list, open) }
}

// Only visibility belongs to this control. Field values stay in the parent draft.
fun LazyListScope.recordDetailsHeader(
    details: RecordDetailsState,
    label: StringResource = Res.string.record_more
) {
    item(key = "details") {
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val scope = rememberCoroutineScope()
        val expanded = details.expanded
        val accent = LocalFintrackColors.current.accent
        val toggle = {
            focus.clearFocus()
            keyboard?.hide()
            details.open.value = !expanded
            if (!expanded) {
                val index = details.list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "details" }?.index
                if (index != null) scope.launch { details.list.animateScrollToItem(index) }
            }
        }
        TextButton(
            onClick = toggle,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics {
                if (expanded) collapse { toggle(); true } else expand { toggle(); true }
            }
        ) {
            FintrackBodyMediumText(stringResource(label), modifier = Modifier.weight(1f), color = accent)
            Icon(if (expanded) DesignIcons.ChevronUp else DesignIcons.ChevronDown, null, tint = accent)
        }
    }
}
