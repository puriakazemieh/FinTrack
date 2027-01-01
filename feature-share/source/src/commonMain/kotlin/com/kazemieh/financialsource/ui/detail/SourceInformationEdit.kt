package com.kazemieh.financialsource.ui.detail

import com.kazemieh.common.model.Source
import com.kazemieh.financialsource.ui.add.TypeSource
import com.kazemieh.financialsource.ui.add.parseSourceBalance
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.StringResource

internal enum class SourceInformationField(val label: StringResource) {
    NAME(Res.string.record_name),
    DESCRIPTION(Res.string.description_label),
    BALANCE(Res.string.label_balance),
    CARD(Res.string.card_number_label),
    CVV(Res.string.label_cvv2),
    SHABA(Res.string.label_shaba_number),
    ACCOUNT(Res.string.label_account_number),
    BRANCH_CODE(Res.string.label_branch_code),
    BRANCH_NAME(Res.string.label_branch_name)
}

internal sealed interface SourceInformationEdit {
    data class Field(val field: SourceInformationField, val value: String) : SourceInformationEdit
    data class Expiration(val month: String?, val year: String?) : SourceInformationEdit
    data class Appearance(val colorId: Int, val iconId: Int) : SourceInformationEdit
    data class Type(val value: TypeSource) : SourceInformationEdit
    data class SmsSender(val value: String?) : SourceInformationEdit
    data object SetDefault : SourceInformationEdit
}

internal fun String.bankDigits(): String = mapNotNull { it.digitToIntOrNull()?.digitToChar() }.joinToString("")

internal fun Source.applyInformationEdit(edit: SourceInformationEdit): Source = when (edit) {
    is SourceInformationEdit.Field -> {
        val text = edit.value.trim().ifEmpty { null }
        when (edit.field) {
            SourceInformationField.NAME -> copy(name = requireNotNull(text))
            SourceInformationField.DESCRIPTION -> copy(description = text)
            SourceInformationField.BALANCE -> copy(balance = requireNotNull(parseSourceBalance(edit.value)))
            SourceInformationField.CARD -> copy(cardNumber = text)
            SourceInformationField.CVV -> copy(cvv2 = text)
            SourceInformationField.SHABA -> copy(shabaNumber = text?.let {
                if (shabaNumber.orEmpty().startsWith("IR", ignoreCase = true)) "IR$it" else it
            })
            SourceInformationField.ACCOUNT -> copy(accountNumber = text)
            SourceInformationField.BRANCH_CODE -> copy(branchCode = text)
            SourceInformationField.BRANCH_NAME -> copy(branchName = text)
        }
    }
    is SourceInformationEdit.Expiration -> copy(expirationMonth = edit.month, expirationYear = edit.year)
    is SourceInformationEdit.Appearance -> copy(colorId = edit.colorId, iconId = edit.iconId)
    is SourceInformationEdit.Type -> copy(
        type = edit.value.ordinal,
        iconId = when (edit.value) {
            TypeSource.CASH -> if (iconId >= 1000) 1 else iconId
            TypeSource.CREDIT -> if (iconId < 1000) 1000 else iconId
        }
    )
    is SourceInformationEdit.SmsSender -> copy(smsSender = edit.value)
    SourceInformationEdit.SetDefault -> copy(isDefault = true)
}
