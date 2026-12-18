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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private fun hex(rgb: Long, alpha: Float = 1f): Color = Color(rgb or 0xFF000000L).copy(alpha = alpha)

@Immutable
data class VerreColors(
    val isDark: Boolean,
    // Layered grounds & surfaces
    val canvas: Color,
    val desk: Color,
    val card: Color,
    val subtle: Color,
    val raised: Color,
    val composerCard: Color,
    val codeBlock: Color,
    val userBubble: Color,
    // Typography inks
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val faint: Color,
    val prose: Color,
    // Hairline borders & rails
    val line: Color,
    val lineSubtle: Color,
    val lineStrong: Color,
    val rail: Color,
    // Monochrome primary buttons
    val inkFill: Color,
    val onFill: Color,
    // Controls & semantic accents
    val control: Color,
    val controlTint: Color,
    val switchOn: Color,
    val switchTrack: Color,
    val online: Color,
    val success: Color,
    val successTint: Color,
    val attention: Color,
    val attentionDot: Color,
    val attentionTint: Color,
    val attentionBorder: Color,
    val danger: Color,
    val dangerTint: Color,
    val dangerBorder: Color,
    // Inline code & diffs
    val inlineCodeBg: Color,
    val inlineCodeText: Color,
    val diffAddBg: Color,
    val diffAddText: Color,
    val diffDelBg: Color,
    val diffDelText: Color,
    // Visual accents (folder, quota ring, context pie)
    val folderBlue: Color,
    val quotaRingFill: Color,
    val contextPieBg: Color,
    val contextPieFill: Color,
)

val LightVerreColors = VerreColors(
    isDark = false,
    canvas = hex(0xFFFFFF),
    desk = hex(0xF6F6F7),
    card = hex(0xFFFFFF),
    subtle = hex(0xF3F3F5),
    raised = hex(0xFFFFFF),
    composerCard = hex(0xFFFFFF),
    codeBlock = hex(0xF5F5F7),
    userBubble = hex(0xF2F2F4),
    ink = hex(0x18181B),
    ink2 = hex(0x52525B),
    ink3 = hex(0x6E6E73),
    faint = hex(0x9A9AA0),
    prose = hex(0x18181B, 0.88f),
    line = hex(0x000000, 0.09f),
    lineSubtle = hex(0x000000, 0.055f),
    lineStrong = hex(0x000000, 0.15f),
    rail = hex(0x000000, 0.12f),
    inkFill = hex(0x1B1C1F),
    onFill = hex(0xFFFFFF),
    control = hex(0x0060E2),
    controlTint = hex(0x0060E2, 0.09f),
    switchOn = hex(0x18181B),
    switchTrack = hex(0xD4D4D8),
    online = hex(0x22A06B),
    success = hex(0x1A7F4B),
    successTint = hex(0xEAF5EF),
    attention = hex(0xC2410C),
    attentionDot = hex(0xF2581B),
    attentionTint = hex(0xFFF5F0),
    attentionBorder = hex(0xF2581B, 0.24f),
    danger = hex(0xDC2626),
    dangerTint = hex(0xFEF2F2),
    dangerBorder = hex(0xDC2626, 0.20f),
    inlineCodeBg = hex(0xF9EFEA),
    inlineCodeText = hex(0x8E4A26),
    diffAddBg = hex(0x1A7F4B, 0.09f),
    diffAddText = hex(0x157347),
    diffDelBg = hex(0xCF222E, 0.08f),
    diffDelText = hex(0xB91C1C),
    folderBlue = hex(0x36A2F8),
    quotaRingFill = hex(0x3B82F6),
    contextPieBg = hex(0xDCF3E2),
    contextPieFill = hex(0x4CAF6A),
)

val DarkVerreColors = VerreColors(
    isDark = true,
    canvas = hex(0x121214),
    desk = hex(0x0C0C0E),
    card = hex(0x1C1C1F),
    subtle = hex(0x252529),
    raised = hex(0x26262A),
    composerCard = hex(0x1B1B1E),
    codeBlock = hex(0x18181C),
    userBubble = hex(0x242428),
    ink = hex(0xEFEFF1),
    ink2 = hex(0xA6A6AD),
    ink3 = hex(0x8E8E95),
    faint = hex(0x6E6E75),
    prose = hex(0xFFFFFF, 0.86f),
    line = hex(0xFFFFFF, 0.11f),
    lineSubtle = hex(0xFFFFFF, 0.07f),
    lineStrong = hex(0xFFFFFF, 0.17f),
    rail = hex(0xFFFFFF, 0.16f),
    inkFill = hex(0xEFEFF1),
    onFill = hex(0x121214),
    control = hex(0x5B9AFF),
    controlTint = hex(0x5B9AFF, 0.15f),
    switchOn = hex(0xEFEFF1),
    switchTrack = hex(0x3A3A40),
    online = hex(0x34D399),
    success = hex(0x5CC08E),
    successTint = hex(0x1A2B23),
    attention = hex(0xFB923C),
    attentionDot = hex(0xFA6E28),
    attentionTint = hex(0x2B1E18),
    attentionBorder = hex(0xFA6E28, 0.30f),
    danger = hex(0xF87171),
    dangerTint = hex(0x2E1C1E),
    dangerBorder = hex(0xF87171, 0.28f),
    inlineCodeBg = hex(0x2E2420),
    inlineCodeText = hex(0xF0A982),
    diffAddBg = hex(0x3FB978, 0.13f),
    diffAddText = hex(0x6EE7B7),
    diffDelBg = hex(0xF85149, 0.12f),
    diffDelText = hex(0xFCA5A5),
    folderBlue = hex(0x52B0FF),
    quotaRingFill = hex(0x60A5FA),
    contextPieBg = hex(0x1E3526),
    contextPieFill = hex(0x5BD07F),
)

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

    val pageTitle = token(24.sp, FontWeight.SemiBold, 30.sp, (-0.4).sp)
    val navTitle = token(16.5.sp, FontWeight.SemiBold, 21.sp, (-0.2).sp)
    val section = token(12.5.sp, FontWeight.Medium, 16.sp, 0.1.sp)
    val rowTitle = token(15.sp, FontWeight.Medium, 20.sp)
    val prose = token(15.5.sp, FontWeight.Normal, 23.sp)
    val body = token(14.5.sp, FontWeight.Normal, 20.sp)
    val facts = token(13.sp, FontWeight.Normal, 18.sp)
    val caption = token(12.sp, FontWeight.Normal, 16.sp)
    val button = token(14.5.sp, FontWeight.Medium, 18.sp)
    val buttonSmall = token(13.sp, FontWeight.Medium, 17.sp)
    val mono = token(12.5.sp, FontWeight.Normal, 18.sp, family = FontFamily.Monospace)
    val monoSmall = token(11.5.sp, FontWeight.Normal, 16.sp, family = FontFamily.Monospace)
}

@Composable
fun VerreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkVerreColors else LightVerreColors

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
            primary = palette.inkFill,
            onPrimary = palette.onFill,
            secondary = palette.control,
            onSecondary = Color.White,
            background = palette.desk,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.subtle,
            onSurfaceVariant = palette.ink2,
            outline = palette.line,
            outlineVariant = palette.lineSubtle,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerTint,
            onErrorContainer = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.inkFill,
            onPrimary = palette.onFill,
            secondary = palette.control,
            onSecondary = Color.White,
            background = palette.desk,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.subtle,
            onSurfaceVariant = palette.ink2,
            outline = palette.line,
            outlineVariant = palette.lineSubtle,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerTint,
            onErrorContainer = palette.danger,
        )
    }

    val m3Typography = Typography(
        titleLarge = VerreType.pageTitle,
        titleMedium = VerreType.navTitle,
        titleSmall = VerreType.rowTitle,
        bodyLarge = VerreType.prose,
        bodyMedium = VerreType.body,
        bodySmall = VerreType.facts,
        labelMedium = VerreType.buttonSmall,
        labelSmall = VerreType.caption,
    )

    CompositionLocalProvider(LocalVerreColors provides palette) {
        MaterialTheme(
            colorScheme = m3Colors,
            typography = m3Typography,
            content = content,
        )
    }
}
