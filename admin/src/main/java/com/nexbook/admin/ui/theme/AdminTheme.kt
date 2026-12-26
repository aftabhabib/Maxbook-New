package com.nexbook.admin.ui.theme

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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexbook.admin.R
import com.nexbook.admin.domain.AdminThemeMode

val PlusJakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val AdminTypography = Typography(
    headlineMedium = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp)
)

// Official MAXBOOK Brand Tokens (Red, White, Charcoal Black & Complementary Neutrals)
val NexbookRed = Color(0xFFD91E2A)
val NexbookRedBright = Color(0xFFFF525D)
val NexbookDeepMaroon = Color(0xFF5A0C14)
val NexbookCharcoal = Color(0xFF14090B)
val NexbookAmber = Color(0xFFF48116)

@Immutable
data class AdminSemanticColors(
    val heroStart: Color,
    val heroEnd: Color,
    val crimsonAccent: Color,
    val cardBorder: Color,
    val liteColor: Color,
    val proColor: Color,
    val maxColor: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val info: Color,
    val infoBg: Color
)

private val LightAdminSemantic = AdminSemanticColors(
    heroStart = Color(0xFF1A070A),
    heroEnd = Color(0xFF5A0C14),
    crimsonAccent = NexbookRed,
    cardBorder = Color(0xFFE3DADD),
    liteColor = Color(0xFF1D4ED8),
    proColor = NexbookRed,
    maxColor = Color(0xFFD97706),
    success = Color(0xFF15803D),
    successBg = Color(0xFFE8F7EE),
    warning = Color(0xFFB45309),
    warningBg = Color(0xFFFEF3C7),
    danger = Color(0xFFB91C1C),
    dangerBg = Color(0xFFFEE2E2),
    info = Color(0xFF1D4ED8),
    infoBg = Color(0xFFDBEAFE)
)

private val DarkAdminSemantic = AdminSemanticColors(
    heroStart = Color(0xFF13080A),
    heroEnd = Color(0xFF420A10),
    crimsonAccent = NexbookRedBright,
    cardBorder = Color(0xFF453336),
    liteColor = Color(0xFF60A5FA),
    proColor = NexbookRedBright,
    maxColor = Color(0xFFFFB74D),
    success = Color(0xFF4ADE80),
    successBg = Color(0xFF123522),
    warning = Color(0xFFFBBF24),
    warningBg = Color(0xFF3E2712),
    danger = Color(0xFFF87171),
    dangerBg = Color(0xFF45161B),
    info = Color(0xFF60A5FA),
    infoBg = Color(0xFF17274D)
)

val LocalAdminColors = staticCompositionLocalOf { LightAdminSemantic }

private val AdminLightScheme = lightColorScheme(
    primary = NexbookRed,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFCECEE),
    onPrimaryContainer = Color(0xFF5A0C14),
    secondary = NexbookCharcoal,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE7E9),
    onSecondaryContainer = Color(0xFF1A1315),
    tertiary = NexbookAmber,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFF0DB),
    onTertiaryContainer = Color(0xFF5C2C00),
    background = Color(0xFFFAF8F8),
    onBackground = Color(0xFF1A1315),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1315),
    surfaceVariant = Color(0xFFF3EFF0),
    onSurfaceVariant = Color(0xFF65595D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF8F8),
    surfaceContainer = Color(0xFFF3EFF0),
    surfaceContainerHigh = Color(0xFFEDE6E8),
    surfaceContainerHighest = Color(0xFFE6DDE0),
    outline = Color(0xFFE3DADD),
    outlineVariant = Color(0xFFEDE6E8),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val AdminDarkScheme = darkColorScheme(
    primary = NexbookRedBright,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF4E171D),
    onPrimaryContainer = Color(0xFFFFDADF),
    secondary = Color(0xFFE4DCDD),
    onSecondary = Color(0xFF1E1315),
    secondaryContainer = Color(0xFF332326),
    onSecondaryContainer = Color(0xFFF4ECEE),
    tertiary = Color(0xFFFFA73B),
    onTertiary = Color(0xFF3D1C00),
    tertiaryContainer = Color(0xFF4A2B0A),
    onTertiaryContainer = Color(0xFFFFE4BE),
    background = Color(0xFF120B0C),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1E1315),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF291A1C),
    onSurfaceVariant = Color(0xFFC2B7B9),
    surfaceContainerLowest = Color(0xFF120B0C),
    surfaceContainerLow = Color(0xFF1E1315),
    surfaceContainer = Color(0xFF291A1C),
    surfaceContainerHigh = Color(0xFF342225),
    surfaceContainerHighest = Color(0xFF412B2F),
    outline = Color(0xFF48363A),
    outlineVariant = Color(0xFF342225),
    error = Color(0xFFF87171),
    onError = Color(0xFF2D060A),
    errorContainer = Color(0xFF45161B),
    onErrorContainer = Color(0xFFFCA5A5)
)

val AdminShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun AdminTheme(
    themeMode: AdminThemeMode = AdminThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AdminThemeMode.LIGHT -> false
        AdminThemeMode.DARK -> true
        AdminThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (isDark) AdminDarkScheme else AdminLightScheme
    val sem = if (isDark) DarkAdminSemantic else LightAdminSemantic

    CompositionLocalProvider(LocalAdminColors provides sem) {
        MaterialTheme(
            colorScheme = colors,
            typography = AdminTypography,
            shapes = AdminShapes,
            content = content
        )
    }
}
