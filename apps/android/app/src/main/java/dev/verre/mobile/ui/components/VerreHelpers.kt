package dev.verre.mobile.ui.components

import dev.verre.mobile.ffi.FfiConfigCategory
import dev.verre.mobile.ffi.FfiConfigChoice
import dev.verre.mobile.ffi.FfiConfigOption
import dev.verre.mobile.ffi.FfiItemKind
import dev.verre.mobile.ffi.FfiRateLimit
import dev.verre.mobile.ffi.FfiSlashCommand
import dev.verre.mobile.ffi.FfiThreadStatus
import dev.verre.mobile.ffi.FfiThreadUsage
import dev.verre.mobile.ffi.FfiTimelineItem
import dev.verre.mobile.ffi.FfiTokenUsage
import dev.verre.mobile.ui.theme.VerreStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

fun formatClockTime(tsMs: Long): String {
    if (tsMs <= 0L) return ""
    val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return fmt.format(Date(tsMs))
}

fun formatRelativeTime(tsMs: Long, nowMs: Long, isZh: Boolean): String {
    val diffSecs = ((nowMs - tsMs) / 1000L).coerceAtLeast(0L)
    return if (isZh) {
        when {
            diffSecs < 60L -> "刚刚"
            diffSecs < 3600L -> "${diffSecs / 60L}分"
            diffSecs < 86_400L -> "${diffSecs / 3600L}时"
            diffSecs < 86_400L * 30L -> "${diffSecs / 86_400L}天"
            else -> "${diffSecs / (86_400L * 30L)}月"
        }
    } else {
        when {
            diffSecs < 60L -> "now"
            diffSecs < 3600L -> "${diffSecs / 60L}m"
            diffSecs < 86_400L -> "${diffSecs / 3600L}h"
            diffSecs < 86_400L * 30L -> "${diffSecs / 86_400L}d"
            else -> "${diffSecs / (86_400L * 30L)}mo"
        }
    }
}

fun formatCountdownMs(ms: Long): String {
    val secs = ((ms.coerceAtLeast(0L) + 999L) / 1000L)
    val mins = secs / 60L
    val rem = secs % 60L
    return if (mins > 0L) String.format(Locale.US, "%d:%02d", mins, rem) else "${rem}s"
}

fun formatDurationMs(ms: ULong): String {
    val v = ms.toLong()
    return when {
        v < 1000L -> "${v}ms"
        v < 60_000L -> "${v / 1000L}s"
        else -> {
            val mins = v / 60_000L
            val secs = (v % 60_000L) / 1000L
            if (secs == 0L) "${mins}m" else "${mins}m ${secs}s"
        }
    }
}

fun formatTokens(n: ULong): String {
    val v = n.toDouble()
    return when {
        n >= 1_000_000UL -> {
            val m = v / 1_000_000.0
            if (m >= 10.0) String.format(Locale.US, "%.0fM", m)
            else String.format(Locale.US, "%.1fM", m)
        }
        n >= 1_000UL -> {
            val k = v / 1_000.0
            if (k >= 100.0) String.format(Locale.US, "%.0fk", k)
            else String.format(Locale.US, "%.1fk", k)
        }
        else -> n.toString()
    }
}

fun statusLabel(status: FfiThreadStatus, s: VerreStrings): String = when (status) {
    FfiThreadStatus.IDLE -> s.statusIdle
    FfiThreadStatus.RUNNING -> s.statusRunning
    FfiThreadStatus.AWAITING_INPUT -> s.statusAwaitingInput
    FfiThreadStatus.ERROR -> s.statusError
}

fun normalizePath(path: String): String =
    path.replace('\\', '/').trimEnd('/').lowercase(Locale.ROOT)

fun shortPath(path: String): String =
    path.split('/', '\\').lastOrNull { it.isNotEmpty() } ?: path

fun splitRelPath(path: String): Pair<String, String> {
    val idx = maxOf(path.lastIndexOf('/'), path.lastIndexOf('\\'))
    return if (idx >= 0) {
        path.substring(0, idx + 1) to path.substring(idx + 1)
    } else {
        "" to path
    }
}

fun isQuickChat(cwd: String?, quickChatDirs: List<String>): Boolean {
    val clean = cwd?.trim()?.takeIf { it.isNotEmpty() } ?: return true
    val norm = normalizePath(clean)
    return quickChatDirs.any { dir ->
        val base = normalizePath(dir)
        base.isNotEmpty() && (norm == base || norm.startsWith("$base/"))
    }
}

fun tildePath(path: String, homeDir: String?): String {
    val home = homeDir?.trimEnd('/', '\\')?.takeIf { it.isNotEmpty() } ?: return path
    if (path == home) return "~"
    if (path.startsWith(home)) {
        val rest = path.substring(home.length)
        if (rest.startsWith('/') || rest.startsWith('\\')) {
            return "~$rest"
        }
    }
    return path
}

fun stripMarkTags(text: String): String =
    text.replace("<mark>", "").replace("</mark>", "")

private val DANGER_TERMS = listOf(
    "bypass", "yolo", "danger", "full-access", "full_access", "full access",
    "unrestricted", "autonomous", "dontask", "dont-ask", "skip-permissions",
    "skip_permissions", "trust-all", "allow-all", "turbo",
)

fun isDangerChoice(option: FfiConfigOption, choice: FfiConfigChoice): Boolean {
    if (choice.danger) return true
    val key = "${option.id} ${option.name}".lowercase(Locale.US)
    val governs = option.category == FfiConfigCategory.MODE ||
        listOf("mode", "perm", "approval", "sandbox", "autopilot", "trust", "safety", "policy")
            .any { key.contains(it) }
    if (!governs) return false
    val v = choice.value.trim().lowercase(Locale.US)
    val n = choice.name.trim().lowercase(Locale.US)
    if (key.contains("approval") && v == "never") return true
    if (key.contains("autopilot") && listOf(v, n).any { it in setOf("on", "true", "enabled", "always") }) {
        return true
    }
    return DANGER_TERMS.any { term -> v.contains(term) || n.contains(term) }
}

fun readableChoiceLabel(choice: FfiConfigChoice): String {
    val raw = choice.name
    if (raw != choice.value || raw.isEmpty() || !raw[0].isLetter() ||
        !raw.all { it.isLetterOrDigit() || it == '_' || it == '-' }
    ) {
        return raw
    }
    val sb = StringBuilder(raw.length + 4)
    var prevLowerOrDigit = false
    for (ch in raw) {
        when {
            ch == '_' || ch == '-' -> {
                if (sb.isNotEmpty() && sb.last() != ' ') sb.append(' ')
                prevLowerOrDigit = false
            }
            ch.isUpperCase() && prevLowerOrDigit -> {
                sb.append(' ').append(ch.lowercaseChar())
                prevLowerOrDigit = true
            }
            else -> {
                sb.append(ch.lowercaseChar())
                prevLowerOrDigit = ch.isLowerCase() || ch.isDigit()
            }
        }
    }
    val words = sb.toString()
    return words.replaceFirstChar { it.uppercaseChar() }
}

data class PreparedChoice(
    val choice: FfiConfigChoice,
    val label: String,
    val section: String,
    val danger: Boolean,
)

fun prepareChoices(option: FfiConfigOption): List<PreparedChoice> {
    val suffixed = option.choices.size > 1 &&
        option.choices.all { it.group == null && it.name.contains(" · ") }
    return option.choices.map { choice ->
        val danger = isDangerChoice(option, choice)
        when {
            choice.group != null -> PreparedChoice(
                choice = choice,
                label = readableChoiceLabel(choice),
                section = choice.group.orEmpty(),
                danger = danger,
            )
            suffixed -> {
                val idx = choice.name.lastIndexOf(" · ")
                if (idx >= 0) {
                    PreparedChoice(
                        choice = choice,
                        label = choice.name.substring(0, idx),
                        section = choice.name.substring(idx + 3),
                        danger = danger,
                    )
                } else {
                    PreparedChoice(choice, readableChoiceLabel(choice), "", danger)
                }
            }
            else -> PreparedChoice(choice, readableChoiceLabel(choice), "", danger)
        }
    }
}

/**
 * Exact port of `composer.rs::partition_options`:
 * `model -> thought_level -> primary mode -> approvalPolicy -> active danger`,
 * remainder into overflow menu.
 */
fun partitionOptions(
    options: List<FfiConfigOption>,
    overrides: Map<String, String>?,
): Pair<List<FfiConfigOption>, List<FfiConfigOption>> {
    val selectable = options.filter { it.choices.isNotEmpty() }
    val primary = mutableListOf<FfiConfigOption>()
    val seen = HashSet<String>()
    fun push(opt: FfiConfigOption?) {
        if (opt != null && seen.add(opt.id)) primary.add(opt)
    }

    val modes = selectable.filter { it.category == FfiConfigCategory.MODE }
    val primaryMode = modes.firstOrNull {
        val id = it.id.lowercase(Locale.US)
        id.contains("permission") || id.contains("sandbox")
    } ?: modes.firstOrNull()
    val approvalMode = modes.firstOrNull {
        it.id == "approvalPolicy" && primaryMode?.id != it.id
    }

    push(selectable.firstOrNull { it.category == FfiConfigCategory.MODEL })
    push(selectable.firstOrNull { it.category == FfiConfigCategory.THOUGHT_LEVEL })
    push(primaryMode)
    push(approvalMode)

    for (opt in selectable) {
        val currentVal = overrides?.get(opt.id) ?: opt.currentValue
        if (opt.choices.any { it.value == currentVal && isDangerChoice(opt, it) }) {
            push(opt)
        }
    }

    val extra = selectable
        .filterNot { it.id in seen }
        .sortedBy { if (it.category == FfiConfigCategory.MODE) 0 else 1 }

    return primary to extra
}

data class ContextMeterStats(
    val percent: Int?,
    val usedTokens: ULong?,
    val windowTokens: ULong?,
)

fun contextMeterStats(
    usage: FfiThreadUsage?,
    items: List<FfiTimelineItem> = emptyList(),
): ContextMeterStats? {
    val turnFallback: FfiTokenUsage? = if (usage?.lastTurn == null) {
        items.asReversed().firstNotNullOfOrNull { (it.kind as? FfiItemKind.TurnEnd)?.usage }
    } else null
    val last = usage?.lastTurn ?: turnFallback ?: usage?.total ?: return null
    val window = last.contextWindow?.takeIf { it > 0UL }
        ?: usage?.total?.contextWindow?.takeIf { it > 0UL }
    val explicitUsed = last.contextUsed?.takeIf { it > 0UL }
    val fallbackInput = last.input?.takeIf { it > 0UL }

    if (explicitUsed != null && window != null) {
        val ratio = (explicitUsed.toDouble() / window.toDouble()).coerceIn(0.0, 1.0)
        return ContextMeterStats(
            percent = (ratio * 100.0).roundToInt(),
            usedTokens = explicitUsed,
            windowTokens = window,
        )
    }
    last.contextPercent?.let { pct ->
        return ContextMeterStats(
            percent = pct.toInt().coerceIn(0, 100),
            usedTokens = explicitUsed ?: fallbackInput,
            windowTokens = window,
        )
    }
    if (fallbackInput != null && window != null) {
        val ratio = (fallbackInput.toDouble() / window.toDouble()).coerceIn(0.0, 1.0)
        return ContextMeterStats(
            percent = (ratio * 100.0).roundToInt(),
            usedTokens = fallbackInput,
            windowTokens = window,
        )
    }
    val usedOnly = explicitUsed ?: fallbackInput
    if (usedOnly != null) {
        return ContextMeterStats(
            percent = null,
            usedTokens = usedOnly,
            windowTokens = window,
        )
    }
    return null
}

fun formatDurationSpan(ms: Long, isZh: Boolean): String {
    val minutes = ((ms.coerceAtLeast(0L) + 30_000L) / 60_000L).coerceAtLeast(1L)
    return if (isZh) {
        when {
            minutes < 60L -> "${minutes}分钟"
            minutes < 24L * 60L -> "${(minutes + 30L) / 60L}小时"
            else -> "${(minutes + 720L) / (24L * 60L)}天"
        }
    } else {
        when {
            minutes < 60L -> "${minutes}m"
            minutes < 24L * 60L -> "${(minutes + 30L) / 60L}h"
            else -> "${(minutes + 720L) / (24L * 60L)}d"
        }
    }
}

fun formatRateLimitReset(resetsAtMs: Long?, nowMs: Long, s: VerreStrings): String? {
    if (resetsAtMs == null) return null
    if (resetsAtMs <= nowMs) return s.usageResetDone
    return s.usageResetsIn(formatDurationSpan(resetsAtMs - nowMs, s.isZh))
}

fun formatSnapshotAge(updatedAtMs: Long?, nowMs: Long, s: VerreStrings): String? {
    if (updatedAtMs == null) return null
    val age = (nowMs - updatedAtMs).coerceAtLeast(0L)
    return if (age < 60_000L) s.usageUpdatedNow else s.usageUpdatedAgo(formatDurationSpan(age, s.isZh))
}

fun headlineLimits(limits: List<FfiRateLimit>): List<FfiRateLimit> {
    if (limits.size <= 2) return limits
    val keep = limits.indices
        .sortedByDescending { limits[it].usedPercent }
        .take(2)
        .sorted()
    return keep.map { limits[it] }
}

private val MODEL_TIER_TOKENS = setOf(
    "pro", "flash", "lite", "ultra",
    "opus", "sonnet", "haiku",
    "spark", "mini",
)

private val MODEL_TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")

private fun tokenizeModelText(text: String): List<String> =
    text.lowercase(Locale.US)
        .split(MODEL_TOKEN_SPLIT_REGEX)
        .filter { it.isNotEmpty() }

private fun extractModelFamilies(text: String): Set<String> {
    val tokens = tokenizeModelText(text)
    val families = HashSet<String>()
    for (tok in tokens) {
        when {
            tok == "gemini" || tok.startsWith("gemini") -> families.add("gemini")
            tok == "claude" || tok.startsWith("claude") || tok == "opus" || tok == "sonnet" || tok == "haiku" ->
                families.add("claude")
            tok == "gpt" || tok.startsWith("gpt") || tok == "codex" || tok == "openai" ||
                tok == "o1" || tok == "o3" || tok == "o4" ->
                families.add("gpt")
            tok == "deepseek" -> families.add("deepseek")
            tok == "qwen" -> families.add("qwen")
            tok == "kimi" || tok == "moonshot" -> families.add("kimi")
            tok == "glm" || tok == "zhipu" -> families.add("glm")
            tok == "minimax" -> families.add("minimax")
            tok == "llama" -> families.add("llama")
            tok == "mistral" -> families.add("mistral")
            tok == "grok" -> families.add("grok")
        }
    }
    return families
}

private fun extractModelTiers(text: String): Set<String> =
    tokenizeModelText(text).filterTo(HashSet()) { it in MODEL_TIER_TOKENS }

/**
 * Resolves the active session's model name/value string for filtering composer rate-limit chips.
 */
fun resolveActiveModelText(
    options: List<FfiConfigOption>,
    selectedOverrides: Map<String, String>?,
    threadModel: String? = null,
    items: List<FfiTimelineItem> = emptyList(),
): String? {
    val modelOpt = options.firstOrNull { it.category == FfiConfigCategory.MODEL }
    if (modelOpt != null) {
        val curVal = selectedOverrides?.get(modelOpt.id) ?: modelOpt.currentValue
        val choice = modelOpt.choices.firstOrNull { it.value == curVal }
        val combined = listOfNotNull(choice?.name, curVal.takeIf { it.isNotBlank() }).joinToString(" ").trim()
        if (combined.isNotEmpty()) return combined
    }
    if (!threadModel.isNullOrBlank()) return threadModel
    return items.asReversed().firstNotNullOfOrNull { (it.kind as? FfiItemKind.TurnEnd)?.run?.model?.takeIf { m -> m.isNotBlank() } }
}

/**
 * Filters rate-limit buckets to those relevant to the active session's model family (e.g. Gemini),
 * falling back to all limits when limits are model-agnostic or no bucket matches.
 */
fun filterLimitsForModel(
    limits: List<FfiRateLimit>,
    activeModel: String?,
): List<FfiRateLimit> {
    if (limits.size <= 1 || activeModel.isNullOrBlank()) return limits
    val activeFamilies = extractModelFamilies(activeModel)
    val activeTiers = extractModelTiers(activeModel)
    if (activeFamilies.isEmpty() && activeTiers.isEmpty()) return limits

    val annotated = limits.map { rl ->
        val hay = "${rl.label} ${rl.detail.orEmpty()}"
        Triple(rl, extractModelFamilies(hay), extractModelTiers(hay))
    }
    val hasModelTagged = annotated.any { (_, fams, tiers) -> fams.isNotEmpty() || tiers.isNotEmpty() }
    if (!hasModelTagged) return limits

    val familyMatched = annotated.filter { (_, fams, tiers) ->
        when {
            fams.isNotEmpty() -> fams.any { it in activeFamilies }
            tiers.isNotEmpty() -> tiers.any { it in activeTiers }
            else -> true
        }
    }
    if (familyMatched.isEmpty()) return limits

    val refined = if (activeTiers.isNotEmpty() && familyMatched.any { (_, _, tiers) -> tiers.any { it in activeTiers } }) {
        familyMatched.filter { (_, _, tiers) -> tiers.isEmpty() || tiers.any { it in activeTiers } }
    } else {
        familyMatched
    }
    return refined.map { it.first }.ifEmpty { limits }
}

private data class ShortParts(val window: String, val group: String?, val short: String)

private fun parseWordOrNumber(s: String): Int? = when (s) {
    "one" -> 1; "two" -> 2; "three" -> 3; "four" -> 4; "five" -> 5
    "six" -> 6; "seven" -> 7; "eight" -> 8; "nine" -> 9; "ten" -> 10; "twelve" -> 12
    else -> s.toIntOrNull()
}

private fun unitSuffix(u: String): Char? = when (u) {
    "m", "min", "mins", "minute", "minutes" -> 'm'
    "h", "hr", "hrs", "hour", "hours" -> 'h'
    "d", "day", "days" -> 'd'
    "w", "wk", "wks", "week", "weeks" -> 'w'
    else -> null
}

private fun shortWindow(inner: String): String {
    val lower = inner.trim().lowercase(Locale.US)
    if (lower == "weekly") return "7d"
    if (lower == "daily") return "1d"
    val parts = lower.replace('_', ' ').replace('-', ' ').split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (parts.isNotEmpty()) {
        val first = parts[0]
        val rest = parts.drop(1)
        val num = parseWordOrNumber(first)
        if (num != null && rest.isNotEmpty()) {
            unitSuffix(rest[0])?.let { s ->
                return if (rest.size > 1) "$num$s ${rest.drop(1).joinToString(" ")}" else "$num$s"
            }
        }
        val digits = first.takeWhile { it.isDigit() }
        if (digits.isNotEmpty() && rest.isEmpty()) {
            unitSuffix(first.substring(digits.length))?.let { s ->
                return "$digits$s"
            }
        }
    }
    return inner.trim()
}

private fun shortParts(label: String): ShortParts {
    val trimmed = label.trim()
    val open = trimmed.lastIndexOf('(')
    if (open > 0 && trimmed.endsWith(')')) {
        val group = trimmed.substring(0, open).trim()
        val inner = trimmed.substring(open + 1, trimmed.length - 1).trim()
        val window = shortWindow(inner)
        if (group.isNotEmpty()) {
            val short = if (group.any { it.isWhitespace() }) {
                "${group.split(Regex("\\s+")).first()} $window"
            } else {
                window
            }
            return ShortParts(window, group, short)
        }
    }
    val w = shortWindow(trimmed)
    return ShortParts(w, null, w)
}

fun shortLimitLabel(label: String, siblings: List<String>): String {
    val parts = shortParts(label)
    val group = parts.group ?: return parts.window
    val clash = siblings.any { other -> other != label && shortParts(other).short == parts.short }
    return if (clash) "$group ${parts.window}" else parts.short
}

fun slashCommandQuery(draft: String): String? {
    val trimmed = draft.trimStart()
    if (!trimmed.startsWith('/')) return null
    val rest = trimmed.substring(1)
    if (rest.any { it.isWhitespace() }) return null
    return rest
}

fun leavingSlashCommand(draft: String, commands: List<FfiSlashCommand>): String? {
    val trimmed = draft.trimStart()
    if (!trimmed.startsWith('/')) return null
    val rest = trimmed.substring(1)
    val name = rest.split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotEmpty() && !it.contains('/') }
        ?: return null
    val matches = commands.any { cmd ->
        cmd.leavesThread && if (cmd.native) cmd.name == name else cmd.name.equals(name, ignoreCase = true)
    }
    return if (matches) name else null
}

fun unrecognizedSlashCommand(draft: String, commands: List<FfiSlashCommand>): String? {
    val trimmed = draft.trimStart()
    if (!trimmed.startsWith('/')) return null
    val rest = trimmed.substring(1)
    val name = rest.split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotEmpty() && !it.contains('/') }
        ?: return null
    val known = commands.any { cmd ->
        if (cmd.native == true) cmd.name == name else cmd.name.equals(name, ignoreCase = true)
    }
    return if (!known) name else null
}

fun extractTrailingAt(draft: String): String? {
    if (draft.isEmpty() || draft.last().isWhitespace()) return null
    val token = draft.split(Regex("\\s+")).lastOrNull() ?: return null
    return if (token.startsWith('@')) token.substring(1) else null
}

fun replaceTrailingAt(draft: String, replacement: String): String {
    val pos = draft.lastIndexOf('@')
    return if (pos >= 0) "${draft.substring(0, pos)}$replacement " else "$draft$replacement "
}

fun wrapWirePayload(text: String, maxCols: Int = 52): String {
    val out = StringBuilder(text.length + text.length / maxCols.coerceAtLeast(1))
    val lines = text.split('\n')
    for (idx in lines.indices) {
        if (idx > 0) out.append('\n')
        var col = 0
        for (ch in lines[idx]) {
            out.append(ch)
            col++
            val breakAfter = ch == ',' || ch == ';' || ch == '{' || ch == '['
            if (col >= maxCols || (col >= (maxCols - 14).coerceAtLeast(1) && breakAfter)) {
                out.append('\n')
                col = 0
            }
        }
    }
    return out.toString()
}
