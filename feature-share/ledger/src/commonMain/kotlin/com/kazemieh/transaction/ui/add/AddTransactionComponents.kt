package com.kazemieh.transaction.ui.add

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Message
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.SmsDraft
import com.kazemieh.common.model.TransactionType
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.model.bankForSms
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.SectionContainer
import com.kazemieh.designsystem.component.surface.AddChip
import com.kazemieh.designsystem.component.surface.RemovableChip
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.type_expense
import fintrack.core.designsystem.generated.resources.type_income
import fintrack.core.designsystem.generated.resources.type_transfer
import fintrack.core.designsystem.generated.resources.sms_ref_label
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun SmsReferenceBanner(
    draft: SmsDraft,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    val bank = bankForSms(draft.bankName)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, FintrackBlue, RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(bank.logo),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    FintrackLabelSmallText(
                        text = stringResource(Res.string.sms_ref_label, stringResource(bank.title)),
                        color = FintrackBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            FintrackLabelSmallText(
                text = draft.body,
                color = surfaceColors.text
            )
        }
    }
}

@Composable
fun FintrackSegmentedSelector(
    selectedType: TransactionType,
    onTypeSelected: (TransactionType) -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    val types = listOf(
        TransactionType.EXPENSE to stringResource(Res.string.type_expense),
        TransactionType.INCOME to stringResource(Res.string.type_income),
        TransactionType.TRANSFER to stringResource(Res.string.type_transfer)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(surfaceColors.divider, RoundedCornerShape(16.dp))
            .border(1.dp, surfaceColors.border, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        types.forEach { (type, label) ->
            val active = type == selectedType
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (active) surfaceColors.action else Color.Transparent)
                    .selectable(selected = active, role = Role.Tab, onClick = { onTypeSelected(type) })
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                FintrackBodyMediumText(
                    text = label,
                    color = if (active) surfaceColors.onAction else surfaceColors.text2
                )
            }
        }
    }
}
