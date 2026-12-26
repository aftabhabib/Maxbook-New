package com.nexbook.business.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.ThemeMode

@Immutable
data class NexbookSemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroAccent: Color,
    val headerBg: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val floatingNavBg: Color,
    val tableHeaderBg: Color,
    val cardBorder: Color,
    val chartIncome: Color,
    val chartExpense: Color,
    val surfaceSubtle: Color
)

private val LightSemantic = NexbookSemanticColors(
    success = SuccessGreen,
    successContainer = SuccessContainerLight,
    onSuccessContainer = OnSuccessContainerLight,
    warning = WarningAmber,
    warningContainer = WarningContainerLight,
    onWarningContainer = OnWarningContainerLight,
    error = ErrorCrimson,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    info = InfoSlate,
    infoContainer = InfoContainerLight,
    onInfoContainer = OnInfoContainerLight,
    heroStart = DarkMaroon,
    heroMid = DeepMaroon,
    heroEnd = CrimsonAccent,
    heroAccent = BrandRed,
    headerBg = ObsidianHeader.copy(alpha = 0.94f),
    glassSurface = PureWhite.copy(alpha = 0.13f),
    glassBorder = PureWhite.copy(alpha = 0.24f),
    floatingNavBg = PureWhite.copy(alpha = 0.96f),
    tableHeaderBg = DeepMaroon,
    cardBorder = OutlineToken,
    chartIncome = SuccessGreen,
    chartExpense = BrandRed,
    surfaceSubtle = SubtleSurface
)

private val DarkSemantic = NexbookSemanticColors(
    success = Color(0xFF4ADE80),
    successContainer = SuccessContainerDark,
    onSuccessContainer = OnSuccessContainerDark,
    warning = WarmOrange,
    warningContainer = WarningContainerDark,
    onWarningContainer = OnWarningContainerDark,
    error = DarkPrimary,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    info = Color(0xFF60A5FA),
    infoContainer = InfoContainerDark,
    onInfoContainer = OnInfoContainerDark,
    heroStart = Color(0xFF1D0609),
    heroMid = Color(0xFF4A0A12),
    heroEnd = Color(0xFF8C101C),
    heroAccent = DarkPrimary,
    headerBg = Color(0xFF140709).copy(alpha = 0.90f),
    glassSurface = PureWhite.copy(alpha = 0.10f),
    glassBorder = PureWhite.copy(alpha = 0.20f),
    floatingNavBg = DarkSurface.copy(alpha = 0.95f),
    tableHeaderBg = Color(0xFF3B1218),
    cardBorder = DarkOutline,
    chartIncome = Color(0xFF4ADE80),
    chartExpense = DarkPrimary,
    surfaceSubtle = DarkSurfaceVariant
)

val LocalNexbookColors = staticCompositionLocalOf { LightSemantic }

private val NexbookLightColorScheme = lightColorScheme(
    primary = BrandRed,
    onPrimary = PureWhite,
    primaryContainer = PaleRose,
    onPrimaryContainer = DeepMaroon,
    secondary = BrandOrange,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFFFF0DB),
    onSecondaryContainer = Color(0xFF5C2C00),
    tertiary = DeepMaroon,
    onTertiary = PureWhite,
    background = SoftWarmWhite,
    onBackground = DarkText,
    surface = PureWhite,
    onSurface = DarkText,
    surfaceVariant = SubtleSurface,
    onSurfaceVariant = MutedText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SoftWarmWhite,
    surfaceContainer = SubtleSurface,
    surfaceContainerHigh = Color(0xFFEDE6E8),
    surfaceContainerHighest = Color(0xFFE6DDE0),
    outline = OutlineToken,
    outlineVariant = Color(0xFFEDE6E8),
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val NexbookDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFF4E171D),
    onPrimaryContainer = Color(0xFFFFDADF),
    secondary = WarmOrange,
    onSecondary = Color(0xFF3D1C00),
    secondaryContainer = Color(0xFF4A2B0A),
    onSecondaryContainer = Color(0xFFFFE4BE),
    tertiary = BrightRed,
    onTertiary = PureWhite,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF422C30),
    outline = DarkOutline,
    outlineVariant = DarkSurfaceHigh,
    error = Color(0xFFF87171),
    onError = DarkMaroon,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val NexbookShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

object NexbookDimens {
    val ScreenPadding = 16.dp
    val CardPadding = 14.dp
    val SectionSpacing = 14.dp
    val MinTouchTarget = 48.dp
}

@Composable
fun NexbookTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (isDark) NexbookDarkColorScheme else NexbookLightColorScheme
    val semantic = if (isDark) DarkSemantic else LightSemantic

    CompositionLocalProvider(LocalNexbookColors provides semantic) {
        MaterialTheme(
            colorScheme = colors,
            typography = NexbookTypography,
            shapes = NexbookShapes,
            content = content
        )
    }
}
