package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.statusBarsPadding

import androidx.compose.foundation.layout.heightIn
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.DesignIcons
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.a11y_close
import org.jetbrains.compose.resources.stringResource
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.FintrackTitleSmallText

/**
 * 2.8 SheetFrame — bottom sheet shell
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetFrame(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sub: String? = null,
    horizontalPadding: Dp = LocalSpacing.current.pageInset,
    isFullScreen: Boolean = false,
    primaryButtonText: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
    secondaryButtonText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    scrimColor: androidx.compose.ui.graphics.Color = DesignEffects.sheetScrim,
    primaryEnabled: Boolean = true,
    gesturesEnabled: Boolean = true,
    showScrimInStatusBar: Boolean = false,
    closeAtEnd: Boolean = false,
    destructivePrimary: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {

    ModalBottomSheet(
        modifier = if (showScrimInStatusBar) Modifier.statusBarsPadding() else Modifier,
        scrimColor = scrimColor,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = gesturesEnabled,
        containerColor = MaterialTheme.colorScheme.background,
        shape = DesignEffects.sheetShape,
        dragHandle = if (gesturesEnabled) { { DesignEffects.SheetHandle(filter = scrimColor == DesignEffects.filterScrim) } } else null
    ) {
        Box(
            modifier = modifier
                .let { if (isFullScreen) it.fillMaxSize() else it.wrapContentHeight() }
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Match the content after measurement instead of expanding compact sheets.
            Column(
                modifier = if (isFullScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
            ) {
                ScreenHeader(
                    title = title,
                    sub = sub,
                    onClose = onDismiss.takeUnless { closeAtEnd },
                    trailingContent = {
                        trailingContent()
                        if (closeAtEnd) {
                            IconButton(onClick = onDismiss) {
                                Icon(DesignIcons.X, stringResource(Res.string.a11y_close))
                            }
                        }
                    }
                )

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .let {
                            when {
                                isFullScreen -> it.weight(1f)
                                primaryButtonText != null -> it.weight(1f, fill = false)
                                else -> it.wrapContentHeight()
                            }
                        }
                        .padding(horizontal = horizontalPadding)
                ) {
                    content()
                }

                // Footer / CTAs
                if (primaryButtonText != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LocalSpacing.current.pageInset, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val secondaryAction: @Composable () -> Unit = {
                            if (secondaryButtonText != null) {
                                FintrackCard(
                                    onClick = onSecondaryClick,
                                    padding = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        FintrackTitleSmallText(
                                            text = secondaryButtonText,
                                            fontWeight = FontWeight.W500,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        if (destructivePrimary) secondaryAction()
                        Button(
                            onClick = { onPrimaryClick?.invoke() },
                            enabled = primaryEnabled,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (destructivePrimary) LocalFintrackColors.current.destructiveAction else LocalFintrackColors.current.action,
                                contentColor = if (destructivePrimary) androidx.compose.ui.graphics.Color.White else LocalFintrackColors.current.onAction
                            )
                        ) {
                            FintrackTitleMediumText(
                                text = primaryButtonText,
                                color = androidx.compose.material3.LocalContentColor.current,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.W600
                            )
                        }

                        if (!destructivePrimary) secondaryAction()
                    }
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
