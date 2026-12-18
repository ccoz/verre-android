package dev.verre.mobile.ui.components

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.delay
import java.net.URLDecoder

enum class VerreButtonStyle {
    InkFill,
    Primary,
    Subtle,
    Danger,
    Ghost,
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
 * Crisp 38.dp tactile circular icon button used in top bars, nested inside a 44.dp touch area.
 */
@Composable
fun VerreCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = VerrePalette.colors.ink,
    backgroundColor: Color = VerrePalette.colors.card,
    borderColor: Color = VerrePalette.colors.line,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f),
        label = "circleBtnScale",
    )

    Box(
        modifier = modifier
            .size(42.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .alpha(if (enabled) 1f else 0.42f)
                .clip(CircleShape)
                .background(backgroundColor)
                .border(0.5.dp, borderColor, CircleShape),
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
        VerreButtonStyle.Ghost -> Color.Transparent
    }
    val fg = when (style) {
        VerreButtonStyle.InkFill -> c.onFill
        VerreButtonStyle.Primary -> c.control
        VerreButtonStyle.Subtle -> c.ink
        VerreButtonStyle.Danger -> c.danger
        VerreButtonStyle.Ghost -> c.ink2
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
    leadingDotColor: Color? = null,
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
            } else if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor),
                )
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
 * Editorial lightweight Markdown renderer matching Verre Desktop's Markdown.tsx:
 * headings, GFM tables, nested bullet/ordered/task lists, horizontal rules, blockquotes,
 * clickable web and file:// links, bold/italic/strikethrough/inline-code spans,
 * and fenced code blocks with wrap toggle and copy action.
 */
@Composable
fun VerreMarkdown(
    text: String,
    modifier: Modifier = Modifier,
    onOpenLink: ((MdLinkTarget) -> Unit)? = null,
) {
    val c = VerrePalette.colors
    val uriHandler = LocalUriHandler.current
    val blocks = remember(text) { parseMarkdownBlocks(text) }

    val handleLink: (MdLinkTarget) -> Unit = { target ->
        if (onOpenLink != null) {
            onOpenLink(target)
        } else if (target is MdLinkTarget.Web) {
            runCatching { uriHandler.openUri(target.url) }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Code -> CodeBlockCard(language = block.language, code = block.code)
                is MdBlock.Rule -> {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = c.line,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 19.sp
                        2 -> 17.sp
                        3 -> 15.5.sp
                        else -> 14.5.sp
                    }
                    Text(
                        text = remember(block.text, c.isDark) {
                            renderInlineMarkdown(block.text, c, handleLink)
                        },
                        style = VerreType.prose.copy(
                            fontSize = size,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = (size.value + 6f).sp,
                        ),
                        color = c.ink,
                    )
                }
                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .heightIn(min = 20.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(c.lineStrong),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = remember(block.text, c.isDark) {
                                renderInlineMarkdown(block.text, c, handleLink)
                            },
                            style = VerreType.prose,
                            color = c.ink2,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is MdBlock.ListGroup -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        block.items.forEach { item ->
                            val startPad = (item.indent.coerceAtMost(3) * 14).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = startPad),
                                verticalAlignment = Alignment.Top,
                            ) {
                                val markerColor = when (item.checked) {
                                    true -> c.online
                                    false -> c.faint
                                    null -> c.ink3
                                }
                                Text(
                                    text = item.marker,
                                    style = VerreType.prose.copy(
                                        fontWeight = if (item.checked != null) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = markerColor,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                                Text(
                                    text = remember(item.text, c.isDark) {
                                        renderInlineMarkdown(item.text, c, handleLink)
                                    },
                                    style = VerreType.prose.copy(
                                        textDecoration = if (item.checked == true) TextDecoration.LineThrough else TextDecoration.None,
                                    ),
                                    color = if (item.checked == true) c.ink3 else c.prose,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                is MdBlock.Table -> {
                    MarkdownTableCard(table = block, onOpenLink = handleLink)
                }
                is MdBlock.Paragraph -> {
                    Text(
                        text = remember(block.text, c.isDark) {
                            renderInlineMarkdown(block.text, c, handleLink)
                        },
                        style = VerreType.prose,
                        color = c.prose,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownTableCard(
    table: MdBlock.Table,
    onOpenLink: (MdLinkTarget) -> Unit,
) {
    val c = VerrePalette.colors
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400)
            copied = false
        }
    }

    val colCount = maxOf(
        table.headers.size,
        table.rows.maxOfOrNull { it.size } ?: 0,
    ).coerceAtLeast(1)

    // Estimate natural width per column so compact 2-column tables (e.g. Direction | Meaning)
    // fill the mobile width proportionally without awkward horizontal scrolling.
    val colMaxChars = remember(table, colCount) {
        IntArray(colCount) { col ->
            val headerLen = table.headers.getOrNull(col)?.length ?: 0
            val bodyLen = table.rows.maxOfOrNull { it.getOrNull(col)?.length ?: 0 } ?: 0
            maxOf(headerLen, bodyLen, 4)
        }
    }
    val fitWidth = colCount <= 2

    val copyMarkdown: () -> Unit = {
        val md = buildString {
            append("| ").append(table.headers.joinToString(" | ")).append(" |\n")
            append("| ").append(List(colCount) { "---" }.joinToString(" | ")).append(" |\n")
            table.rows.forEach { row ->
                append("| ").append(row.joinToString(" | ")).append(" |\n")
            }
        }
        clipboard.setText(AnnotatedString(md.trimEnd()))
        copied = true
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.codeBlock)
            .border(0.75.dp, c.line, RoundedCornerShape(12.dp)),
    ) {
        Column(
            modifier = if (fitWidth) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            },
        ) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.card),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (col in 0 until colCount) {
                    val cell = table.headers.getOrNull(col).orEmpty()
                    val cellMod = if (fitWidth) {
                        val w = colMaxChars[col].coerceIn(6, 36).toFloat()
                        Modifier
                            .weight(w)
                            .padding(
                                start = 12.dp,
                                end = if (col == colCount - 1) 34.dp else 10.dp,
                                top = 9.dp,
                                bottom = 9.dp,
                            )
                    } else {
                        val dpWidth = (colMaxChars[col] * 8 + 28).coerceIn(96, 210).dp
                        Modifier
                            .width(dpWidth)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    }
                    Box(modifier = cellMod) {
                        Text(
                            text = remember(cell, c.isDark) { renderInlineMarkdown(cell, c, onOpenLink) },
                            style = VerreType.facts.copy(fontWeight = FontWeight.SemiBold),
                            color = c.ink,
                        )
                    }
                }
            }
            VerreHairlineDivider()
            // Body rows
            table.rows.forEachIndexed { rowIdx, row ->
                if (rowIdx > 0) VerreHairlineDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    for (col in 0 until colCount) {
                        val cell = row.getOrNull(col).orEmpty()
                        val cellMod = if (fitWidth) {
                            val w = colMaxChars[col].coerceIn(6, 36).toFloat()
                            Modifier
                                .weight(w)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        } else {
                            val dpWidth = (colMaxChars[col] * 8 + 28).coerceIn(96, 210).dp
                            Modifier
                                .width(dpWidth)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        }
                        Box(modifier = cellMod) {
                            Text(
                                text = remember(cell, c.isDark) { renderInlineMarkdown(cell, c, onOpenLink) },
                                style = VerreType.facts,
                                color = c.prose,
                            )
                        }
                    }
                }
            }
        }

        // Unobtrusive copy button anchored top-right of the header row
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 5.dp, end = 6.dp)
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = copyMarkdown),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                contentDescription = "Copy table",
                tint = if (copied) c.online else c.faint,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

private val CODE_KEYWORDS = setOf(
    "const", "let", "var", "function", "return", "async", "await", "import", "export", "from",
    "if", "else", "for", "while", "switch", "case", "break", "continue", "try", "catch", "throw",
    "new", "class", "interface", "type", "extends", "implements", "typeof", "in", "of",
    "fun", "val", "object", "data", "sealed", "when", "override", "private", "public", "internal",
    "pub", "fn", "struct", "enum", "impl", "trait", "match", "use", "mod", "mut", "ref", "self",
    "def", "lambda", "with", "as", "yield", "pass", "elif", "and", "or", "not",
    "true", "false", "null", "nil", "undefined", "None", "Some", "Ok", "Err",
)

private val CODE_TOKEN_REGEX = Regex(
    """(//[^\n]*|/\*[\s\S]*?\*/|#[^\n]*)|("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`)|\b(\d+(?:\.\d+)?)\b|\b([A-Za-z_][A-Za-z0-9_]*)\b""",
)

private fun highlightCodeSnippet(
    code: String,
    isDark: Boolean,
    baseColor: Color,
    commentColor: Color,
): AnnotatedString {
    if (code.length > 16_000) return AnnotatedString(code)
    val kwColor = if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
    val strColor = if (isDark) Color(0xFF7DD3A8) else Color(0xFF0F766E)
    val numColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val fnColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)

    return buildAnnotatedString {
        var cursor = 0
        for (m in CODE_TOKEN_REGEX.findAll(code)) {
            if (m.range.first > cursor) {
                pushStyle(SpanStyle(color = baseColor))
                append(code.substring(cursor, m.range.first))
                pop()
            }
            val token = m.value
            val color = when {
                m.groups[1] != null -> commentColor
                m.groups[2] != null -> strColor
                m.groups[3] != null -> numColor
                m.groups[4] != null -> {
                    val nextIdx = m.range.last + 1
                    val nextChar = if (nextIdx < code.length) code[nextIdx] else ' '
                    when {
                        token in CODE_KEYWORDS -> kwColor
                        nextChar == '(' -> fnColor
                        else -> baseColor
                    }
                }
                else -> baseColor
            }
            pushStyle(SpanStyle(color = color))
            append(token)
            pop()
            cursor = m.range.last + 1
        }
        if (cursor < code.length) {
            pushStyle(SpanStyle(color = baseColor))
            append(code.substring(cursor))
            pop()
        }
    }
}

@Composable
private fun CodeBlockCard(language: String?, code: String) {
    val c = VerrePalette.colors
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var wrapped by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    val highlighted = remember(code, c.isDark) {
        highlightCodeSnippet(
            code = code,
            isDark = c.isDark,
            baseColor = c.ink,
            commentColor = c.faint,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.codeBlock)
            .border(0.75.dp, c.line, RoundedCornerShape(12.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.card)
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = language?.ifBlank { "text" } ?: "text",
                style = VerreType.monoSmall,
                color = c.ink3,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (wrapped) c.subtle else Color.Transparent)
                    .clickable { wrapped = !wrapped },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.WrapText,
                    contentDescription = if (wrapped) "Unwrap code" else "Wrap code",
                    tint = if (wrapped) c.ink else c.faint,
                    modifier = Modifier.size(14.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = "Copy code",
                    tint = if (copied) c.online else c.faint,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        VerreHairlineDivider()
        Text(
            text = highlighted,
            style = VerreType.mono,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (wrapped) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                .padding(12.dp),
        )
    }
}

private data class MdListItem(
    val indent: Int,
    val marker: String,
    val text: String,
    val checked: Boolean? = null,
)

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Code(val language: String?, val code: String) : MdBlock
    data class ListGroup(val items: List<MdListItem>) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Rule : MdBlock
}

private val HEADING_REGEX = Regex("^(#{1,4})\\s+(.*)$")
private val RULE_REGEX = Regex("^(?:---+|_{3,}|\\*{3,})\\s*$")
private val TABLE_SEP_REGEX = Regex("^\\|?\\s*:?-{3,}:?\\s*(?:\\|\\s*:?-{3,}:?\\s*)+\\|?$")
private val TASK_LIST_REGEX = Regex("^(\\s*)[-*+]\\s+\\[([ xX])]\\s+(.*)$")
private val BULLET_LIST_REGEX = Regex("^(\\s*)[-*+]\\s+(.*)$")
private val ORDERED_LIST_REGEX = Regex("^(\\s*)(\\d+)\\.\\s+(.*)$")

private fun splitTableCells(line: String): List<String> {
    var trimmed = line.trim()
    if (trimmed.startsWith("|")) trimmed = trimmed.substring(1)
    if (trimmed.endsWith("|")) trimmed = trimmed.dropLast(1)
    return trimmed.split('|').map { it.trim() }
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val result = mutableListOf<MdBlock>()
    val lines = input.lines()
    val para = StringBuilder()
    val quoteBuf = StringBuilder()
    val listBuf = mutableListOf<MdListItem>()
    var inCode = false
    var codeLang: String? = null
    val codeBuf = StringBuilder()

    fun flushPara() {
        val text = para.toString().trim()
        if (text.isNotEmpty()) result.add(MdBlock.Paragraph(text))
        para.clear()
    }

    fun flushQuote() {
        val text = quoteBuf.toString().trim()
        if (text.isNotEmpty()) result.add(MdBlock.Quote(text))
        quoteBuf.clear()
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

    var idx = 0
    while (idx < lines.size) {
        val line = lines[idx]
        val trimmed = line.trimStart()

        if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
            val fence = trimmed.take(3)
            if (!inCode) {
                flushAllText()
                inCode = true
                codeLang = trimmed.removePrefix(fence).trim().ifEmpty { null }
                codeBuf.clear()
            } else {
                result.add(MdBlock.Code(codeLang, codeBuf.toString().trimEnd('\n')))
                inCode = false
                codeLang = null
                codeBuf.clear()
            }
            idx++
            continue
        }

        if (inCode) {
            if (codeBuf.isNotEmpty()) codeBuf.append('\n')
            codeBuf.append(line)
            idx++
            continue
        }

        if (trimmed.isEmpty()) {
            flushAllText()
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
            val rows = mutableListOf<List<String>>()
            idx += 2
            while (idx < lines.size && lines[idx].trim().contains('|') && lines[idx].trim().isNotEmpty()) {
                rows.add(splitTableCells(lines[idx]))
                idx++
            }
            result.add(MdBlock.Table(headers, rows))
            continue
        }

        if (RULE_REGEX.matches(trimmed)) {
            flushAllText()
            result.add(MdBlock.Rule)
            idx++
            continue
        }

        val headingMatch = HEADING_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            flushAllText()
            result.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            idx++
            continue
        }

        if (trimmed.startsWith(">")) {
            flushPara()
            flushList()
            val content = trimmed.removePrefix(">").removePrefix(" ")
            if (quoteBuf.isNotEmpty()) quoteBuf.append('\n')
            quoteBuf.append(content)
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
                    marker = if (checked) "☑" else "☐",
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
                    marker = if (indent == 0) "•" else "◦",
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
            listBuf.add(
                MdListItem(
                    indent = indent,
                    marker = "${orderedMatch.groupValues[2]}.",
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
        result.add(MdBlock.Code(codeLang, codeBuf.toString().trimEnd('\n')))
    } else {
        flushAllText()
    }
    return result
}

private val LINE_SUFFIX_REGEX = Regex("(?:#L(\\d+)(?:C\\d+)?(?:-L?\\d+(?:C\\d+)?)?|:(\\d+)(?::\\d+)?(?:-\\d+)?)$")
private val WINDOWS_ABS_REGEX = Regex("^[A-Za-z]:[\\\\/]")
private val BARE_URL_REGEX = Regex("^https?://[^\\s<>()\\[\\]\"']+")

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
        if (Regex("^/[A-Za-z]:(?:[\\\\/]|$)").containsMatchIn(path)) {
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
    if (!Regex("^[a-z][a-z0-9+.-]*:", RegexOption.IGNORE_CASE).containsMatchIn(href) ||
        WINDOWS_ABS_REGEX.containsMatchIn(href)
    ) {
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
    onOpenLink: (MdLinkTarget) -> Unit,
): AnnotatedString = buildAnnotatedString {
    appendInlineRange(text, 0, text.length, c, onOpenLink)
}

private fun AnnotatedString.Builder.appendInlineRange(
    text: String,
    start: Int,
    end: Int,
    c: dev.verre.mobile.ui.theme.VerreColors,
    onOpenLink: (MdLinkTarget) -> Unit,
) {
    var i = start
    while (i < end) {
        val ch = text[i]
        when {
            // Inline code span `...`
            ch == '`' -> {
                val close = text.indexOf('`', i + 1)
                if (close in (i + 1) until end) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.5.sp,
                            background = c.inlineCodeBg,
                            color = c.inlineCodeText,
                        ),
                    )
                    append(" ${text.substring(i + 1, close)} ")
                    pop()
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
                                    color = c.control,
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
                val match = BARE_URL_REGEX.find(text.substring(i, end))
                if (match != null) {
                    val rawUrl = match.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']')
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
                    appendInlineRange(text, i + 2, close, c, onOpenLink)
                    pop()
                    i = close + 2
                } else {
                    append("~~")
                    i += 2
                }
            }
            // Bold **text**
            ch == '*' && i + 1 < end && text[i + 1] == '*' -> {
                val close = text.indexOf("**", i + 2)
                if (close in (i + 2) until end) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = c.ink))
                    appendInlineRange(text, i + 2, close, c, onOpenLink)
                    pop()
                    i = close + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            // Italic *text*
            ch == '*' && !(i + 1 < end && text[i + 1] == ' ') -> {
                val close = text.indexOf('*', i + 1)
                if (close in (i + 1) until end) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    appendInlineRange(text, i + 1, close, c, onOpenLink)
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
