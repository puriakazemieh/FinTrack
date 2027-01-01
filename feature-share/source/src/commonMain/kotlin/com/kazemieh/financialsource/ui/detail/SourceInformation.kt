package com.kazemieh.financialsource.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.Source
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.ContentText
import com.kazemieh.designsystem.component.FinTrackLeadingIcon
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.ColorSwatches
import com.kazemieh.designsystem.component.surface.IconGrid
import com.kazemieh.designsystem.component.surface.NumberEntrySheet
import com.kazemieh.designsystem.component.surface.RecordChoice
import com.kazemieh.designsystem.component.surface.RecordInput
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.groupDigitsByFour
import com.kazemieh.designsystem.component.surface.rememberNumberEntryState
import com.kazemieh.designsystem.component.surface.rememberOpenNumberEntry
import com.kazemieh.designsystem.jalaliMonthNameResource
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import com.kazemieh.designsystem.picker.FinTrackSourceIcons
import com.kazemieh.financialsource.ui.add.CardExpirationSheet
import com.kazemieh.financialsource.ui.add.ExpirationPart
import com.kazemieh.financialsource.ui.add.TypeSource
import com.kazemieh.financialsource.ui.add.expirationNumber
import com.kazemieh.financialsource.ui.add.sourceSmsSenderOptions
import com.kazemieh.financialsource.ui.list.sourceCurrency
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourceInformation(source: Source, isSaving: Boolean, viewModel: SourceDetailViewModel) {
    var textField by rememberSaveable(source.id) { mutableStateOf<SourceInformationField?>(null) }
    var expiration by rememberSaveable(source.id) { mutableStateOf<ExpirationPart?>(null) }
    var showSms by rememberSaveable(source.id) { mutableStateOf(false) }
    var showAppearance by rememberSaveable(source.id) { mutableStateOf(false) }
    var showDefault by rememberSaveable(source.id) { mutableStateOf(false) }
    val hidden = LocalHideBalance.current
    val type = TypeSource.entries.getOrNull(source.type) ?: TypeSource.CASH
    val currency = sourceCurrency(source.currencyCode)
    val senders = listOf(null to stringResource(Res.string.label_auto_detect)) + sourceSmsSenderOptions()
    val senderLabel = senders.firstOrNull { it.first == source.smsSender }?.second ?: source.smsSender.orEmpty()

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SourceDetailEffect.InformationSaved -> {
                    if ((effect.edit as? SourceInformationEdit.Field)?.field == textField) textField = null
                }
                is SourceDetailEffect.ShowError -> SnackbarController.showMessage(effect.message)
            }
        }
    }
    fun save(edit: SourceInformationEdit) = viewModel.onIntent(SourceDetailIntent.SaveInformation(edit))
    val saveField: (SourceInformationField, String) -> Unit = { field, value ->
        save(SourceInformationEdit.Field(field, value))
    }

    SourceTextRow(SourceInformationField.NAME, source.name, textField, isSaving, { textField = it }, saveField)
    RecordChoice(
        label = stringResource(Res.string.label_type),
        options = TypeSource.entries.map { it to it.value.asString() },
        selected = type,
        onSelect = { if (it != type) save(SourceInformationEdit.Type(it)) }
    )
    RecordRow(stringResource(Res.string.record_currency)) {
        FintrackBodyMediumText(localizedCurrencyUnit(currency) + " · " + currency.code)
    }
    SourceNumberRow(
        SourceInformationField.BALANCE, source.balance.toString(), isSaving, saveField,
        amount = true, hideValue = hidden, maxLength = 20
    )
    val hasBankDetails = type == TypeSource.CREDIT || listOf(
        source.cardNumber, source.shabaNumber, source.accountNumber, source.cvv2,
        source.expirationMonth, source.expirationYear, source.branchCode, source.branchName, source.smsSender
    ).any { !it.isNullOrBlank() }
    if (hasBankDetails) {
        SourceNumberRow(SourceInformationField.CARD, source.cardNumber.orEmpty().bankDigits(), isSaving, saveField,
            groupPrefix = "", maxLength = 16, requiredLength = 16, hideValue = hidden)
        SourceNumberRow(SourceInformationField.SHABA, source.shabaNumber.orEmpty().bankDigits(), isSaving, saveField,
            groupPrefix = "IR", maxLength = 24, requiredLength = 24, hideValue = hidden)
        SourceNumberRow(SourceInformationField.ACCOUNT, source.accountNumber.orEmpty().bankDigits(), isSaving, saveField,
            groupPrefix = "", maxLength = 32, hideValue = hidden)
        SourceNumberRow(SourceInformationField.CVV, source.cvv2.orEmpty().bankDigits(), isSaving, saveField,
            maxLength = 4, hideValue = true)
        RecordRow(stringResource(Res.string.source_information_expiry_month), onClick = { expiration = ExpirationPart.MONTH }) {
            val month = expirationNumber(source.expirationMonth)?.takeIf { it in 1..12 }
            FintrackBodyMediumText(month?.let { stringResource(jalaliMonthNameResource(it)) } ?: "—")
        }
        RecordRow(stringResource(Res.string.source_information_expiry_year), onClick = { expiration = ExpirationPart.YEAR }) {
            SourceNumericText(source.expirationYear.orEmpty())
        }
        SourceNumberRow(SourceInformationField.BRANCH_CODE, source.branchCode.orEmpty().bankDigits(), isSaving, saveField)
        SourceTextRow(SourceInformationField.BRANCH_NAME, source.branchName.orEmpty(), textField, isSaving, { textField = it }, saveField)
        RecordRow(stringResource(Res.string.source_information_sms_sender), onClick = { showSms = true }) {
            FintrackBodyMediumText(senderLabel)
        }
    }

    RecordRow(stringResource(Res.string.record_appearance), onClick = { showAppearance = true }) {
        FinTrackLeadingIcon(source.colorId, source.iconId, size = 32.dp, iconSize = 18.dp)
    }
    RecordRow(stringResource(Res.string.label_default), onClick = if (source.isDefault) null else ({ showDefault = true })) {
        FintrackBodyMediumText(stringResource(if (source.isDefault) Res.string.label_active else Res.string.label_inactive))
    }
    SourceTextRow(SourceInformationField.DESCRIPTION, source.description.orEmpty(), textField, isSaving, { textField = it }, saveField)

    expiration?.let { part ->
        CardExpirationSheet(
            initialMonth = source.expirationMonth,
            initialYear = source.expirationYear,
            initialPart = part,
            onDismiss = { expiration = null },
            onSelect = { month, year -> save(SourceInformationEdit.Expiration(month, year)) }
        )
    }
    if (showSms) {
        SheetFrame(stringResource(Res.string.source_information_sms_sender), onDismiss = { showSms = false }) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                senders.forEach { (sender, label) ->
                    RecordRow(label, onClick = {
                        showSms = false
                        save(SourceInformationEdit.SmsSender(sender))
                    }) {}
                }
            }
        }
    }
    if (showAppearance) {
        SourceAppearanceSheet(source, type, onDismiss = { showAppearance = false }) { color, icon ->
            showAppearance = false
            save(SourceInformationEdit.Appearance(color, icon))
        }
    }
    if (showDefault) {
        val label = stringResource(Res.string.entity_set_default)
        SheetFrame(label, onDismiss = { showDefault = false },
            primaryButtonText = label, onPrimaryClick = {
                showDefault = false
                save(SourceInformationEdit.SetDefault)
            }
        ) { FintrackBodyMediumText(source.name) }
    }
}

@Composable
private fun SourceTextRow(
    field: SourceInformationField,
    value: String,
    editing: SourceInformationField?,
    isSaving: Boolean,
    select: (SourceInformationField?) -> Unit,
    save: (SourceInformationField, String) -> Unit
) {
    val label = stringResource(field.label)
    if (editing != field) {
        RecordRow(label, onClick = { select(field) }) {
            ContentText(value.ifBlank { "—" }, Modifier.fillMaxWidth(), color = LocalFintrackColors.current.text)
        }
        return
    }

    var draft by rememberSaveable { mutableStateOf(value) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(focus) {
        focus.requestFocus()
        keyboard?.show()
    }
    RecordInput(label, draft, focus = focus, multiline = field == SourceInformationField.DESCRIPTION,
        required = field == SourceInformationField.NAME, onChange = { draft = it })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = {
            keyboard?.hide()
            select(null)
        }) {
            Text(stringResource(Res.string.cancell_))
        }
        FilledTonalButton(
            enabled = !isSaving && (field != SourceInformationField.NAME || draft.isNotBlank()),
            onClick = {
                keyboard?.hide()
                save(field, draft)
            }
        ) {
            Text(stringResource(Res.string.action_save))
        }
    }
}

@Composable
private fun SourceNumberRow(
    field: SourceInformationField,
    value: String,
    isSaving: Boolean,
    save: (SourceInformationField, String) -> Unit,
    groupPrefix: String? = null,
    maxLength: Int = 19,
    requiredLength: Int? = null,
    amount: Boolean = false,
    hideValue: Boolean = false
) {
    val entry = rememberNumberEntryState()
    val open = rememberOpenNumberEntry(entry)
    val label = stringResource(field.label)
    val display = when {
        value.isEmpty() -> ""
        hideValue -> "•".repeat(if (amount) 6 else value.length)
        amount -> requireNotNull(value.toLongOrNull()).toPersianPrice()
        groupPrefix != null -> value.groupDigitsByFour(groupPrefix)
        else -> value
    }
    RecordRow(label, onClick = open.takeUnless { isSaving }) {
        SourceNumericText(display)
    }
    val entryLabel = when (field) {
        SourceInformationField.CARD -> stringResource(Res.string.label_card_16_digits)
        SourceInformationField.SHABA -> stringResource(Res.string.label_shaba_no_ir)
        else -> label
    }
    NumberEntrySheet(
        entry, entryLabel, value, onChange = { save(field, it) },
        calculator = amount && !hideValue,
        groupDigits = amount,
        signed = amount,
        maxLength = maxLength,
        maskReadout = hideValue,
        fourDigitGroupPrefix = groupPrefix,
        acceptInput = { it.isEmpty() || requiredLength == null || it.length == requiredLength }
    )
}

@Composable
private fun SourceNumericText(value: String) {
    Text(
        localizedDigits(value.ifEmpty { "—" }),
        color = LocalFintrackColors.current.text,
        style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceAppearanceSheet(
    source: Source,
    type: TypeSource,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit
) {
    val colors = FinTrackPickerColors.rainbow()
    val icons = if (type == TypeSource.CREDIT) FinTrackSourceIcons.icons else FinTrackIcons.icons
    var colorId by rememberSaveable { mutableStateOf(source.colorId) }
    var iconId by rememberSaveable { mutableStateOf(source.iconId) }
    SheetFrame(
        stringResource(Res.string.record_appearance),
        onDismiss = onDismiss,
        primaryButtonText = stringResource(Res.string.action_save),
        onPrimaryClick = { onSave(colorId, iconId) }
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ColorSwatches(colors.map { it.color }, colors.indexOfFirst { it.id == colorId }, { colorId = colors[it].id })
            IconGrid(icons, icons.indexOfFirst { it.id == iconId }, LocalFintrackColors.current.accent, { iconId = icons[it].id })
        }
    }
}
