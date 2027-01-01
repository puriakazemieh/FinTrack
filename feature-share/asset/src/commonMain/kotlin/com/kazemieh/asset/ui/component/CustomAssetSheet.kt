package com.kazemieh.asset.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kazemieh.asset.ui.AssetIntent
import com.kazemieh.asset.ui.AssetViewModel
import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetType
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackOutlinedTextField
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordInput
import com.kazemieh.designsystem.component.NumberCommaTransformation
import com.kazemieh.designsystem.component.withContentAlignment
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.action_save
import fintrack.core.designsystem.generated.resources.description
import fintrack.core.designsystem.generated.resources.label_current_unit_value
import fintrack.core.designsystem.generated.resources.label_quantity
import fintrack.core.designsystem.generated.resources.source_name_label
import fintrack.core.designsystem.generated.resources.title_add_custom_asset
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAssetSheet(
    onDismiss: () -> Unit,
    viewModel: AssetViewModel = koinViewModel()
) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var currentPrice by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    val submitAsset = {
        val asset = Asset(
            name = name,
            type = AssetType.CUSTOM,
            quantity = quantity.toDoubleOrNull() ?: 0.0,
            purchasePrice = currentPrice.toLongOrNull() ?: 0L,
            description = description,
            colorId = 1,
            iconId = 1
        )
        viewModel.onIntent(AssetIntent.AddAsset(asset))
        onDismiss()
    }

    SheetFrame(
        title = stringResource(Res.string.title_add_custom_asset),
        onDismiss = onDismiss,
        isFullScreen = false,
        primaryButtonText = stringResource(Res.string.action_save),
        onPrimaryClick = submitAsset
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FintrackOutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { FintrackBodyMediumText(stringResource(Res.string.source_name_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            RecordGroup {
                RecordInput(
                    label = stringResource(Res.string.label_quantity),
                    value = quantity,
                    keyboard = KeyboardType.Decimal,
                    onChange = { quantity = it }
                )
                RecordInput(
                    label = stringResource(Res.string.label_current_unit_value),
                    value = currentPrice,
                    keyboard = KeyboardType.Number,
                    transformation = NumberCommaTransformation(),
                    allowNumberCalculator = true,
                    onChange = { currentPrice = it }
                )
            }

            FintrackOutlinedTextField(
                value = description,
                onValueChange = { description = it },
                textStyle = androidx.compose.material3.MaterialTheme.typography.bodyMedium.withContentAlignment(),
                label = { FintrackBodyMediumText(stringResource(Res.string.description)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitAsset() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
