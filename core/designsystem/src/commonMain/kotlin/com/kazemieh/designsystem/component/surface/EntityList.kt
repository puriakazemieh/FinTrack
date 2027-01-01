package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.FinTrackLeadingIcon
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackBodySmallText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.LeadingIconStyle
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.model.asString
import com.kazemieh.designsystem.picker.FinTrackIcons
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * 2.9 EntityList — management list with summary header + search + edit/delete rows
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EntityList(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = FintrackGreen,
    addLabel: String? = null,
    summary: List<EntitySummary>? = null,
    items: List<EntityItem>,
    onEditClick: (EntityItem) -> Unit,
    onDeleteClick: (EntityItem) -> Unit,
    onSetDefaultClick: ((EntityItem) -> Unit)? = null,
    onFilterClick: ((EntityItem) -> Unit)? = null,
    onItemClick: (EntityItem) -> Unit = {},
    onExpandClick: ((EntityItem) -> Unit)? = null,
    emptyHint: String? = null,
    showActions: Boolean = true,
    showAddFab: Boolean = true,
    isReorderMode: Boolean = false,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    indentSubCategories: Boolean = false,
    parentId: Long? = null,
    searchTrailing: (@Composable () -> Unit)? = null,
    itemGroups: List<EntityItemGroup>? = null,
    dockAddButton: Boolean = false,
    onReorder: (() -> Unit)? = null,
    onManage: (() -> Unit)? = null,
    initialSelectionId: Long? = null,
    onConfirmItem: ((EntityItem) -> Unit)? = null,
    selectable: (EntityItem) -> Boolean = { true },
    beforeSearch: (@Composable () -> Unit)? = null,
    afterSearch: (@Composable () -> Unit)? = null
) {
    var pendingId by remember(initialSelectionId) { mutableStateOf(initialSelectionId) }
    val pending = items.firstOrNull { it.id == pendingId && selectable(it) }
    var internalItems by remember(items, isReorderMode) { mutableStateOf(items) }

    Box(modifier = modifier.fillMaxSize()) {
        if (isReorderMode) {
            val lazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
            val state = rememberReorderableLazyListState(
                lazyListState = lazyListState,
                onMove = { from, to ->
                    val fromIdx = from.index
                    val toIdx = to.index
                    if (fromIdx >= 0 && toIdx >= 0 && fromIdx < internalItems.size && toIdx < internalItems.size) {
                        internalItems = internalItems.toMutableList().apply {
                            add(toIdx, removeAt(fromIdx))
                        }
                        onMove(fromIdx, toIdx)
                    }
                }
            )

            Column(modifier = Modifier.fillMaxSize()) {
                SummaryHeader(summary)
                beforeSearch?.invoke()
                if (showActions || showAddFab || query.isNotBlank()) SearchHeader(query, onQueryChange, title, searchTrailing)
                afterSearch?.invoke()

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    state = lazyListState,
                    contentPadding = PaddingValues(bottom = if (dockAddButton) 12.dp else 100.dp)
                ) {
                    items(internalItems, key = { it.id }) { item ->
                        ReorderableItem(state, key = item.id) { isDragging ->
                            EntityRow(
                                item = item,
                                mainColor = color,
                                showActions = false,
                                onEdit = {},
                                onDelete = {},
                                onSetDefault = null,
                                onClick = {},
                                isReorderMode = true,
                                onMoveUp = {
                                    val idx = internalItems.indexOf(item)
                                    if (idx > 0) {
                                        internalItems = internalItems.toMutableList().apply {
                                            add(idx - 1, removeAt(idx))
                                        }
                                        onMove(idx, idx - 1)
                                    }
                                },
                                onMoveDown = {
                                    val idx = internalItems.indexOf(item)
                                    if (idx < internalItems.size - 1) {
                                        internalItems = internalItems.toMutableList().apply {
                                            add(idx + 1, removeAt(idx))
                                        }
                                        onMove(idx, idx + 1)
                                    }
                                },
                                modifier = Modifier
                                    .padding(horizontal = LocalSpacing.current.pageInset, vertical = 5.dp)

                                    .draggableHandle()
                            )
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                SummaryHeader(summary)
                beforeSearch?.invoke()
                if (showActions || showAddFab || query.isNotBlank()) SearchHeader(query, onQueryChange, title, searchTrailing)
                afterSearch?.invoke()

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = if (dockAddButton) 12.dp else 100.dp)
                ) {
                    if (onReorder != null && items.isNotEmpty() && query.isBlank()) {
                        item {
                            Row(Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(Res.string.tools_group_favorites), Modifier.weight(1f),
                                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = LocalFintrackColors.current.text)
                                TextButton(onClick = onReorder) {
                                    Text(stringResource(Res.string.record_reorder), fontSize = 13.sp,
                                        color = LocalFintrackColors.current.accent)
                                }
                            }
                        }
                    }
                    val groups = itemGroups ?: listOf(EntityItemGroup(items = items))
                    if (groups.all { it.items.isEmpty() }) {
                        item {
                            // A large illustration can push the empty message below the fixed action.
                            BoxWithConstraints(
                                modifier = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val compact = maxHeight < 240.dp * LocalDensity.current.fontScale
                                if (compact) {
                                    FintrackBodyMediumText(
                                        text = stringResource(Res.string.msg_empty_list),
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                        textAlign = TextAlign.Center,
                                        color = LocalFintrackColors.current.text2
                                    )
                                } else {
                                    EmptyList(emptyHint, Modifier.padding(top = 40.dp))
                                }
                            }
                        }
                    } else {
                        groups.forEach { group ->
                            if (group.title != null && group.items.isNotEmpty()) {
                                stickyHeader { EntityGroupHeader(group.title) }
                            }
                            val grouped = (onReorder != null || onConfirmItem != null) &&
                                (!indentSubCategories || group.items.none { it.parentId != null })
                            itemsIndexed(group.items, key = if (onReorder != null) { _, row -> row.id } else null) { index, item ->
                                val top = if (index == 0) 22.dp else 0.dp
                                val bottom = if (index == group.items.lastIndex) 22.dp else 0.dp
                                AnimatedVisibility(
                                    visible = true,
                                    enter = expandVertically(tween(200)),
                                    exit = shrinkVertically(tween(200))
                                ) {
                                    EntityRow(
                                        item = item,
                                        mainColor = color,
                                        showActions = showActions,
                                        compactActions = onManage != null,
                                        onEdit = { onEditClick(item) },
                                        onDelete = { onDeleteClick(item) },
                                        onSetDefault = onSetDefaultClick?.let { callback -> { callback(item) } },
                                        onFilter = onFilterClick?.let { callback -> { callback(item) } },
                                        onClick = {
                                            if (onConfirmItem != null && selectable(item)) pendingId = item.id
                                            else onItemClick(item)
                                        },
                                        checked = if (onConfirmItem != null && selectable(item)) item.id == pending?.id else null,
                                        onExpand = onExpandClick?.let { callback -> { callback(item) } },
                                        isSubCategory = indentSubCategories && item.parentId != null,
                                        shape = if (grouped) RoundedCornerShape(top, top, bottom, bottom)
                                            else MaterialTheme.shapes.large,
                                        modifier = Modifier.padding(
                                            horizontal = LocalSpacing.current.pageInset,
                                            vertical = if (grouped) 0.dp else 5.dp
                                        )
                                    )
                                }
                            }
                        }
                        if (onReorder != null && query.isBlank()) {
                            item {
                                val palette = LocalFintrackColors.current
                                val inset = LocalSpacing.current.pageInset
                                Text(stringResource(Res.string.label_management),
                                    Modifier.padding(horizontal = inset, vertical = 16.dp),
                                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.text)
                                FintrackCard(Modifier.fillMaxWidth().padding(horizontal = inset), padding = if (onManage != null) 14.dp else 10.dp, onClick = onManage ?: onReorder) {
                                    Row(Modifier.fillMaxWidth().heightIn(min = 42.dp),
                                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Box(Modifier.size(42.dp).background(palette.accentSoft, RoundedCornerShape(17.dp)),
                                            contentAlignment = Alignment.Center) {
                                            Icon(if (onManage != null) DesignIcons.Settings2 else DesignIcons.GripVertical, null, Modifier.size(21.dp), tint = palette.accent)
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(stringResource(Res.string.record_manage), fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold, color = palette.text)
                                            Text(title, fontSize = 12.sp, color = palette.text2)
                                        }
                                        Icon(DesignIcons.ChevronRight, null, tint = palette.text2)
                                    }
                                }
                            }
                        }
                    }
                }
                if (onConfirmItem != null) {
                    PickerActions(addLabel ?: title, onAddClick, pending != null) {
                        pending?.let(onConfirmItem)
                    }
                } else if (dockAddButton && showAddFab) {
                    ListAddButton(
                        label = addLabel ?: stringResource(Res.string.label_add_specific_new_entity, title),
                        onClick = onAddClick
                    )
                }
            }
        }

        if (!isReorderMode && showAddFab && !dockAddButton && onConfirmItem == null) {
            Fab(
                label = addLabel ?: stringResource(Res.string.label_add_specific_new_entity, title.split(" ").first()),
                icon = rememberVectorPainter(DesignIcons.Plus),
                onClick = onAddClick,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            )
        }
    }
}

@Composable
fun SummaryHeader(summary: List<EntitySummary>?) {
    val surfaceColors = LocalFintrackColors.current
    if (summary.isNullOrEmpty()) return
    val main = summary.first()
    FinancialSummaryCard(
        title = main.label.asString(),
        value = localizedDigits(main.value),
        unit = main.unit,
        titleIcon = { main.symbol?.let { Icon(it, null, Modifier.size(20.dp), tint = surfaceColors.onBalance) } },
        modifier = Modifier.padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp)
    ) {
        summary.drop(1).forEach { item ->
            FintrackBodyMediumText(
                text = listOfNotNull(item.label.asString(), localizedDigits(item.value), item.unit).joinToString(" "),
                color = surfaceColors.onBalance
            )
        }
    }
}

@Composable
private fun SearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    title: String,
    trailing: (@Composable () -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = LocalSpacing.current.pageInset, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(Res.string.hint_search_in, title),
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
private fun EntityGroupHeader(title: String) {
    val surfaceColors = LocalFintrackColors.current
    FintrackBodyLargeText(
        text = title,
        fontWeight = FontWeight.Bold,
        color = surfaceColors.text,
        modifier = Modifier.stickyHeaderSurface().padding(horizontal = LocalSpacing.current.pageInset, vertical = 9.dp)
    )
}

@Composable
fun EntityRow(
    item: EntityItem,
    mainColor: Color,
    showActions: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSetDefault: (() -> Unit)? = null,
    onFilter: (() -> Unit)? = null,
    onClick: () -> Unit,
    onExpand: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isReorderMode: Boolean = false,
    isSubCategory: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    checked: Boolean? = null,
    compactActions: Boolean = false,
    shape: Shape = MaterialTheme.shapes.large
) {
    val surfaceColors = LocalFintrackColors.current
    val color = item.color ?: mainColor
    val endAmount = !item.showBadgeBackground && !isReorderMode &&
        androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.15f
    var actionsExpanded by remember(item.id) { mutableStateOf(false) }
    FintrackCard(
        modifier = modifier
            .padding(start = if (isSubCategory) 24.dp else 0.dp)
            .then(if (checked != null) Modifier.semantics { selected = checked } else Modifier)
            .then(if (compactActions && showActions) Modifier.combinedClickable(
                onClick = onClick,
                onLongClickLabel = stringResource(Res.string.entity_actions, item.name),
                onLongClick = { actionsExpanded = true }
            ) else Modifier.clickable(enabled = !isReorderMode, onClick = onClick)),
        shape = shape,
        tone = CardTone.Default,
        padding = if (compactActions) 0.dp else 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().then(if (compactActions)
                Modifier.padding(horizontal = 14.dp, vertical = 3.dp).heightIn(min = 62.dp) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isReorderMode) {
                Icon(
                    imageVector = DesignIcons.GripVertical,
                    contentDescription = null,
                    tint = surfaceColors.text3,
                    modifier = Modifier.size(20.dp)
                )
            }

            val tone = item.tone ?: if (checked != null) ToolTone.Default else null
            if (tone != null) {
                val (ink, background) = tone.iconColors()
                Box(Modifier.size(42.dp).background(background, RoundedCornerShape(17.dp)),
                    contentAlignment = Alignment.Center) {
                    if (checked == true) Icon(DesignIcons.Check, null, Modifier.size(21.dp), tint = ink)
                    else if (item.symbol != null) Icon(item.symbol, null, Modifier.size(21.dp), tint = ink)
                    else {
                        val icon = FinTrackIcons.findIcon(item.iconId)
                        Icon(painterResource(icon.resource), null, Modifier.size(21.dp),
                            tint = if (icon.isTintable) ink else Color.Unspecified)
                    }
                }
            } else {
                FinTrackLeadingIcon(colorId = item.colorId, iconId = item.iconId, style = LeadingIconStyle.Badge,
                    size = 42.dp, iconSize = 21.dp, corner = 17.dp)
            }

            if (item.isExpandable && onExpand != null && !isReorderMode) {
                ActionIcon(
                    icon = if (item.isExpanded) DesignIcons.ChevronUp else DesignIcons.ChevronDown,
                    onClick = onExpand,
                    color = surfaceColors.text2
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FintrackTitleSmallText(
                        text = item.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = surfaceColors.text,
                        maxLines = 1
                    )
                    if (item.isDefault && !compactActions) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            FintrackLabelSmallText(
                                text = stringResource(Res.string.label_default),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (!endAmount) item.badge?.let {
                    Box(
                        modifier = Modifier
                            .then(
                                if (item.showBadgeBackground) Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                else Modifier
                            )
                            .then(
                                if (onExpand != null) Modifier.clickable(onClick = onExpand)
                                else Modifier
                            )
                    ) {
                        FintrackTitleSmallText(
                            text = it,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                    }
                }
                item.sub?.let {
                    FintrackBodySmallText(
                        text = it,
                        color = surfaceColors.text3,
                        maxLines = 1
                    )
                }
                item.sub2?.let {
                    FintrackBodySmallText(
                        text = it,
                        color = color,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            if (endAmount && item.badge != null) {
                Text(item.badge, Modifier.widthIn(max = 142.dp), fontSize = 15.sp,
                    fontWeight = FontWeight.Bold, color = item.color ?: surfaceColors.text)
            }
            if (checked != null) {
                Icon(DesignIcons.ChevronRight, null, Modifier.size(18.dp), tint = surfaceColors.text2)
            }
            item.trailingContent?.let { it() }

            if (isReorderMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ActionIcon(
                        icon = DesignIcons.ChevronUp,
                        onClick = onMoveUp,
                        color = surfaceColors.text2
                    )
                    ActionIcon(
                        icon = DesignIcons.ChevronDown,
                        onClick = onMoveDown,
                        color = surfaceColors.text2
                    )
                }
            } else if (showActions && !compactActions) {
                Box {
                    IconButton(onClick = { actionsExpanded = true }) {
                        Icon(DesignIcons.EllipsisVertical,
                            contentDescription = stringResource(Res.string.entity_actions, item.name),
                            tint = surfaceColors.text2)
                    }
                }
            }
        }
    }
    if (actionsExpanded) {
        EntityActionsBottomSheet(item.name, item.isDefault,
            onDismiss = { actionsExpanded = false }, onEdit = onEdit, onDelete = onDelete,
            onSetDefault = onSetDefault, onFilter = onFilter)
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

data class EntitySummary(
    val label: UiText,
    val value: String,
    val unit: String? = null,
    val color: Color? = null,
    val symbol: ImageVector? = null
)

data class EntityItem(
    val id: Long,
    val name: String,
    val sub: String? = null,
    val sub2: String? = null,
    val badge: String? = null,
    val iconId: Int? = null,
    val colorId: Int? = null,
    val color: Color? = null,
    val parentId: Long? = null,
    val isExpandable: Boolean = false,
    val isExpanded: Boolean = false,
    val isDefault: Boolean = false,
    val showBadgeBackground: Boolean = true,
    val tone: ToolTone? = null,
    val symbol: ImageVector? = null,
    val trailingContent: (@Composable () -> Unit)? = null
)

data class EntityItemGroup(
    val title: String? = null,
    val items: List<EntityItem>
)
