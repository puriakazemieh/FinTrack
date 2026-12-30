package com.kazemieh.lock

import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import androidx.compose.foundation.border
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Lock
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.model.asString
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PINScreen(
    state: LockState,
    onIntent: (LockIntent) -> Unit
) {
    val space = LocalSpacing.current

    FintrackScreen {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(space.pageInset),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (state.mode == LockMode.UNLOCK) {
                FintrackTitleLargeText(
                    text = stringResource(Res.string.biometric_title),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val palette = LocalFintrackColors.current
            Box(
                Modifier.size(70.dp).background(palette.balanceSurface, MaterialTheme.shapes.extraLarge),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, null, Modifier.size(34.dp), tint = palette.highlight)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val title = when (state.mode) {
                    LockMode.UNLOCK -> stringResource(Res.string.lock_enter_pin)
                    LockMode.CREATE -> stringResource(Res.string.lock_create_pin)
                    LockMode.CONFIRM -> stringResource(Res.string.lock_confirm_pin)
                    LockMode.VERIFY_BEFORE_DISABLE -> stringResource(Res.string.lock_verify_to_disable)
                }

                FintrackHeadlineMediumText(
                    text = title,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(space.medium))
                val subtitleText = state.subtitle?.asString() ?: when (state.mode) {
                    LockMode.CREATE -> stringResource(Res.string.lock_enter_pin)
                    LockMode.CONFIRM -> stringResource(Res.string.lock_confirm_pin_desc)
                    LockMode.VERIFY_BEFORE_DISABLE -> stringResource(Res.string.lock_verify_to_disable_desc)
                    LockMode.UNLOCK -> stringResource(Res.string.lock_enter_pin)
                }
                if (subtitleText != title) FintrackBodyLargeText(
                    text = subtitleText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(space.extraLarge))

                // PIN Dots
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space.medium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { index ->
                            val isFilled = index < state.pin.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isFilled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .then(
                                        if (isFilled) Modifier
                                        else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                            )
                        }
                    }
                }

                if (state.error != null) {
                    Spacer(modifier = Modifier.height(space.medium))
                    FintrackBodyLargeText(
                        text = when (state.error) {
                            "lock_error_pin" -> stringResource(Res.string.lock_error_pin)
                            "lock_error_mismatch" -> stringResource(Res.string.lock_error_mismatch)
                            "biometric_failed" -> stringResource(Res.string.biometric_failed)
                            "lock_error_wrong_answer" -> stringResource(Res.string.lock_error_wrong_answer)
                            else -> state.error
                        },
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Numeric Keypad
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(space.medium)
                ) {
                    val keypadRows = listOf(
                        listOf(KeypadKey.DIGIT_1, KeypadKey.DIGIT_2, KeypadKey.DIGIT_3),
                        listOf(KeypadKey.DIGIT_4, KeypadKey.DIGIT_5, KeypadKey.DIGIT_6),
                        listOf(KeypadKey.DIGIT_7, KeypadKey.DIGIT_8, KeypadKey.DIGIT_9),
                        listOf(null, KeypadKey.DIGIT_0, KeypadKey.DELETE)
                    )

                    keypadRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(space.medium)
                        ) {
                            row.forEach { key ->
                                val isEnabled = when (key) {
                                    KeypadKey.DELETE -> state.pin.isNotEmpty()
                                    else -> state.pin.length < 4
                                }

                                if (key == null) {
                                    Spacer(Modifier.weight(1f))
                                } else Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable(enabled = isEnabled, role = Role.Button) {
                                            onIntent(LockIntent.KeyPressed(key))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (key) {
                                        KeypadKey.DELETE -> Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = stringResource(Res.string.a11y_delete_digit),
                                            modifier = Modifier.size(28.dp),
                                            tint = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
                                        )

                                        else -> FintrackHeadlineSmallText(
                                            text = localizedInteger(key.toString().toInt()),
                                            fontSize = 23.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(space.medium))

            if ((state.mode == LockMode.UNLOCK || state.mode == LockMode.VERIFY_BEFORE_DISABLE) &&
                state.securityQuestion.isNotBlank()
            ) {
                FintrackLabelLargeText(
                    text = stringResource(Res.string.lock_forgot_password),
                    color = palette.accent,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) { onIntent(LockIntent.ForgotPasswordClicked) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
            if (state.mode == LockMode.UNLOCK && state.isBiometricEnabled) {
                FintrackButton(
                    text = stringResource(Res.string.a11y_biometric_auth),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onIntent(LockIntent.AuthenticateBiometric) }
                )
            }
        }

        if (state.showResetSheet) {
            com.kazemieh.designsystem.component.surface.SheetFrame(
                onDismiss = { onIntent(LockIntent.DismissResetSheet) },
                title = stringResource(Res.string.lock_reset_pin_title),
                isFullScreen = false,
                primaryButtonText = stringResource(Res.string.confirm),
                onPrimaryClick = { onIntent(LockIntent.ResetPIN) },
                secondaryButtonText = stringResource(Res.string.cancell_),
                onSecondaryClick = { onIntent(LockIntent.DismissResetSheet) }
            ) {
                ResetQuestionContent(state, onIntent)
            }
        }
        
        if (state.showSecuritySetupSheet) {
            com.kazemieh.designsystem.component.surface.SheetFrame(
                onDismiss = { onIntent(LockIntent.DismissSecuritySetup) },
                title = stringResource(Res.string.lock_security_setup_title),
                isFullScreen = false,
                primaryButtonText = stringResource(Res.string.confirm),
                onPrimaryClick = { onIntent(LockIntent.SaveSecuritySetup) }
            ) {
                Column(modifier = Modifier.padding(space.large)) {
                    FintrackBodyMediumText(stringResource(Res.string.lock_security_setup_desc))
                    Spacer(modifier = Modifier.height(space.medium))
                    OutlinedTextField(
                        value = state.setupQuestion,
                        onValueChange = { onIntent(LockIntent.SetupQuestionChanged(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        label = { FintrackBodyMediumText(stringResource(Res.string.lock_security_setup_title)) },
                        placeholder = { FintrackBodyMediumText(stringResource(Res.string.lock_security_question_hint)) }
                    )
                    Spacer(modifier = Modifier.height(space.medium))
                    OutlinedTextField(
                        value = state.setupAnswer,
                        onValueChange = { onIntent(LockIntent.SetupAnswerChanged(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onIntent(LockIntent.SaveSecuritySetup) }),
                        label = { FintrackBodyMediumText(stringResource(Res.string.onboarding_setup_security_answer)) }
                    )
                }
            }
        }
    }
}


@Composable
fun ResetQuestionContent(state: LockState, onIntent: (LockIntent) -> Unit) {
    val space = LocalSpacing.current
    Column(modifier = Modifier.padding(space.large)) {
        FintrackBodyMediumText(stringResource(Res.string.lock_reset_pin_desc))
        Spacer(modifier = Modifier.height(space.medium))
        FintrackBodyLargeText(
            text = state.securityQuestion,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(space.medium))
        OutlinedTextField(
            value = state.resetAnswer,
            isError = state.error == "lock_error_wrong_answer",
            visualTransformation = PasswordVisualTransformation(),
            onValueChange = { onIntent(LockIntent.SecurityAnswerChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onIntent(LockIntent.ResetPIN) }),
            label = { FintrackBodyMediumText(stringResource(Res.string.onboarding_setup_security_answer)) }
        )
        if (state.error == "lock_error_wrong_answer") {
            FintrackBodyMediumText(
                text = stringResource(Res.string.lock_error_wrong_answer),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
