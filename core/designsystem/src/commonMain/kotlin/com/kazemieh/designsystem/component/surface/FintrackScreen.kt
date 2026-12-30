package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun FintrackScreen(
    modifier: Modifier = Modifier,
    title: String? = null,
    sub: String? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    actions: List<HeaderAction> = emptyList(),
    center: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {

        Column(modifier = Modifier.fillMaxSize()) {
            if (title != null) {
                ScreenHeader(
                    title = title,
                    sub = sub,
                    onBack = onBack,
                    onClose = onClose,
                    actions = actions,
                    center = center,
                    trailingContent = trailingContent
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            floatingActionButton()
        }
    }
}
