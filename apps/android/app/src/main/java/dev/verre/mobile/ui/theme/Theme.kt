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
    // Exact Verre Remote palette (synced 1:1 with verre-remote/apps/desktop/src/theme.rs)
    val canvas: Color,
    val desk: Color,
    val sidebarRowActive: Color,
    val sidebarRowHover: Color,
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
    // Primary action fill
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
    val diffHunkBg: Color,
    val diffHunkText: Color,
)

val LightVerreColors = VerreColors(
    isDark = false,
    canvas = hex(0xFCFCFD),
    desk = hex(0xEEF2F7),
    sidebarRowActive = hex(0xD8E4F5),
    sidebarRowHover = hex(0xE4EBF4),
    card = hex(0xFFFFFF),
    subtle = hex(0xF2F4F7),
    raised = hex(0xFFFFFF),
    composerCard = hex(0xFFFFFF),
    codeBlock = hex(0xF7F8FA),
    codeBlockRing = hex(0xE5E7EB),
    userBubble = hex(0xD7E4F6),
    ink = hex(0x18181B),
    ink2 = hex(0x4B5563),
    ink3 = hex(0x6B7280),
    faint = hex(0x9CA3AF),
    prose = hex(0x18181B, 0.90f),
    threadInk = hex(0x18181B),
    line = hex(0xE5E7EB),
    lineSubtle = hex(0xE5E7EB, 0.72f),
    lineStrong = hex(0xD1D5DB),
    rail = hex(0xD1D5DB),
    inkFill = hex(0x2563EB),
    onFill = hex(0xFFFFFF),
    control = hex(0x2563EB),
    controlTint = hex(0x2563EB, 0.10f),
    switchOn = hex(0x2563EB),
    switchTrack = hex(0xD1D5DB),
    online = hex(0x16A34A),
    success = hex(0x166534),
    successTint = hex(0xECFDF5),
    warning = hex(0xB45309),
    merged = hex(0x7C3AED),
    attention = hex(0xB45309),
    attentionDot = hex(0xD97706),
    attentionTint = hex(0xFFFBEB),
    attentionBorder = hex(0xD97706, 0.55f),
    danger = hex(0xDC2626),
    dangerTint = hex(0xFEF2F2),
    dangerBorder = hex(0xFCA5A5, 0.65f),
    inlineCodeBg = hex(0x2563EB, 0.08f),
    inlineCodeBorder = hex(0x2563EB, 0.14f),
    inlineCodeText = hex(0x1D4ED8),
    syntaxKeyword = hex(0xCF222E),
    syntaxString = hex(0x0A3069),
    syntaxNumber = hex(0x0550AE),
    syntaxFunction = hex(0x8250DF),
    syntaxType = hex(0x953800),
    syntaxComment = hex(0x6E7781),
    diffAddBg = hex(0xECFDF5),
    diffAddText = hex(0x166534),
    diffDelBg = hex(0xFEF2F2),
    diffDelText = hex(0x991B1B),
    diffHunkBg = hex(0xEFF6FF),
    diffHunkText = hex(0x1D4ED8),
)

val DarkVerreColors = VerreColors(
    isDark = true,
    canvas = hex(0x0B0C0F),
    desk = hex(0x11141B),
    sidebarRowActive = hex(0x1F2A3D),
    sidebarRowHover = hex(0x191E29),
    card = hex(0x12141A),
    subtle = hex(0x1A1D25),
    raised = hex(0x1E222D),
    composerCard = hex(0x161922),
    codeBlock = hex(0x13161D),
    codeBlockRing = hex(0x242834),
    userBubble = hex(0x1E2C44),
    ink = hex(0xF3F4F6),
    ink2 = hex(0xD1D5DB),
    ink3 = hex(0x9CA3AF),
    faint = hex(0x6B7280),
    prose = hex(0xF3F4F6, 0.92f),
    threadInk = hex(0xF3F4F6),
    line = hex(0x242834),
    lineSubtle = hex(0x242834, 0.72f),
    lineStrong = hex(0x363C4C),
    rail = hex(0x363C4C),
    inkFill = hex(0x3B82F6),
    onFill = hex(0xFFFFFF),
    control = hex(0x3B82F6),
    controlTint = hex(0x3B82F6, 0.14f),
    switchOn = hex(0x3B82F6),
    switchTrack = hex(0x363C4C),
    online = hex(0x22C55E),
    success = hex(0x86EFAC),
    successTint = hex(0x112A1C),
    warning = hex(0xFBBF24),
    merged = hex(0xA78BFA),
    attention = hex(0xFBBF24),
    attentionDot = hex(0xF59E0B),
    attentionTint = hex(0x1F1911),
    attentionBorder = hex(0xD97706, 0.65f),
    danger = hex(0xF87171),
    dangerTint = hex(0x2E1518),
    dangerBorder = hex(0x7F1D1D, 0.8f),
    inlineCodeBg = hex(0x3B82F6, 0.16f),
    inlineCodeBorder = hex(0x3B82F6, 0.24f),
    inlineCodeText = hex(0x93C5FD),
    syntaxKeyword = hex(0xFF7B72),
    syntaxString = hex(0xA5D6FF),
    syntaxNumber = hex(0x79C0FF),
    syntaxFunction = hex(0xD2A8FF),
    syntaxType = hex(0xFFA657),
    syntaxComment = hex(0x8B949E),
    diffAddBg = hex(0x112A1C),
    diffAddText = hex(0x86EFAC),
    diffDelBg = hex(0x2E1518),
    diffDelText = hex(0xFCA5A5),
    diffHunkBg = hex(0x162238),
    diffHunkText = hex(0x93C5FD),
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
    val prose = token(15.5.sp, FontWeight.Normal, 25.sp)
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
