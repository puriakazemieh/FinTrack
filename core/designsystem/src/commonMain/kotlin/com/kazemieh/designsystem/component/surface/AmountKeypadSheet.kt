package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_done
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmountKeypadSheet(
    onDismiss: () -> Unit,
    onDone: () -> Unit,
    onKey: (String?) -> Unit,
    isKeyEnabled: (String?) -> Boolean,
    doneEnabled: Boolean = true,
    fractional: Boolean = false,
    signed: Boolean = false,
    actionGap: Dp = 12.dp,
    scrimColor: Color = DesignEffects.sheetScrim,
    readout: @Composable () -> Unit = {}
) {
    val colors = LocalFintrackColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = DesignEffects.sheetShape,
        scrimColor = scrimColor,
        dragHandle = null
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Column(
                Modifier.fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                readout()
                NumberKeypad(
                    fractional = fractional,
                    signed = signed,
                    isKeyEnabled = isKeyEnabled,
                    onKey = onKey
                )
            }
            Button(
                onClick = onDone,
                enabled = doneEnabled,
                modifier = Modifier.fillMaxWidth().padding(top = actionGap).heightIn(min = 54.dp),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(containerColor = colors.action, contentColor = colors.onAction)
            ) {
                Text(stringResource(Res.string.label_done), fontWeight = FontWeight.Bold)
            }
        }
    }
}
