package app.hourglass.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Years a full bulb holds. */
private const val CAPACITY = 112f

/**
 * The hourglass: [top] years of sand still above (the forecast), [strata] the colour of each lived year below,
 * a thin stream while [flowing]. The sand above settles smoothly when the forecast changes.
 */
@Composable
fun Hourglass(top: Float, strata: List<Int>, flowing: Boolean, modifier: Modifier = Modifier, still: Boolean = false) {
    val shown by animateFloatAsState(top, if (still || Still.on) tween(0) else tween(1100), label = "sand")
    val phase = if (flowing && !Still.on) {
        val tr = rememberInfiniteTransition(label = "stream")
        tr.animateFloat(0f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing)), label = "phase").value
    } else 0f
    Canvas(modifier) { drawHourglass(shown.coerceAtLeast(0f), strata, flowing, phase) }
}

/** A small still hourglass for the shelf. */
@Composable
fun MiniGlass(top: Float, strata: List<Int>, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawHourglass(top, strata, false, 0f, mini = true) }
}

private fun DrawScope.drawHourglass(top: Float, strata: List<Int>, flowing: Boolean, phase: Float, mini: Boolean = false) {
    val w = size.width; val h = size.height
    val cx = w / 2
    val cap = (h * 0.045f).coerceAtLeast(5f)
    val y0 = cap + 2f; val y1 = h - cap - 2f
    val ym = (y0 + y1) / 2; val hh = (y1 - y0) / 2
    val r = min(w * 0.40f, hh * 0.80f)
    val neck = (r * 0.055f).coerceAtLeast(2.2f)

    fun wf(t: Float): Float {
        val s = min(1f, t / 0.82f)
        var x = neck + (r - neck) * sin(s * PI / 2).toFloat().pow(1.15f)
        if (t > 0.82f) { val u = (t - 0.82f) / 0.18f; x *= 1 - 0.22f * u * u }
        return x
    }

    // area from the neck outwards, to fill by volume
    val n = 120
    val cum = FloatArray(n + 1)
    for (i in 1..n) cum[i] = cum[i - 1] + 2 * wf((i - 0.5f) / n) * hh / n
    val total = cum[n]
    fun tAt(a: Float): Float {
        if (a <= 0) return 0f
        if (a >= total) return 1f
        var i = 1
        while (i < n && cum[i] < a) i++
        val f = (a - cum[i - 1]) / (cum[i] - cum[i - 1])
        return (i - 1 + f) / n
    }
    val perYear = total * 0.95f / CAPACITY

    val glass = Path().apply {
        for (i in n downTo 0) { val t = i.toFloat() / n; val p = Offset(cx - wf(t), ym - t * hh); if (i == n) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        for (i in 1..n) { val t = i.toFloat() / n; lineTo(cx - wf(t), ym + t * hh) }
        for (i in n downTo 0) { val t = i.toFloat() / n; lineTo(cx + wf(t), ym + t * hh) }
        for (i in 1..n) { val t = i.toFloat() / n; lineTo(cx + wf(t), ym - t * hh) }
        close()
    }

    // the frame: posts behind the glass
    val postW = (w * 0.012f).coerceAtLeast(2f)
    for (sx in listOf(-1, 1)) {
        drawRect(C.brassDeep, Offset(cx + sx * (r + 9f) - postW / 2, cap), Size(postW, h - 2 * cap))
    }

    drawPath(glass, Color(0x0FFFFFFF))
    clipPath(glass) {
        // sand above
        val a = min(top * perYear, total * 0.97f)
        if (a > 0.5f) {
            val t = tAt(a)
            val ys = ym - t * hh
            val dip = min(if (mini) 2f else 7f, t * hh * 0.3f)
            val p = Path().apply {
                moveTo(cx - r - 6, ys); quadraticTo(cx, ys + 2 * dip, cx + r + 6, ys)
                lineTo(cx + r + 6, ym + 1); lineTo(cx - r - 6, ym + 1); close()
            }
            drawPath(p, Brush.verticalGradient(listOf(C.sand, C.sandDeep), ys, ym))
        }
        // the lived years, oldest at the bottom
        val bump = min(if (mini) 2.5f else 7f, r * 0.08f)
        var pileTop = y1
        for (i in strata.indices.reversed()) {
            val ai = min((i + 1) * perYear, total * 0.985f)
            val yi = ym + tAt(total - ai) * hh
            if (i == strata.lastIndex) pileTop = yi - bump * 1.2f
            val p = Path().apply {
                moveTo(cx - r - 6, yi + bump * 0.4f); quadraticTo(cx, yi - bump * 1.6f, cx + r + 6, yi + bump * 0.4f)
                lineTo(cx + r + 6, y1 + 6); lineTo(cx - r - 6, y1 + 6); close()
            }
            drawPath(p, Color(strata[i]))
        }
        // the stream
        if (flowing && top > 0.3f) {
            drawLine(C.sand.copy(alpha = 0.9f), Offset(cx, ym), Offset(cx, pileTop), strokeWidth = (neck * 0.7f).coerceAtLeast(1.4f))
            for (k in 0 until 6) {
                val f = (phase + k / 6f) % 1f
                drawCircle(C.brassLight, radius = neck * 0.55f, center = Offset(cx + (if (k % 2 == 0) 0.6f else -0.6f), ym + f * (pileTop - ym)))
            }
        }
        // a soft highlight on the left of the glass
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x16FFFFFF), Color.Transparent), cx - r * 0.8f, cx - r * 0.45f), Offset(cx - r * 0.8f, y0), Size(r * 0.35f, y1 - y0))
    }
    drawPath(glass, C.glass, style = Stroke(width = if (mini) 1f else 1.6f))

    // the caps
    val capW = 2 * r + 28f
    val brush = Brush.verticalGradient(listOf(C.brassLight, C.brass, C.brassDeep))
    drawRoundRect(brush, Offset(cx - capW / 2, 0f), Size(capW, cap), CornerRadius(cap * 0.35f))
    drawRoundRect(brush, Offset(cx - capW / 2, h - cap), Size(capW, cap), CornerRadius(cap * 0.35f))
}

/** Freezes animation for screenshots. */
object Still { @Volatile var on = false }
