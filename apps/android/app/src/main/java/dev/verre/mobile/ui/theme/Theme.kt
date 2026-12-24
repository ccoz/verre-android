package dev.verre.mobile.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import dev.verre.mobile.data.FontScaleMode

private fun rgb(hex: Long, alpha: Float = 1f): Color =
    Color(hex or 0xFF000000L).copy(alpha = alpha)

/**
 * Exact 1:1 port of `verre-remote/apps/desktop/src/theme.rs` (`Theme` + `SemanticColors`).
 */
@Immutable
data class VerreColors(
    val isDark: Boolean,
    // Core CPUI theme tokens
    val background: Color,
    val surface: Color,
    val muted: Color,
    val mutedForeground: Color,
    val border: Color,
    val borderStrong: Color,
    val foreground: Color,
    val accent: Color,
    val accentHover: Color,
    val accentActive: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val shadow: Color,
    // SemanticColors from theme.rs
    val sidebarBg: Color,
    val sidebarRowActive: Color,
    val sidebarRowHover: Color,
    val userBubbleBg: Color,
    val userBubbleFg: Color,
    val codeBg: Color,
    val codeHeaderBg: Color,
    val composerBg: Color,
    val composerBorder: Color,
    val warningFg: Color,
    val sendIdleBg: Color,
    val sendIdleFg: Color,
    val rateTrackBg: Color,
    val rateFillFg: Color,
    val diffAddBg: Color,
    val diffAddFg: Color,
    val diffDelBg: Color,
    val diffDelFg: Color,
    val diffHunkBg: Color,
    val diffHunkFg: Color,
    val requestBorder: Color,
    val requestBg: Color,
    // Alert surface tints
    val dangerBg: Color,
    val dangerBorder: Color,
    val warningBg: Color,
    val warningBorder: Color,
    val infoBg: Color,
    val infoBorder: Color,
    val inlineCodeBg: Color,
    val inlineCodeFg: Color,
)

val LightVerreColors = VerreColors(
    isDark = false,
    background = rgb(0xFCFCFD),
    surface = rgb(0xFFFFFF),
    muted = rgb(0xF2F4F7),
    mutedForeground = rgb(0x6B7280),
    border = rgb(0xE5E7EB),
    borderStrong = rgb(0xD1D5DB),
    foreground = rgb(0x18181B),
    accent = rgb(0x2563EB),
    accentHover = rgb(0x1D4ED8),
    accentActive = rgb(0x1E40AF),
    success = rgb(0x16A34A),
    warning = rgb(0xD97706),
    danger = rgb(0xDC2626),
    shadow = Color.Black.copy(alpha = 0.08f),
    sidebarBg = rgb(0xEEF2F7),
    sidebarRowActive = rgb(0xD8E4F5),
    sidebarRowHover = rgb(0xE4EBF4),
    userBubbleBg = rgb(0xD7E4F6),
    userBubbleFg = rgb(0x18181B),
    codeBg = rgb(0xF7F8FA),
    codeHeaderBg = rgb(0xF2F4F7),
    composerBg = rgb(0xFFFFFF),
    composerBorder = rgb(0xE5E7EB),
    warningFg = rgb(0xB45309),
    sendIdleBg = rgb(0xE5E7EB),
    sendIdleFg = rgb(0x4B5563),
    rateTrackBg = rgb(0xD9DDE5),
    rateFillFg = rgb(0x2C303A),
    diffAddBg = rgb(0xECFDF5),
    diffAddFg = rgb(0x166534),
    diffDelBg = rgb(0xFEF2F2),
    diffDelFg = rgb(0x991B1B),
    diffHunkBg = rgb(0xEFF6FF),
    diffHunkFg = rgb(0x1D4ED8),
    requestBorder = rgb(0xD97706),
    requestBg = rgb(0xFFFBEB),
    dangerBg = rgb(0xFEF2F2),
    dangerBorder = rgb(0xFCA5A5),
    warningBg = rgb(0xFFFBEB),
    warningBorder = rgb(0xFCD34D),
    infoBg = rgb(0xEFF6FF),
    infoBorder = rgb(0xBFDBFE),
    inlineCodeBg = rgb(0xF2F4F7),
    inlineCodeFg = rgb(0x1D4ED8),
)

val DarkVerreColors = VerreColors(
    isDark = true,
    background = rgb(0x0B0C0F),
    surface = rgb(0x12141A),
    muted = rgb(0x1A1D25),
    mutedForeground = rgb(0x9CA3AF),
    border = rgb(0x242834),
    borderStrong = rgb(0x363C4C),
    foreground = rgb(0xF3F4F6),
    accent = rgb(0x3B82F6),
    accentHover = rgb(0x60A5FA),
    accentActive = rgb(0x2563EB),
    success = rgb(0x22C55E),
    warning = rgb(0xF59E0B),
    danger = rgb(0xEF4444),
    shadow = Color.Black.copy(alpha = 0.36f),
    sidebarBg = rgb(0x11141B),
    sidebarRowActive = rgb(0x1F2A3D),
    sidebarRowHover = rgb(0x191E29),
    userBubbleBg = rgb(0x1E2C44),
    userBubbleFg = rgb(0xF3F4F6),
    codeBg = rgb(0x13161D),
    codeHeaderBg = rgb(0x191D26),
    composerBg = rgb(0x161922),
    composerBorder = rgb(0x2A3040),
    warningFg = rgb(0xFBBF24),
    sendIdleBg = rgb(0x2B303C),
    sendIdleFg = rgb(0x9CA3AF),
    rateTrackBg = rgb(0x2B3140),
    rateFillFg = rgb(0xE5E7EB),
    diffAddBg = rgb(0x112A1C),
    diffAddFg = rgb(0x86EFAC),
    diffDelBg = rgb(0x2E1518),
    diffDelFg = rgb(0xFCA5A5),
    diffHunkBg = rgb(0x162238),
    diffHunkFg = rgb(0x93C5FD),
    requestBorder = rgb(0xD97706),
    requestBg = rgb(0x1F1911),
    dangerBg = rgb(0x2E1518),
    dangerBorder = rgb(0x7F1D1D),
    warningBg = rgb(0x1F1911),
    warningBorder = rgb(0x92400E),
    infoBg = rgb(0x162238),
    infoBorder = rgb(0x1D4ED8),
    inlineCodeBg = rgb(0x1A1D25),
    inlineCodeFg = rgb(0x93C5FD),
)

object VerreRadius {
    val sm = 6.dp
    val md = 8.dp
    val lg = 14.dp
    val bubble = 16.dp
    val composer = 20.dp
}

val LocalVerreColors = staticCompositionLocalOf { LightVerreColors }

object VerrePalette {
    val colors: VerreColors
        @Composable get() = LocalVerreColors.current
}

val TextStyle.tabular: TextStyle
    get() = copy(fontFeatureSettings = "tnum")

object VerreType {
    private val platformStyle = PlatformTextStyle(includeFontPadding = false)
    private val lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    )

    private fun token(
        size: TextUnit,
        weight: FontWeight,
        lineHeight: TextUnit,
        letterSpacing: TextUnit = TextUnit.Unspecified,
        family: FontFamily = FontFamily.SansSerif,
    ): TextStyle = TextStyle(
        fontFamily = family,
        fontSize = size,
        fontWeight = weight,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
        platformStyle = platformStyle,
        lineHeightStyle = lineHeightStyle,
    )

    val heading = token(22.sp, FontWeight.SemiBold, 28.sp, (-0.3).sp)
    val h1 = token(19.5.sp, FontWeight.SemiBold, 27.sp, (-0.2).sp)
    val h2 = token(17.5.sp, FontWeight.SemiBold, 25.sp, (-0.15).sp)
    val h3 = token(16.sp, FontWeight.SemiBold, 23.sp)
    val title = token(16.sp, FontWeight.SemiBold, 22.sp)
    val body = token(15.sp, FontWeight.Normal, 22.sp)
    val bodyMedium = token(15.sp, FontWeight.Medium, 21.sp)
    val prose = token(15.5.sp, FontWeight.Normal, 24.sp)
    val sm = token(13.5.sp, FontWeight.Normal, 19.sp)
    val smMedium = token(13.5.sp, FontWeight.Medium, 19.sp)
    val xs = token(12.sp, FontWeight.Medium, 16.sp)
    val mono = token(13.sp, FontWeight.Normal, 19.sp, family = FontFamily.Monospace)
    val monoSm = token(12.sp, FontWeight.Normal, 17.sp, family = FontFamily.Monospace)
}

private object NoOpHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

@Composable
fun VerreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontScaleMode: FontScaleMode = FontScaleMode.SYSTEM,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkVerreColors else LightVerreColors
    val baseDensity = LocalDensity.current
    val resolvedFontScale = when (fontScaleMode) {
        FontScaleMode.SYSTEM -> baseDensity.fontScale.coerceIn(0.85f, 1.45f)
        FontScaleMode.COMPACT -> 0.90f
        FontScaleMode.STANDARD -> 1.00f
        FontScaleMode.COMFORTABLE -> 1.12f
        FontScaleMode.LARGE -> 1.24f
    }
    val adaptedDensity = Density(density = baseDensity.density, fontScale = resolvedFontScale)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val m3Colors = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.accent,
            onSecondary = Color.White,
            background = palette.background,
            onBackground = palette.foreground,
            surface = palette.surface,
            onSurface = palette.foreground,
            surfaceVariant = palette.muted,
            onSurfaceVariant = palette.mutedForeground,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerBg,
            onErrorContainer = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.accent,
            onSecondary = Color.White,
            background = palette.background,
            onBackground = palette.foreground,
            surface = palette.surface,
            onSurface = palette.foreground,
            surfaceVariant = palette.muted,
            onSurfaceVariant = palette.mutedForeground,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerBg,
            onErrorContainer = palette.danger,
        )
    }

    val m3Typography = Typography(
        titleLarge = VerreType.heading,
        titleMedium = VerreType.title,
        titleSmall = VerreType.bodyMedium,
        bodyLarge = VerreType.prose,
        bodyMedium = VerreType.body,
        bodySmall = VerreType.sm,
        labelMedium = VerreType.smMedium,
        labelSmall = VerreType.xs,
    )

    val currentHaptics = LocalHapticFeedback.current
    val resolvedHaptics = if (hapticsEnabled) currentHaptics else NoOpHapticFeedback

    CompositionLocalProvider(
        LocalVerreColors provides palette,
        LocalDensity provides adaptedDensity,
        LocalHapticFeedback provides resolvedHaptics,
    ) {
        MaterialTheme(
            colorScheme = m3Colors,
            typography = m3Typography,
            content = content,
        )
    }
}
