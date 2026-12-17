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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.delay

enum class VerreButtonStyle {
    InkFill,
    Primary,
    Subtle,
    Danger,
    Ghost,
}

/**
 * Clean floating grouped card with whisper-thin hairline border and 18.dp radius.
 */
@Composable
fun VerreCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = VerrePalette.colors.card,
    borderColor: Color = VerrePalette.colors.lineSubtle,
    cornerRadius: Dp = 18.dp,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(0.5.dp, borderColor),
        shadowElevation = if (VerrePalette.colors.isDark) 0.dp else 0.75.dp,
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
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
            if (leadingDotColor != null) {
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

/**
 * Editorial lightweight Markdown renderer supporting headings, bullet/ordered lists,
 * blockquotes, bold/italic/inline-code spans, and fenced code blocks with copy action.
 */
@Composable
fun VerreMarkdown(
    text: String,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val blocks = remember(text) { parseMarkdownBlocks(text) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Code -> CodeBlockCard(language = block.language, code = block.code)
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 19.sp
                        2 -> 17.sp
                        else -> 15.5.sp
                    }
                    Text(
                        text = remember(block.text, c.isDark) { renderInlineMarkdown(block.text, c) },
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
                            text = remember(block.text, c.isDark) { renderInlineMarkdown(block.text, c) },
                            style = VerreType.prose,
                            color = c.ink2,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is MdBlock.Paragraph -> {
                    Text(
                        text = remember(block.text, c.isDark) { renderInlineMarkdown(block.text, c) },
                        style = VerreType.prose,
                        color = c.prose,
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(language: String?, code: String) {
    val c = VerrePalette.colors
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.codeBlock)
            .border(0.5.dp, c.lineSubtle, RoundedCornerShape(12.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = language?.ifBlank { "code" } ?: "code",
                style = VerreType.monoSmall,
                color = c.faint,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = "Copy code",
                    tint = if (copied) c.online else c.faint,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = if (copied) "Copied" else "Copy",
                    style = VerreType.caption,
                    color = if (copied) c.online else c.faint,
                )
            }
        }
        VerreHairlineDivider()
        Text(
            text = code,
            style = VerreType.mono,
            color = c.ink,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp),
        )
    }
}

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Code(val language: String?, val code: String) : MdBlock
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val result = mutableListOf<MdBlock>()
    val lines = input.lines()
    val para = StringBuilder()
    var inCode = false
    var codeLang: String? = null
    val codeBuf = StringBuilder()

    fun flushPara() {
        val text = para.toString().trim()
        if (text.isNotEmpty()) result.add(MdBlock.Paragraph(text))
        para.clear()
    }

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                flushPara()
                inCode = true
                codeLang = trimmed.removePrefix("```").trim().ifEmpty { null }
                codeBuf.clear()
            } else {
                result.add(MdBlock.Code(codeLang, codeBuf.toString().trimEnd('\n')))
                inCode = false
                codeLang = null
                codeBuf.clear()
            }
            continue
        }
        if (inCode) {
            if (codeBuf.isNotEmpty()) codeBuf.append('\n')
            codeBuf.append(line)
            continue
        }
        if (trimmed.isEmpty()) {
            flushPara()
            continue
        }
        val headingMatch = Regex("^(#{1,3})\\s+(.*)$").matchEntire(trimmed)
        if (headingMatch != null) {
            flushPara()
            result.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            continue
        }
        if (trimmed.startsWith("> ")) {
            flushPara()
            result.add(MdBlock.Quote(trimmed.removePrefix("> ")))
            continue
        }
        val formattedLine = if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
            "•  " + trimmed.substring(2)
        } else {
            line
        }
        if (para.isNotEmpty()) para.append('\n')
        para.append(formattedLine)
    }
    if (inCode && codeBuf.isNotEmpty()) {
        result.add(MdBlock.Code(codeLang, codeBuf.toString().trimEnd('\n')))
    } else {
        flushPara()
    }
    return result
}

private fun renderInlineMarkdown(text: String, c: dev.verre.mobile.ui.theme.VerreColors): AnnotatedString =
    buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i + 1) {
                        pushStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.5.sp,
                                background = c.inlineCodeBg,
                                color = c.inlineCodeText,
                            ),
                        )
                        append(" ${text.substring(i + 1, end)} ")
                        pop()
                        i = end + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end > i + 2) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = c.ink))
                        append(text.substring(i + 2, end))
                        pop()
                        i = end + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }
                text[i] == '*' && !text.startsWith("* ", i) -> {
                    val end = text.indexOf('*', i + 1)
                    if (end > i + 1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(text.substring(i + 1, end))
                        pop()
                        i = end + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
