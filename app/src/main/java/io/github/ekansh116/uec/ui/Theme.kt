package io.github.ekansh116.uec.ui

import android.app.Activity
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class UecColorTokens(
    val isDark: Boolean,
    val canvas: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val statusOk: Color,
    val statusOkSurface: Color,
    val statusWarn: Color,
    val statusWarnSurface: Color,
    val statusError: Color,
    val statusErrorSurface: Color,
    val statusNeutral: Color,
    val statusNeutralSurface: Color,
)

private val LightUecTokens = UecColorTokens(
    isDark = false,
    canvas = Color(0xFFEEF1EE),
    surfaceElevated = Color(0xFFF7F9F7),
    surfaceSubtle = Color(0xFFE3E8E3),
    inkPrimary = Color(0xFF232B28),
    inkSecondary = Color(0xFF55605B),
    inkTertiary = Color(0xFF7B8782),
    accent = Color(0xFF2F5E5B),
    onAccent = Color(0xFFF4F7F6),
    accentSoft = Color(0xFFD9E6E3),
    onAccentSoft = Color(0xFF1F4240),
    hairline = Color(0xFFD5DDD7),
    hairlineStrong = Color(0xFFBAC5BD),
    statusOk = Color(0xFF256B4B),
    statusOkSurface = Color(0xFFDFEFE6),
    statusWarn = Color(0xFF945D1E),
    statusWarnSurface = Color(0xFFF5EAD8),
    statusError = Color(0xFFA83834),
    statusErrorSurface = Color(0xFFF6E3E2),
    statusNeutral = Color(0xFF626B66),
    statusNeutralSurface = Color(0xFFE3E7E4),
)

private val DarkUecTokens = UecColorTokens(
    isDark = true,
    canvas = Color(0xFF151918),
    surfaceElevated = Color(0xFF1D2321),
    surfaceSubtle = Color(0xFF252C29),
    inkPrimary = Color(0xFFD7DFDC),
    inkSecondary = Color(0xFF98A49F),
    inkTertiary = Color(0xFF6B7772),
    accent = Color(0xFF76B0A9),
    onAccent = Color(0xFF112120),
    accentSoft = Color(0xFF223634),
    onAccentSoft = Color(0xFFC2DFDC),
    hairline = Color(0xFF2B3431),
    hairlineStrong = Color(0xFF3A4541),
    statusOk = Color(0xFF6EC096),
    statusOkSurface = Color(0xFF1C2F26),
    statusWarn = Color(0xFFD9A35B),
    statusWarnSurface = Color(0xFF2E2518),
    statusError = Color(0xFFDF7E79),
    statusErrorSurface = Color(0xFF321E1E),
    statusNeutral = Color(0xFF8E9994),
    statusNeutralSurface = Color(0xFF252A28),
)

private val LightMaterialColors = lightColorScheme(
    primary = LightUecTokens.accent,
    onPrimary = LightUecTokens.onAccent,
    primaryContainer = LightUecTokens.accentSoft,
    onPrimaryContainer = LightUecTokens.onAccentSoft,
    secondary = LightUecTokens.inkSecondary,
    onSecondary = LightUecTokens.onAccent,
    secondaryContainer = LightUecTokens.surfaceSubtle,
    onSecondaryContainer = LightUecTokens.inkPrimary,
    background = LightUecTokens.canvas,
    onBackground = LightUecTokens.inkPrimary,
    surface = LightUecTokens.canvas,
    onSurface = LightUecTokens.inkPrimary,
    surfaceVariant = LightUecTokens.surfaceSubtle,
    onSurfaceVariant = LightUecTokens.inkSecondary,
    surfaceContainerLowest = LightUecTokens.surfaceElevated,
    surfaceContainerLow = LightUecTokens.surfaceElevated,
    surfaceContainer = LightUecTokens.surfaceSubtle,
    surfaceContainerHigh = Color(0xFFDCE2DC),
    outline = LightUecTokens.hairlineStrong,
    outlineVariant = LightUecTokens.hairline,
    error = LightUecTokens.statusError,
    onError = Color.White,
)

private val DarkMaterialColors = darkColorScheme(
    primary = DarkUecTokens.accent,
    onPrimary = DarkUecTokens.onAccent,
    primaryContainer = DarkUecTokens.accentSoft,
    onPrimaryContainer = DarkUecTokens.onAccentSoft,
    secondary = DarkUecTokens.inkSecondary,
    onSecondary = DarkUecTokens.onAccent,
    secondaryContainer = DarkUecTokens.surfaceSubtle,
    onSecondaryContainer = DarkUecTokens.inkPrimary,
    background = DarkUecTokens.canvas,
    onBackground = DarkUecTokens.inkPrimary,
    surface = DarkUecTokens.canvas,
    onSurface = DarkUecTokens.inkPrimary,
    surfaceVariant = DarkUecTokens.surfaceSubtle,
    onSurfaceVariant = DarkUecTokens.inkSecondary,
    surfaceContainerLowest = DarkUecTokens.canvas,
    surfaceContainerLow = DarkUecTokens.surfaceElevated,
    surfaceContainer = DarkUecTokens.surfaceSubtle,
    surfaceContainerHigh = Color(0xFF2D3633),
    outline = DarkUecTokens.hairlineStrong,
    outlineVariant = DarkUecTokens.hairline,
    error = DarkUecTokens.statusError,
    onError = Color(0xFF210B0A),
)

object UecSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val maxContentWidth = 760.dp
}

private val UecTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.7.sp,
    ),
)

val UecMonoBodyStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Normal,
)

val UecMonoLabelStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 11.sp,
    lineHeight = 15.sp,
    fontWeight = FontWeight.Medium,
)

private val UecShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

val LocalUecColors = staticCompositionLocalOf { LightUecTokens }

object UecPalette {
    val current: UecColorTokens
        @Composable get() = LocalUecColors.current
}

@Composable
fun UecTheme(
    preference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (preference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val tokens = if (useDark) DarkUecTokens else LightUecTokens
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalUecColors provides tokens) {
        MaterialTheme(
            colorScheme = if (useDark) DarkMaterialColors else LightMaterialColors,
            typography = UecTypography,
            shapes = UecShapes,
            content = content,
        )
    }
}
