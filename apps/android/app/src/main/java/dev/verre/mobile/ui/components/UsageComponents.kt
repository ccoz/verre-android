package dev.verre.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.verre.mobile.ffi.FfiAgentInfo
import dev.verre.mobile.ffi.FfiRateLimit
import dev.verre.mobile.ffi.FfiThreadUsage
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreType
import dev.verre.mobile.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

enum class UsageTone { NORMAL, WARNING, ERROR }

data class RateLimitSourceData(
    val limits: List<FfiRateLimit>,
    val updatedAt: Long?,
    val provider: String?,
    val source: String?,
)

/**
 * Mirrors Verre Desktop's `rateLimitSource`: reuses only the rate-limit snapshots pushed by
 * Verre core (from ACP/Claude/Codex or the host's configured feed) without issuing any extra RPCs.
 */
fun resolveRateLimitSource(
    usage: FfiThreadUsage?,
    agent: FfiAgentInfo?,
): RateLimitSourceData {
    val external = agent?.rateLimitsExternal == true
    val provider = if (external) null else agent?.provider
    val source = if (external) agent?.rateLimitsSource else null
    if (!external && usage != null && usage.rateLimits.isNotEmpty()) {
        return RateLimitSourceData(
            limits = usage.rateLimits,
            updatedAt = null,
            provider = provider,
            source = source,
        )
    }
    return RateLimitSourceData(
        limits = agent?.rateLimits.orEmpty(),
        updatedAt = agent?.rateLimitsUpdatedAt,
        provider = provider,
        source = source,
    )
}

private fun clampPercent(value: Double): Int = value.roundToInt().coerceIn(0, 100)

fun usedPercent(limit: FfiRateLimit): Int = clampPercent(limit.usedPercent)

fun remainingPercent(limit: FfiRateLimit): Int = clampPercent(100.0 - limit.usedPercent)

fun limitTone(limit: FfiRateLimit): UsageTone = when {
    limit.usedPercent >= 100.0 -> UsageTone.ERROR
    limit.usedPercent >= 80.0 -> UsageTone.WARNING
    else -> UsageTone.NORMAL
}

fun contextTone(usedPercent: Int): UsageTone = when {
    usedPercent >= 90 -> UsageTone.ERROR
    usedPercent >= 80 -> UsageTone.WARNING
    else -> UsageTone.NORMAL
}

fun formatTokens(count: ULong): String {
    val n = count.toDouble()
    return when {
        n >= 1_000_000.0 -> "${"%.1f".format(n / 1_000_000.0)}M"
        n >= 10_000.0 -> "${(n / 1_000.0).roundToInt()}k"
        n >= 1_000.0 -> "${"%.1f".format(n / 1_000.0)}k"
        else -> count.toString()
    }
}

private val NAMED_WINDOW_REGEX = Regex("^(.+?)\\s*\\(([^)]+)\\)$")
private val WORDED_WINDOW_REGEX = Regex(
    "^(one|two|three|four|five|six|seven|eight|nine|ten|twelve|\\d+)[_\\s-](hour|day|week)s?(?:[_\\s-](.+))?$",
)
private val SPAN_WINDOW_REGEX = Regex(
    "^(\\d+)\\s*-?\\s*(m|mins?|minutes?|h|hrs?|hours?|d|days?|w|wks?|weeks?)$",
)
private val WORD_NUMBERS = mapOf(
    "one" to 1,
    "two" to 2,
    "three" to 3,
    "four" to 4,
    "five" to 5,
    "six" to 6,
    "seven" to 7,
    "eight" to 8,
    "nine" to 9,
    "ten" to 10,
    "twelve" to 12,
)

private fun shortWindow(inner: String): String {
    val lower = inner.lowercase()
    WORDED_WINDOW_REGEX.matchEntire(lower)?.let { m ->
        val count = WORD_NUMBERS[m.groupValues[1]] ?: m.groupValues[1].toIntOrNull() ?: return inner
        val unit = m.groupValues[2].first()
        val scope = m.groupValues[3].takeIf { it.isNotEmpty() }?.replace('_', ' ')?.let { " $it" }.orEmpty()
        return "$count$unit$scope"
    }
    if (lower == "weekly") return "7d"
    if (lower == "daily") return "1d"
    SPAN_WINDOW_REGEX.matchEntire(lower)?.let { m ->
        return "${m.groupValues[1]}${m.groupValues[2].first()}"
    }
    return inner
}

private data class ShortParts(val window: String, val group: String?, val short: String)

private fun shortParts(label: String): ShortParts {
    val trimmed = label.trim()
    val named = NAMED_WINDOW_REGEX.matchEntire(trimmed)
    val window = shortWindow((named?.groupValues?.get(2) ?: trimmed).trim())
    val group = named?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
        ?: return ShortParts(window, null, window)
    val short = if (group.any { it.isWhitespace() }) {
        "${group.split(Regex("\\s+")).first()} $window"
    } else {
        window
    }
    return ShortParts(window, group, short)
}

fun shortLimitLabel(label: String, siblings: List<String> = emptyList()): String {
    val parts = shortParts(label)
    if (parts.group == null) return parts.window
    val clash = siblings.any { other -> other != label && shortParts(other).short == parts.short }
    return if (clash) "${parts.group} ${parts.window}" else parts.short
}

/** Keeps the two most constrained windows, in the order the agent reported them. */
private fun headlineLimits(limits: List<FfiRateLimit>): List<FfiRateLimit> {
    if (limits.size <= 2) return limits
    val top = limits.sortedByDescending { it.usedPercent }.take(2).toSet()
    return limits.filter { it in top }.take(2)
}

private fun formatDurationSpan(ms: Long): String {
    val minutes = max(1L, (ms + 30_000L) / 60_000L)
    if (minutes < 60L) return "${minutes}m"
    val hours = (minutes + 30L) / 60L
    if (hours < 24L) return "${hours}h"
    val days = (hours + 12L) / 24L
    return "${days}d"
}

private fun resetLabel(limit: FfiRateLimit, nowMs: Long): String? {
    val resetsAt = limit.resetsAt ?: return null
    if (resetsAt <= nowMs) return "reset"
    return "in ${formatDurationSpan(resetsAt - nowMs)}"
}

private fun snapshotAgeLabel(updatedAt: Long?, nowMs: Long): String? {
    if (updatedAt == null) return null
    val age = (nowMs - updatedAt).coerceAtLeast(0L)
    return if (age < 60_000L) "updated just now" else "updated ${formatDurationSpan(age)} ago"
}

@Composable
private fun toneValueColor(tone: UsageTone): Color {
    val c = VerrePalette.colors
    return when (tone) {
        UsageTone.ERROR -> c.danger
        UsageTone.WARNING -> c.attention
        UsageTone.NORMAL -> c.ink2
    }
}

@Composable
private fun toneBarColor(tone: UsageTone): Color {
    val c = VerrePalette.colors
    return when (tone) {
        UsageTone.ERROR -> c.danger
        UsageTone.WARNING -> c.attentionDot
        UsageTone.NORMAL -> c.ink2
    }
}

@Composable
fun UsageHairline(
    fillPercent: Int,
    tone: UsageTone,
    width: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val fraction = (fillPercent / 100f).coerceIn(0f, 1f)
    val fillColor = toneBarColor(tone)
    Box(
        modifier = modifier
            .width(width)
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(c.lineStrong),
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.12f))
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(fillColor),
            )
        }
    }
}

@Composable
fun ContextPieChip(
    used: ULong,
    window: ULong,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val ratio = (used.toDouble() / window.toDouble()).toFloat().coerceIn(0f, 1f)
    val percent = (ratio * 100f).roundToInt()
    val tone = contextTone(percent)
    val pieBg = when (tone) {
        UsageTone.ERROR -> c.dangerTint
        UsageTone.WARNING -> c.attentionTint
        UsageTone.NORMAL -> c.contextPieBg
    }
    val pieFill = when (tone) {
        UsageTone.ERROR -> c.danger
        UsageTone.WARNING -> c.attentionDot
        UsageTone.NORMAL -> c.contextPieFill
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(modifier = Modifier.size(15.dp)) {
            drawCircle(color = pieBg)
            if (ratio > 0f) {
                drawArc(
                    color = pieFill,
                    startAngle = -90f,
                    sweepAngle = (360f * ratio).coerceAtLeast(18f),
                    useCenter = true,
                )
            }
        }
        Text(
            text = "$percent%",
            style = VerreType.facts.tabular,
            color = if (tone == UsageTone.NORMAL) c.ink2 else toneValueColor(tone),
        )
    }
}

@Composable
fun RateLimitRingChip(
    source: RateLimitSourceData,
    maxWindows: Int = 1,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val shown = remember(source.limits, maxWindows) {
        headlineLimits(source.limits).take(maxWindows)
    }
    if (shown.isEmpty()) return
    val allLabels = remember(source.limits) { source.limits.map { it.label } }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shown.forEach { limit ->
            val tone = limitTone(limit)
            val remaining = remainingPercent(limit)
            val ratio = (remaining / 100f).coerceIn(0f, 1f)
            val ringColor = when (tone) {
                UsageTone.ERROR -> c.danger
                UsageTone.WARNING -> c.attentionDot
                UsageTone.NORMAL -> c.quotaRingFill
            }
            val trackColor = c.line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Canvas(modifier = Modifier.size(15.dp)) {
                    val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(color = trackColor, style = stroke)
                    if (ratio > 0f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * ratio,
                            useCenter = false,
                            style = stroke,
                        )
                    }
                }
                Text(
                    text = "${shortLimitLabel(limit.label, allLabels)} $remaining%",
                    style = VerreType.facts.tabular,
                    color = if (tone == UsageTone.NORMAL) c.ink2 else toneValueColor(tone),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Below-composer status strip matching the reference design:
 * Left: host badge + server name, blue folder + project name.
 * Right: quota ring (e.g. 7d 38%) + context pie (e.g. 4%) — reusing pushed snapshots only.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComposerUsageBar(
    usage: FfiThreadUsage?,
    agent: FfiAgentInfo?,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    hostName: String? = null,
    isHostOnline: Boolean = true,
    folderName: String? = null,
) {
    val c = VerrePalette.colors
    val lastTurn = usage?.lastTurn
    val contextUsed = lastTurn?.contextUsed
    val contextWindow = lastTurn?.contextWindow
    val hasContext = contextUsed != null && contextWindow != null && contextWindow > 0uL
    val limitSource = remember(usage, agent) { resolveRateLimitSource(usage, agent) }
    val hasLimits = limitSource.limits.isNotEmpty()
    val hasLeft = !hostName.isNullOrBlank() || !folderName.isNullOrBlank()

    if (!hasLeft && !hasContext && !hasLimits) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (hasLeft) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!hostName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        VerreHostBadge(isOnline = isHostOnline, size = 15.dp)
                        Text(
                            text = hostName,
                            style = VerreType.facts,
                            color = c.ink2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!folderName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        VerreFolderIcon(size = 15.dp)
                        Text(
                            text = folderName,
                            style = VerreType.facts,
                            color = c.ink2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }

        if (hasLimits || hasContext) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (hasLimits) {
                    RateLimitRingChip(
                        source = limitSource,
                        maxWindows = if (hasLeft && hasContext) 1 else 2,
                        onClick = onOpenDetails,
                    )
                }
                if (hasContext) {
                    ContextPieChip(
                        used = contextUsed!!,
                        window = contextWindow!!,
                        onClick = onOpenDetails,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageDetailsSheet(
    usage: FfiThreadUsage?,
    agent: FfiAgentInfo?,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowMs = System.currentTimeMillis()
        }
    }

    val lastTurn = usage?.lastTurn
    val total = usage?.total
    val contextUsed = lastTurn?.contextUsed
    val contextWindow = lastTurn?.contextWindow
    val hasContext = contextUsed != null && contextWindow != null && contextWindow > 0uL
    val limitSource = remember(usage, agent) { resolveRateLimitSource(usage, agent) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.desk,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Context & Quota",
                style = VerreType.navTitle,
                color = c.ink,
            )

            if (hasContext) {
                val pct = ((contextUsed!!.toDouble() / contextWindow!!.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
                val tone = contextTone(pct)
                VerreCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Context window", style = VerreType.rowTitle, color = c.ink)
                        Text(
                            text = "$pct% used",
                            style = VerreType.rowTitle.tabular,
                            color = toneValueColor(tone),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    UsageHairline(
                        fillPercent = pct,
                        tone = tone,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${formatTokens(contextUsed)} / ${formatTokens(contextWindow)} tokens",
                        style = VerreType.facts.tabular,
                        color = c.ink2,
                    )
                    val breakdown = buildList {
                        total?.input?.let { add("Input ${formatTokens(it)}") }
                        total?.cachedInput?.takeIf { it > 0uL }?.let { add("Cached ${formatTokens(it)}") }
                        total?.output?.let { add("Output ${formatTokens(it)}") }
                        total?.reasoning?.takeIf { it > 0uL }?.let { add("Reasoning ${formatTokens(it)}") }
                    }
                    if (breakdown.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Thread total · ${breakdown.joinToString(" · ")}",
                            style = VerreType.caption.tabular,
                            color = c.faint,
                        )
                    }
                }
            }

            if (limitSource.limits.isNotEmpty()) {
                VerreCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(14.dp),
                ) {
                    Text(
                        text = agent?.name?.let { "$it Rate Limits" } ?: "Rate Limits",
                        style = VerreType.rowTitle,
                        color = c.ink,
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        limitSource.limits.forEachIndexed { idx, limit ->
                            if (idx > 0) VerreHairlineDivider()
                            val tone = limitTone(limit)
                            val rem = remainingPercent(limit)
                            val used = usedPercent(limit)
                            val reset = resetLabel(limit, nowMs)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = limit.label,
                                        style = VerreType.facts,
                                        color = c.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    UsageHairline(fillPercent = rem, tone = tone, width = 44.dp)
                                    Text(
                                        text = "$rem% left",
                                        style = VerreType.facts.tabular.copy(fontWeight = FontWeight.Medium),
                                        color = toneValueColor(tone),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "$used% used",
                                        style = VerreType.caption.tabular,
                                        color = c.faint,
                                    )
                                    if (reset != null) {
                                        Text(
                                            text = "Resets $reset",
                                            style = VerreType.caption.tabular,
                                            color = c.ink3,
                                        )
                                    }
                                }
                                limit.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                                    Text(
                                        text = detail,
                                        style = VerreType.caption,
                                        color = c.ink3,
                                    )
                                }
                            }
                        }
                    }

                    val meta = buildList {
                        limitSource.source?.takeIf { it.isNotBlank() }?.let { add(it) }
                        if (limitSource.source.isNullOrBlank()) {
                            limitSource.provider?.takeIf { it.isNotBlank() }?.let { add("via $it") }
                        }
                        snapshotAgeLabel(limitSource.updatedAt, nowMs)?.let { add(it) }
                    }
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        VerreHairlineDivider()
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = meta.joinToString(" · "),
                            style = VerreType.caption,
                            color = c.faint,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
