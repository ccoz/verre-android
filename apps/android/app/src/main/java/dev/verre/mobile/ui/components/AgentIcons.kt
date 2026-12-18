package dev.verre.mobile.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import dev.verre.mobile.ui.theme.VerrePalette
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

private val PROJECT_MONOGRAM_LIGHT = listOf(
    Color(0xFFDC2626), // red-600
    Color(0xFFEA580C), // orange-600
    Color(0xFFB45309), // amber-700
    Color(0xFF4D7C0F), // lime-700
    Color(0xFF15803D), // green-700
    Color(0xFF047857), // emerald-700
    Color(0xFF0F766E), // teal-700
    Color(0xFF0E7490), // cyan-700
    Color(0xFF0369A1), // sky-700
    Color(0xFF2563EB), // blue-600
    Color(0xFF4F46E5), // indigo-600
    Color(0xFF7C3AED), // violet-600
    Color(0xFF9333EA), // purple-600
    Color(0xFFC026D3), // fuchsia-600
    Color(0xFFDB2777), // pink-600
    Color(0xFFE11D48), // rose-600
)

private val PROJECT_MONOGRAM_DARK = listOf(
    Color(0xFFF87171), // red-400
    Color(0xFFFB923C), // orange-400
    Color(0xFFFBBF24), // amber-400
    Color(0xFFA3E635), // lime-400
    Color(0xFF4ADE80), // green-400
    Color(0xFF34D399), // emerald-400
    Color(0xFF2DD4BF), // teal-400
    Color(0xFF22D3EE), // cyan-400
    Color(0xFF38BDF8), // sky-400
    Color(0xFF60A5FA), // blue-400
    Color(0xFF818CF8), // indigo-400
    Color(0xFFA78BFA), // violet-400
    Color(0xFFC084FC), // purple-400
    Color(0xFFE879F9), // fuchsia-400
    Color(0xFFF472B6), // pink-400
    Color(0xFFFB7185), // rose-400
)

private fun projectMonogramGlyph(name: String): String {
    val normalized = Normalizer.normalize(name, Normalizer.Form.NFKC).trim()
    val first = normalized.firstOrNull { it.isLetterOrDigit() } ?: return "P"
    return first.toString().uppercase(Locale.ROOT)
}

private fun projectMonogramColor(name: String, isDark: Boolean): Color {
    val seed = Normalizer.normalize(name, Normalizer.Form.NFKC).trim().lowercase(Locale.US)
        .ifEmpty { "project" }
    val palette = if (isDark) PROJECT_MONOGRAM_DARK else PROJECT_MONOGRAM_LIGHT
    var index = 0
    for (ch in seed) {
        index = ((index * 31) + ch.code).mod(palette.size)
    }
    return palette[index]
}

/**
 * Deterministic tinted rounded-square project initial badge matching Verre Desktop's
 * `ProjectMonogram` (e.g. teal `V`, sky `A`, fuchsia `F`).
 */
@Composable
fun VerreProjectMonogram(
    name: String,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val glyph = remember(name) { projectMonogramGlyph(name) }
    val color = remember(name, c.isDark) { projectMonogramColor(name, c.isDark) }
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = color,
            fontSize = (size.value * 0.62f).sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = (size.value * 0.72f).sp,
        )
    }
}

/**
 * Minimal Verre glass prism brand mark matching the Desktop sidebar top-left logo.
 */
@Composable
fun VerreBrandMark(
    size: Dp = 18.dp,
    tint: Color = VerrePalette.colors.ink,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = (this.size.minDimension * 0.105f).coerceAtLeast(1.3.dp.toPx())
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.42f
        drawCircle(
            color = tint,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        drawCircle(
            color = tint.copy(alpha = 0.45f),
            radius = r * 0.46f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke * 0.85f),
        )
    }
}

/**
 * Sky-blue rounded folder icon matching the reference macOS/iOS project & breadcrumb folder glyph.
 */
@Composable
fun VerreFolderIcon(
    size: Dp = 22.dp,
    tint: Color = VerrePalette.colors.folderBlue,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = Icons.Default.Folder,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size),
    )
}

/**
 * Crisp split-pane sidebar/drawer icon (rounded square with vertical divider) matching the
 * conversation top-right changes drawer button.
 */
@Composable
fun VerreDrawerIcon(
    size: Dp = 18.dp,
    tint: Color = VerrePalette.colors.ink,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = 1.5.dp.toPx()
        val inset = stroke / 2f + 1.dp.toPx()
        val w = this.size.width - inset * 2f
        val h = this.size.height - inset * 2f
        val radius = 3.5.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(inset, inset),
            size = Size(w, h),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = stroke),
        )
        val dividerX = inset + w * 0.64f
        drawLine(
            color = tint,
            start = Offset(dividerX, inset),
            end = Offset(dividerX, inset + h),
            strokeWidth = stroke,
        )
    }
}

/**
 * Host platform badge with a tiny live status dot overlay for the composer footer bar.
 */
@Composable
fun VerreHostBadge(
    isOnline: Boolean,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    Box(modifier = modifier.size(size + 3.dp)) {
        Icon(
            imageVector = Icons.Default.Computer,
            contentDescription = null,
            tint = c.ink2,
            modifier = Modifier
                .size(size)
                .align(Alignment.CenterStart),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(7.dp)
                .clip(CircleShape)
                .background(c.canvas)
                .padding(1.dp)
                .clip(CircleShape)
                .background(if (isOnline) c.online else c.faint),
        )
    }
}

/**
 * Normalizes compact SVG elliptical arc flags (`00`, `01`, `10`, `11` directly followed by
 * coordinates) so AndroidX [PathParser] can parse all bundled vector marks without error.
 */
internal fun normalizeSvgArcFlags(d: String): String {
    if (!d.contains('a') && !d.contains('A')) return d
    val out = StringBuilder(d.length + 24)
    val n = d.length
    var i = 0

    fun skipSep() {
        while (i < n && (d[i] == ' ' || d[i] == ',' || d[i] == '\t' || d[i] == '\n' || d[i] == '\r')) i++
    }

    fun readNumber(): String? {
        skipSep()
        if (i >= n) return null
        val start = i
        if (d[i] == '+' || d[i] == '-') i++
        var hasDigit = false
        while (i < n && d[i] in '0'..'9') {
            hasDigit = true
            i++
        }
        if (i < n && d[i] == '.') {
            i++
            while (i < n && d[i] in '0'..'9') {
                hasDigit = true
                i++
            }
        }
        if (!hasDigit) {
            i = start
            return null
        }
        if (i < n && (d[i] == 'e' || d[i] == 'E')) {
            val expStart = i
            i++
            if (i < n && (d[i] == '+' || d[i] == '-')) i++
            var expDigits = false
            while (i < n && d[i] in '0'..'9') {
                expDigits = true
                i++
            }
            if (!expDigits) i = expStart
        }
        return d.substring(start, i)
    }

    fun readFlag(): Char? {
        skipSep()
        if (i >= n) return null
        val ch = d[i]
        return if (ch == '0' || ch == '1') {
            i++
            ch
        } else {
            null
        }
    }

    while (i < n) {
        val ch = d[i]
        if (ch == 'a' || ch == 'A') {
            out.append(ch)
            i++
            var firstTuple = true
            while (true) {
                val save = i
                val rx = readNumber()
                val ry = if (rx != null) readNumber() else null
                val rot = if (ry != null) readNumber() else null
                val large = if (rot != null) readFlag() else null
                val sweep = if (large != null) readFlag() else null
                val x = if (sweep != null) readNumber() else null
                val y = if (x != null) readNumber() else null
                if (rx == null || ry == null || rot == null || large == null || sweep == null || x == null || y == null) {
                    i = save
                    break
                }
                if (!firstTuple) out.append(' ')
                out.append(rx).append(' ')
                    .append(ry).append(' ')
                    .append(rot).append(' ')
                    .append(large).append(' ')
                    .append(sweep).append(' ')
                    .append(x).append(' ')
                    .append(y)
                firstTuple = false
            }
        } else {
            out.append(ch)
            i++
        }
    }
    return out.toString()
}

// MARK: Agent vector mark schema & offscreen rasterization cache (adapted from KettuAI/android)

data class MarkColor(val light: Long, val dark: Long, val opacity: Float = 1f) {
    fun resolveArgb(isDark: Boolean, layerOpacity: Float): Int {
        val base = if (isDark) dark else light
        val a = (((base ushr 24) and 0xFF) * opacity * layerOpacity).toInt().coerceIn(0, 255)
        return (a shl 24) or (base.toInt() and 0x00FFFFFF)
    }
}

data class MarkStop(val color: MarkColor, val offset: Float)

data class MarkGradient(
    val stops: List<MarkStop>,
    val radial: Boolean,
    val points: FloatArray,
    val objectBox: Boolean = true,
    val transform: FloatArray? = null,
)

sealed interface MarkPaint {
    data object Ink : MarkPaint
    data class Solid(val color: MarkColor) : MarkPaint
    data class Grad(val gradient: MarkGradient) : MarkPaint
}

data class MarkStroke(
    val width: Float,
    val cap: String = "butt",
    val join: String = "miter",
    val dash: FloatArray? = null,
)

data class MarkLayer(
    val d: String,
    val paint: MarkPaint,
    val transform: FloatArray? = null,
    val evenOdd: Boolean = false,
    val stroke: MarkStroke? = null,
    val opacity: Float = 1f,
    val blur: Float = 0f,
    val clip: String? = null,
    val clipTransform: FloatArray? = null,
)

data class MarkArt(
    val vbX: Float,
    val vbY: Float,
    val vbW: Float,
    val vbH: Float,
    val color: List<MarkLayer>,
    val mono: List<MarkLayer>,
)

private class CachedAgentMark(val bitmap: Bitmap) {
    val imageBitmap: ImageBitmap by lazy(LazyThreadSafetyMode.PUBLICATION) { bitmap.asImageBitmap() }
}

private val agentMarkCache = ConcurrentHashMap<String, CachedAgentMark>()

/** Converts an SVG [a,b,c,d,e,f] affine matrix into an Android [Matrix]. */
private fun svgMatrix(m: FloatArray?): Matrix {
    val matrix = Matrix()
    if (m != null && m.size == 6) {
        matrix.setValues(floatArrayOf(m[0], m[2], m[4], m[1], m[3], m[5], 0f, 0f, 1f))
    }
    return matrix
}

/** Offscreen-rasterizes and caches an agent brand mark for zero-jank scrolling in Compose lists. */
private fun rasterizeAgentMarkCached(
    harness: String,
    art: MarkArt,
    pxSize: Int,
    isDark: Boolean,
    mono: Boolean,
    inkArgb: Int,
): CachedAgentMark {
    val key = "$harness|$pxSize|$isDark|$mono|$inkArgb"
    return agentMarkCache.getOrPut(key) {
        val safePx = max(8, pxSize)
        val bitmap = createBitmap(safePx, safePx)
        val canvas = AndroidCanvas(bitmap)
        val scale = min(safePx / max(1f, art.vbW), safePx / max(1f, art.vbH))
        val tx = (safePx - art.vbW * scale) / 2f - art.vbX * scale
        val ty = (safePx - art.vbH * scale) / 2f - art.vbY * scale
        val rootMatrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(tx, ty)
        }
        canvas.concat(rootMatrix)

        val layers = if (mono) art.mono else art.color
        for (layer in layers) {
            val rawPath = try {
                PathParser.createPathFromPathData(normalizeSvgArcFlags(layer.d))
            } catch (_: Throwable) {
                null
            } ?: continue
            val path = AndroidPath(rawPath).apply {
                fillType = if (layer.evenOdd) AndroidPath.FillType.EVEN_ODD else AndroidPath.FillType.WINDING
                if (layer.transform != null) transform(svgMatrix(layer.transform))
            }
            val bounds = RectF()
            @Suppress("DEPRECATION")
            path.computeBounds(bounds, true)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            if (layer.stroke != null) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = layer.stroke.width
                paint.strokeCap = when (layer.stroke.cap) {
                    "round" -> Paint.Cap.ROUND
                    "square" -> Paint.Cap.SQUARE
                    else -> Paint.Cap.BUTT
                }
                paint.strokeJoin = when (layer.stroke.join) {
                    "round" -> Paint.Join.ROUND
                    "bevel" -> Paint.Join.BEVEL
                    else -> Paint.Join.MITER
                }
                val dash = layer.stroke.dash
                if (dash != null && dash.size >= 2) {
                    paint.pathEffect = DashPathEffect(dash, 0f)
                }
            } else {
                paint.style = Paint.Style.FILL
            }

            if (layer.blur > 0.05f) {
                paint.maskFilter = BlurMaskFilter(layer.blur, BlurMaskFilter.Blur.NORMAL)
            }

            when (val p = layer.paint) {
                is MarkPaint.Ink -> {
                    val a = (((inkArgb ushr 24) and 0xFF) * layer.opacity).toInt().coerceIn(0, 255)
                    paint.color = (a shl 24) or (inkArgb and 0x00FFFFFF)
                }
                is MarkPaint.Solid -> {
                    paint.color = p.color.resolveArgb(isDark, layer.opacity)
                }
                is MarkPaint.Grad -> {
                    val g = p.gradient
                    if (g.stops.isNotEmpty()) {
                        val stopColors = IntArray(g.stops.size) { i ->
                            g.stops[i].color.resolveArgb(isDark, layer.opacity)
                        }
                        val stopPos = FloatArray(g.stops.size) { i -> g.stops[i].offset.coerceIn(0f, 1f) }
                        val shader: Shader = if (g.radial && g.points.size >= 3) {
                            val cx = if (g.objectBox) bounds.left + g.points[0] * bounds.width() else g.points[0]
                            val cy = if (g.objectBox) bounds.top + g.points[1] * bounds.height() else g.points[1]
                            val r = max(0.01f, if (g.objectBox) g.points[2] * max(bounds.width(), bounds.height()) else g.points[2])
                            RadialGradient(cx, cy, r, stopColors, stopPos, Shader.TileMode.CLAMP)
                        } else if (g.points.size >= 4) {
                            val x1 = if (g.objectBox) bounds.left + g.points[0] * bounds.width() else g.points[0]
                            val y1 = if (g.objectBox) bounds.top + g.points[1] * bounds.height() else g.points[1]
                            val x2 = if (g.objectBox) bounds.left + g.points[2] * bounds.width() else g.points[2]
                            val y2 = if (g.objectBox) bounds.top + g.points[3] * bounds.height() else g.points[3]
                            LinearGradient(x1, y1, x2, y2, stopColors, stopPos, Shader.TileMode.CLAMP)
                        } else {
                            paint.color = stopColors.first()
                            LinearGradient(0f, 0f, 1f, 0f, stopColors, stopPos, Shader.TileMode.CLAMP)
                        }
                        if (g.transform != null) shader.setLocalMatrix(svgMatrix(g.transform))
                        paint.shader = shader
                    }
                }
            }

            canvas.save()
            if (layer.clip != null) {
                val clipPath = try {
                    PathParser.createPathFromPathData(normalizeSvgArcFlags(layer.clip))
                } catch (_: Throwable) {
                    null
                }
                if (clipPath != null) {
                    if (layer.clipTransform != null) clipPath.transform(svgMatrix(layer.clipTransform))
                    canvas.clipPath(clipPath)
                }
            }
            canvas.drawPath(path, paint)
            canvas.restore()
        }
        CachedAgentMark(bitmap)
    }
}

private fun rasterizeAgentMark(
    harness: String,
    art: MarkArt,
    pxSize: Int,
    isDark: Boolean,
    mono: Boolean,
    inkArgb: Int,
): ImageBitmap = rasterizeAgentMarkCached(harness, art, pxSize, isDark, mono, inkArgb).imageBitmap

/**
 * Brand vector marks for supported coding agents/providers (Antigravity, Claude Code, Codex,
 * Devin, Kiro, Gemini, OpenCode, Cursor, Cline, Copilot, etc.) sourced from KettuAI/android,
 * with a clean monogram fallback for custom unknown ACP agents.
 */
@Composable
fun VerreAgentBadge(
    agentId: String?,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    tint: Color? = null,
) {
    val c = VerrePalette.colors
    val resolved = remember(agentId) { AgentMarkArt.resolve(agentId) }
    val resolvedTint = tint ?: if (mono) LocalContentColor.current else c.ink

    if (resolved != null) {
        val (harness, art) = resolved
        val density = LocalDensity.current
        val pxSize = ceil(with(density) { size.toPx() }).toInt().coerceAtLeast(16)
        val bmp = remember(harness, pxSize, c.isDark, mono, resolvedTint) {
            rasterizeAgentMark(harness, art, pxSize, c.isDark, mono, resolvedTint.toArgb())
        }
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = modifier.size(size),
        )
    } else {
        val letter = agentId.orEmpty().trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
        val fg = if (mono) resolvedTint else c.ink2
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.25f))
                .background(if (mono) Color.Transparent else c.subtle)
                .border(
                    width = 0.5.dp,
                    color = if (mono) fg.copy(alpha = 0.35f) else c.line,
                    shape = RoundedCornerShape(size * 0.25f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = letter,
                color = fg,
                fontSize = (size.value * 0.58f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
