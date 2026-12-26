package com.prankscreenfx.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BrandColors {
    val DeepBlack = Color(0xFF07060C)
    val DarkPurple = Color(0xFF120C1F)
    val SurfaceCard = Color(0xFF191229)
    val SurfaceBorder = Color(0xFF2B2044)
    val PrimaryPurple = Color(0xFF7C3AED)
    val ElectricBlue = Color(0xFF3B82F6)
    val FireOrange = Color(0xFFF97316)
    val TextPrimary = Color(0xFFF5F3FF)
    val TextMuted = Color(0xFFA8A0C4)
    val SuccessGreen = Color(0xFF22C55E)
    val ErrorRed = Color(0xFFEF4444)
}

private val PrankDarkColorScheme = darkColorScheme(
    primary = BrandColors.PrimaryPurple,
    onPrimary = Color.White,
    secondary = BrandColors.ElectricBlue,
    onSecondary = Color.White,
    tertiary = BrandColors.FireOrange,
    onTertiary = Color.White,
    background = BrandColors.DeepBlack,
    onBackground = BrandColors.TextPrimary,
    surface = BrandColors.DarkPurple,
    onSurface = BrandColors.TextPrimary,
    surfaceVariant = BrandColors.SurfaceCard,
    onSurfaceVariant = BrandColors.TextMuted,
    outline = BrandColors.SurfaceBorder,
    error = BrandColors.ErrorRed,
    onError = Color.White
)

private val PrankTypography = Typography(
    displaySmall = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.TextPrimary),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.TextPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, color = BrandColors.TextPrimary),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = BrandColors.TextMuted, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = BrandColors.TextMuted)
)

@Composable
fun PrankScreenFXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PrankDarkColorScheme,
        typography = PrankTypography,
        content = content
    )
}
