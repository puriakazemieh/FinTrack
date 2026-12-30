package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter

@Composable
fun WidgetRecord(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: ToolTone = ToolTone.Default,
    value: String? = null,
    valueColor: Color = LocalFintrackColors.current.text,
    progress: Float? = null
) {
    val colors = LocalFintrackColors.current
    val (ink, fill) = tone.iconColors()
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(42.dp).background(fill, RoundedCornerShape(17.dp)),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(21.dp), tint = ink)
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, color = colors.text2, fontSize = 12.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                }
            }
            if (value != null) {
                Text(value, Modifier.widthIn(max = 128.dp), fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, color = valueColor)
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(colors.divider)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f))
                    .background(colors.accent, CircleShape))
            }
        }
    }
}

@Composable
fun widgetAmount(amount: Long, currencyCode: String): String {
    if (LocalHideBalance.current) return "••••••"
    val currency = Currency.valueOf(currencyCode)
    return localizedDigits(MoneyFormatter.format(amount, currency, currency.code != LocalCurrency.current.code))
}
