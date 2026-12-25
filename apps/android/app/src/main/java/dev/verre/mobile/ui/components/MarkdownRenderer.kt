package dev.verre.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Code(val lang: String, val code: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class ListItem(val depth: Int, val marker: String, val text: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Rule : MdBlock
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").split('\n')
    val out = mutableListOf<MdBlock>()
    val para = mutableListOf<String>()

    fun flushPara() {
        if (para.isNotEmpty()) {
            out.add(MdBlock.Paragraph(para.joinToString("\n")))
            para.clear()
        }
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // Fenced code block
        if (trimmed.startsWith("```")) {
            flushPara()
            val lang = trimmed.removePrefix("```").trim().split(' ').firstOrNull().orEmpty()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            out.add(MdBlock.Code(lang, codeLines.joinToString("\n")))
            i++
            continue
        }

        // Blank line
        if (trimmed.isEmpty()) {
            flushPara()
            i++
            continue
        }

        // Horizontal rule
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushPara()
            out.add(MdBlock.Rule)
            i++
            continue
        }

        // Heading
        val headingMatch = Regex("^(#{1,4})\\s+(.+)$").find(trimmed)
        if (headingMatch != null) {
            flushPara()
            out.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }

        // Blockquote
        if (trimmed.startsWith(">")) {
            flushPara()
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                i++
            }
            out.add(MdBlock.Quote(quoteLines.joinToString("\n")))
            continue
        }

        // Table (header | sep | rows)
        if (trimmed.contains('|') && i + 1 < lines.size && isTableSeparator(lines[i + 1])) {
            flushPara()
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains('|') && lines[i].trim().isNotEmpty()) {
                rows.add(splitTableRow(lines[i].trim()))
                i++
            }
            out.add(MdBlock.Table(headers, rows))
            continue
        }

        // List item (unordered, task, or ordered)
        val listMatch = Regex("^(\\s*)(?:([-*+])|(\\d+\\.))\\s+(.*)$").find(line)
        if (listMatch != null) {
            flushPara()
            val indent = (listMatch.groupValues[1].length / 2).coerceIn(0, 4)
            val ordered = listMatch.groupValues[3]
            var content = listMatch.groupValues[4]
            val marker = when {
                ordered.isNotEmpty() -> ordered
                content.startsWith("[x] ") || content.startsWith("[X] ") -> {
                    content = content.substring(4)
                    "☑"
                }
                content.startsWith("[ ] ") -> {
                    content = content.substring(4)
                    "☐"
                }
                else -> "•"
            }
            out.add(MdBlock.ListItem(indent, marker, content))
            i++
            continue
        }

        para.add(line)
        i++
    }
    flushPara()
    return out
}

private fun isTableSeparator(line: String): Boolean {
    val t = line.trim().trim('|').trim()
    if (!t.contains('-')) return false
    return t.split('|').all { cell ->
        val c = cell.trim()
        c.isNotEmpty() && c.all { it == '-' || it == ':' }
    }
}

private fun splitTableRow(line: String): List<String> =
    line.trim().trim('|').split('|').map { it.trim() }

@Composable
private fun buildInlineStyled(
    text: String,
    baseColor: Color,
    accentColor: Color,
    codeBg: Color,
    codeFg: Color,
    mutedColor: Color,
): AnnotatedString = remember(text, baseColor, accentColor, codeBg, codeFg, mutedColor) {
    buildAnnotatedString {
        var i = 0
        val n = text.length
        while (i < n) {
            // Inline code `...`
            if (text[i] == '`') {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            color = codeFg,
                            background = codeBg,
                        ),
                    )
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                    continue
                }
            }
            // Bold **...**
            if (i + 1 < n && text[i] == '*' && text[i + 1] == '*') {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                    continue
                }
            }
            // Strikethrough ~~...~~
            if (i + 1 < n && text[i] == '~' && text[i + 1] == '~') {
                val end = text.indexOf("~~", i + 2)
                if (end > i + 2) {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = mutedColor))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                    continue
                }
            }
            // Italic *...*
            if (text[i] == '*' && (i + 1 < n && text[i + 1] != ' ' && text[i + 1] != '*')) {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                    continue
                }
            }
            // Link [label](url)
            if (text[i] == '[') {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket > i + 1 && closeBracket + 1 < n && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen > closeBracket + 2) {
                        val label = text.substring(i + 1, closeBracket)
                        pushStyle(
                            SpanStyle(
                                color = accentColor,
                                fontWeight = FontWeight.Medium,
                                textDecoration = TextDecoration.Underline,
                            ),
                        )
                        append(label)
                        pop()
                        i = closeParen + 1
                        continue
                    }
                }
            }
            append(text[i])
            i++
        }
    }
}

/**
 * Exact 1:1 visual port of `verre-remote/apps/desktop/src/markdown.rs::render_markdown`.
 */
@Composable
fun VerreMarkdown(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = VerrePalette.colors.foreground,
    onToast: ((String) -> Unit)? = null,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val clipboard = LocalClipboardManager.current
    val blocks = remember(text) { parseMarkdownBlocks(text) }

    if (blocks.isEmpty()) {
        SelectionContainer {
            Text(
                text = text,
                style = VerreType.prose,
                color = textColor,
                modifier = modifier.fillMaxWidth(),
            )
        }
        return
    }

    SelectionContainer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (block in blocks) {
                when (block) {
                    is MdBlock.Heading -> {
                        val style = when (block.level) {
                            1 -> VerreType.h1
                            2 -> VerreType.h2
                            3 -> VerreType.h3
                            else -> VerreType.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = buildInlineStyled(block.text, textColor, c.accent, c.inlineCodeBg, c.inlineCodeFg, c.mutedForeground),
                            style = style,
                            color = textColor,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    is MdBlock.Paragraph -> {
                        Text(
                            text = buildInlineStyled(block.text, textColor, c.accent, c.inlineCodeBg, c.inlineCodeFg, c.mutedForeground),
                            style = VerreType.prose,
                            color = textColor,
                        )
                    }

                    is MdBlock.Quote -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .clip(RoundedCornerShape(VerreRadius.sm))
                                .background(c.muted)
                                .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(c.accent),
                            )
                            Text(
                                text = buildInlineStyled(block.text, c.mutedForeground, c.accent, c.inlineCodeBg, c.inlineCodeFg, c.mutedForeground),
                                style = VerreType.body,
                                color = c.mutedForeground,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    is MdBlock.ListItem -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (block.depth * 16).dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = block.marker,
                                style = VerreType.prose,
                                color = c.mutedForeground,
                                modifier = Modifier.width(20.dp),
                            )
                            Text(
                                text = buildInlineStyled(block.text, textColor, c.accent, c.inlineCodeBg, c.inlineCodeFg, c.mutedForeground),
                                style = VerreType.prose,
                                color = textColor,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    is MdBlock.Table -> {
                        val shape = RoundedCornerShape(10.dp)
                        val colCount = maxOf(block.headers.size, block.rows.maxOfOrNull { it.size } ?: 0, 1)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(c.surface)
                                .border(1.dp, c.border, shape),
                        ) {
                            if (block.headers.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(c.codeHeaderBg)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    for (col in 0 until colCount) {
                                        Text(
                                            text = block.headers.getOrElse(col) { "" },
                                            style = VerreType.smMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.foreground,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                if (block.rows.isNotEmpty()) VerreDivider()
                            }
                            block.rows.forEachIndexed { rIdx, row ->
                                if (rIdx > 0) VerreDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    for (col in 0 until colCount) {
                                        Text(
                                            text = buildInlineStyled(
                                                row.getOrElse(col) { "" },
                                                c.foreground,
                                                c.accent,
                                                c.inlineCodeBg,
                                                c.inlineCodeFg,
                                                c.mutedForeground,
                                            ),
                                            style = VerreType.sm,
                                            color = c.foreground,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is MdBlock.Code -> {
                        val shape = RoundedCornerShape(10.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(c.codeBg)
                                .border(1.dp, c.border, shape),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(c.codeHeaderBg)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = block.lang.ifEmpty { "text" },
                                    style = VerreType.monoSm,
                                    color = c.mutedForeground,
                                    modifier = Modifier.weight(1f),
                                )
                                VerreIconButton(
                                    icon = Icons.Outlined.ContentCopy,
                                    contentDescription = s.actionCopy,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(block.code))
                                        onToast?.invoke(s.timelineCopiedCode)
                                    },
                                    size = 26.dp,
                                    iconSize = 14.dp,
                                )
                            }
                            VerreDivider()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = block.code,
                                    style = VerreType.mono,
                                    color = c.foreground,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    MdBlock.Rule -> VerreDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    }
}

enum class DiffLineKind { Header, Hunk, Add, Del, Context }

/**
 * Classifies each line in a unified diff without mistaking changed lines starting with
 * `+++` or `---` inside a hunk for file headers (matching Verre commit b861274 / verre-remote).
 */
fun classifyUnifiedDiffLines(diffText: String): List<Pair<DiffLineKind, String>> {
    val lines = diffText.lines()
    val hasHunk = lines.any { it.startsWith("@@") }
    var inHunk = false
    val out = ArrayList<Pair<DiffLineKind, String>>(lines.size)
    for (line in lines) {
        if (!hasHunk) {
            val kind = when {
                line.startsWith('+') -> DiffLineKind.Add
                line.startsWith('-') -> DiffLineKind.Del
                else -> DiffLineKind.Context
            }
            out.add(kind to line)
            continue
        }
        when {
            line.startsWith("diff --git") -> {
                inHunk = false
                out.add(DiffLineKind.Header to line)
            }
            line.startsWith("@@") -> {
                inHunk = true
                out.add(DiffLineKind.Hunk to line)
            }
            !inHunk && (line.startsWith("--- ") || line.startsWith("+++ ") || line.startsWith("index ")) -> {
                out.add(DiffLineKind.Header to line)
            }
            line.startsWith('+') -> out.add(DiffLineKind.Add to line)
            line.startsWith('-') -> out.add(DiffLineKind.Del to line)
            else -> out.add(DiffLineKind.Context to line)
        }
    }
    return out
}

/**
 * Exact 1:1 visual port of `verre-remote/apps/desktop/src/markdown.rs::render_unified_diff`.
 */
@Composable
fun VerreUnifiedDiff(
    diffText: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 220,
) {
    val c = VerrePalette.colors
    val classified = remember(diffText) { classifyUnifiedDiffLines(diffText) }
    val shown = if (classified.size > maxLines) classified.take(maxLines) else classified
    val truncatedCount = (classified.size - shown.size).coerceAtLeast(0)

    SelectionContainer {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                for ((kind, line) in shown) {
                    val (bg, fg) = when (kind) {
                        DiffLineKind.Hunk -> c.diffHunkBg to c.diffHunkFg
                        DiffLineKind.Add -> c.diffAddBg to c.diffAddFg
                        DiffLineKind.Del -> c.diffDelBg to c.diffDelFg
                        DiffLineKind.Header -> Color.Transparent to c.mutedForeground
                        DiffLineKind.Context -> Color.Transparent to c.foreground
                    }
                    Text(
                        text = line.ifEmpty { " " },
                        style = VerreType.monoSm,
                        color = fg,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bg)
                            .padding(horizontal = 8.dp, vertical = 1.dp),
                    )
                }
                if (truncatedCount > 0) {
                    Text(
                        text = "… +$truncatedCount more lines",
                        style = VerreType.monoSm,
                        color = c.mutedForeground,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
