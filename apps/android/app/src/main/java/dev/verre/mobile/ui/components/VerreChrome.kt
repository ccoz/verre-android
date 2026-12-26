package dev.verre.mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Exact 1:1 port of `verre-remote/apps/desktop/src/ui/mod.rs::draw_verre_mark`.
 * Minimalist concentric glass-lens emblem in the sidebar header.
 */
@Composable
fun VerreLensMark(
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    Canvas(modifier = modifier.size(size)) {
        val outer = minOf(this.size.width, this.size.height)
        val inset = 1.dp.toPx().coerceAtMost(outer * 0.1f)
        val outerDiam = outer - inset * 2f
        drawRoundRect(
            color = c.mutedForeground.copy(alpha = 0.24f),
            topLeft = Offset(inset, inset),
            size = Size(outerDiam, outerDiam),
            cornerRadius = CornerRadius(outerDiam / 2f, outerDiam / 2f),
        )
        val inner = outer * 0.56f
        val offset = (outer - inner) * 0.5f
        drawRoundRect(
            color = c.foreground.copy(alpha = 0.85f),
            topLeft = Offset(offset, offset),
            size = Size(inner, inner),
            cornerRadius = CornerRadius(inner / 2f, inner / 2f),
        )
    }
}

/**
 * Exact 1:1 port of `verre-remote/apps/desktop/src/ui/mod.rs::draw_brain_icon`.
 */
@Composable
fun VerreBrainIcon(
    size: Dp = 15.dp,
    tint: Color = VerrePalette.colors.mutedForeground,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        val sw = (1.65f * sx).coerceAtLeast(1.2f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawLine(
            color = tint,
            start = Offset(12f * sx, 5f * sy),
            end = Offset(12f * sx, 19f * sy),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )

        val left = Path().apply {
            moveTo(12f * sx, 5.5f * sy)
            cubicTo(12f * sx, 3f * sy, 7.5f * sx, 3f * sy, 7.2f * sx, 6f * sy)
            cubicTo(4.2f * sx, 6.2f * sy, 3.2f * sx, 9.8f * sy, 5.2f * sx, 12f * sy)
            cubicTo(3f * sx, 14f * sy, 4.4f * sx, 17.8f * sy, 7.4f * sx, 17.8f * sy)
            cubicTo(7.8f * sx, 20.6f * sy, 12f * sx, 20.8f * sy, 12f * sx, 18.4f * sy)
        }
        drawPath(left, color = tint, style = stroke)

        val right = Path().apply {
            moveTo(12f * sx, 5.5f * sy)
            cubicTo(12f * sx, 3f * sy, 16.5f * sx, 3f * sy, 16.8f * sx, 6f * sy)
            cubicTo(19.8f * sx, 6.2f * sy, 20.8f * sx, 9.8f * sy, 18.8f * sx, 12f * sy)
            cubicTo(21f * sx, 14f * sy, 19.6f * sx, 17.8f * sy, 16.6f * sx, 17.8f * sy)
            cubicTo(16.2f * sx, 20.6f * sy, 12f * sx, 20.8f * sy, 12f * sx, 18.4f * sy)
        }
        drawPath(right, color = tint, style = stroke)

        val creases = Path().apply {
            moveTo(7.8f * sx, 9.2f * sy)
            quadraticTo(9.5f * sx, 9.5f * sy, 9.8f * sx, 11.2f * sy)
            moveTo(16.2f * sx, 9.2f * sy)
            quadraticTo(14.5f * sx, 9.5f * sy, 14.2f * sx, 11.2f * sy)
            moveTo(7.6f * sx, 14.6f * sy)
            quadraticTo(9.4f * sx, 14.4f * sy, 9.8f * sx, 13f * sy)
            moveTo(16.4f * sx, 14.6f * sy)
            quadraticTo(14.6f * sx, 14.4f * sy, 14.2f * sx, 13f * sy)
        }
        drawPath(creases, color = tint, style = stroke)
    }
}

/**
 * Exact 1:1 port of `verre-remote/apps/desktop/src/ui/composer.rs::draw_shield_off_icon`.
 */
@Composable
fun VerreShieldOffIcon(
    size: Dp = 15.dp,
    tint: Color = VerrePalette.colors.warningFg,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        val sw = (1.8f * sx).coerceAtLeast(1.25f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val upper = Path().apply {
            moveTo(8.8f * sx, 4.7f * sy)
            lineTo(12f * sx, 3f * sy)
            lineTo(19.5f * sx, 6.2f * sy)
            lineTo(19.5f * sx, 11.8f * sy)
            cubicTo(19.5f * sx, 13.8f * sy, 18.7f * sx, 15.6f * sy, 17.5f * sx, 17f * sy)
        }
        drawPath(upper, color = tint, style = stroke)

        val lower = Path().apply {
            moveTo(4.5f * sx, 7.6f * sy)
            lineTo(4.5f * sx, 11.8f * sy)
            cubicTo(4.5f * sx, 16.5f * sy, 8.2f * sx, 19.6f * sy, 12f * sx, 21f * sy)
            cubicTo(13.5f * sx, 20.4f * sy, 15f * sx, 19.5f * sy, 16.2f * sx, 18.3f * sy)
        }
        drawPath(lower, color = tint, style = stroke)

        drawLine(
            color = tint,
            start = Offset(2.5f * sx, 2.5f * sy),
            end = Offset(21.5f * sx, 21.5f * sy),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun VerreSpinner(
    size: Dp = 14.dp,
    color: Color = VerrePalette.colors.mutedForeground,
    modifier: Modifier = Modifier,
) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        color = color,
        strokeWidth = (size.value * 0.13f).coerceAtLeast(1.6f).dp,
    )
}

@Composable
fun VerreDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = VerrePalette.colors.border,
    )
}

enum class VerreButtonVariant { Primary, Outline, Ghost, Danger }

@Composable
fun VerreButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: VerreButtonVariant = VerreButtonVariant.Outline,
    icon: ImageVector? = null,
    small: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val c = VerrePalette.colors
    val effectiveEnabled = enabled && !loading
    val bg = when (variant) {
        VerreButtonVariant.Primary -> if (effectiveEnabled) c.accent else c.accent.copy(alpha = 0.45f)
        VerreButtonVariant.Danger -> if (effectiveEnabled) c.danger else c.danger.copy(alpha = 0.45f)
        VerreButtonVariant.Outline -> c.surface
        VerreButtonVariant.Ghost -> Color.Transparent
    }
    val fg = when (variant) {
        VerreButtonVariant.Primary, VerreButtonVariant.Danger -> Color.White
        VerreButtonVariant.Outline -> if (effectiveEnabled) c.foreground else c.mutedForeground
        VerreButtonVariant.Ghost -> if (effectiveEnabled) c.foreground else c.mutedForeground
    }
    val borderColor = when (variant) {
        VerreButtonVariant.Outline -> c.border
        else -> Color.Transparent
    }
    val shape = RoundedCornerShape(if (small) VerreRadius.sm else VerreRadius.md)
    val pad = if (small) PaddingValues(horizontal = 11.dp, vertical = 7.dp) else PaddingValues(horizontal = 15.dp, vertical = 10.dp)

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = if (small) 36.dp else 42.dp)
            .clip(shape)
            .background(bg)
            .then(if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .clickable(enabled = effectiveEnabled, role = Role.Button, onClick = onClick)
            .padding(pad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            VerreSpinner(size = 14.dp, color = fg)
            Spacer(Modifier.width(6.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (small) 16.dp else 18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = if (small) VerreType.smMedium else VerreType.bodyMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VerreIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    tint: Color = VerrePalette.colors.mutedForeground,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val c = VerrePalette.colors
    val shape = RoundedCornerShape(VerreRadius.sm)
    val bg = if (active) c.muted else Color.Transparent
    val resolvedTint = when {
        !enabled -> c.mutedForeground.copy(alpha = 0.4f)
        active -> c.foreground
        else -> tint
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = size, minHeight = size)
            .clip(shape)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

enum class VerreBadgeTone { Neutral, Primary, Warning, Danger, Success }

@Composable
fun VerreBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: VerreBadgeTone = VerreBadgeTone.Neutral,
    mono: Boolean = false,
) {
    val c = VerrePalette.colors
    val (bg, fg) = when (tone) {
        VerreBadgeTone.Neutral -> c.muted to c.mutedForeground
        VerreBadgeTone.Primary -> c.accent.copy(alpha = 0.14f) to c.accent
        VerreBadgeTone.Warning -> c.warningBg to c.warningFg
        VerreBadgeTone.Danger -> c.dangerBg to c.danger
        VerreBadgeTone.Success -> c.diffAddBg to c.diffAddFg
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(VerreRadius.sm))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = if (mono) VerreType.monoSm.copy(fontWeight = FontWeight.Medium) else VerreType.xs,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

enum class VerreAlertTone { Info, Warning, Danger }

@Composable
fun VerreAlert(
    text: String,
    modifier: Modifier = Modifier,
    tone: VerreAlertTone = VerreAlertTone.Info,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = VerrePalette.colors
    val (bg, border, fg) = when (tone) {
        VerreAlertTone.Info -> Triple(c.infoBg, c.infoBorder, c.foreground)
        VerreAlertTone.Warning -> Triple(c.warningBg, c.warningBorder, c.warningFg)
        VerreAlertTone.Danger -> Triple(c.dangerBg, c.dangerBorder, c.danger)
    }
    val shape = RoundedCornerShape(VerreRadius.md)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = text,
            style = VerreType.sm,
            color = fg,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun VerreTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    clearable: Boolean = false,
    mono: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onSubmit: (() -> Unit)? = null,
) {
    val c = VerrePalette.colors
    val shape = RoundedCornerShape(VerreRadius.md)
    val style = (if (mono) VerreType.mono else VerreType.sm).copy(
        color = if (enabled) c.foreground else c.mutedForeground,
    )
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(if (enabled) c.surface else c.muted)
            .border(1.dp, c.border, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = c.mutedForeground,
                modifier = Modifier.size(16.dp),
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = style.copy(color = c.mutedForeground),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                textStyle = style,
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(
                    onDone = { onSubmit?.invoke() },
                    onSearch = { onSubmit?.invoke() },
                    onGo = { onSubmit?.invoke() },
                    onSend = { onSubmit?.invoke() },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (clearable && value.isNotEmpty() && enabled) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = c.mutedForeground,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
fun VerreEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val c = VerrePalette.colors
    Column(
        modifier = modifier
            .widthIn(max = 420.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.muted)
                .border(1.dp, c.border, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.mutedForeground,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = title,
            style = VerreType.title,
            color = c.foreground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = description,
            style = VerreType.sm,
            color = c.mutedForeground,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(4.dp))
            action()
        }
    }
}

@Composable
fun VerreDialog(
    title: String,
    onDismiss: () -> Unit,
    maxWidth: Dp = 520.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = VerrePalette.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
            shape = RoundedCornerShape(VerreRadius.lg),
            color = c.surface,
            border = BorderStroke(1.dp, c.border),
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = VerreType.title,
                        color = c.foreground,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    VerreIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = null,
                        onClick = onDismiss,
                        size = 28.dp,
                        iconSize = 16.dp,
                    )
                }
                content()
            }
        }
    }
}

/**
 * Mobile-native bottom sheet for secondary menus, pickers, and detail popovers.
 * Built directly on Compose `Dialog` with smooth slide-up entry and drag-down-to-dismiss
 * on the handle/header bar (no experimental Material 3 `ModalBottomSheet`).
 */
@Composable
fun VerreBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = VerrePalette.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val initialOffsetPx = with(density) { 56.dp.toPx() }
    val offsetY = remember { Animatable(initialOffsetPx) }
    val entryAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { entryAlpha.animateTo(1f, tween(durationMillis = 160)) }
        offsetY.animateTo(
            0f,
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .graphicsLayer {
                        translationY = offsetY.value.coerceAtLeast(0f)
                        alpha = entryAlpha.value
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = c.surface,
                border = BorderStroke(1.dp, c.border),
                shadowElevation = 16.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(bottom = 14.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(dismissThresholdPx) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (offsetY.value > dismissThresholdPx) {
                                            onDismiss()
                                        } else {
                                            scope.launch {
                                                offsetY.animateTo(
                                                    0f,
                                                    spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMedium,
                                                    ),
                                                )
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch { offsetY.animateTo(0f) }
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        scope.launch {
                                            val next = (offsetY.value + dragAmount).coerceAtLeast(0f)
                                            offsetY.snapTo(next)
                                        }
                                    },
                                )
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onDismiss,
                                )
                                .padding(top = 10.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(c.borderStrong),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 12.dp, top = 2.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = title,
                                    style = VerreType.title,
                                    color = c.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = VerreType.xs,
                                        color = c.mutedForeground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (trailing != null) {
                                trailing()
                            }
                            VerreIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = null,
                                onClick = onDismiss,
                                size = 34.dp,
                                iconSize = 18.dp,
                            )
                        }
                    }
                    VerreDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

@Immutable
data class VerreSwipeAction(
    val icon: ImageVector,
    val label: String,
    val backgroundColor: Color,
    val contentColor: Color = Color.White,
    val onClick: () -> Unit,
)

/**
 * Mobile swipe-left-to-reveal action row inspired by Kettu's `SwipeRevealRow`.
 * Uses pure Compose `pointerInput` horizontal drag + spring settle with single-row coordination.
 */
@Composable
fun VerreSwipeRevealRow(
    itemKey: String,
    openedKey: String?,
    onOpenedKeyChange: (String?) -> Unit,
    trailingActions: List<VerreSwipeAction>,
    rowBackground: Color,
    modifier: Modifier = Modifier,
    actionWidth: Dp = 64.dp,
    content: @Composable (isRevealed: Boolean, close: () -> Unit) -> Unit,
) {
    if (trailingActions.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth()) {
            content(false) {}
        }
        return
    }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxRevealPx = with(density) { (actionWidth * trailingActions.size).toPx() }
    val offsetX = remember(itemKey) { Animatable(0f) }

    val isRevealed = openedKey == itemKey

    LaunchedEffect(isRevealed, maxRevealPx) {
        val target = if (isRevealed) -maxRevealPx else 0f
        if (offsetX.value != target) {
            offsetX.animateTo(
                target,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    val closeRow: () -> Unit = {
        if (openedKey == itemKey) onOpenedKeyChange(null)
        scope.launch {
            offsetX.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clipToBounds(),
    ) {
        if (offsetX.value < -1f || isRevealed) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(rowBackground),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (act in trailingActions) {
                    Column(
                        modifier = Modifier
                            .width(actionWidth)
                            .fillMaxHeight()
                            .background(act.backgroundColor)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                closeRow()
                                act.onClick()
                            }
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = act.icon,
                            contentDescription = act.label,
                            tint = act.contentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = act.label,
                            style = VerreType.xs,
                            color = act.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(rowBackground)
                .pointerInput(itemKey, maxRevealPx) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            if (openedKey != null && openedKey != itemKey) {
                                onOpenedKeyChange(null)
                            }
                        },
                        onDragEnd = {
                            val openThreshold = -maxRevealPx * 0.35f
                            val shouldOpen = offsetX.value < openThreshold
                            if (shouldOpen) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenedKeyChange(itemKey)
                            } else if (openedKey == itemKey) {
                                onOpenedKeyChange(null)
                            }
                            scope.launch {
                                offsetX.animateTo(
                                    if (shouldOpen) -maxRevealPx else 0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(if (isRevealed) -maxRevealPx else 0f)
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-maxRevealPx, 0f)
                                offsetX.snapTo(next)
                            }
                        },
                    )
                },
        ) {
            content(isRevealed, closeRow)
        }
    }
}

@Composable
fun VerreSheetSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    Text(
        text = text,
        style = VerreType.xs.copy(fontWeight = FontWeight.SemiBold),
        color = c.mutedForeground,
        modifier = modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 2.dp),
    )
}

@Composable
fun VerreSheetActionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = VerrePalette.colors
    val rowBg = if (selected) c.muted else Color.Transparent
    val titleColor = when {
        !enabled -> c.mutedForeground.copy(alpha = 0.55f)
        danger -> c.danger
        else -> c.foreground
    }
    val iconBg = when {
        danger -> c.dangerBg
        selected -> c.accent.copy(alpha = 0.14f)
        else -> c.muted.copy(alpha = 0.7f)
    }
    val iconTint = when {
        !enabled -> c.mutedForeground.copy(alpha = 0.45f)
        danger -> c.danger
        selected -> c.accent
        else -> c.mutedForeground
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leading != null) {
            leading()
        } else if (icon != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = if (selected) VerreType.bodyMedium else VerreType.body,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = VerreType.xs,
                    color = c.mutedForeground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
