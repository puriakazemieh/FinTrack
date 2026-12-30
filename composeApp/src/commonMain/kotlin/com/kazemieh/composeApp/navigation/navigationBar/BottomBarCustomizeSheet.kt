package com.kazemieh.composeApp.navigation.navigationBar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.composeApp.navigation.Destinations
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.add_new_item
import fintrack.core.designsystem.generated.resources.bottombar_center_hint
import fintrack.core.designsystem.generated.resources.bottombar_customize_hint
import fintrack.core.designsystem.generated.resources.bottombar_customize_title
import fintrack.core.designsystem.generated.resources.bottombar_save_order
import fintrack.core.designsystem.generated.resources.delete
import fintrack.core.designsystem.generated.resources.dp_cancel
import fintrack.core.designsystem.generated.resources.shopping_move_down
import fintrack.core.designsystem.generated.resources.shopping_move_up
import org.jetbrains.compose.resources.stringResource

private const val MAX_TABS = 4

/**
 * Lets the user choose which four destinations occupy the bottom bar and in what
 * order. Selecting fewer/more than four keeps the previous layout until a valid set
 * of four is present; each valid edit is applied immediately via [onApply].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomBarCustomizeSheet(
    selected: List<Destinations>,
    onApply: (List<Destinations>) -> Unit,
    onDismiss: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    var chosen by remember { mutableStateOf(selected) }

    fun update(newList: List<Destinations>) {
        chosen = newList
        if (newList.size == MAX_TABS) onApply(newList)
    }

    fun move(from: Int, to: Int) {
        if (to !in chosen.indices) return
        update(chosen.toMutableList().apply { add(to, removeAt(from)) })
    }

    val available = Destinations.entries.filter { it !in chosen }

    val complete = chosen.size == MAX_TABS
    SheetFrame(
        title = stringResource(Res.string.bottombar_customize_title),
        onDismiss = onDismiss,
        primaryButtonText = stringResource(if (complete) Res.string.bottombar_save_order else Res.string.dp_cancel),
        onPrimaryClick = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FintrackCard(Modifier.fillMaxWidth(), padding = 6.dp) {
                Column {
                    chosen.forEachIndexed { index, dest ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TabIcon(dest, surfaceColors.accent)
                            FintrackBodyLargeText(
                                text = stringResource(dest.label),
                                modifier = Modifier.weight(1f),
                                color = surfaceColors.text
                            )
                            IconButton(onClick = { move(index, index - 1) }, enabled = index > 0) {
                                Icon(Icons.Default.KeyboardArrowUp, stringResource(Res.string.shopping_move_up), tint = surfaceColors.text2)
                            }
                            IconButton(onClick = { move(index, index + 1) }, enabled = index < chosen.size - 1) {
                                Icon(Icons.Default.KeyboardArrowDown, stringResource(Res.string.shopping_move_down), tint = surfaceColors.text2)
                            }

                            // Keep at least one tab; removal is only allowed above the minimum.
                            IconButton(
                                onClick = { update(chosen.toMutableList().apply { removeAt(index) }) },
                                enabled = chosen.size > 1
                            ) {
                                Icon(Icons.Default.Close, stringResource(Res.string.delete), tint = surfaceColors.text3)
                            }
                        }
                    }
                }
            }
            if (complete) {
                FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Strong, padding = 14.dp) {
                    FintrackBodyMediumText(
                        text = stringResource(Res.string.bottombar_center_hint),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            } else {
                FintrackLabelMediumText(
                    text = stringResource(Res.string.bottombar_customize_hint),
                    color = surfaceColors.text2,
                    fontWeight = FontWeight.Bold
                )
                FintrackCard(Modifier.fillMaxWidth(), padding = 6.dp) {
                    Column {
                        available.forEach { dest ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TabIcon(dest, surfaceColors.accent)
                                FintrackBodyLargeText(
                                    text = stringResource(dest.label),
                                    modifier = Modifier.weight(1f),
                                    color = surfaceColors.text2
                                )
                                IconButton(
                                    onClick = { update(chosen + dest) },
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        stringResource(Res.string.add_new_item),
                                        tint = surfaceColors.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(dest: Destinations, tint: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(dest.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}
