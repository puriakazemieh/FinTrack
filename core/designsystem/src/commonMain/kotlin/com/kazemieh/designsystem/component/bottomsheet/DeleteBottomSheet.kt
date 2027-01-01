package com.kazemieh.designsystem.component.bottomsheet


import com.kazemieh.designsystem.component.surface.DesignEffects
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackInlineFeedback
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.ScreenHeader
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.cancell_
import fintrack.core.designsystem.generated.resources.confirm
import fintrack.core.designsystem.generated.resources.delete_confirm_question
import fintrack.core.designsystem.generated.resources.delete_named_item_question
import fintrack.core.designsystem.generated.resources.transaction_delete
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteBottomSheet(
    title: String? = null,
    itemName: String? = null,
    itemType: String? = null,
    confirmButtonText: String = stringResource(Res.string.confirm),
    secondaryButtonText: String? = null,
    dismissButtonText: String = stringResource(Res.string.cancell_),
    confirmButtonColors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError
    ),
    secondaryButtonColors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ),
    dismissClicked: () -> Unit,
    confirmClicked: () -> Unit,
    secondaryClicked: (() -> Unit)? = null,
    // Destructive confirmations are intentionally compact: they should not read like a screen.
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),

    confirmEnabled: Boolean = true,
    dismissEnabled: Boolean = true,
    isLoading: Boolean = false,
    message: String? = null,
    errorText: String? = null,
    warning: String? = null,
    messageContent: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val space = LocalSpacing.current

    val name = itemName?.trim()?.takeIf { it.isNotEmpty() }
    val type = itemType?.trim()?.takeIf { it.isNotEmpty() }
    val finalTitle = title ?: when {
        name != null && type != null -> stringResource(Res.string.delete_confirm_question, type, name)
        name != null -> stringResource(Res.string.delete_named_item_question, name)
        else -> stringResource(Res.string.transaction_delete)
    }

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        shape = DesignEffects.sheetShape,
        onDismissRequest = { if (dismissEnabled && !isLoading) dismissClicked() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = { DesignEffects.SheetHandle() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Decorative content must not determine the sheet's measured height.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                ScreenHeader(
                    title = finalTitle,
                    titleMaxLines = Int.MAX_VALUE,
                    onClose = if (dismissEnabled && !isLoading) dismissClicked else null
                )

                messageContent?.let { body ->
                    Box(Modifier.fillMaxWidth().padding(horizontal = space.pageInset)) { body() }
                }
                message?.let {
                    val inset = Modifier.fillMaxWidth().padding(horizontal = space.pageInset)
                    if (warning == null) {
                        FintrackBodyMediumText(text = it, color = MaterialTheme.colorScheme.onSurface, modifier = inset)
                    } else {
                        FintrackCard(modifier = inset, padding = 14.dp) {
                            FintrackBodyMediumText(text = it)
                        }
                    }
                }
                warning?.let {
                    FintrackBodyMediumText(
                        text = it,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = space.pageInset).padding(top = 14.dp)
                            .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.large)
                            .padding(14.dp)
                    )
                }
                content?.let { body ->
                    Box(Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset)) { body() }
                }
                errorText?.let {
                    FintrackInlineFeedback(text = it, isError = true,
                        modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = space.mediumSmall))
                }

                // Footer / CTAs
                if (secondaryButtonText != null && secondaryClicked != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LocalSpacing.current.pageInset, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = confirmClicked,
                            enabled = confirmEnabled && !isLoading,
                            colors = confirmButtonColors,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = LocalContentColor.current,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    FintrackTitleMediumText(
                                        text = confirmButtonText,
                                        color = LocalContentColor.current,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.W600
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = secondaryClicked,
                            enabled = confirmEnabled && !isLoading,
                            colors = secondaryButtonColors,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                FintrackTitleMediumText(
                                    text = secondaryButtonText,
                                    color = LocalContentColor.current,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.W600
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { if (dismissEnabled && !isLoading) dismissClicked() },
                            enabled = dismissEnabled && !isLoading,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                FintrackTitleSmallText(
                                    text = dismissButtonText,
                                    fontWeight = FontWeight.W500,
                                    color = LocalContentColor.current
                                )
                            }
                        }
                    }
                } else if (warning != null) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = space.pageInset, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Button(
                            onClick = dismissClicked,
                            enabled = dismissEnabled && !isLoading,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            FintrackTitleSmallText(dismissButtonText, color = LocalContentColor.current)
                        }
                        Button(
                            onClick = confirmClicked,
                            enabled = confirmEnabled && !isLoading,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = confirmButtonColors
                        ) {
                            if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), color = LocalContentColor.current)
                            else FintrackTitleMediumText(confirmButtonText, color = LocalContentColor.current)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LocalSpacing.current.pageInset, vertical = 16.dp).height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(space.mediumLarge)
                    ) {
                        Button(
                            onClick = confirmClicked,
                            enabled = confirmEnabled && !isLoading,
                            colors = confirmButtonColors,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = LocalContentColor.current,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    FintrackTitleMediumText(
                                        text = confirmButtonText,
                                        color = LocalContentColor.current,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.W600
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { if (dismissEnabled && !isLoading) dismissClicked() },
                            enabled = dismissEnabled && !isLoading,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                FintrackTitleSmallText(
                                    text = dismissButtonText,
                                    fontWeight = FontWeight.W500,
                                    color = LocalContentColor.current
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

