package dev.verre.mobile.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLDecoder

enum class VerreButtonStyle {
    InkFill,
    Primary,
    Subtle,
    Danger,
}

/**
 * Reusable clipboard copy helper that only starts a timer coroutine when clicked,
 * avoiding idle [LaunchedEffect] allocations on every row/card.
 */
@Composable
fun rememberCopyAction(resetMs: Long = 1500L): Pair<Boolean, (String) -> Unit> {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    var resetJob by remember { mutableStateOf<Job?>(null) }
    val copy = remember(clipboard, scope, resetMs) {
        { text: String ->
            clipboard.setText(AnnotatedString(text))
            copied = true
            resetJob?.cancel()
            resetJob = scope.launch {
                delay(resetMs)
                copied = false
            }
        }
    }
    return copied to copy
}

/**
 * Decodes a Base64-encoded image asynchronously off the main thread and caches the [ImageBitmap].
 */
@Composable
fun rememberDecodedBase64Image(base64Data: String): ImageBitmap? {
    val image by produceState<ImageBitmap?>(initialValue = null, key1 = base64Data) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return image
}

/**
 * Clean floating grouped card with whisper-thin hairline border matching Verre Desktop radii.
 */
@Composable
fun VerreCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = VerrePalette.colors.card,
    borderColor: Color = VerrePalette.colors.line,
    cornerRadius: Dp = 14.dp,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(0.75.dp, borderColor),
        shadowElevation = if (VerrePalette.colors.isDark) 0.dp else 0.75.dp,
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/**
 * Unified Verre popup dropdown menu matching Verre Desktop's bordered surface menus.
 */
@Composable
fun VerreDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = VerrePalette.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        containerColor = c.raised,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.75.dp, c.line),
        shadowElevation = if (c.isDark) 6.dp else 4.dp,
        modifier = modifier.widthIn(min = 176.dp),
        content = content,
    )
}

/**
 * Consistent menu row used across all Verre overflow & context menus.
 */
@Composable
fun VerreMenuItem(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    muted: Boolean = false,
) {
    val c = VerrePalette.colors
    val contentColor = when {
        destructive -> c.danger
        muted -> c.ink2
        else -> c.ink
    }
    DropdownMenuItem(
        leadingIcon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (destructive) c.danger else c.ink3,
                    modifier = Modifier.size(17.dp),
                )
            }
        } else {
            null
        },
        text = {
            Text(
                text = text,
                style = VerreType.body,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
        onClick = onClick,
    )
}

/**
 * Hairline separator between menu groups (e.g. before destructive Remove / Archive actions).
 */
@Composable
fun VerreMenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        thickness = 0.5.dp,
        color = VerrePalette.colors.lineSubtle,
    )
}

/**
 * Unified Verre bottom sheet with consistent raised surface, subtle drag handle, and 20.dp top corners.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerreBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = VerrePalette.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = c.card,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.lineStrong),
                )
            }
        },
        content = content,
    )
}

/**
 * Calm borderless icon button matching Verre Desktop's header and sidebar utility buttons.
 */
@Composable
fun VerreGhostIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = VerrePalette.colors.ink2,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Refined button with tactile press-scale, matching monochrome inkFill / subtle / tinted styles.
 */
@Composable
fun VerreButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: VerreButtonStyle = VerreButtonStyle.InkFill,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
    loading: Boolean = false,
) {
    val c = VerrePalette.colors
    val bg = when (style) {
        VerreButtonStyle.InkFill -> c.inkFill
        VerreButtonStyle.Primary -> c.controlTint
        VerreButtonStyle.Subtle -> c.subtle
        VerreButtonStyle.Danger -> c.dangerTint
    }
    val fg = when (style) {
        VerreButtonStyle.InkFill -> c.onFill
        VerreButtonStyle.Primary -> c.control
        VerreButtonStyle.Subtle -> c.ink
        VerreButtonStyle.Danger -> c.danger
    }
    val border = when (style) {
        VerreButtonStyle.Danger -> BorderStroke(0.5.dp, c.dangerBorder)
        VerreButtonStyle.Subtle -> BorderStroke(0.5.dp, c.lineSubtle)
        else -> null
    }
    val radius = if (compact) 10.dp else 13.dp
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val interactive = enabled && !loading
    val scale by animateFloatAsState(
        targetValue = if (pressed && interactive) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
        label = "btnScale",
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = if (compact) 34.dp else 44.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(radius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = interactive,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(radius),
        color = bg,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 7.dp else 10.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 2.dp,
                    color = fg,
                )
                Spacer(Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(if (compact) 15.dp else 17.dp),
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = if (compact) VerreType.buttonSmall else VerreType.button,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Compact selectable pill (replaces bulky Material FilterChip / AssistChip).
 */
@Composable
fun VerrePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingIcon: ImageVector? = null,
) {
    val c = VerrePalette.colors
    val bg = if (selected) c.inkFill else c.card
    val fg = if (selected) c.onFill else c.ink2
    val border = if (selected) Color.Transparent else c.line

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = if (selected) null else BorderStroke(0.5.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (leadingContent != null) {
                leadingContent()
            }
            Text(
                text = label,
                style = VerreType.buttonSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Soft-square tactile switch (42x26 dp, 9.dp track radius) inspired by modern iOS/Kettu controls.
 */
@Composable
fun VerreSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = VerrePalette.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.switchOn else c.switchTrack,
        label = "switchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "switchThumb",
    )
    val thumbColor = if (checked && c.isDark) c.canvas else Color.White

    Box(
        modifier = modifier
            .size(width = 42.dp, height = 26.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(9.dp))
            .background(trackColor)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .shadow(1.dp, RoundedCornerShape(7.dp))
                .clip(RoundedCornerShape(7.dp))
                .background(thumbColor),
        )
    }
}

/**
 * Clean minimal text input on subtle surface (avoids noisy Material floating outline labels).
 */
@Composable
fun VerreInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val c = VerrePalette.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = VerreType.section,
                color = c.ink2,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.subtle)
                .border(0.5.dp, c.line, RoundedCornerShape(12.dp))
                .padding(horizontal = 13.dp, vertical = 12.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = VerreType.body,
                    color = c.faint,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                textStyle = VerreType.body.copy(color = c.ink),
                cursorBrush = SolidColor(c.ink),
                keyboardOptions = keyboardOptions,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Clean, calm top bar matching edge-to-edge layout with hairline divider on scroll.
 */
@Composable
fun VerreTopBar(
    backgroundColor: Color,
    showDivider: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    title: @Composable RowScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = VerrePalette.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(4.dp))
            } else {
                Spacer(Modifier.width(6.dp))
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                content = title,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                content = actions,
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = c.lineSubtle)
        }
    }
}

@Composable
fun VerreHairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.5.dp,
        color = VerrePalette.colors.lineSubtle,
    )
}

sealed interface MdLinkTarget {
    data class Web(val url: String) : MdLinkTarget
    data class File(val path: String, val line: Int?, val label: String) : MdLinkTarget
}

/**
 * Editorial Markdown renderer modeled after KettuAI/android:
 * 16sp/1.65x prose, fox-orange rounded-pill inline code, H1–H6 headings,
 * GitHub Alerts and blockquotes, nested & GFM task lists with checkboxes,
 * clean borderless editorial tables with alignment & numeric right-align,
 * and sunken frameless code blocks with GitHub syntax highlighting and >20-line folding.
 */
@Composable
fun VerreMarkdown(
    text: String,
    modifier: Modifier = Modifier,
    streaming: Boolean = false,
    onOpenLink: ((MdLinkTarget) -> Unit)? = null,
) {
    val c = VerrePalette.colors
    val uriHandler = LocalUriHandler.current
    val latestOnOpenLink by rememberUpdatedState(onOpenLink)
    val parser = remember { IncrementalMarkdownParser() }
    val blocks = remember(text) { parser.parse(text) }
    val proseStyle = VerreType.prose

    val handleLink: (MdLinkTarget) -> Unit = remember(uriHandler) {
        { target ->
            val handler = latestOnOpenLink
            if (handler != null) {
                handler(target)
            } else if (target is MdLinkTarget.Web) {
                runCatching { uriHandler.openUri(target.url) }
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEachIndexed { blockIdx, block ->
            when (block) {
                is MdBlock.Code -> CodeBlockCard(
                    language = block.language,
                    code = block.code,
                    closed = block.closed && !streaming,
                    title = block.title,
                )
                is MdBlock.Rule -> {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = c.line,
                    )
                }
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 19.sp
                        2 -> 17.5.sp
                        3 -> 16.5.sp
                        4 -> 16.sp
                        5 -> 15.sp
                        else -> 14.5.sp
                    }
                    if (blockIdx > 0) Spacer(Modifier.height(4.dp))
                    InlineMarkdownText(
                        text = block.text,
                        style = proseStyle.copy(
                            fontSize = size,
                            lineHeight = (size.value * 1.38f).sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (block.level >= 6) c.ink2 else c.threadInk,
                        onOpenLink = handleLink,
                    )
                }
                is MdBlock.Quote -> {
                    val alertKind = block.alertKind
                    val accentColor = when (alertKind) {
                        MarkdownAlertKind.NOTE -> c.control
                        MarkdownAlertKind.TIP -> c.success
                        MarkdownAlertKind.IMPORTANT -> c.merged
                        MarkdownAlertKind.WARNING -> c.warning
                        MarkdownAlertKind.CAUTION -> c.danger
                        null -> c.lineStrong
                    }
                    val barModifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            val barWidth = 2.dp.toPx()
                            val radius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            drawRoundRect(
                                color = accentColor,
                                topLeft = Offset(0f, 2.dp.toPx()),
                                size = Size(barWidth, (size.height - 4.dp.toPx()).coerceAtLeast(12.dp.toPx())),
                                cornerRadius = radius,
                            )
                        }
                        .padding(start = if (alertKind != null) 14.dp else 12.dp)

                    if (alertKind != null) {
                        val alertIcon = when (alertKind) {
                            MarkdownAlertKind.NOTE -> Icons.Outlined.Info
                            MarkdownAlertKind.TIP -> Icons.Outlined.Lightbulb
                            MarkdownAlertKind.IMPORTANT -> Icons.Outlined.Feedback
                            MarkdownAlertKind.WARNING -> Icons.Outlined.WarningAmber
                            MarkdownAlertKind.CAUTION -> Icons.Outlined.ErrorOutline
                        }
                        Column(
                            modifier = barModifier,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = alertIcon,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = alertKind.title,
                                    style = proseStyle.copy(
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = accentColor,
                                )
                            }
                            if (block.bodyText.isNotEmpty()) {
                                InlineMarkdownText(
                                    text = block.bodyText,
                                    style = proseStyle,
                                    color = c.prose,
                                    onOpenLink = handleLink,
                                )
                            }
                        }
                    } else {
                        Box(modifier = barModifier) {
                            InlineMarkdownText(
                                text = block.bodyText,
                                style = proseStyle,
                                color = c.ink2,
                                onOpenLink = handleLink,
                            )
                        }
                    }
                }
                is MdBlock.ListGroup -> {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        block.items.forEach { item ->
                            val checked = item.checked
                            val startPad = (item.indent.coerceAtMost(4) * 16).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = startPad),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (checked != null) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .then(
                                                if (checked) {
                                                    Modifier.background(c.control)
                                                } else {
                                                    Modifier.border(
                                                        width = 1.5.dp,
                                                        color = c.lineStrong,
                                                        shape = RoundedCornerShape(4.dp),
                                                    )
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (checked) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp),
                                            )
                                        }
                                    }
                                } else {
                                    val marker = if (item.ordered) {
                                        "${item.ordinal}."
                                    } else {
                                        when (item.indent) {
                                            0 -> "•"
                                            1 -> "◦"
                                            else -> "▪"
                                        }
                                    }
                                    Text(
                                        text = marker,
                                        style = proseStyle,
                                        color = c.ink3,
                                    )
                                }
                                InlineMarkdownText(
                                    text = item.text,
                                    style = if (checked == true) {
                                        proseStyle.copy(textDecoration = TextDecoration.LineThrough)
                                    } else {
                                        proseStyle
                                    },
                                    color = if (checked == true) c.ink3 else c.prose,
                                    onOpenLink = handleLink,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                is MdBlock.Table -> {
                    MarkdownTableView(table = block, onOpenLink = handleLink)
                }
                is MdBlock.Paragraph -> {
                    InlineMarkdownText(
                        text = block.text,
                        style = proseStyle,
                        color = c.prose,
                        onOpenLink = handleLink,
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineMarkdownText(
    text: String,
    style: TextStyle,
    color: Color,
    onOpenLink: (MdLinkTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val inlineCodeSize = (style.fontSize.value - 1.7f).coerceAtLeast(12f).sp
    val annotated = remember(text, c, inlineCodeSize) {
        renderInlineMarkdown(text, c, inlineCodeSize, onOpenLink)
    }
    val codeAnnotations = remember(annotated) {
        annotated.getStringAnnotations("INLINE_CODE", 0, annotated.length)
    }
    val hasCodePills = codeAnnotations.isNotEmpty()
    var textLayoutResult by remember(annotated, hasCodePills) { mutableStateOf<TextLayoutResult?>(null) }

    val drawCodePillsModifier = if (!hasCodePills) {
        modifier
    } else {
        modifier.drawBehind {
            val layout = textLayoutResult ?: return@drawBehind
            val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            val padX = 2.dp.toPx()
            val insetY = 2.dp.toPx()
            val strokeWidth = 0.5.dp.toPx()
            val maxIdx = annotated.length - 1
            if (maxIdx < 0) return@drawBehind

            for (ann in codeAnnotations) {
                val start = ann.start.coerceIn(0, maxIdx)
                val endExclusive = ann.end.coerceIn(start + 1, annotated.length)
                val startLine = layout.getLineForOffset(start)
                val endLine = layout.getLineForOffset((endExclusive - 1).coerceAtLeast(start))

                for (line in startLine..endLine) {
                    val segStart = if (line == startLine) start else layout.getLineStart(line)
                    val segEndExclusive = if (line == endLine) endExclusive else layout.getLineEnd(line, visibleEnd = true)
                    if (segEndExclusive <= segStart) continue

                    val firstBox = layout.getBoundingBox(segStart.coerceIn(0, maxIdx))
                    val lastBox = layout.getBoundingBox((segEndExclusive - 1).coerceIn(0, maxIdx))
                    val left = (minOf(firstBox.left, lastBox.left) - padX).coerceAtLeast(0f)
                    val right = (maxOf(firstBox.right, lastBox.right) + padX).coerceAtMost(size.width)
                    val lineTop = layout.getLineTop(line)
                    val lineBottom = layout.getLineBottom(line)
                    val boxTop = (lineTop + insetY).coerceAtMost(lineBottom - 2f)
                    val boxHeight = (lineBottom - lineTop - insetY * 2f).coerceAtLeast(10f)
                    val boxWidth = (right - left).coerceAtLeast(4f)

                    drawRoundRect(
                        color = c.inlineCodeBg,
                        topLeft = Offset(left, boxTop),
                        size = Size(boxWidth, boxHeight),
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = c.inlineCodeBorder,
                        topLeft = Offset(left, boxTop),
                        size = Size(boxWidth, boxHeight),
                        cornerRadius = radius,
                        style = Stroke(width = strokeWidth),
                    )
                }
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        color = color,
        modifier = drawCodePillsModifier,
        onTextLayout = if (hasCodePills) {
            { textLayoutResult = it }
        } else {
            {}
        },
    )
}

@Composable
private fun BareIconAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    background: Color = Color.Transparent,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
    }
}

private const val CODE_COLLAPSE_THRESHOLD = 20
private const val CODE_COLLAPSED_PREVIEW_LINES = 7

private val NUMERIC_TABLE_CELL_REGEX = Regex(
    """^[~≈±+\-$€£¥]?\d[\d,_.\s]*(?:[%kKmMbBgGtT]|ms|s|px|pt|dp|KB|MB|GB|TB|GiB|MiB)?(?:\s*/\s*\w+)?$""",
)

private fun resolveTableColumnAlign(explicit: TableAlign?, isNumeric: Boolean): TextAlign = when (explicit) {
    TableAlign.LEFT -> TextAlign.Start
    TableAlign.CENTER -> TextAlign.Center
    TableAlign.RIGHT -> TextAlign.End
    null -> if (isNumeric) TextAlign.End else TextAlign.Start
}

@Composable
private fun MarkdownTableView(
    table: MdBlock.Table,
    onOpenLink: (MdLinkTarget) -> Unit,
) {
    val c = VerrePalette.colors
    val (copied, copyText) = rememberCopyAction(resetMs = 1400L)

    val colCount = remember(table) {
        maxOf(
            table.headers.size,
            table.rows.maxOfOrNull { it.size } ?: 0,
        ).coerceAtLeast(1)
    }

    val numericColumns = remember(table, colCount) {
        if (table.rows.isEmpty()) {
            emptySet()
        } else {
            buildSet {
                for (col in 0 until colCount) {
                    var sawValue = false
                    var allNumeric = true
                    for (row in table.rows) {
                        val raw = row.getOrNull(col)?.trim().orEmpty()
                        if (raw.isEmpty() || raw == "-" || raw == "—" || raw == "N/A") continue
                        sawValue = true
                        if (!NUMERIC_TABLE_CELL_REGEX.matches(raw)) {
                            allNumeric = false
                            break
                        }
                    }
                    if (sawValue && allNumeric) add(col)
                }
            }
        }
    }

    val colMaxChars = remember(table, colCount) {
        IntArray(colCount) { col ->
            val headerLen = table.headers.getOrNull(col)?.length ?: 0
            val bodyLen = table.rows.maxOfOrNull { it.getOrNull(col)?.length ?: 0 } ?: 0
            maxOf(headerLen, bodyLen, 4)
        }
    }
    val fitWidth = colCount <= 2

    val copyMarkdown = remember(table, colCount, copyText) {
        {
            val escapedHeaders = (0 until colCount).joinToString(" | ") { col ->
                table.headers.getOrNull(col).orEmpty().replace("|", "\\|").replace("\n", " ")
            }
            val sep = List(colCount) { "---" }.joinToString(" | ")
            val body = table.rows.joinToString("\n") { row ->
                "| " + (0 until colCount).joinToString(" | ") { col ->
                    row.getOrNull(col).orEmpty().replace("|", "\\|").replace("\n", " ")
                } + " |"
            }
            copyText("| $escapedHeaders |\n| $sep |\n$body")
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = if (fitWidth) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            },
        ) {
            Row(
                modifier = Modifier
                    .then(if (fitWidth) Modifier.fillMaxWidth() else Modifier)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                for (col in 0 until colCount) {
                    val header = table.headers.getOrNull(col).orEmpty()
                    val align = resolveTableColumnAlign(table.alignments.getOrNull(col), col in numericColumns)
                    val cellMod = if (fitWidth) {
                        Modifier.weight(colMaxChars[col].coerceIn(6, 36).toFloat())
                    } else {
                        Modifier.width((colMaxChars[col] * 8 + 24).coerceIn(104, 200).dp)
                    }
                    InlineMarkdownText(
                        text = header,
                        style = VerreType.facts.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = align,
                        ),
                        color = c.ink3,
                        onOpenLink = onOpenLink,
                        modifier = cellMod,
                    )
                }
            }
            HorizontalDivider(color = c.line, thickness = 1.dp)
            table.rows.forEachIndexed { rowIdx, row ->
                if (rowIdx > 0) {
                    HorizontalDivider(color = c.lineSubtle, thickness = 0.5.dp)
                }
                Row(
                    modifier = Modifier
                        .then(if (fitWidth) Modifier.fillMaxWidth() else Modifier)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    for (col in 0 until colCount) {
                        val cell = row.getOrNull(col).orEmpty()
                        val align = resolveTableColumnAlign(table.alignments.getOrNull(col), col in numericColumns)
                        val cellMod = if (fitWidth) {
                            Modifier.weight(colMaxChars[col].coerceIn(6, 36).toFloat())
                        } else {
                            Modifier.width((colMaxChars[col] * 8 + 24).coerceIn(104, 200).dp)
                        }
                        InlineMarkdownText(
                            text = cell,
                            style = VerreType.facts.copy(textAlign = align),
                            color = c.prose,
                            onOpenLink = onOpenLink,
                            modifier = cellMod,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            BareIconAction(
                icon = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                contentDescription = if (copied) "Copied" else "Copy table",
                tint = if (copied) c.online else c.faint,
                onClick = copyMarkdown,
            )
        }
    }
}

private val CODE_KEYWORDS = setOf(
    "const", "let", "var", "function", "return", "async", "await", "import", "export", "from",
    "if", "else", "for", "while", "do", "switch", "case", "default", "break", "continue",
    "try", "catch", "finally", "throw", "new", "class", "interface", "type", "extends",
    "implements", "typeof", "instanceof", "in", "of", "void", "delete", "readonly",
    "fun", "val", "object", "data", "sealed", "when", "override", "private", "public",
    "protected", "internal", "companion", "suspend", "inline", "lateinit", "package", "is",
    "pub", "fn", "struct", "enum", "impl", "trait", "match", "use", "mod", "mut", "ref",
    "self", "Self", "where", "crate", "super", "move", "unsafe", "extern", "loop",
    "def", "lambda", "with", "as", "yield", "pass", "elif", "and", "or", "not", "global",
    "nonlocal", "raise", "except", "assert", "del", "go", "defer", "chan", "select", "range",
    "true", "false", "null", "nil", "undefined", "None", "Some", "Ok", "Err", "this",
)

private val CODE_TOKEN_REGEX = Regex(
    """(//[^\n]*|/\*[\s\S]*?\*/|#[^\n]*)|("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`)|\b(0x[0-9a-fA-F_]+|\d+(?:\.\d+)?)\b|\b([A-Za-z_][A-Za-z0-9_]*)\b""",
)

private fun highlightCodeSnippet(
    code: String,
    c: dev.verre.mobile.ui.theme.VerreColors,
): AnnotatedString {
    if (code.length > 16_000) return AnnotatedString(code)

    val commentStyle = SpanStyle(color = c.syntaxComment)
    val stringStyle = SpanStyle(color = c.syntaxString)
    val numberStyle = SpanStyle(color = c.syntaxNumber)
    val keywordStyle = SpanStyle(color = c.syntaxKeyword)
    val functionStyle = SpanStyle(color = c.syntaxFunction)
    val typeStyle = SpanStyle(color = c.syntaxType)

    return buildAnnotatedString {
        append(code)
        for (m in CODE_TOKEN_REGEX.findAll(code)) {
            val token = m.value
            val style = when {
                m.groups[1] != null -> commentStyle
                m.groups[2] != null -> stringStyle
                m.groups[3] != null -> numberStyle
                m.groups[4] != null -> {
                    val nextIdx = m.range.last + 1
                    val nextChar = if (nextIdx < code.length) code[nextIdx] else ' '
                    when {
                        token in CODE_KEYWORDS -> keywordStyle
                        nextChar == '(' -> functionStyle
                        token.length > 1 && token[0].isUpperCase() && token.any { it.isLowerCase() } -> typeStyle
                        else -> null
                    }
                }
                else -> null
            }
            if (style != null) {
                addStyle(style, m.range.first, m.range.last + 1)
            }
        }
    }
}

/** Sunken frameless code block modeled after KettuAI/android: compact short mode, GitHub syntax colors, >20-line folding. */
@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    closed: Boolean = true,
    title: String? = null,
) {
    val c = VerrePalette.colors
    val (copied, copyText) = rememberCopyAction(resetMs = 1500L)
    var wrapped by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    val headerLabel = title?.takeIf { it.isNotBlank() } ?: language
    val trimmedCode = remember(code) { if (code.endsWith("\n")) code.dropLast(1) else code }
    val lineCount = remember(trimmedCode) { if (trimmedCode.isEmpty()) 0 else trimmedCode.count { it == '\n' } + 1 }
    val isCompact = headerLabel.isBlank() && lineCount <= 3
    val canCollapse = closed && lineCount > CODE_COLLAPSE_THRESHOLD
    val isCollapsed = canCollapse && !expanded

    // Defer expensive regex syntax highlighting while a long block is still actively streaming.
    val highlighted = remember(trimmedCode, closed, c) {
        if (!closed && trimmedCode.length > 1200) {
            AnnotatedString(trimmedCode)
        } else {
            highlightCodeSnippet(code = trimmedCode, c = c)
        }
    }

    val shape = RoundedCornerShape(12.dp)
    val ringModifier = if (c.codeBlockRing != Color.Transparent) {
        Modifier.border(0.5.dp, c.codeBlockRing, shape)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.codeBlock)
            .then(ringModifier),
    ) {
        if (!isCompact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = headerLabel,
                    style = VerreType.monoSmall,
                    color = c.ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                BareIconAction(
                    icon = Icons.AutoMirrored.Filled.WrapText,
                    contentDescription = if (wrapped) "Unwrap code" else "Wrap code",
                    tint = if (wrapped) c.ink else c.ink3,
                    background = if (wrapped) c.subtle else Color.Transparent,
                    onClick = { wrapped = !wrapped },
                )
                BareIconAction(
                    icon = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = if (copied) "Copied" else "Copy code",
                    tint = if (copied) c.online else c.ink3,
                    onClick = { copyText(code) },
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isCollapsed) Modifier.heightIn(max = 160.dp).clipToBounds() else Modifier)
                    .then(if (wrapped) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                    .padding(
                        start = 12.dp,
                        end = if (isCompact) 38.dp else 12.dp,
                        top = if (isCompact) 10.dp else 4.dp,
                        bottom = if (isCollapsed) 26.dp else 10.dp,
                    ),
            ) {
                Text(
                    text = highlighted,
                    style = VerreType.mono,
                    color = c.ink,
                )
            }
            if (isCollapsed) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    c.codeBlock.copy(alpha = 0f),
                                    c.codeBlock.copy(alpha = 0.92f),
                                    c.codeBlock,
                                ),
                            ),
                        ),
                )
            }
            if (isCompact) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp),
                ) {
                    BareIconAction(
                        icon = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = if (copied) "Copied" else "Copy code",
                        tint = if (copied) c.online else c.ink3,
                        onClick = { copyText(code) },
                    )
                }
            }
        }
        if (canCollapse) {
            val remaining = (lineCount - CODE_COLLAPSED_PREVIEW_LINES).coerceAtLeast(1)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.card.copy(alpha = 0.85f))
                        .border(0.5.dp, c.lineSubtle, RoundedCornerShape(999.dp))
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (expanded) {
                            "Show less"
                        } else {
                            "Show $remaining more ${if (remaining == 1) "line" else "lines"}"
                        },
                        style = VerreType.caption.copy(fontWeight = FontWeight.Medium),
                        color = c.ink2,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = c.ink3,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

private enum class MarkdownAlertKind(val title: String) {
    NOTE("Note"),
    TIP("Tip"),
    IMPORTANT("Important"),
    WARNING("Warning"),
    CAUTION("Caution"),
}

private enum class TableAlign {
    LEFT,
    CENTER,
    RIGHT,
}

private data class MdListItem(
    val indent: Int,
    val ordered: Boolean,
    val ordinal: Int,
    val text: String,
    val checked: Boolean? = null,
)

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Quote(val bodyText: String, val alertKind: MarkdownAlertKind? = null) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Code(
        val language: String,
        val code: String,
        val closed: Boolean = true,
        val title: String? = null,
    ) : MdBlock
    data class ListGroup(val items: List<MdListItem>) : MdBlock
    data class Table(
        val headers: List<String>,
        val rows: List<List<String>>,
        val alignments: List<TableAlign?> = emptyList(),
    ) : MdBlock
    data object Rule : MdBlock
}

private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.*?)(?:\\s+#+)?\\s*$")
private val RULE_REGEX = Regex("^(?:---+|_{3,}|\\*{3,})\\s*$")
private val TABLE_SEP_REGEX = Regex("^\\|?\\s*:?-{3,}:?\\s*(?:\\|\\s*:?-{3,}:?\\s*)+\\|?$")
private val TASK_LIST_REGEX = Regex("^(\\s*)[-*+]\\s+\\[([ xX])]\\s+(.*)$")
private val BULLET_LIST_REGEX = Regex("^(\\s*)[-*+]\\s+(.*)$")
private val ORDERED_LIST_REGEX = Regex("^(\\s*)(\\d+)\\.\\s+(.*)$")
private val GITHUB_ALERT_REGEX = Regex("^\\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)]\\s*$", RegexOption.IGNORE_CASE)
private val FENCE_TITLE_REGEX = Regex("""(?:title|file|filename)\s*=\s*(?:"([^"]+)"|'([^']+)'|(\S+))""", RegexOption.IGNORE_CASE)

private fun parseGitHubAlertMarker(line: String): MarkdownAlertKind? {
    val match = GITHUB_ALERT_REGEX.matchEntire(line.trim()) ?: return null
    return when (match.groupValues[1].uppercase()) {
        "NOTE" -> MarkdownAlertKind.NOTE
        "TIP" -> MarkdownAlertKind.TIP
        "IMPORTANT" -> MarkdownAlertKind.IMPORTANT
        "WARNING" -> MarkdownAlertKind.WARNING
        "CAUTION" -> MarkdownAlertKind.CAUTION
        else -> null
    }
}

private fun parseCodeFenceInfo(info: String): Pair<String, String?> {
    val trimmed = info.trim()
    if (trimmed.isEmpty()) return "" to null
    val titleAttr = FENCE_TITLE_REGEX.find(trimmed)?.let { m ->
        m.groupValues[1].ifEmpty { m.groupValues[2].ifEmpty { m.groupValues[3] } }
    }
    val firstToken = trimmed.substringBefore(' ')
    if (titleAttr != null) {
        return firstToken.substringBefore(':') to titleAttr
    }
    val colonIdx = firstToken.indexOf(':')
    if (colonIdx in 1 until firstToken.lastIndex) {
        return firstToken.substring(0, colonIdx) to firstToken.substring(colonIdx + 1)
    }
    return firstToken to null
}

private fun splitTableCells(line: String): List<String> {
    var trimmed = line.trim()
    if (trimmed.startsWith("|")) trimmed = trimmed.substring(1)
    if (trimmed.endsWith("|") && !trimmed.endsWith("\\|")) trimmed = trimmed.dropLast(1)
    val cells = mutableListOf<String>()
    val cur = StringBuilder()
    var inCode = false
    var i = 0
    while (i < trimmed.length) {
        val ch = trimmed[i]
        when {
            ch == '\\' && i + 1 < trimmed.length && trimmed[i + 1] == '|' -> {
                cur.append('|')
                i += 2
            }
            ch == '`' -> {
                inCode = !inCode
                cur.append(ch)
                i++
            }
            ch == '|' && !inCode -> {
                cells.add(cur.toString().trim())
                cur.clear()
                i++
            }
            else -> {
                cur.append(ch)
                i++
            }
        }
    }
    cells.add(cur.toString().trim())
    return cells
}

private fun parseTableAlignments(line: String): List<TableAlign?> =
    splitTableCells(line).map { cell ->
        val t = cell.trim()
        val left = t.startsWith(":")
        val right = t.endsWith(":")
        when {
            left && right -> TableAlign.CENTER
            right -> TableAlign.RIGHT
            left -> TableAlign.LEFT
            else -> null
        }
    }

private fun codeFencePrefix(trimmed: String): String? {
    if (trimmed.startsWith("```")) {
        var count = 0
        while (count < trimmed.length && trimmed[count] == '`') count++
        return trimmed.substring(0, count)
    }
    if (trimmed.startsWith("~~~")) {
        var count = 0
        while (count < trimmed.length && trimmed[count] == '~') count++
        return trimmed.substring(0, count)
    }
    return null
}

private fun isClosingCodeFence(trimmed: String, openFence: String): Boolean {
    if (trimmed.isEmpty()) return false
    val fenceChar = openFence[0]
    if (trimmed[0] != fenceChar) return false
    var count = 0
    while (count < trimmed.length && trimmed[count] == fenceChar) count++
    return count >= openFence.length && trimmed.substring(count).isBlank()
}

/**
 * Incremental Markdown block parser for streaming replies: when [input] appends to the previous
 * text, already-committed prefix blocks separated by blank lines outside fenced code are reused
 * verbatim so streaming stays O(1) amortized instead of reparsing the entire message per token.
 */
private class IncrementalMarkdownParser {
    private var lastInput: String = ""
    private var committedEnd: Int = 0
    private var committedBlocks: List<MdBlock> = emptyList()
    private var lastResult: List<MdBlock> = emptyList()

    fun parse(input: String): List<MdBlock> {
        if (input == lastInput) return lastResult
        if (input.isBlank()) {
            lastInput = input
            committedEnd = 0
            committedBlocks = emptyList()
            lastResult = emptyList()
            return emptyList()
        }
        val canReuse = lastInput.isNotEmpty() &&
            committedEnd > 0 &&
            committedEnd <= input.length &&
            input.length >= lastInput.length &&
            input.startsWith(lastInput)
        if (!canReuse) {
            committedEnd = 0
            committedBlocks = emptyList()
        }

        val tail = parseMarkdownSlice(input, committedEnd)
        val combined = when {
            committedBlocks.isEmpty() -> tail.blocks
            tail.blocks.isEmpty() -> committedBlocks
            else -> ArrayList<MdBlock>(committedBlocks.size + tail.blocks.size).apply {
                addAll(committedBlocks)
                addAll(tail.blocks)
            }
        }
        if (tail.committedEndOffset > committedEnd) {
            if (tail.committedBlockCount > 0) {
                val next = ArrayList<MdBlock>(committedBlocks.size + tail.committedBlockCount)
                next.addAll(committedBlocks)
                for (i in 0 until tail.committedBlockCount) next.add(tail.blocks[i])
                committedBlocks = next
            }
            committedEnd = tail.committedEndOffset
        }
        lastInput = input
        lastResult = combined
        return combined
    }
}

private data class SliceParseResult(
    val blocks: List<MdBlock>,
    val committedBlockCount: Int,
    val committedEndOffset: Int,
)

private fun parseMarkdownSlice(input: String, startOffset: Int): SliceParseResult {
    if (startOffset >= input.length) return SliceParseResult(emptyList(), 0, startOffset)
    val result = mutableListOf<MdBlock>()
    val lines = ArrayList<String>()
    val nextOffsets = ArrayList<Int>()
    val hasNewlines = ArrayList<Boolean>()
    var pos = startOffset
    val len = input.length
    while (pos <= len) {
        val nl = input.indexOf('\n', pos)
        if (nl >= 0) {
            val end = if (nl > pos && input[nl - 1] == '\r') nl - 1 else nl
            lines.add(input.substring(pos, end))
            nextOffsets.add(nl + 1)
            hasNewlines.add(true)
            pos = nl + 1
            if (pos == len) break
        } else {
            lines.add(input.substring(pos, len))
            nextOffsets.add(len)
            hasNewlines.add(false)
            break
        }
    }

    val para = StringBuilder()
    val quoteBuf = mutableListOf<String>()
    val listBuf = mutableListOf<MdListItem>()
    var inCode = false
    var openFence = ""
    var codeLang = ""
    var codeTitle: String? = null
    val codeBuf = StringBuilder()
    var committedCount = 0
    var committedOffset = startOffset

    fun flushPara() {
        val text = para.toString().trim()
        if (text.isNotEmpty()) result.add(MdBlock.Paragraph(text))
        para.clear()
    }

    fun flushQuote() {
        if (quoteBuf.isNotEmpty()) {
            val alertKind = quoteBuf.firstOrNull()?.let { parseGitHubAlertMarker(it) }
            val bodyLines = if (alertKind != null) {
                quoteBuf.drop(1).dropWhile { it.isBlank() }
            } else {
                quoteBuf
            }
            if (alertKind != null || bodyLines.any { it.isNotBlank() }) {
                result.add(MdBlock.Quote(bodyText = bodyLines.joinToString("\n"), alertKind = alertKind))
            }
            quoteBuf.clear()
        }
    }

    fun flushList() {
        if (listBuf.isNotEmpty()) {
            result.add(MdBlock.ListGroup(listBuf.toList()))
            listBuf.clear()
        }
    }

    fun flushAllText() {
        flushPara()
        flushQuote()
        flushList()
    }

    fun markCommitted(lineIdx: Int) {
        if (hasNewlines[lineIdx] && nextOffsets[lineIdx] > committedOffset) {
            committedCount = result.size
            committedOffset = nextOffsets[lineIdx]
        }
    }

    var idx = 0
    while (idx < lines.size) {
        val line = lines[idx]
        val trimmed = line.trimStart()

        if (!inCode) {
            val fence = codeFencePrefix(trimmed)
            if (fence != null) {
                flushAllText()
                inCode = true
                openFence = fence
                val (lang, title) = parseCodeFenceInfo(trimmed.substring(fence.length))
                codeLang = lang
                codeTitle = title
                codeBuf.clear()
                idx++
                continue
            }
        } else {
            if (isClosingCodeFence(trimmed.trimEnd(), openFence)) {
                result.add(
                    MdBlock.Code(
                        language = codeLang,
                        code = codeBuf.toString().trimEnd('\n'),
                        closed = true,
                        title = codeTitle,
                    ),
                )
                inCode = false
                openFence = ""
                codeLang = ""
                codeTitle = null
                codeBuf.clear()
                markCommitted(idx)
                idx++
                continue
            }
            if (codeBuf.isNotEmpty()) codeBuf.append('\n')
            codeBuf.append(line)
            idx++
            continue
        }

        if (trimmed.isEmpty()) {
            flushAllText()
            markCommitted(idx)
            idx++
            continue
        }

        // GFM Table: current line has pipes and next line is separator row.
        if (
            idx + 1 < lines.size &&
            line.contains('|') &&
            TABLE_SEP_REGEX.matches(lines[idx + 1].trim())
        ) {
            flushAllText()
            val headers = splitTableCells(line)
            val alignments = parseTableAlignments(lines[idx + 1])
            val rows = mutableListOf<List<String>>()
            idx += 2
            while (idx < lines.size && lines[idx].trim().contains('|') && lines[idx].trim().isNotEmpty()) {
                rows.add(splitTableCells(lines[idx]))
                idx++
            }
            result.add(MdBlock.Table(headers = headers, rows = rows, alignments = alignments))
            continue
        }

        if (RULE_REGEX.matches(trimmed)) {
            flushAllText()
            result.add(MdBlock.Rule)
            markCommitted(idx)
            idx++
            continue
        }

        val headingMatch = HEADING_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            flushAllText()
            result.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim()))
            markCommitted(idx)
            idx++
            continue
        }

        if (trimmed.startsWith(">")) {
            flushPara()
            flushList()
            val content = trimmed.removePrefix(">").removePrefix(" ")
            quoteBuf.add(content)
            idx++
            continue
        } else {
            flushQuote()
        }

        val taskMatch = TASK_LIST_REGEX.matchEntire(line)
        if (taskMatch != null) {
            flushPara()
            val indent = taskMatch.groupValues[1].length / 2
            val checked = taskMatch.groupValues[2].equals("x", ignoreCase = true)
            listBuf.add(
                MdListItem(
                    indent = indent,
                    ordered = false,
                    ordinal = 0,
                    text = taskMatch.groupValues[3],
                    checked = checked,
                ),
            )
            idx++
            continue
        }

        val bulletMatch = BULLET_LIST_REGEX.matchEntire(line)
        if (bulletMatch != null) {
            flushPara()
            val indent = bulletMatch.groupValues[1].length / 2
            listBuf.add(
                MdListItem(
                    indent = indent,
                    ordered = false,
                    ordinal = 0,
                    text = bulletMatch.groupValues[2],
                ),
            )
            idx++
            continue
        }

        val orderedMatch = ORDERED_LIST_REGEX.matchEntire(line)
        if (orderedMatch != null) {
            flushPara()
            val indent = orderedMatch.groupValues[1].length / 2
            val ordinal = orderedMatch.groupValues[2].toIntOrNull() ?: 1
            listBuf.add(
                MdListItem(
                    indent = indent,
                    ordered = true,
                    ordinal = ordinal,
                    text = orderedMatch.groupValues[3],
                ),
            )
            idx++
            continue
        }

        flushList()
        if (para.isNotEmpty()) para.append('\n')
        para.append(line)
        idx++
    }

    if (inCode && codeBuf.isNotEmpty()) {
        result.add(
            MdBlock.Code(
                language = codeLang,
                code = codeBuf.toString().trimEnd('\n'),
                closed = false,
                title = codeTitle,
            ),
        )
    } else {
        flushAllText()
    }
    return SliceParseResult(
        blocks = result,
        committedBlockCount = committedCount,
        committedEndOffset = committedOffset,
    )
}

private val LINE_SUFFIX_REGEX = Regex("(?:#L(\\d+)(?:C\\d+)?(?:-L?\\d+(?:C\\d+)?)?|:(\\d+)(?::\\d+)?(?:-\\d+)?)$")
private val WINDOWS_ABS_REGEX = Regex("^[A-Za-z]:[\\\\/]")
private val WINDOWS_LEADING_SLASH_REGEX = Regex("^/[A-Za-z]:(?:[\\\\/]|$)")
private val URI_SCHEME_REGEX = Regex("^[a-z][a-z0-9+.-]*:", RegexOption.IGNORE_CASE)
private val BARE_URL_REGEX = Regex("https?://[^\\s<>()\\[\\]\"']+")

private fun safeUrlDecode(value: String): String =
    runCatching { URLDecoder.decode(value.replace("+", "%2B"), "UTF-8") }.getOrDefault(value)

private fun parseLinkTarget(rawHref: String, label: String): MdLinkTarget? {
    val href = rawHref.trim()
        .removePrefix("<")
        .removeSuffix(">")
        .substringBefore(" \"")
        .trim()
    if (href.isEmpty()) return null
    if (href.startsWith("http://", ignoreCase = true) ||
        href.startsWith("https://", ignoreCase = true) ||
        href.startsWith("mailto:", ignoreCase = true)
    ) {
        return MdLinkTarget.Web(href)
    }
    if (href.startsWith("file:", ignoreCase = true)) {
        var rest = href.substring(5)
        var fragment = ""
        val hash = rest.indexOf('#')
        if (hash >= 0) {
            fragment = rest.substring(hash)
            rest = rest.substring(0, hash)
        }
        rest = rest.substringBefore('?')
        if (rest.startsWith("//")) {
            rest = rest.substring(2)
            val slash = rest.indexOf('/')
            val host = if (slash < 0) rest else rest.substring(0, slash)
            val tail = if (slash < 0) "" else rest.substring(slash)
            rest = if (host.isEmpty() || host.equals("localhost", ignoreCase = true)) tail else "//$host$tail"
        }
        var path = safeUrlDecode(rest)
        if (WINDOWS_LEADING_SLASH_REGEX.containsMatchIn(path)) {
            path = path.substring(1).replace('/', '\\')
        }
        if (path.isEmpty() || path == "/") return null
        val combined = if (fragment.startsWith("#L")) path + fragment else path
        val lineMatch = LINE_SUFFIX_REGEX.find(combined)
        val line = lineMatch?.let { (it.groupValues[1].ifEmpty { it.groupValues[2] }).toIntOrNull() }
        val cleanPath = if (lineMatch != null && lineMatch.range.first > 0) {
            combined.substring(0, lineMatch.range.first)
        } else {
            combined
        }
        return MdLinkTarget.File(path = cleanPath, line = line, label = label)
    }
    // Scheme-less file path link (e.g. [Foo.kt](src/Foo.kt#L12))
    if (!URI_SCHEME_REGEX.containsMatchIn(href) || WINDOWS_ABS_REGEX.containsMatchIn(href)) {
        val decoded = safeUrlDecode(href)
        val lineMatch = LINE_SUFFIX_REGEX.find(decoded)
        val line = lineMatch?.let { (it.groupValues[1].ifEmpty { it.groupValues[2] }).toIntOrNull() }
        val cleanPath = if (lineMatch != null && lineMatch.range.first > 0) {
            decoded.substring(0, lineMatch.range.first)
        } else {
            decoded
        }
        return MdLinkTarget.File(path = cleanPath, line = line, label = label)
    }
    return null
}

/**
 * Finds the closing ')' of a Markdown link destination starting right after '(',
 * respecting balanced parentheses inside file paths or URLs.
 */
private fun findClosingLinkParen(text: String, openParenIdx: Int): Int {
    var depth = 0
    var i = openParenIdx
    while (i < text.length) {
        when (text[i]) {
            '\\' -> i++
            '(' -> depth++
            ')' -> {
                depth--
                if (depth == 0) return i
            }
            '\n' -> return -1
        }
        i++
    }
    return -1
}

private fun renderInlineMarkdown(
    text: String,
    c: dev.verre.mobile.ui.theme.VerreColors,
    inlineCodeSize: androidx.compose.ui.unit.TextUnit,
    onOpenLink: (MdLinkTarget) -> Unit,
): AnnotatedString = buildAnnotatedString {
    appendInlineRange(text, 0, text.length, c, inlineCodeSize, onOpenLink)
}

private fun AnnotatedString.Builder.appendInlineRange(
    text: String,
    start: Int,
    end: Int,
    c: dev.verre.mobile.ui.theme.VerreColors,
    inlineCodeSize: androidx.compose.ui.unit.TextUnit,
    onOpenLink: (MdLinkTarget) -> Unit,
) {
    var i = start
    while (i < end) {
        val ch = text[i]
        when {
            // Backslash escape for punctuation
            ch == '\\' && i + 1 < end && text[i + 1] in "\\`*_{}[]()#+-.!|~" -> {
                append(text[i + 1])
                i += 2
            }
            // Inline code span `...` — Kettu rounded pill via INLINE_CODE annotation
            ch == '`' -> {
                val close = text.indexOf('`', i + 1)
                if (close in (i + 1) until end) {
                    append("\u2009")
                    val codeStart = length
                    pushStringAnnotation("INLINE_CODE", "1")
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = inlineCodeSize,
                            color = c.inlineCodeText,
                        ),
                    ) {
                        append("\u2009${text.substring(i + 1, close)}\u2009")
                    }
                    pop()
                    if (length > codeStart) {
                        append("\u2009")
                    }
                    i = close + 1
                } else {
                    append(ch)
                    i++
                }
            }
            // Markdown link [label](url)
            ch == '[' -> {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket in (i + 1) until end && closeBracket + 1 < end && text[closeBracket + 1] == '(') {
                    val closeParen = findClosingLinkParen(text, closeBracket + 1)
                    if (closeParen in (closeBracket + 2) until end) {
                        val rawLabel = text.substring(i + 1, closeBracket)
                        val rawHref = text.substring(closeBracket + 2, closeParen)
                        val cleanLabel = rawLabel.replace("`", "")
                        val target = parseLinkTarget(rawHref, cleanLabel)
                        if (target != null) {
                            val linkStyle = when (target) {
                                is MdLinkTarget.Web -> SpanStyle(
                                    color = if (cleanLabel == target.url) c.control else c.ink,
                                    textDecoration = TextDecoration.Underline,
                                )
                                is MdLinkTarget.File -> SpanStyle(
                                    color = c.control,
                                    fontFamily = if (rawLabel.startsWith("`") && rawLabel.endsWith("`")) {
                                        FontFamily.Monospace
                                    } else {
                                        FontFamily.Default
                                    },
                                    background = c.controlTint,
                                    textDecoration = TextDecoration.Underline,
                                )
                            }
                            pushLink(
                                LinkAnnotation.Clickable(
                                    tag = "verre_link",
                                    styles = TextLinkStyles(style = linkStyle),
                                    linkInteractionListener = { onOpenLink(target) },
                                ),
                            )
                            append(cleanLabel.ifEmpty { rawHref })
                            pop()
                            i = closeParen + 1
                            continue
                        }
                    }
                }
                append(ch)
                i++
            }
            // Bare http(s):// URL
            (ch == 'h' || ch == 'H') &&
                (text.regionMatches(i, "https://", 0, 8, ignoreCase = true) ||
                    text.regionMatches(i, "http://", 0, 7, ignoreCase = true)) -> {
                val match = BARE_URL_REGEX.matchAt(text, i)
                if (match != null) {
                    val matchedEnd = minOf(match.range.last + 1, end)
                    val rawUrl = text.substring(i, matchedEnd).trimEnd('.', ',', ';', ':', '!', '?', ')', ']')
                    val target = MdLinkTarget.Web(rawUrl)
                    pushLink(
                        LinkAnnotation.Clickable(
                            tag = "verre_url",
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = c.control,
                                    textDecoration = TextDecoration.Underline,
                                ),
                            ),
                            linkInteractionListener = { onOpenLink(target) },
                        ),
                    )
                    append(rawUrl)
                    pop()
                    i += rawUrl.length
                } else {
                    append(ch)
                    i++
                }
            }
            // Strikethrough ~~text~~
            ch == '~' && i + 1 < end && text[i + 1] == '~' -> {
                val close = text.indexOf("~~", i + 2)
                if (close in (i + 2) until end) {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = c.ink3))
                    appendInlineRange(text, i + 2, close, c, inlineCodeSize, onOpenLink)
                    pop()
                    i = close + 2
                } else {
                    append("~~")
                    i += 2
                }
            }
            // Bold+Italic ***text***
            ch == '*' && i + 2 < end && text[i + 1] == '*' && text[i + 2] == '*' -> {
                val close = text.indexOf("***", i + 3)
                if (close in (i + 3) until end) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic, color = c.threadInk))
                    appendInlineRange(text, i + 3, close, c, inlineCodeSize, onOpenLink)
                    pop()
                    i = close + 3
                } else {
                    append("***")
                    i += 3
                }
            }
            // Bold **text**
            ch == '*' && i + 1 < end && text[i + 1] == '*' -> {
                val close = text.indexOf("**", i + 2)
                if (close in (i + 2) until end) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = c.threadInk))
                    appendInlineRange(text, i + 2, close, c, inlineCodeSize, onOpenLink)
                    pop()
                    i = close + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            // Bold __text__
            ch == '_' && i + 1 < end && text[i + 1] == '_' -> {
                val close = text.indexOf("__", i + 2)
                if (close in (i + 2) until end) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = c.threadInk))
                    appendInlineRange(text, i + 2, close, c, inlineCodeSize, onOpenLink)
                    pop()
                    i = close + 2
                } else {
                    append("__")
                    i += 2
                }
            }
            // Italic *text*
            ch == '*' && !(i + 1 < end && text[i + 1] == ' ') -> {
                val close = text.indexOf('*', i + 1)
                if (close in (i + 1) until end) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    appendInlineRange(text, i + 1, close, c, inlineCodeSize, onOpenLink)
                    pop()
                    i = close + 1
                } else {
                    append(ch)
                    i++
                }
            }
            else -> {
                append(ch)
                i++
            }
        }
    }
}
