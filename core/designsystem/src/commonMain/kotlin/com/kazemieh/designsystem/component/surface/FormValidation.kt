package com.kazemieh.designsystem.component.surface

import androidx.compose.runtime.Composable
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.form_required_fields
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun requiredFormFields(vararg fields: Pair<Boolean, StringResource>): String? {
    val missing = fields.filterNot { it.first }.map { stringResource(it.second) }
    return if (missing.isEmpty()) null else stringResource(Res.string.form_required_fields, missing.joinToString(" · "))
}
