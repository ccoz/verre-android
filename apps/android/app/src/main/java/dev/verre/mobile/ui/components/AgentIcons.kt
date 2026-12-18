package dev.verre.mobile.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.verre.mobile.ui.theme.VerrePalette
import kotlin.math.cos
import kotlin.math.sin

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
 * Distinct vector marks for native coding agents (Antigravity, Claude, Codex, Devin, Kiro)
 * with a clean monogram fallback for custom ACP agents.
 */
@Composable
fun VerreAgentBadge(
    agentId: String?,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val c = VerrePalette.colors
    val normalized = agentId.orEmpty().trim().lowercase()
    when {
        normalized.contains("antigravity") || normalized == "agy" -> {
            // Smooth multi-color chevron A mark
            Canvas(modifier = modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.86f)
                    cubicTo(w * 0.28f, h * 0.56f, w * 0.40f, h * 0.16f, w * 0.50f, h * 0.16f)
                    cubicTo(w * 0.60f, h * 0.16f, w * 0.72f, h * 0.56f, w * 0.84f, h * 0.86f)
                }
                val brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF4285F4),
                        Color(0xFFEA4335),
                        Color(0xFFFBBC05),
                        Color(0xFF34A853),
                        Color(0xFF4285F4),
                    ),
                    start = Offset(0f, h),
                    end = Offset(w, h * 0.3f),
                )
                drawPath(
                    path = path,
                    brush = brush,
                    style = Stroke(
                        width = (w * 0.19f).coerceAtLeast(2.dp.toPx()),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
        normalized.contains("claude") -> {
            // Warm coral starburst mark
            Canvas(modifier = modifier.size(size)) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.42f
                val stroke = (this.size.minDimension * 0.13f).coerceAtLeast(1.5.dp.toPx())
                val coral = Color(0xFFD97757)
                for (i in 0 until 6) {
                    val angle = Math.toRadians(i * 30.0)
                    val dx = (cos(angle) * r).toFloat()
                    val dy = (sin(angle) * r).toFloat()
                    drawLine(
                        color = coral,
                        start = Offset(cx - dx, cy - dy),
                        end = Offset(cx + dx, cy + dy),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        normalized.contains("codex") || normalized.contains("openai") -> {
            // Crisp monochrome hexagon ring
            Canvas(modifier = modifier.size(size)) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.38f
                val stroke = (this.size.minDimension * 0.14f).coerceAtLeast(1.5.dp.toPx())
                val path = Path()
                for (i in 0 until 6) {
                    val angle = Math.toRadians(i * 60.0 - 30.0)
                    val x = cx + (cos(angle) * r).toFloat()
                    val y = cy + (sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(
                    path = path,
                    color = c.ink,
                    style = Stroke(width = stroke, join = StrokeJoin.Round),
                )
            }
        }
        else -> {
            val letter = normalized.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
            val accent = when {
                normalized.contains("devin") -> Color(0xFF0EA5E9)
                normalized.contains("kiro") -> Color(0xFF8B5CF6)
                else -> c.ink2
            }
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(0.5.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    color = accent,
                    fontSize = (size.value * 0.62f).sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
