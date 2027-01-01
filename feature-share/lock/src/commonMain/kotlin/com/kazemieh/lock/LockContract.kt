package com.kazemieh.lock

import com.kazemieh.designsystem.component.model.UiText

data class LockState(
    val pin: String = "",
    val error: String? = null,
    val isLocked: Boolean = false, // Start as false to prevent flicker, VM will init correctly
    val isBiometricAvailable: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val isLockEnabled: Boolean = false,
    val mode: LockMode = LockMode.UNLOCK,
    val subtitle: UiText? = null,
    val isInitialized: Boolean = false,
    val securityQuestion: String = "",
    val showResetSheet: Boolean = false,
    val resetAnswer: String = "",
    val showSecuritySetupSheet: Boolean = false,
    val setupQuestion: String = "",
    val setupAnswer: String = ""
)

enum class LockMode {
    UNLOCK, // Normal app entry
    CREATE, // Setting up new PIN (Step 1)
    CONFIRM, // Confirming new PIN (Step 2)
    VERIFY_BEFORE_DISABLE, // Verify PIN before disabling lock in settings
    VERIFY_BEFORE_CHANGE,
    VERIFY_BEFORE_SECURITY_SETUP
}

enum class KeypadKey {
    DIGIT_0, DIGIT_1, DIGIT_2, DIGIT_3, DIGIT_4, DIGIT_5, DIGIT_6, DIGIT_7, DIGIT_8, DIGIT_9,
    DELETE, BIOMETRIC;

    override fun toString(): String {
        return when (this) {
            DIGIT_0 -> "0"
            DIGIT_1 -> "1"
            DIGIT_2 -> "2"
            DIGIT_3 -> "3"
            DIGIT_4 -> "4"
            DIGIT_5 -> "5"
            DIGIT_6 -> "6"
            DIGIT_7 -> "7"
            DIGIT_8 -> "8"
            DIGIT_9 -> "9"
            else -> name
        }
    }
}

sealed interface LockIntent {
    data class KeyPressed(val key: KeypadKey) : LockIntent
    data object AuthenticateBiometric : LockIntent
    data class Init(val mode: LockMode, val subtitle: UiText? = null) : LockIntent
    data object ForgotPasswordClicked : LockIntent
    data class SecurityAnswerChanged(val answer: String) : LockIntent
    data object ResetPIN : LockIntent
    data object DismissResetSheet : LockIntent
    
    // Security Setup
    data class SetupQuestionChanged(val question: String) : LockIntent
    data class SetupAnswerChanged(val answer: String) : LockIntent
    data object SaveSecuritySetup : LockIntent
    data object DismissSecuritySetup : LockIntent
}

sealed interface LockEffect {
    data object Success : LockEffect
    data class SuccessWithToast(val message: UiText) : LockEffect
    data class Error(val message: String) : LockEffect
    data object TriggerBiometric : LockEffect
}
