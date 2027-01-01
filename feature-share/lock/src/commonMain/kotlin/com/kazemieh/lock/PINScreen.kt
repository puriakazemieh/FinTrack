package com.kazemieh.lock

import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import androidx.compose.foundation.border
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.SolidColor
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import fintrack.core.designsystem.generated.resources.recovery_check
import fintrack.core.designsystem.generated.resources.recovery_question
import fintrack.core.designsystem.generated.resources.recovery_answer
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.foundation.background
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordInput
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

    val palette = LocalFintrackColors.current
    val insets = if (state.mode == LockMode.UNLOCK) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier
    FintrackScreen(modifier = insets) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = space.pageInset, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.mode == LockMode.UNLOCK) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    FintrackTitleLargeText(
                        text = stringResource(Res.string.biometric_title), modifier = Modifier.weight(1f),
                        fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Icon(DesignIcons.ShieldCheck, null, Modifier.size(21.dp), tint = palette.text)
                }
                Spacer(Modifier.height(8.dp))
            }
            Box(
                Modifier.size(70.dp).background(palette.balanceSurface, MaterialTheme.shapes.extraLarge),
                contentAlignment = Alignment.Center
            ) {
                Icon(DesignIcons.Lock, null, Modifier.size(34.dp), tint = palette.highlight)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val title = when (state.mode) {
                    LockMode.UNLOCK -> stringResource(Res.string.lock_enter_pin)
                    LockMode.CREATE -> stringResource(Res.string.lock_create_pin)
                    LockMode.CONFIRM -> stringResource(Res.string.lock_confirm_pin)
                    LockMode.VERIFY_BEFORE_CHANGE, LockMode.VERIFY_BEFORE_SECURITY_SETUP -> stringResource(Res.string.settings_pin_verify)
                    LockMode.VERIFY_BEFORE_DISABLE -> stringResource(Res.string.lock_verify_to_disable)
                }

                FintrackHeadlineMediumText(
                    text = title,
                    fontWeight = FontWeight.Bold
                )
                val subtitleText = state.subtitle?.asString() ?: when (state.mode) {
                    LockMode.CREATE -> stringResource(Res.string.lock_enter_pin)
                    LockMode.CONFIRM -> stringResource(Res.string.lock_confirm_pin_desc)
                    LockMode.VERIFY_BEFORE_CHANGE, LockMode.VERIFY_BEFORE_SECURITY_SETUP -> stringResource(Res.string.settings_pin_verify)
                    LockMode.VERIFY_BEFORE_DISABLE -> stringResource(Res.string.lock_verify_to_disable_desc)
                    LockMode.UNLOCK -> stringResource(Res.string.lock_enter_pin)
                }
                if (subtitleText != title) {
                    Spacer(Modifier.height(space.medium))
                    FintrackBodyLargeText(text = subtitleText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.height(space.extraLarge))

                // Use the reading direction for the indicators, and LTR only for keypad digits.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        val isFilled = index < state.pin.length
                        Box(
                            modifier = Modifier
                                .size(10.dp)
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

            Spacer(Modifier.height(12.dp))
            // Numeric Keypad
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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

            if ((state.mode == LockMode.UNLOCK || state.mode == LockMode.VERIFY_BEFORE_DISABLE) &&
                state.securityQuestion.isNotBlank()
            ) {
                FintrackLabelLargeText(
                    text = stringResource(Res.string.lock_forgot_password),
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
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
                closeAtEnd = true,
                isFullScreen = true,
                gesturesEnabled = false,
                primaryButtonText = stringResource(Res.string.recovery_check),
                primaryEnabled = state.resetAnswer.isNotBlank(),
                onPrimaryClick = { onIntent(LockIntent.ResetPIN) }
            ) {
                ResetQuestionContent(state, onIntent)
            }
        }
        
        if (state.showSecuritySetupSheet) {
            com.kazemieh.designsystem.component.surface.SheetFrame(
                onDismiss = { onIntent(LockIntent.DismissSecuritySetup) },
                title = stringResource(Res.string.lock_security_setup_title),
                closeAtEnd = true,
                isFullScreen = false,
                primaryButtonText = stringResource(Res.string.confirm),
                primaryEnabled = state.setupQuestion.isNotBlank() && state.setupAnswer.isNotBlank(),
                onPrimaryClick = { onIntent(LockIntent.SaveSecuritySetup) }
            ) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FintrackBodyMediumText(stringResource(Res.string.lock_security_setup_desc))
                    RecordGroup {
                        RecordInput(
                            label = stringResource(Res.string.lock_security_setup_title),
                            value = state.setupQuestion,
                            placeholder = stringResource(Res.string.lock_security_question_hint),
                            required = true,
                            showKeyboardOnRowTap = true,
                            onChange = { onIntent(LockIntent.SetupQuestionChanged(it)) }
                        )
                        RecordInput(
                            label = stringResource(Res.string.onboarding_setup_security_answer),
                            value = state.setupAnswer,
                            keyboard = KeyboardType.Password,
                            transformation = PasswordVisualTransformation(),
                            required = true,
                            showKeyboardOnRowTap = true,
                            onChange = { onIntent(LockIntent.SetupAnswerChanged(it)) }
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun ResetQuestionContent(state: LockState, onIntent: (LockIntent) -> Unit) {
    val colors = LocalFintrackColors.current
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Strong) {
            FintrackBodyMediumText(stringResource(Res.string.lock_reset_pin_desc), color = colors.accentDeep)
        }
        FintrackCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    FintrackBodyMediumText(stringResource(Res.string.recovery_question), Modifier.weight(1f), color = colors.text2)
                    FintrackBodyMediumText(state.securityQuestion, Modifier.weight(2f), fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
                BasicTextField(
                    value = state.resetAnswer,
                    onValueChange = { onIntent(LockIntent.SecurityAnswerChanged(it)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    cursorBrush = SolidColor(colors.accent),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (state.resetAnswer.isNotBlank()) onIntent(LockIntent.ResetPIN)
                    }),
                    decorationBox = { field ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                            FintrackBodyMediumText(stringResource(Res.string.recovery_answer), Modifier.weight(1f), color = colors.text2)
                            Box(Modifier.weight(2f), contentAlignment = Alignment.CenterEnd) { field() }
                        }
                    }
                )
            }
        }
        if (state.error == "lock_error_wrong_answer") {
            FintrackBodyMediumText(stringResource(Res.string.lock_error_wrong_answer), color = MaterialTheme.colorScheme.error)
        }
    }
}
