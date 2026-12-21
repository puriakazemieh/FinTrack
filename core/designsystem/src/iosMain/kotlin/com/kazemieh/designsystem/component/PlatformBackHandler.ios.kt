package com.kazemieh.designsystem.component

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit
) {
    // iOS uses edge-swipe navigation handled by the host controller.
}
