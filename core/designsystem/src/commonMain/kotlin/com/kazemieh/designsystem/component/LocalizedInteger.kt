package com.kazemieh.designsystem.component

import androidx.compose.runtime.Composable
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.number_digits
import org.jetbrains.compose.resources.stringResource

/** Counts follow the same resource locale as their surrounding labels. */
@Composable
fun localizedInteger(value: Int): String = localizedDigits(value.toString())

@Composable
fun localizedDigits(value: String): String {
    val digits = stringResource(Res.string.number_digits).takeIf { it.length == 10 } ?: "0123456789"
    return buildString(value.length) {
        for (char in value) {
            val index = char.digitToIntOrNull()
            append(if (index == null) char else digits[index])
        }
    }
}
