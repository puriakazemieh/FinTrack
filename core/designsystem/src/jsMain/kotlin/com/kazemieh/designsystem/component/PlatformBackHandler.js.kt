package com.kazemieh.designsystem.component

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit
) {
    // Browser history navigation is handled outside Compose.
}
