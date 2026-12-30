package com.kazemieh.sms_reader.ui

import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import com.kazemieh.designsystem.component.localizedInteger
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.WidgetCard
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.sms_banner_desc
import fintrack.core.designsystem.generated.resources.sms_banner_text
import fintrack.core.designsystem.generated.resources.sms_sheet_sub
import org.jetbrains.compose.resources.stringResource

@Composable
fun SmsBanner(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return

    Row(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val tint = MaterialTheme.colorScheme.onPrimaryContainer
        Icon(Icons.Default.Sms, null, tint = tint)
        FintrackLabelSmallText(
            text = stringResource(Res.string.sms_banner_text, localizedInteger(count)),
            modifier = Modifier.weight(1f), color = tint, fontSize = 14.sp
        )
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = tint)
    }
}
