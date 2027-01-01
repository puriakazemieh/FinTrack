package com.kazemieh.sms_reader.ui

import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.localizedInteger
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.sms_banner_text
import fintrack.core.designsystem.generated.resources.sms_sheet_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun SmsBanner(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick).heightIn(min = 50.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val tint = MaterialTheme.colorScheme.onPrimaryContainer
        Icon(DesignIcons.MessageSquareText, null, tint = tint)
        FintrackLabelSmallText(
            text = if (count > 0) stringResource(Res.string.sms_banner_text, localizedInteger(count))
                else stringResource(Res.string.sms_sheet_title),
            modifier = Modifier.weight(1f), color = tint, fontSize = 13.sp, fontWeight = FontWeight.Bold
        )
        Icon(DesignIcons.ChevronRight, null, Modifier.size(20.dp), tint = tint)
    }
}
