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
    // Layered grounds & surfaces (aligned with KettuAI/android Palette.kt)
    val canvas: Color,
    val desk: Color,
    val card: Color,
    val subtle: Color,
    val raised: Color,
    val composerCard: Color,
    val codeBlock: Color,
    val codeBlockRing: Color,
    val userBubble: Color,
    // Typography inks
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val faint: Color,
    val prose: Color,
    val threadInk: Color,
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
    val warning: Color,
    val merged: Color,
    val attention: Color,
    val attentionDot: Color,
    val attentionTint: Color,
    val attentionBorder: Color,
    val danger: Color,
    val dangerTint: Color,
    val dangerBorder: Color,
    // Inline code, syntax highlighting & diffs
    val inlineCodeBg: Color,
    val inlineCodeBorder: Color,
    val inlineCodeText: Color,
    val syntaxKeyword: Color,
    val syntaxString: Color,
    val syntaxNumber: Color,
    val syntaxFunction: Color,
    val syntaxType: Color,
    val syntaxComment: Color,
    val diffAddBg: Color,
    val diffAddText: Color,
    val diffDelBg: Color,
    val diffDelText: Color,
)

val LightVerreColors = VerreColors(
    isDark = false,
    // KettuAI/android LightKettuColors tokens
    canvas = hex(0xFFFFFF),
    desk = hex(0xF6F6F7),
    card = hex(0xFFFFFF),
    subtle = hex(0xF4F4F5),
    raised = hex(0xFFFFFF),
    composerCard = hex(0xFFFFFF),
    codeBlock = hex(0xF5F5F7),
    codeBlockRing = Color.Transparent,
    userBubble = hex(0xF4F4F5),
    ink = hex(0x1F1F1F),
    ink2 = hex(0x5C5C5C),
    ink3 = hex(0x6E6E6E),
    faint = hex(0x9A9A9A),
    prose = hex(0x000000, 0.80f),
    threadInk = hex(0x000000, 0.88f),
    line = hex(0x000000, 0.10f),
    lineSubtle = hex(0x000000, 0.06f),
    lineStrong = hex(0x000000, 0.16f),
    rail = hex(0x000000, 0.12f),
    inkFill = hex(0x1B1C1F),
    onFill = hex(0xFFFFFF),
    control = hex(0x0060E2),
    controlTint = hex(0x0060E2, 0.07f),
    switchOn = hex(0x3C85E9),
    switchTrack = hex(0xD5DAE1),
    online = hex(0x2FB26A),
    success = hex(0x2E7550),
    successTint = hex(0xEAF1ED),
    warning = hex(0x936600),
    merged = hex(0x6F4C8E),
    attention = hex(0xC2410C),
    attentionDot = hex(0xFA5615),
    attentionTint = hex(0xFFF4EE),
    attentionBorder = hex(0xFA5615, 0.30f),
    danger = hex(0xAC3B2D),
    dangerTint = hex(0xFAF3F2),
    dangerBorder = hex(0xF0DCD9),
    inlineCodeBg = hex(0xF2581B, 0.09f),
    inlineCodeBorder = hex(0xF2581B, 0.11f),
    inlineCodeText = hex(0xA8431C),
    syntaxKeyword = hex(0xCF222E),
    syntaxString = hex(0x0A3069),
    syntaxNumber = hex(0x0550AE),
    syntaxFunction = hex(0x8250DF),
    syntaxType = hex(0x953800),
    syntaxComment = hex(0x6E7781),
    diffAddBg = hex(0x1A7F4B, 0.09f),
    diffAddText = hex(0x1A7F4B),
    diffDelBg = hex(0xCF222E, 0.07f),
    diffDelText = hex(0xDC2626),
)

val DarkVerreColors = VerreColors(
    isDark = true,
    // KettuAI/android DarkKettuColors tokens
    canvas = hex(0x141416),
    desk = hex(0x0E0E10),
    card = hex(0x212124),
    subtle = hex(0x2A2A2D),
    raised = hex(0x333336),
    composerCard = hex(0x1B1B1E),
    codeBlock = hex(0x1B1B1F),
    codeBlockRing = hex(0xFFFFFF, 0.05f),
    userBubble = hex(0x262629),
    ink = hex(0xE9E9EA),
    ink2 = hex(0xABABAD),
    ink3 = hex(0x98989B),
    faint = hex(0x77777A),
    prose = hex(0xFFFFFF, 0.84f),
    threadInk = hex(0xFFFFFF, 0.90f),
    line = hex(0xFFFFFF, 0.12f),
    lineSubtle = hex(0xFFFFFF, 0.08f),
    lineStrong = hex(0xFFFFFF, 0.18f),
    rail = hex(0xFFFFFF, 0.15f),
    inkFill = hex(0xECECEE),
    onFill = hex(0x141416),
    control = hex(0x5B9AFF),
    controlTint = hex(0x5B9AFF, 0.11f),
    switchOn = hex(0x4D8DFF),
    switchTrack = hex(0x3A424D),
    online = hex(0x2FB26A),
    success = hex(0x6FBF8F),
    successTint = hex(0x1C2B25),
    warning = hex(0xD9B463),
    merged = hex(0xB798D4),
    attention = hex(0xFB8A55),
    attentionDot = hex(0xFA6E28),
    attentionTint = hex(0x2E211B),
    attentionBorder = hex(0xFA6E28, 0.34f),
    danger = hex(0xEA8A7D),
    dangerTint = hex(0x2D2022),
    dangerBorder = hex(0x4A3034),
    inlineCodeBg = hex(0xF27642, 0.15f),
    inlineCodeBorder = hex(0xF27642, 0.18f),
    inlineCodeText = hex(0xF2A27C),
    syntaxKeyword = hex(0xFF7B72),
    syntaxString = hex(0xA5D6FF),
    syntaxNumber = hex(0x79C0FF),
    syntaxFunction = hex(0xD2A8FF),
    syntaxType = hex(0xFFA657),
    syntaxComment = hex(0x8B949E),
    diffAddBg = hex(0x3FB978, 0.13f),
    diffAddText = hex(0x5CC08E),
    diffDelBg = hex(0xF85149, 0.11f),
    diffDelText = hex(0xF87171),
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
    val section = token(13.sp, FontWeight.Medium, 17.sp, 0.1.sp)
    val rowTitle = token(15.5.sp, FontWeight.Medium, 21.sp)
    val prose = token(16.sp, FontWeight.Normal, 26.4.sp)
    val body = token(15.sp, FontWeight.Normal, 21.sp)
    val facts = token(13.sp, FontWeight.Normal, 18.sp)
    val caption = token(12.sp, FontWeight.Normal, 16.sp)
    val button = token(14.5.sp, FontWeight.Medium, 18.sp)
    val buttonSmall = token(13.sp, FontWeight.Medium, 17.sp)
    val mono = token(13.sp, FontWeight.Normal, 19.sp, family = FontFamily.Monospace)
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
