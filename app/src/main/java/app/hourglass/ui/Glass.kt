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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.runtime.remember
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
    val ctx = LocalContext.current
    val g = remember { GlassArt.get(ctx) }
    Canvas(modifier) {
        if (g != null) drawPainted(g, shown.coerceAtLeast(0f), strata, flowing, phase)
        else drawHourglass(shown.coerceAtLeast(0f), strata, flowing, phase)
    }
}

/** A small still hourglass for the shelf. */
@Composable
fun MiniGlass(top: Float, strata: List<Int>, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val g = remember { GlassArt.get(ctx) }
    Canvas(modifier) { if (g != null) drawPainted(g, top, strata, false, 0f, mini = true) else drawHourglass(top, strata, false, 0f, mini = true) }
}

/** The Codex-painted frame (glass cut out) and the glass profile measured from it by tools/pack_art.py. */
class GlassArt(val frame: ImageBitmap, val aspect: Float, val neck: Int, val ys: FloatArray, val ls: FloatArray, val rs: FloatArray) {
    companion object {
        @Volatile private var cached: GlassArt? = null
        @Volatile private var tried = false
        fun get(ctx: android.content.Context): GlassArt? = synchronized(this) {
            if (!tried) {
                tried = true
                cached = runCatching {
                    val o = org.json.JSONObject(ctx.assets.open("art/glass.json").bufferedReader().readText())
                    val rows = o.getJSONArray("rows")
                    val n = rows.length()
                    val ys = FloatArray(n); val ls = FloatArray(n); val rs = FloatArray(n)
                    for (i in 0 until n) rows.getJSONArray(i).let { ys[i] = it.getDouble(0).toFloat(); ls[i] = it.getDouble(1).toFloat(); rs[i] = it.getDouble(2).toFloat() }
                    val bmp = ctx.assets.open("art/glass_frame.webp").use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap()
                    GlassArt(bmp, o.getDouble("aspect").toFloat(), o.getInt("neck"), ys, ls, rs)
                }.getOrNull()
            }
            cached
        }
    }
}

private fun DrawScope.drawPainted(g: GlassArt, top: Float, strata: List<Int>, flowing: Boolean, phase: Float, mini: Boolean = false) {
    // fit the picture into the canvas
    val boxAspect = size.width / size.height
    val w: Float; val h: Float
    if (boxAspect > g.aspect) { h = size.height; w = h * g.aspect } else { w = size.width; h = w / g.aspect }
    val ox = (size.width - w) / 2; val oy = (size.height - h) / 2
    val n = g.ys.size
    val y = FloatArray(n) { oy + g.ys[it] * h }
    val l = FloatArray(n) { ox + g.ls[it] * w }
    val r = FloatArray(n) { ox + g.rs[it] * w }
    val rowH = if (n > 1) (y[n - 1] - y[0]) / (n - 1) else 1f
    val neck = g.neck
    val cx = (l[neck] + r[neck]) / 2
    // area of the rows, gathered from the neck up (top bulb) and from the bottom up (bottom bulb)
    val upCum = FloatArray(neck + 1)
    for (k in 1..neck) upCum[k] = upCum[k - 1] + (r[neck - k + 1] - l[neck - k + 1]) * rowH
    val downN = n - 1 - neck
    val botCum = FloatArray(downN + 1)
    for (k in 1..downN) botCum[k] = botCum[k - 1] + (r[n - k] - l[n - k]) * rowH
    val total = min(upCum[neck], botCum[downN])
    val perYear = total * 0.95f / CAPACITY
    fun topY(a: Float): Float { var k = 0; while (k < neck && upCum[k] < a) k++; return y[neck - k] }
    fun botY(a: Float): Float { var k = 0; while (k < downN && botCum[k] < a) k++; return y[n - 1 - k] }

    val glass = Path().apply {
        moveTo(l[0], y[0])
        var i = 0
        while (i < n) { lineTo(l[i], y[i]); i += 2 }
        lineTo(l[n - 1], y[n - 1]); lineTo(r[n - 1], y[n - 1])
        i = n - 1
        while (i >= 0) { lineTo(r[i], y[i]); i -= 2 }
        lineTo(r[0], y[0]); close()
    }
    val gl = l.min(); val gr = r.max(); val gw = gr - gl
    val half = gw / 2 + 4
    drawPath(glass, Color(0x10FFFFFF))
    val grain = if (mini) null else ShaderBrush(ImageShader(Grain.image, TileMode.Repeated, TileMode.Repeated))
    // the sides of a round bulb are in shade: darker towards the glass, lit in the middle
    val volume = Brush.horizontalGradient(
        0f to Color(0x66140C04), 0.22f to Color(0x14140C04), 0.45f to Color(0x10FFF4D8), 0.62f to Color.Transparent,
        0.85f to Color(0x24140C04), 1f to Color(0x70140C04), startX = gl, endX = gr,
    )
    clipPath(glass) {
        // sand above: a funnel-shaped surface with a lit rim, darker and denser towards the neck
        val a = min(top * perYear, upCum[neck] * 0.97f)
        if (a > 0.5f) {
            val ys = topY(a)
            val dip = min(if (mini) 3f else half * 0.22f, (y[neck] - ys) * 0.55f)
            val surface = Path().apply {
                moveTo(cx - half, ys)
                cubicTo(cx - half * 0.45f, ys + dip * 0.15f, cx - half * 0.12f, ys + dip, cx, ys + dip * 1.05f)
                cubicTo(cx + half * 0.12f, ys + dip, cx + half * 0.45f, ys + dip * 0.15f, cx + half, ys)
            }
            val body = Path().apply { addPath(surface); lineTo(cx + half, y[neck] + 1); lineTo(cx - half, y[neck] + 1); close() }
            drawPath(body, Brush.verticalGradient(listOf(Color(0xFFE6C88E), C.sand, C.sandDeep, Color(0xFF8F6A35)), ys, y[neck]))
            grain?.let { drawPath(body, it) }
            drawPath(body, volume)
            if (!mini) drawPath(surface, Color(0x88FFF1CF), style = Stroke(width = 1.6f))
        }

        // the lived years: each a layer of a cone-shaped pile, with a slightly uneven edge, oldest at the bottom
        val peak = half * (if (mini) 0.10f else 0.16f)
        val amp = if (mini) 0.2f else half * 0.007f
        val bottom = y[n - 1] + 6
        fun layer(yi: Float, seed: Int): Path = Path().apply {
            val steps = if (mini) 16 else 48
            for (k in 0..steps) {
                val x = cx - half + 2 * half * k / steps
                val d = kotlin.math.abs(x - cx) / half
                val t0 = (1 - d).coerceIn(0f, 1f)
                val cone = t0 * t0 * (3 - 2 * t0)
                val wave = amp * (sin(x * 0.045f + seed * 1.37f) + 0.5f * sin(x * 0.09f + seed * 2.11f))
                val yy = yi + peak * 0.3f - peak * 1.5f * cone + wave
                if (k == 0) moveTo(x, yy) else lineTo(x, yy)
            }
            lineTo(cx + half, bottom); lineTo(cx - half, bottom); close()
        }
        var pileTop = y[n - 1]
        var top0: Path? = null
        for (i in strata.indices.reversed()) {
            val yi = botY(min((i + 1) * perYear, botCum[downN] * 0.985f))
            val p = layer(yi, i)
            if (i == strata.lastIndex) { pileTop = yi + peak * 0.3f - peak * 1.5f; top0 = p }
            drawPath(p, Color(strata[i]))
        }
        top0?.let { pile ->
            grain?.let { drawPath(pile, it) }
            drawPath(pile, volume)
        }

        // the stream: a thin falling thread with grains running down it, and a little splash on the pile
        if (flowing && top > 0.3f) {
            val nw = (r[neck] - l[neck]).coerceAtLeast(2f)
            val sw = (nw * 0.4f).coerceIn(1.2f, 3.4f)
            drawLine(Brush.verticalGradient(listOf(Color(0xFFE6C88E), C.sand.copy(alpha = 0.75f)), y[neck], pileTop), Offset(cx, y[neck]), Offset(cx, pileTop), strokeWidth = sw)
            for (k in 0 until 9) {
                val f = (phase + k / 9f) % 1f
                drawCircle(if (k % 3 == 0) Color(0xFFF3DDA8) else C.sandDeep, radius = sw * 0.45f,
                    center = Offset(cx + (if (k % 2 == 0) 0.7f else -0.7f), y[neck] + f * (pileTop - y[neck])))
            }
            for (k in 0 until 5) {
                val f = (phase * 1.7f + k / 5f) % 1f
                val dx = (if (k % 2 == 0) 1 else -1) * (2f + k * 1.6f) * f * sw
                drawCircle(Color(0xFFE6C88E).copy(alpha = 1 - f), radius = sw * 0.35f, center = Offset(cx + dx, pileTop - sw * 2 * sin(f * PI.toFloat())))
            }
        }
        // glass sheen: a soft band down the left and a thin one on the right
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x22FFFFFF), Color.Transparent), gl + gw * 0.08f, gl + gw * 0.3f), Offset(gl + gw * 0.08f, y[0]), Size(gw * 0.22f, y[n - 1] - y[0]))
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x14FFFFFF), Color.Transparent), gl + gw * 0.78f, gl + gw * 0.86f), Offset(gl + gw * 0.78f, y[0]), Size(gw * 0.08f, y[n - 1] - y[0]))
    }
    drawPath(glass, Color(0x40FFFFFF), style = Stroke(width = if (mini) 0.8f else 1.4f))
    drawImage(g.frame, dstOffset = IntOffset(ox.toInt(), oy.toInt()), dstSize = IntSize(w.toInt(), h.toInt()), filterQuality = FilterQuality.High)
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

/** A tile of sand grains: dark and light specks laid over the sand colours. */
object Grain {
    val image: ImageBitmap by lazy {
        val n = 96
        val bmp = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
        val r = java.util.Random(7)
        for (yy in 0 until n) for (xx in 0 until n) {
            val v = r.nextFloat()
            val c = when {
                v < 0.16f -> android.graphics.Color.argb(40 + r.nextInt(50), 40, 24, 8)
                v < 0.26f -> android.graphics.Color.argb(40 + r.nextInt(60), 255, 244, 214)
                else -> 0
            }
            bmp.setPixel(xx, yy, c)
        }
        bmp.asImageBitmap()
    }
}

/** Freezes animation for screenshots. */
object Still { @Volatile var on = false }
