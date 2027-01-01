package com.kazemieh.transaction.ui.detail

import com.kazemieh.common.isReceiptVideo
import com.kazemieh.designsystem.component.picker.VideoAttachment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.ImageStorage
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.designsystem.picker.FinTrackPickerColors
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailBottomSheet(
    transactionWithRelations: TransactionWithRelations,
    onEdit: (TransactionWithRelations) -> Unit,
    onDelete: (TransactionWithRelations) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalFintrackColors.current
    val tx = transactionWithRelations.transaction
    val unit = com.kazemieh.money.Currency.valueOf(tx.currencyCode).symbol
    val type = stringResource(when (tx.type) {
        TransactionType.EXPENSE -> Res.string.type_expense
        TransactionType.INCOME -> Res.string.type_income
        TransactionType.TRANSFER -> Res.string.type_transfer
        TransactionType.ALL -> Res.string.transaction
    })
    val colors = FinTrackPickerColors.rainbow()
    ModalBottomSheet(
        scrimColor = palette.bg0,
        shape = androidx.compose.ui.graphics.RectangleShape,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.bg0,
        dragHandle = null
    ) {
        AddFrame(
            title = stringResource(Res.string.receipt_title),
            onClose = onDismiss,
            showHero = false,
            backInsteadOfClose = true,
            primaryLabel = stringResource(Res.string.a11y_close),
            onPrimaryClick = onDismiss,
            trailingContent = {
                RecordActionsMenu(
                    name = stringResource(Res.string.receipt_title),
                    onEdit = { onEdit(transactionWithRelations) },
                    onDelete = { onDelete(transactionWithRelations) },
                    editLabel = stringResource(Res.string.btn_edit_transaction),
                    deleteLabel = stringResource(Res.string.btn_delete_transaction)
                )
            }
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier.size(78.dp).background(palette.balanceSurface, RoundedCornerShape(30.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(DesignIcons.Check, null, Modifier.size(40.dp), tint = palette.highlight)
                        }
                        FintrackTitleMediumText(stringResource(Res.string.receipt_recorded, type),
                            fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        FintrackBodyMediumText(unit, color = palette.text2)
                        FintrackDisplayLargeText(
                            if (LocalHideBalance.current) "••••••" else tx.amount.toPersianPrice(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 37.sp, fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                item {
                    FintrackCard(Modifier.fillMaxWidth(), padding = 16.dp, onClick = { onEdit(transactionWithRelations) }) {
                        Column {
                            tx.description?.takeIf { it.isNotBlank() }?.let {
                                ReceiptRow(stringResource(Res.string.review_expense_description), it, description = true)
                            }
                            ReceiptRow(stringResource(Res.string.entry_source), transactionWithRelations.source.name)
                            transactionWithRelations.sourceEnd?.takeIf { tx.type == TransactionType.TRANSFER }?.let {
                                ReceiptRow(stringResource(Res.string.label_to), it.name)
                            }
                            if (tx.type == TransactionType.TRANSFER && tx.amountTransfer > 0 && !LocalHideBalance.current) {
                                ReceiptRow(stringResource(Res.string.entry_fee),
                                    stringResource(Res.string.label_amount_with_unit, tx.amountTransfer.toPersianPrice(), unit))
                            }
                            ReceiptRow(stringResource(Res.string.review_expense_category), transactionWithRelations.category.name)
                            ReceiptRow(stringResource(Res.string.label_time), listOf(
                                formatCalendarDate(tx.timeStamp, LocalCalendarSystem.current),
                                com.kazemieh.common.util.DateUtils.formatTime(tx.timeStamp)
                            ).joinToString(" · "))
                        }
                    }
                }
                item {
                    Button(
                        onClick = { onEdit(transactionWithRelations) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        FintrackTitleMediumText(stringResource(Res.string.btn_edit_transaction),
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                if (transactionWithRelations.tags.isNotEmpty()) {
                    item { DetailTagsSection(transactionWithRelations.tags, colors) }
                }
                if (transactionWithRelations.persons.isNotEmpty()) {
                    item { DetailPersonsSection(transactionWithRelations.persons) }
                }
                tx.photoPath?.let { path -> item { DetailPhotoSection(path) } }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, description: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintrackBodyMediumText(label, color = LocalFintrackColors.current.text2)
        if (description) {
            ContentText(
                value, Modifier.weight(1f),
                color = LocalFintrackColors.current.text,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            )
        } else {
            FintrackBodyMediumText(value, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp),
            tint = LocalFintrackColors.current.text2)
    }
}

@Composable
private fun DetailTagsSection(tags: List<com.kazemieh.common.model.Tag>, colors: List<com.kazemieh.designsystem.picker.PickableColor>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackLabelMediumText(text = stringResource(Res.string.tags), color = LocalFintrackColors.current.text3)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tags.forEach { tag ->
                val color = colors.firstOrNull { it.id == tag.colorId }?.color ?: FintrackBlue
                Chip(color = color, onClick = {}) {
                    FintrackLabelSmallText(text = "#${tag.name}", color = color)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailPersonsSection(persons: List<com.kazemieh.common.model.Person>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackLabelMediumText(text = stringResource(Res.string.persons), color = LocalFintrackColors.current.text3)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            persons.forEach { person ->
                Chip(color = FintrackGreen, onClick = {}) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(12.dp), tint = FintrackGreen)
                        Spacer(Modifier.width(4.dp))
                        FintrackLabelSmallText(text = person.name, color = FintrackGreen)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailPhotoSection(path: String) {
    val imageStorage = koinInject<ImageStorage>()
    var attachment by remember(path) { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(path) { attachment = imageStorage.loadImage(path) }
    val bytes = attachment ?: return
    if (bytes.isReceiptVideo()) {
        VideoAttachment(bytes, null)
        return
    }
    val bitmap = remember(bytes) { runCatching { bytes.decodeToImageBitmap() }.getOrNull() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FintrackLabelMediumText(text = stringResource(Res.string.label_attachment), color = LocalFintrackColors.current.text3)
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16/9f)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
        }
    }
}
