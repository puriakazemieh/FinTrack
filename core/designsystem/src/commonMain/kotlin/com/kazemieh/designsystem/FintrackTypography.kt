package com.kazemieh.designsystem


import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.vazirmatn_regular
import fintrack.core.designsystem.generated.resources.vazirmatn_medium
import fintrack.core.designsystem.generated.resources.vazirmatn_semibold
import fintrack.core.designsystem.generated.resources.vazirmatn_bold
import fintrack.core.designsystem.generated.resources.vazirmatn_extrabold
import fintrack.core.designsystem.generated.resources.shabnam_regular
import fintrack.core.designsystem.generated.resources.shabnam_medium
import fintrack.core.designsystem.generated.resources.shabnam_bold
import fintrack.core.designsystem.generated.resources.sahel_regular
import fintrack.core.designsystem.generated.resources.sahel_semibold
import fintrack.core.designsystem.generated.resources.sahel_bold
import org.jetbrains.compose.resources.Font


@Composable
fun vazirmatnFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.vazirmatn_regular, FontWeight.W400),
        Font(Res.font.vazirmatn_medium, FontWeight.W500),
        Font(Res.font.vazirmatn_semibold, FontWeight.W600),
        Font(Res.font.vazirmatn_bold, FontWeight.W700),
        Font(Res.font.vazirmatn_extrabold, FontWeight.W800)
    )
}


@Composable
fun shabnamFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.shabnam_regular, FontWeight.W400),
        Font(Res.font.shabnam_medium, FontWeight.W500),
        Font(Res.font.shabnam_medium, FontWeight.W600), // shabnam doesn't have semibold, use medium
        Font(Res.font.shabnam_bold, FontWeight.W700),
        Font(Res.font.shabnam_bold, FontWeight.W800)
    )
}

@Composable
fun sahelFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.sahel_regular, FontWeight.W400),
        Font(Res.font.sahel_regular, FontWeight.W500), // sahel doesn't have medium, use regular
        Font(Res.font.sahel_semibold, FontWeight.W600),
        Font(Res.font.sahel_bold, FontWeight.W700),
        Font(Res.font.sahel_bold, FontWeight.W800)
    )
}

@Composable
fun currentFontFamily(): FontFamily {
    return when (LocalTextFont.current) {
        TextFont.VAZIRMATN -> vazirmatnFontFamily()
        TextFont.SHABNAM -> shabnamFontFamily()
        TextFont.SAHEL -> sahelFontFamily()
    }
}

@Composable
fun fintrackTypography(): Typography {
    val family = currentFontFamily()
    
    return Typography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W700,
            fontSize = 32.sp,
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W700,
            fontSize = 22.sp,
            letterSpacing = (-0.2).sp // 20 * -0.01
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W700,
            fontSize = 18.sp,
            letterSpacing = (-0.18).sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W700,
            fontSize = 17.sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W600,
            fontSize = 15.sp
        ),
        titleSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.W600, fontSize = 15.sp),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W500,
            fontSize = 16.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W500,
            fontSize = 14.sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W500,
            fontSize = 13.sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W400,
            fontSize = 14.sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W700,
            fontSize = 13.sp
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.W500,
            fontSize = 12.sp
        )
    )
}