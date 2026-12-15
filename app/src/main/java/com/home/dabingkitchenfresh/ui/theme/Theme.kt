package com.home.dabingkitchenfresh.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 樱花暖厨语义扩展色板
 * 为今日厨房、冰箱保鲜、高亮开火按钮与小米 18 Pro OLED 护眼暗色提供统一色彩规范
 */
@Immutable
data class KitchenSemanticColors(
    val isDark: Boolean,
    val warmOrange: Color,
    val flameStart: Color,
    val flameEnd: Color,
    val freshGreen: Color,
    val sakuraPink: Color,
    val coralRed: Color,
    val amberWarning: Color,
    val tealAccent: Color,
    val indigoAccent: Color,
    val purpleAccent: Color,
    val groupedBackground: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val subtleFill: Color,
    val secondaryText: Color
)

private val LightKitchenSemanticColors = KitchenSemanticColors(
    isDark = false,
    warmOrange = Color(0xFFFF7A21),
    flameStart = Color(0xFFFF8F1F),
    flameEnd = Color(0xFFF24C2E),
    freshGreen = Color(0xFF24A45B),
    sakuraPink = Color(0xFFE86997),
    coralRed = Color(0xFFE5444E),
    amberWarning = Color(0xFFE89117),
    tealAccent = Color(0xFF199B9B),
    indigoAccent = Color(0xFF5A5CE6),
    purpleAccent = Color(0xFF8C4DE8),
    groupedBackground = Color(0xFFF8F4F0),
    cardSurface = Color(0xFFFFFFFF),
    cardBorder = Color(0x142A1E17),
    subtleFill = Color(0xFFF0EAE4),
    secondaryText = Color(0xFF6B6560)
)

private val DarkKitchenSemanticColors = KitchenSemanticColors(
    isDark = true,
    warmOrange = Color(0xFFFF8D3B),
    flameStart = Color(0xFFFF962B),
    flameEnd = Color(0xFFF55538),
    freshGreen = Color(0xFF34C771),
    sakuraPink = Color(0xFFFF82B0),
    coralRed = Color(0xFFFF5E68),
    amberWarning = Color(0xFFFFAD3B),
    tealAccent = Color(0xFF32C2C2),
    indigoAccent = Color(0xFF7D80FF),
    purpleAccent = Color(0xFFAB7BFF),
    groupedBackground = Color(0xFF0B0B0E),
    cardSurface = Color(0xFF17171C),
    cardBorder = Color(0x1FFFFFFF),
    subtleFill = Color(0xFF24242C),
    secondaryText = Color(0xFFA2A2AE)
)

val LocalKitchenColors = staticCompositionLocalOf { LightKitchenSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFEA672C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5D6),
    onPrimaryContainer = Color(0xFF471802),
    secondary = Color(0xFF24A45B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F5E3),
    onSecondaryContainer = Color(0xFF06361A),
    tertiary = Color(0xFFE86997),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0EC),
    onTertiaryContainer = Color(0xFF4B0C26),
    error = Color(0xFFE5444E),
    onError = Color.White,
    errorContainer = Color(0xFFFFE2E4),
    onErrorContainer = Color(0xFF52080E),
    background = Color(0xFFF8F4F0),
    onBackground = Color(0xFF1E1A18),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1E1A18),
    surfaceVariant = Color(0xFFF0EAE4),
    onSurfaceVariant = Color(0xFF6B6560),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF6F2),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF3ECE6),
    surfaceContainerHighest = Color(0xFFEAE2DA),
    outline = Color(0xFFD6CDC6),
    outlineVariant = Color(0xFFE8E0D9)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF8D3B),
    onPrimary = Color(0xFF2B1000),
    primaryContainer = Color(0xFF4B2108),
    onPrimaryContainer = Color(0xFFFFDEC8),
    secondary = Color(0xFF34C771),
    onSecondary = Color(0xFF002610),
    secondaryContainer = Color(0xFF0F3B22),
    onSecondaryContainer = Color(0xFFBDF5D3),
    tertiary = Color(0xFFFF82B0),
    onTertiary = Color(0xFF3A061C),
    tertiaryContainer = Color(0xFF4F132E),
    onTertiaryContainer = Color(0xFFFFD8E6),
    error = Color(0xFFFF5E68),
    onError = Color(0xFF3B0308),
    errorContainer = Color(0xFF4D1016),
    onErrorContainer = Color(0xFFFFD9DC),
    background = Color(0xFF0B0B0E),
    onBackground = Color(0xFFF4F2F0),
    surface = Color(0xFF17171C),
    onSurface = Color(0xFFF4F2F0),
    surfaceVariant = Color(0xFF24242C),
    onSurfaceVariant = Color(0xFFA2A2AE),
    surfaceContainerLowest = Color(0xFF0B0B0E),
    surfaceContainerLow = Color(0xFF121216),
    surfaceContainer = Color(0xFF17171C),
    surfaceContainerHigh = Color(0xFF202028),
    surfaceContainerHighest = Color(0xFF2A2A34),
    outline = Color(0xFF3C3C48),
    outlineVariant = Color(0xFF282832)
)

private val KitchenTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val KitchenShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * 快捷访问当前主题的语义扩展色
 */
object KitchenTheme {
    val colors: KitchenSemanticColors
        @Composable
        get() = LocalKitchenColors.current
}

/**
 * 「大饼鲜厨记」樱花暖厨 Material 3 主题入口
 * @param appearanceMode "system" / "light" / "dark"
 */
@Composable
fun KitchenFreshTheme(
    appearanceMode: String = "system",
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (appearanceMode.lowercase()) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (useDarkTheme) DarkKitchenSemanticColors else LightKitchenSemanticColors

    CompositionLocalProvider(LocalKitchenColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KitchenTypography,
            shapes = KitchenShapes,
            content = content
        )
    }
}
