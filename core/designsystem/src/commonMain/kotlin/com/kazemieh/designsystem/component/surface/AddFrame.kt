package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FinTrackLeadingIcon
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackHeadlineSmallText
import com.kazemieh.designsystem.component.FintrackInlineFeedback
import com.kazemieh.designsystem.component.LeadingIconStyle
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.a11y_close
import fintrack.core.designsystem.generated.resources.filter
import org.jetbrains.compose.resources.stringResource

/**
 * 2.8 AddFrame — full-screen add form
 */
@Composable
fun AddFrame(
    title: String,
    onClose: () -> Unit,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    sub: String? = null,
    iconId: Int? = null,
    colorId: Int? = null,
    heroName: String? = null,
    showHero: Boolean = true,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    tertiaryLabel: String? = null,
    onTertiaryClick: (() -> Unit)? = null,
    onFilterClick: (() -> Unit)? = null,
    backInsteadOfClose: Boolean = false,
    showCloseAction: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
    hero: @Composable (() -> Unit)? = null,
    preventSwipeDismiss: Boolean = true,
    horizontalPadding: androidx.compose.ui.unit.Dp = LocalSpacing.current.pageInset,
    feedbackText: String? = null,
    validationMessage: String? = null,
    isLoading: Boolean = false,
    primaryEnabled: Boolean = true,
    showBottomBar: Boolean = true,
    primaryIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    secondaryIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // A form's residual drag must not dismiss its enclosing sheet before the form
    // reaches its top edge. The first top-edge pull is consumed and arms dismissal;
    // a later, separate pull is handed to ModalBottomSheet. This keeps normal
    // scrolling stable while preserving the familiar pull-to-dismiss gesture.
    var submitAttempted by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var dismissArmed by remember { mutableStateOf(false) }
    var consumedTopEdgePullInGesture by remember { mutableStateOf(false) }
    val keepSheetOpenConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (consumed.y != 0f) {
                    dismissArmed = false
                }
                if (available.y <= 0f) return Offset.Zero

                return if (dismissArmed) {
                    Offset.Zero
                } else {
                    consumedTopEdgePullInGesture = true
                    available.copy(x = 0f)
                }
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                // A release can still carry velocity from the first edge pull.
                // Never pass that velocity to the sheet: dismissal must require a
                // new drag, not the fling from the gesture that armed it.
                return available.copy(x = 0f)
            }
        }
    }
    val dismissGestureGate = Modifier
        .nestedScroll(keepSheetOpenConnection)
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                waitForUpOrCancellation()
                if (consumedTopEdgePullInGesture) {
                    dismissArmed = true
                    consumedTopEdgePullInGesture = false
                }
            }
        }
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (preventSwipeDismiss) dismissGestureGate
                else Modifier
            )
            .background(LocalFintrackColors.current.bg0)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = title,
                sub = sub,
                onBack = if (backInsteadOfClose && !isLoading) onClose else null,
                onClose = if (isLoading || backInsteadOfClose) null else onClose,
                trailingContent = {
                    trailingContent()
                    if (showCloseAction && backInsteadOfClose) {
                        IconButton(onClick = onClose, enabled = !isLoading) {
                            Icon(DesignIcons.X, stringResource(Res.string.a11y_close))
                        }
                    }
                },
                actions = if (onFilterClick != null) {
                    listOf(
                        HeaderAction(
                            icon = rememberVectorPainter(DesignIcons.ListFilter),
                            label = stringResource(Res.string.filter),
                            onClick = onFilterClick
                        )
                    )
                } else emptyList()
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = horizontalPadding)
            ) {
                // Hero Section
                if (showHero) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (hero != null) {
                            Box(modifier = Modifier.padding(bottom = 16.dp)) {
                                hero()
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(bottom = 16.dp)
                            ) {
                                FinTrackLeadingIcon(
                                    colorId = colorId ?: 1,
                                    iconId = iconId ?: 1,
                                    style = LeadingIconStyle.Badge,
                                    size = 64.dp,
                                    iconSize = 32.dp,
                                )
                                if (!heroName.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.width(16.dp))
                                    FintrackHeadlineSmallText(
                                        text = heroName,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }

                // Form Content
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    content()
                }

                Spacer(Modifier.height(8.dp))
            }

            // Fixed CTA at bottom
            (if (submitAttempted) validationMessage ?: feedbackText else feedbackText)?.let {
                FintrackInlineFeedback(text = it, isError = true,
                    modifier = Modifier.padding(horizontal = horizontalPadding))
            }
            if (showBottomBar) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(vertical = if (backInsteadOfClose) 0.dp else 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if ((tertiaryLabel != null) && (onTertiaryClick != null)) {
                    OutlinedButton(
                        onClick = onTertiaryClick,
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(0.5f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        FintrackBodyLargeText(
                            text = tertiaryLabel,
                            color = LocalContentColor.current,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.W700,
                            maxLines = 1
                        )
                    }
                }

                Button(
                    onClick = {
                        submitAttempted = true
                        if (validationMessage == null) onPrimaryClick()
                    },
                    enabled = primaryEnabled && !isLoading,
                    modifier = Modifier
                        .weight(if (secondaryLabel != null || tertiaryLabel != null) 0.6f else 1f)
                        .heightIn(min = 54.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalFintrackColors.current.action,
                        contentColor = LocalFintrackColors.current.onAction
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp, color = LocalContentColor.current)
                        Spacer(Modifier.width(8.dp))
                    }
                    if (!isLoading && primaryIcon != null) {
                        Icon(primaryIcon, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    FintrackBodyLargeText(
                        text = primaryLabel,
                        color = LocalContentColor.current,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.W700
                    )
                }

                if ((secondaryLabel != null) && (onSecondaryClick != null)) {
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(0.4f)
                            .heightIn(min = 54.dp),
                        shape = MaterialTheme.shapes.medium,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.error
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        if (secondaryIcon != null) {
                            Icon(secondaryIcon, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        FintrackBodyLargeText(
                            text = secondaryLabel,
                            color = LocalContentColor.current,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.W700
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EntityDeleteButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        FintrackBodyLargeText(
            text = label,
            color = LocalContentColor.current,
            fontWeight = FontWeight.Bold
        )
    }
}
