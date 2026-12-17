package dev.verre.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.verre.mobile.ffi.FfiConfigCategory
import dev.verre.mobile.ffi.FfiConfigChoice
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.delay

enum class DiffLineKind { ADD, DEL, CTX, HUNK }

data class DiffLine(val kind: DiffLineKind, val text: String)

data class DiffStats(val adds: Int, val dels: Int) {
    val total: Int get() = adds + dels
}

fun buildDiffLines(
    unifiedDiff: String?,
    oldText: String?,
    newText: String?,
): List<DiffLine> {
    if (!unifiedDiff.isNullOrBlank()) {
        val out = ArrayList<DiffLine>()
        for (line in unifiedDiff.lines()) {
            when {
                line.startsWith("diff --git ") ||
                    line.startsWith("index ") ||
                    line.startsWith("--- ") ||
                    line.startsWith("+++ ") -> continue
                line.startsWith("@@") -> out.add(DiffLine(DiffLineKind.HUNK, line))
                line.startsWith("+") -> out.add(DiffLine(DiffLineKind.ADD, line.drop(1)))
                line.startsWith("-") -> out.add(DiffLine(DiffLineKind.DEL, line.drop(1)))
                line.startsWith(" ") -> out.add(DiffLine(DiffLineKind.CTX, line.drop(1)))
                else -> out.add(DiffLine(DiffLineKind.CTX, line))
            }
        }
        return out
    }

    if (oldText == null && newText == null) return emptyList()
    val a = if (oldText.isNullOrEmpty()) emptyList() else oldText.lines()
    val b = if (newText.isNullOrEmpty()) emptyList() else newText.lines()
    if (a.isEmpty()) return b.map { DiffLine(DiffLineKind.ADD, it) }
    if (b.isEmpty()) return a.map { DiffLine(DiffLineKind.DEL, it) }

    // Guard against quadratic memory/CPU on very large files.
    if (a.size * b.size > 160_000) {
        val out = ArrayList<DiffLine>(a.size + b.size)
        a.forEach { out.add(DiffLine(DiffLineKind.DEL, it)) }
        b.forEach { out.add(DiffLine(DiffLineKind.ADD, it)) }
        return out
    }

    // Trim common prefix and suffix before running LCS.
    var prefix = 0
    val minLen = minOf(a.size, b.size)
    while (prefix < minLen && a[prefix] == b[prefix]) prefix++
    var suffix = 0
    while (suffix < minLen - prefix && a[a.size - 1 - suffix] == b[b.size - 1 - suffix]) suffix++

    val midA = a.subList(prefix, a.size - suffix)
    val midB = b.subList(prefix, b.size - suffix)
    val n = midA.size
    val m = midB.size

    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in n - 1 downTo 0) {
        for (j in m - 1 downTo 0) {
            dp[i][j] = if (midA[i] == midB[j]) {
                dp[i + 1][j + 1] + 1
            } else {
                maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
    }

    val raw = ArrayList<DiffLine>(a.size + b.size)
    for (i in 0 until prefix) raw.add(DiffLine(DiffLineKind.CTX, a[i]))
    var i = 0
    var j = 0
    while (i < n && j < m) {
        when {
            midA[i] == midB[j] -> {
                raw.add(DiffLine(DiffLineKind.CTX, midA[i]))
                i++
                j++
            }
            dp[i + 1][j] >= dp[i][j + 1] -> {
                raw.add(DiffLine(DiffLineKind.DEL, midA[i]))
                i++
            }
            else -> {
                raw.add(DiffLine(DiffLineKind.ADD, midB[j]))
                j++
            }
        }
    }
    while (i < n) raw.add(DiffLine(DiffLineKind.DEL, midA[i++]))
    while (j < m) raw.add(DiffLine(DiffLineKind.ADD, midB[j++]))
    for (k in a.size - suffix until a.size) raw.add(DiffLine(DiffLineKind.CTX, a[k]))

    return collapseDiffContext(raw, contextRadius = 3)
}

private fun collapseDiffContext(lines: List<DiffLine>, contextRadius: Int): List<DiffLine> {
    val changed = lines.indices.filter { lines[it].kind != DiffLineKind.CTX }
    if (changed.isEmpty()) return lines.take(20)
    val keep = BooleanArray(lines.size)
    for (idx in changed) {
        val from = (idx - contextRadius).coerceAtLeast(0)
        val to = (idx + contextRadius).coerceAtMost(lines.lastIndex)
        for (k in from..to) keep[k] = true
    }
    val out = ArrayList<DiffLine>(lines.size)
    var skipping = false
    for (idx in lines.indices) {
        if (keep[idx]) {
            if (skipping) {
                out.add(DiffLine(DiffLineKind.HUNK, "@@ … @@"))
                skipping = false
            }
            out.add(lines[idx])
        } else {
            skipping = true
        }
    }
    return out
}

fun computeDiffStats(
    unifiedDiff: String?,
    oldText: String?,
    newText: String?,
): DiffStats {
    val lines = buildDiffLines(unifiedDiff, oldText, newText)
    var adds = 0
    var dels = 0
    for (line in lines) {
        when (line.kind) {
            DiffLineKind.ADD -> adds++
            DiffLineKind.DEL -> dels++
            else -> Unit
        }
    }
    return DiffStats(adds, dels)
}

fun stripCwdPrefix(path: String, cwd: String?): String {
    if (cwd.isNullOrBlank()) return path
    val normPath = path.replace('\\', '/')
    val normCwd = cwd.replace('\\', '/').trimEnd('/') + "/"
    return if (normPath.startsWith(normCwd)) normPath.removePrefix(normCwd) else path
}

fun splitDirAndName(path: String): Pair<String, String> {
    val norm = path.replace('\\', '/')
    val slash = norm.lastIndexOf('/')
    return if (slash >= 0) {
        norm.substring(0, slash + 1) to norm.substring(slash + 1)
    } else {
        "" to norm
    }
}

private val SHELL_WRAPPER_REGEX = Regex(
    """^"?(?:[^"]*[\\/])?(?:pwsh|powershell|bash|sh|zsh|cmd)(?:\.exe)?"?\s+(?:-(?:NoProfile|NoLogo|NonInteractive)\s+)*(?:-Command|-c|-lc|/c)\s+([\s\S]+)$""",
    RegexOption.IGNORE_CASE,
)

fun unwrapShellCommand(command: String): String {
    val match = SHELL_WRAPPER_REGEX.matchEntire(command.trim()) ?: return command.trim()
    val inner = match.groupValues[1].trim()
    return if (inner.length > 1 && ((inner.startsWith('"') && inner.endsWith('"')) || (inner.startsWith('\'') && inner.endsWith('\'')))) {
        inner.substring(1, inner.length - 1)
    } else {
        inner
    }
}

@Composable
fun VerreDiffBlock(
    path: String?,
    unifiedDiff: String?,
    oldText: String? = null,
    newText: String? = null,
    cwd: String? = null,
    truncated: Boolean = false,
    showHeader: Boolean = true,
    maxHeight: Dp = 300.dp,
    onPreviewFile: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1300)
            copied = false
        }
    }

    val lines = remember(unifiedDiff, oldText, newText) {
        buildDiffLines(unifiedDiff, oldText, newText)
    }
    val stats = remember(lines) {
        DiffStats(
            adds = lines.count { it.kind == DiffLineKind.ADD },
            dels = lines.count { it.kind == DiffLineKind.DEL },
        )
    }
    val relPath = remember(path, cwd) { path?.let { stripCwdPrefix(it, cwd) } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(c.codeBlock)
            .border(0.5.dp, c.lineSubtle, RoundedCornerShape(11.dp)),
    ) {
        if (showHeader && !relPath.isNullOrBlank()) {
            val (dir, name) = remember(relPath) { splitDirAndName(relPath) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.subtle.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = buildAnnotatedString {
                        if (dir.isNotEmpty()) {
                            withStyle(SpanStyle(color = c.faint)) { append(dir) }
                        }
                        withStyle(SpanStyle(color = c.ink, fontWeight = FontWeight.Medium)) { append(name) }
                    },
                    style = VerreType.monoSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (stats.adds > 0) {
                    Text(
                        text = "+${stats.adds}",
                        style = VerreType.monoSmall.tabular,
                        color = c.diffAddText,
                    )
                }
                if (stats.dels > 0) {
                    Text(
                        text = "-${stats.dels}",
                        style = VerreType.monoSmall.tabular,
                        color = c.diffDelText,
                    )
                }
                if (onPreviewFile != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .clickable { onPreviewFile(relPath) }
                            .padding(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Preview file",
                            tint = c.faint,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(relPath))
                            copied = true
                        }
                        .padding(3.dp),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = "Copy path",
                        tint = if (copied) c.online else c.faint,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            VerreHairlineDivider()
        }

        if (truncated) {
            Text(
                text = "Diff truncated for size.",
                style = VerreType.caption,
                color = c.faint,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        if (lines.isEmpty()) {
            Text(
                text = "No diff lines available.",
                style = VerreType.caption,
                color = c.faint,
                modifier = Modifier.padding(10.dp),
            )
        } else {
            val cappedLines = remember(lines) { lines.take(400) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
            ) {
                cappedLines.forEach { line ->
                    val bg = when (line.kind) {
                        DiffLineKind.ADD -> c.diffAddBg
                        DiffLineKind.DEL -> c.diffDelBg
                        DiffLineKind.HUNK -> c.controlTint.copy(alpha = 0.55f)
                        DiffLineKind.CTX -> Color.Transparent
                    }
                    val fg = when (line.kind) {
                        DiffLineKind.ADD -> c.diffAddText
                        DiffLineKind.DEL -> c.diffDelText
                        DiffLineKind.HUNK -> c.control
                        DiffLineKind.CTX -> c.ink2
                    }
                    val prefix = when (line.kind) {
                        DiffLineKind.ADD -> "+ "
                        DiffLineKind.DEL -> "- "
                        DiffLineKind.HUNK -> ""
                        DiffLineKind.CTX -> "  "
                    }
                    Text(
                        text = prefix + line.text,
                        style = VerreType.monoSmall,
                        color = fg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bg)
                            .padding(horizontal = 10.dp, vertical = 1.dp),
                    )
                }
                if (lines.size > cappedLines.size) {
                    Text(
                        text = "… ${lines.size - cappedLines.size} more lines",
                        style = VerreType.caption,
                        color = c.faint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun VerreTerminalBlock(
    command: String?,
    output: String?,
    exitCode: Int?,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1300)
            copied = false
        }
    }

    val cleanCmd = remember(command) { command?.let(::unwrapShellCommand)?.takeIf { it.isNotBlank() } }
    val cleanOutput = output?.trimEnd('\n')

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(c.codeBlock)
            .border(0.5.dp, c.lineSubtle, RoundedCornerShape(11.dp)),
    ) {
        if (cleanCmd != null || exitCode != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.subtle.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (cleanCmd != null) "$ $cleanCmd" else "terminal",
                    style = VerreType.monoSmall.copy(fontWeight = FontWeight.Medium),
                    color = c.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (exitCode != null) {
                    val ok = exitCode == 0
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (ok) c.successTint else c.dangerTint)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (ok) "exit 0" else "exit $exitCode",
                            style = VerreType.monoSmall.tabular,
                            color = if (ok) c.success else c.danger,
                        )
                    }
                }
                val copyPayload = buildString {
                    if (cleanCmd != null) append(cleanCmd)
                    if (!cleanOutput.isNullOrBlank()) {
                        if (isNotEmpty()) append('\n')
                        append(cleanOutput)
                    }
                }
                if (copyPayload.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(copyPayload))
                                copied = true
                            }
                            .padding(3.dp),
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = "Copy output",
                            tint = if (copied) c.online else c.faint,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
            if (!cleanOutput.isNullOrBlank()) {
                VerreHairlineDivider()
            }
        }
        if (!cleanOutput.isNullOrBlank()) {
            Text(
                text = cleanOutput.take(4000),
                style = VerreType.monoSmall,
                color = c.ink2,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp),
            )
        }
    }
}

// =============================================================================
// Composer Option Helpers & Picker Sheet (matching Verre Desktop OptionPicker.tsx)
// =============================================================================

private val DANGER_CHOICE_REGEX = Regex(
    "(bypass|danger|never|yolo|full.?access|unrestricted|auto.?approve)",
    RegexOption.IGNORE_CASE,
)

fun isDangerChoice(option: FfiConfigOption, choice: FfiConfigChoice?): Boolean {
    if (choice == null) return false
    if (choice.danger) return true
    if (option.category != FfiConfigCategory.MODE) return false
    return DANGER_CHOICE_REGEX.containsMatchIn(choice.value) ||
        DANGER_CHOICE_REGEX.containsMatchIn(choice.name)
}

fun formatChoiceLabel(option: FfiConfigOption, choice: FfiConfigChoice): String {
    val raw = choice.name.trim()
    if (raw.isEmpty()) return choice.value
    // Keep model names and already spaced labels as reported.
    if (option.category == FfiConfigCategory.MODEL || ' ' in raw) return raw
    val spaced = raw
        .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
    return spaced.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}

fun optionCategoryIcon(
    option: FfiConfigOption,
    activeChoice: FfiConfigChoice?,
): ImageVector = when {
    isDangerChoice(option, activeChoice) -> Icons.Default.Warning
    option.category == FfiConfigCategory.MODEL -> Icons.Default.AutoAwesome
    option.category == FfiConfigCategory.THOUGHT_LEVEL -> Icons.Default.Psychology
    option.category == FfiConfigCategory.MODE -> Icons.Default.Security
    else -> Icons.Default.Tune
}

/**
 * Orders options into canonical Verre slots across every agent:
 * model -> thinking level -> primary mode -> approvalPolicy -> any active danger -> overflow.
 */
fun partitionConfigOptions(
    options: List<FfiConfigOption>,
): Pair<List<FfiConfigOption>, List<FfiConfigOption>> {
    val selectable = options.filter { it.choices.isNotEmpty() }
    val primary = mutableListOf<FfiConfigOption>()
    val seen = HashSet<String>()
    fun push(opt: FfiConfigOption?) {
        if (opt != null && seen.add(opt.id)) primary.add(opt)
    }
    val modes = selectable.filter { it.category == FfiConfigCategory.MODE }
    val primaryMode = modes.firstOrNull { Regex("permission|sandbox", RegexOption.IGNORE_CASE).containsMatchIn(it.id) }
        ?: modes.firstOrNull()
    val approvalMode = modes.firstOrNull { it.id == "approvalPolicy" && it.id != primaryMode?.id }

    push(selectable.firstOrNull { it.category == FfiConfigCategory.MODEL })
    push(selectable.firstOrNull { it.category == FfiConfigCategory.THOUGHT_LEVEL })
    push(primaryMode)
    push(approvalMode)
    for (opt in selectable) {
        val active = opt.choices.firstOrNull { it.value == opt.currentValue }
        if (isDangerChoice(opt, active)) push(opt)
    }

    val remaining = selectable.filterNot { it.id in seen }
    val extra = remaining.filter { it.category == FfiConfigCategory.MODE } +
        remaining.filter { it.category != FfiConfigCategory.MODE }
    return primary to extra
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerreOptionPickerSheet(
    option: FfiConfigOption,
    currentValue: String = option.currentValue,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember(option.id) { mutableStateOf("") }
    val searchable = option.choices.size > 12

    val activeChoice = option.choices.firstOrNull { it.value == currentValue }
    val activeIsDanger = isDangerChoice(option, activeChoice)
    val safeFallback = remember(option) {
        option.choices.firstOrNull { !isDangerChoice(option, it) }
    }

    val filteredChoices = remember(option.choices, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            option.choices
        } else {
            option.choices.filter { choice ->
                choice.name.lowercase().contains(q) ||
                    choice.value.lowercase().contains(q) ||
                    (choice.description?.lowercase()?.contains(q) == true) ||
                    (choice.group?.lowercase()?.contains(q) == true)
            }
        }
    }

    // Group choices by explicit group or " · Provider" suffix when multiple groups exist.
    val grouped = remember(filteredChoices) {
        val pairs = filteredChoices.map { ch ->
            val grp = ch.group?.takeIf { it.isNotBlank() }
                ?: ch.name.substringAfter(" · ", "").takeIf { it.isNotBlank() }
                ?: ""
            grp to ch
        }
        val distinctGroups = pairs.map { it.first }.filter { it.isNotEmpty() }.distinct()
        if (distinctGroups.size >= 2) {
            pairs.groupBy({ it.first }, { it.second })
        } else {
            mapOf("" to filteredChoices)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.card,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = optionCategoryIcon(option, activeChoice),
                    contentDescription = null,
                    tint = if (activeIsDanger) c.danger else c.ink2,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(option.name, style = VerreType.navTitle, color = c.ink)
                    option.description?.takeIf { it.isNotBlank() }?.let { desc ->
                        Text(desc, style = VerreType.caption, color = c.ink3)
                    }
                }
            }

            if (activeIsDanger && safeFallback != null) {
                Surface(
                    color = c.dangerTint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.5.dp, c.dangerBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Elevated access active",
                            style = VerreType.caption,
                            color = c.danger,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(c.card)
                                .clickable { onSelect(safeFallback.value) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                tint = c.ink,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Reset to ${formatChoiceLabel(option, safeFallback)}",
                                style = VerreType.caption,
                                color = c.ink,
                            )
                        }
                    }
                }
            }

            if (searchable) {
                VerreInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Filter ${option.name.lowercase()}…",
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                grouped.forEach { (groupName, groupChoices) ->
                    if (groupName.isNotEmpty()) {
                        item(key = "grp_$groupName") {
                            Text(
                                text = groupName,
                                style = VerreType.section,
                                color = c.ink3,
                                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                            )
                        }
                    }
                    itemsIndexed(groupChoices, key = { _, ch -> "${groupName}_${ch.value}" }) { idx, choice ->
                        if (idx > 0) VerreHairlineDivider()
                        val selected = choice.value == currentValue
                        val danger = isDangerChoice(option, choice)
                        val displayName = if (groupName.isNotEmpty()) {
                            formatChoiceLabel(option, choice).removeSuffix(" · $groupName")
                        } else {
                            formatChoiceLabel(option, choice)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(choice.value) }
                                .padding(vertical = 11.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (danger) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = c.danger,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = displayName,
                                        style = VerreType.rowTitle,
                                        color = if (danger) c.danger else c.ink,
                                    )
                                }
                                choice.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                    Text(
                                        text = desc,
                                        style = VerreType.facts,
                                        color = c.ink2,
                                    )
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = if (danger) c.danger else c.control,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                if (filteredChoices.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = "No matching choices",
                            style = VerreType.facts,
                            color = c.faint,
                            modifier = Modifier.padding(vertical = 18.dp),
                        )
                    }
                }
            }
        }
    }
}
