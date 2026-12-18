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
    canvas = hex(0xFCFCFD),
    desk = hex(0xF5F4F8),
    card = hex(0xFFFFFF),
    subtle = hex(0xF2F0F6),
    raised = hex(0xFFFFFF),
    composerCard = hex(0xFFFFFF),
    codeBlock = hex(0xF7F6FA),
    userBubble = hex(0xECE9F2),
    ink = hex(0x1B1821),
    ink2 = hex(0x524C5E),
    ink3 = hex(0x70697D),
    faint = hex(0x9890A4),
    prose = hex(0x1B1821, 0.90f),
    line = hex(0x1B1821, 0.10f),
    lineSubtle = hex(0x1B1821, 0.06f),
    lineStrong = hex(0x1B1821, 0.16f),
    rail = hex(0x1B1821, 0.12f),
    inkFill = hex(0x1F1B26),
    onFill = hex(0xFFFFFF),
    control = hex(0x2563EB),
    controlTint = hex(0x2563EB, 0.09f),
    switchOn = hex(0x1F1B26),
    switchTrack = hex(0xD4D0DC),
    online = hex(0x16A34A),
    success = hex(0x15803D),
    successTint = hex(0xEAF7EF),
    attention = hex(0xB45309),
    attentionDot = hex(0xD97706),
    attentionTint = hex(0xFEF3C7, 0.55f),
    attentionBorder = hex(0xD97706, 0.28f),
    danger = hex(0xDC2626),
    dangerTint = hex(0xFEF2F2),
    dangerBorder = hex(0xDC2626, 0.22f),
    inlineCodeBg = hex(0xEFECF4),
    inlineCodeText = hex(0x262130),
    diffAddBg = hex(0x16A34A, 0.10f),
    diffAddText = hex(0x15803D),
    diffDelBg = hex(0xDC2626, 0.09f),
    diffDelText = hex(0xB91C1C),
    folderBlue = hex(0x36A2F8),
    quotaRingFill = hex(0x524C5E),
    contextPieBg = hex(0x1B1821, 0.12f),
    contextPieFill = hex(0x3B82F6),
)

val DarkVerreColors = VerreColors(
    isDark = true,
    // Subtle warm-plum charcoal surfaces matching Verre Desktop (T3 Chat dark palette)
    canvas = hex(0x1B1720),
    desk = hex(0x141118),
    card = hex(0x231E29),
    subtle = hex(0x2A2432),
    raised = hex(0x2E2837),
    composerCard = hex(0x221D28),
    codeBlock = hex(0x1E1A24),
    userBubble = hex(0x2B2534),
    ink = hex(0xF3EFF8),
    ink2 = hex(0xB8AEC4),
    ink3 = hex(0x8F859E),
    faint = hex(0x6E657C),
    prose = hex(0xF3EFF8, 0.90f),
    line = hex(0xFFFFFF, 0.09f),
    lineSubtle = hex(0xFFFFFF, 0.055f),
    lineStrong = hex(0xFFFFFF, 0.15f),
    rail = hex(0xFFFFFF, 0.14f),
    inkFill = hex(0xEFEAF5),
    onFill = hex(0x1B1720),
    control = hex(0x60A5FA),
    controlTint = hex(0x60A5FA, 0.14f),
    switchOn = hex(0xEFEAF5),
    switchTrack = hex(0x3D3648),
    online = hex(0x34D399),
    success = hex(0x4ADE80),
    successTint = hex(0x192B23),
    attention = hex(0xE8B143),
    attentionDot = hex(0xE8B143),
    attentionTint = hex(0xE8B143, 0.13f),
    attentionBorder = hex(0xE8B143, 0.28f),
    danger = hex(0xF87171),
    dangerTint = hex(0xF87171, 0.13f),
    dangerBorder = hex(0xF87171, 0.28f),
    inlineCodeBg = hex(0x2C2636),
    inlineCodeText = hex(0xEAE3F4),
    diffAddBg = hex(0x4ADE80, 0.13f),
    diffAddText = hex(0x4ADE80),
    diffDelBg = hex(0xF87171, 0.13f),
    diffDelText = hex(0xF87171),
    folderBlue = hex(0x52B0FF),
    quotaRingFill = hex(0xB8AEC4),
    contextPieBg = hex(0xFFFFFF, 0.14f),
    contextPieFill = hex(0xB8AEC4),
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
