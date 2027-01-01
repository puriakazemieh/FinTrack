package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.progressSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun WidgetRecord(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: ToolTone = ToolTone.Default,
    value: String? = null,
    valueColor: Color = LocalFintrackColors.current.text,
    progress: Float? = null,
    trailingChevron: Boolean = false,
    iconResource: DrawableResource? = null,
    checked: Boolean = false,
    onToggle: (() -> Unit)? = null
) {
    val colors = LocalFintrackColors.current
    val (ink, fill) = tone.iconColors()
    Column(modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val action = if (onToggle == null) Modifier else Modifier.size(48.dp)
                .semantics { contentDescription = title }
                .toggleable(checked, role = Role.Checkbox) { onToggle() }
            Box(action, contentAlignment = Alignment.Center) {
                Box(Modifier.size(42.dp).background(fill, RoundedCornerShape(17.dp)),
                    contentAlignment = Alignment.Center) {
                    if (iconResource == null) {
                        Icon(icon, null, Modifier.size(21.dp), tint = ink)
                    } else {
                        Icon(painterResource(iconResource), null, Modifier.size(21.dp), tint = ink)
                    }
                }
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
                Text(value, Modifier.widthIn(max = 128.dp), fontSize = 15.sp,
                    fontWeight = FontWeight.Bold, color = valueColor)
            }
            if (trailingChevron) {
                Icon(DesignIcons.ChevronRight, null, Modifier.size(18.dp), tint = colors.text2)
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(8.dp))
            WidgetProgress(progress, thickness = 7.dp)
        }
    }
}

@Composable
fun WidgetProgress(
    progress: Float,
    color: Color = LocalFintrackColors.current.accent,
    thickness: Dp = 5.dp
) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(thickness).progressSemantics(fraction)
        .clip(CircleShape).background(LocalFintrackColors.current.divider)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(color, CircleShape))
    }
}

@Composable
fun WidgetSummary(label: String, value: String, color: Color = LocalFintrackColors.current.text) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = LocalFintrackColors.current.text2, fontSize = 14.sp)
        Text(value, Modifier.widthIn(max = 160.dp), color = color,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun widgetAmount(amount: Long, currencyCode: String): String {
    if (LocalHideBalance.current) return "••••••"
    val currency = Currency.valueOf(currencyCode)
    val value = localizedDigits(MoneyFormatter.format(amount, currency, currency.code != LocalCurrency.current.code))
    return if (amount < 0) value.withLRM() else value
}
