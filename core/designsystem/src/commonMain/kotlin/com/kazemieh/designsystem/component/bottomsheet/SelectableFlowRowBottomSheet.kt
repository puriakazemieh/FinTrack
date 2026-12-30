package com.kazemieh.designsystem.component.bottomsheet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.model.ItemPayload
import com.kazemieh.designsystem.component.model.ItemUi
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.component.surface.DesignEffects
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.add_new_item
import fintrack.core.designsystem.generated.resources.cancell_
import fintrack.core.designsystem.generated.resources.edit
import fintrack.core.designsystem.generated.resources.hint_search_in
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SelectableFlowRowBottomSheet(
    title: String,
    items: Set<ItemUi>,
    initialSelection: Set<ItemUi> = emptySet(),
    onConfirm: (selectedItem: Set<ItemUi>) -> Unit,
    onAddClick: () -> Unit,
    onDismiss: () -> Unit,
    isEditShow: Boolean = false,
    showEditButton: Boolean = true,
    onEditClick: ((ItemUi) -> Unit)? = null,
    onDeleteClick: ((ItemUi) -> Unit)? = null,
    addLabel: String? = null,
    searchTitle: String = title,
    content: @Composable () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val surfaceColors = LocalFintrackColors.current

    val itemsList = remember(items) { items.toList().sortedBy { it.id } }

    val initialIds = initialSelection.mapTo(mutableSetOf()) { it.id }
    var selectedIds by remember(initialIds) { mutableStateOf(initialIds.toSet()) }

    var isEditMode by remember { mutableStateOf(isEditShow) }
    var searchQuery by remember { mutableStateOf("") }

    // Resolve titles in a composable way
    val resolvedItems = itemsList.map { it to it.title.asString() }

    val filteredItems = remember(resolvedItems, searchQuery) {
        if (searchQuery.isEmpty()) resolvedItems
        else resolvedItems.filter { it.second.contains(searchQuery, ignoreCase = true) }
    }

    ModalBottomSheet(
        scrimColor = DesignEffects.sheetScrim,
        shape = DesignEffects.sheetShape,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = { DesignEffects.SheetHandle() }
    ) {
        Box(
            modifier = Modifier
                .heightIn(max = 442.dp)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                ScreenHeader(
                    title = title,
                    onClose = onDismiss,
                    trailingContent = {
                        if (showEditButton) {
                            TextButton(onClick = { isEditMode = !isEditMode }) {
                                FintrackLabelMediumText(
                                    text = if (isEditMode) stringResource(Res.string.cancell_) else stringResource(
                                        Res.string.edit
                                    ),
                                    color = surfaceColors.text2
                                )
                            }
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = LocalSpacing.current.pageInset)
                ) {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(Res.string.hint_search_in, searchTitle),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Top,
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (filteredItems.isEmpty()) {
                            item {
                                EmptyList(title)
                            }
                        } else {
                            itemsIndexed(filteredItems) { index, (item, resolvedTitle) ->
                                val isSelected = item.id in selectedIds
                                val top = if (index == 0) 22.dp else 0.dp
                                val bottom = if (index == filteredItems.lastIndex) 22.dp else 0.dp

                                FintrackCard(
                                    onClick = {
                                        selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                    },
                                    padding = 10.dp,
                                    shape = RoundedCornerShape(top, top, bottom, bottom),
                                    tone = CardTone.Default,
                                    modifier = Modifier.fillMaxWidth().semantics { selected = isSelected }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                                    ) {
                                        if (isSelected || item.payload is ItemPayload.PersonPayload) {
                                            Box(
                                                Modifier.size(42.dp).background(surfaceColors.accentSoft, RoundedCornerShape(17.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(if (isSelected) Icons.Default.Check else Icons.Default.Person,
                                                    null, Modifier.size(21.dp), tint = surfaceColors.accent)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                        } else if (item.iconId != null || item.colorId != null) {
                                            FinTrackLeadingIcon(
                                                colorId = item.colorId ?: 1,
                                                iconId = item.iconId ?: 1,
                                                style = LeadingIconStyle.Badge,
                                                size = 42.dp,
                                                iconSize = 21.dp,
                                                corner = 17.dp
                                            )
                                            Spacer(Modifier.width(10.dp))
                                        }

                                        FintrackBodyMediumText(
                                            text = resolvedTitle,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = surfaceColors.text,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (isEditMode) {
                                                ActionIcon(
                                                    icon = Icons.Default.Edit,
                                                    onClick = { onEditClick?.invoke(item) },
                                                    color = surfaceColors.text2
                                                )
                                                ActionIcon(
                                                    icon = Icons.Default.Delete,
                                                    onClick = { onDeleteClick?.invoke(item) },
                                                    color = FintrackRed
                                                )
                                            }

                                            if (!isEditMode) {
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                                                    Modifier.size(18.dp), tint = surfaceColors.text2)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }
                PickerActions(addLabel ?: stringResource(Res.string.add_new_item), onAddClick, true) {
                    onConfirm(items.filterTo(linkedSetOf()) { it.id in selectedIds })
                }
                content()
            }
        }
    }
}

@Composable
private fun ActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    color: Color
) {
    val surfaceColors = LocalFintrackColors.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(surfaceColors.cardSurface)
            .border(1.dp, surfaceColors.border, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
    }
}
