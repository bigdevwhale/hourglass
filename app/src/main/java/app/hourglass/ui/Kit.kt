package app.hourglass.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hourglass.domain.Life

// ——— art from assets ———

object Art {
    private val cache = HashMap<String, ImageBitmap?>()
    fun load(ctx: android.content.Context, path: String): ImageBitmap? = synchronized(cache) {
        cache.getOrPut(path) {
            runCatching { ctx.assets.open("art/$path.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
        }
    }
}

@Composable
fun ArtImage(path: String, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Fit, alpha: Float = 1f) {
    val ctx = LocalContext.current
    val img = remember(path) { Art.load(ctx, path) } ?: return
    Image(img, null, modifier, contentScale = scale, alpha = alpha)
}

// ——— buttons ———

// ——— materials: Codex textures cropped (not stretched) to the shape ———

@Composable
fun tex(name: String): ImageBitmap? {
    val ctx = LocalContext.current
    return remember(name) { Art.load(ctx, "tex/$name") }
}

/** Paints [img] under the content, cropped to the element's proportions. */
fun Modifier.texture(img: ImageBitmap?, alpha: Float = 1f) = drawBehind {
    if (img == null || size.width <= 0f || size.height <= 0f) return@drawBehind
    val k = size.width / size.height
    val sw: Int; val sh: Int
    if (k >= 1) { sw = img.width; sh = (img.width / k).toInt().coerceIn(1, img.height) } else { sh = img.height; sw = (img.height * k).toInt().coerceIn(1, img.width) }
    drawImage(img, srcOffset = IntOffset(0, 0), srcSize = IntSize(sw, sh), dstSize = IntSize(size.width.toInt(), size.height.toInt()), alpha = alpha)
}

/** A thin bevel: light along the top, shade along the bottom. */
private fun Modifier.bevel(light: Color, dark: Color, r: Float) = drawWithContent {
    drawContent()
    drawLine(light, Offset(r, 1.2f), Offset(size.width - r, 1.2f), strokeWidth = 2f)
    drawLine(dark, Offset(r, size.height - 1.2f), Offset(size.width - r, size.height - 1.2f), strokeWidth = 2.5f)
}

/** Dark book leather with a double brass rule: blocks, options, panels. */
@Composable
fun Modifier.leather(selected: Boolean = false, corner: Dp = 12.dp): Modifier {
    val img = tex("leather")
    val shape = RoundedCornerShape(corner)
    return this
        .clip(shape)
        .background(C.panel)
        .texture(img, 0.9f)
        .then(if (selected) Modifier.background(C.brass.copy(alpha = 0.16f)) else Modifier)
        .border(1.dp, if (selected) C.brassLight else C.brass.copy(alpha = 0.5f), shape)
        .padding(3.dp)
        .border(0.6.dp, C.brass.copy(alpha = if (selected) 0.5f else 0.18f), RoundedCornerShape(corner - 3.dp))
}

/** The main button: a brushed brass plaque with engraved lettering. */
@Composable
fun Btn(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, sub: String? = null, onClick: () -> Unit) {
    val img = tex("brass")
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier
            .heightIn(min = 54.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(C.brassLight, C.brass, C.brassDeep)))
            .texture(img, 0.55f)
            .background(Brush.verticalGradient(listOf(Color(0x33FFF3D6), Color.Transparent, Color(0x332A1A08))))
            .bevel(Color(0x88FFF1CF), Color(0x884A3315), 12f)
            .border(1.dp, C.brassDeep, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(text, style = T.btn.copy(color = Color(0xFF2A1C0D), shadow = Shadow(Color(0x66FFF0C8), Offset(0f, 1.5f), 0f)), textAlign = TextAlign.Center)
        if (sub != null) Text(sub, style = T.tiny.copy(color = Color(0xCC2A1C0D)), textAlign = TextAlign.Center)
    }
}

/** The second button: leather with a brass rule. */
@Composable
fun Ghost(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 50.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .leather(corner = 10.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn.copy(color = C.brassLight), textAlign = TextAlign.Center) }
}

/** A plain tappable word, for small secondary actions. */
@Composable
fun Link(text: String, modifier: Modifier = Modifier, color: Color = C.text2, onClick: () -> Unit) {
    Text(text, style = T.small.copy(color = color), modifier = modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp))
}

/** Back arrow and a title: the top of every inner screen. */
@Composable
fun TopBar(title: String = "", right: @Composable () -> Unit = {}, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Icon(Ic.BACK, C.text2, 22.dp)
        }
        Text(title, style = T.h3, modifier = Modifier.weight(1f))
        right()
    }
}

/** A paper card: ink on cream. */
@Composable
fun Paper(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val img = tex("paper")
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(C.paper)
            .texture(img)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x22806040))))
            .border(1.dp, C.paper2, RoundedCornerShape(4.dp))
            .padding(4.dp)
            .border(0.7.dp, C.ink2.copy(alpha = 0.35f))
            .padding(14.dp),
        content = content,
    )
}

// ——— the sheet ———

/** A panel from below over a dim scrim. Back or a tap on the scrim closes it. */
@Composable
fun BoxScope.Sheet(open: Boolean, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (open) BackHandler(onBack = onClose)
    AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0xB0000000)).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
    }
    AnimatedVisibility(
        open, modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically { it }, exit = slideOutVertically { it },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(C.bg2)
                .texture(tex("leather"), 0.8f)
                .border(1.dp, C.brass.copy(alpha = 0.5f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(CircleShape).background(C.line))
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

// ——— small pieces ———

/** Willpower as brass dots. */
@Composable
fun Dots(n: Int, max: Int = Life.MAX_WP, size: Dp = 9.dp, color: Color = C.brassLight) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(max) { i ->
            Box(Modifier.size(size).clip(CircleShape).then(if (i < n) Modifier.background(color) else Modifier.border(1.dp, color.copy(alpha = 0.45f), CircleShape)))
        }
    }
}

/** A thin bar from 0 to 100. */
@Composable
fun Bar(v: Int, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.height(5.dp).clip(CircleShape).background(C.line)) {
        Box(Modifier.fillMaxWidth(v.coerceIn(0, 100) / 100f).height(5.dp).background(color))
    }
}

/** A medal: its Codex coin, dimmed while not earned. */
@Composable
fun Coin(id: String, earned: Boolean, size: Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(C.panel), contentAlignment = Alignment.Center) {
        ArtImage("medal/$id", Modifier.size(size), ContentScale.Crop, alpha = if (earned) 1f else 0.22f)
    }
}

// ——— line icons ———

enum class Ic { SUN, SHELF, MEDAL, GEAR, BACK, SMOKE, ALCOHOL, ACTIVITY, DIET, WEIGHT, SLEEP, SOCIAL, STRESS, RISK, HABITS, LOG, HEART, CLOSE, INFO, LEFT, RIGHT }

fun factorIcon(f: Int) = Ic.entries[Ic.SMOKE.ordinal + f]

@Composable
fun Icon(ic: Ic, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawIcon(ic, color) }
}

private fun DrawScope.drawIcon(ic: Ic, color: Color) {
    val u = size.minDimension / 24f
    val st = Stroke(width = 1.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(vararg pts: Float, close: Boolean = false) = Path().apply {
        moveTo(pts[0] * u, pts[1] * u)
        var i = 2
        while (i < pts.size) { lineTo(pts[i] * u, pts[i + 1] * u); i += 2 }
        if (close) close()
    }
    fun line(vararg pts: Float, close: Boolean = false) = drawPath(p(*pts, close = close), color, style = st)
    fun circle(x: Float, y: Float, r: Float) = drawCircle(color, r * u, Offset(x * u, y * u), style = st)
    when (ic) {
        Ic.BACK -> line(15f, 5f, 8f, 12f, 15f, 19f)
        Ic.SUN -> { circle(12f, 12f, 4f)
            for (k in 0 until 8) { val a = Math.PI * k / 4; val c = kotlin.math.cos(a).toFloat(); val s = kotlin.math.sin(a).toFloat(); line(12 + 6.5f * c, 12 + 6.5f * s, 12 + 9.5f * c, 12 + 9.5f * s) } }
        Ic.SHELF -> { line(3f, 20f, 21f, 20f); line(3f, 11f, 21f, 11f)
            line(6f, 20f, 6f, 13f, 9f, 13f, 9f, 20f); line(11f, 20f, 11f, 14.5f, 13.5f, 14.5f, 13.5f, 20f); line(16f, 20f, 16f, 13f, 19f, 13f, 19f, 20f)
            line(7f, 11f, 7f, 4f, 10f, 4f, 10f, 11f); line(14f, 11f, 14f, 6f, 17f, 6f, 17f, 11f) }
        Ic.MEDAL -> { line(8f, 3f, 10.5f, 9.5f); line(16f, 3f, 13.5f, 9.5f); circle(12f, 15f, 5.5f); circle(12f, 15f, 2.5f) }
        Ic.GEAR -> {
            circle(12f, 12f, 3f)
            val teeth = Path()
            for (k in 0 until 16) {
                val a = Math.PI * 2 * k / 16 - Math.PI / 16
                val rr = if (k % 2 == 0) 9.2f else 7f
                val x = (12 + rr * kotlin.math.cos(a)).toFloat() * u; val yy = (12 + rr * kotlin.math.sin(a)).toFloat() * u
                if (k == 0) teeth.moveTo(x, yy) else teeth.lineTo(x, yy)
                val a2 = Math.PI * 2 * (k + 1) / 16 - Math.PI / 16
                teeth.lineTo((12 + rr * kotlin.math.cos(a2)).toFloat() * u, (12 + rr * kotlin.math.sin(a2)).toFloat() * u)
            }
            teeth.close()
            drawPath(teeth, color, style = st)
        }
        Ic.LEFT -> line(14f, 6f, 8f, 12f, 14f, 18f)
        Ic.RIGHT -> line(10f, 6f, 16f, 12f, 10f, 18f)
        Ic.CLOSE -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
        Ic.SMOKE -> { line(3f, 15f, 17f, 15f, 17f, 18f, 3f, 18f, close = true); line(19f, 15f, 19f, 18f); line(21f, 15f, 21f, 18f)
            drawPath(Path().apply { moveTo(17f * u, 12f * u); cubicTo(15f * u, 10f * u, 19f * u, 8f * u, 17f * u, 5f * u) }, color, style = st) }
        Ic.ALCOHOL -> { drawPath(Path().apply { moveTo(7f * u, 3f * u); lineTo(17f * u, 3f * u); cubicTo(17f * u, 10f * u, 15f * u, 12f * u, 12f * u, 12f * u); cubicTo(9f * u, 12f * u, 7f * u, 10f * u, 7f * u, 3f * u) }, color, style = st)
            line(12f, 12f, 12f, 20f); line(8f, 21f, 16f, 21f) }
        Ic.ACTIVITY -> { circle(14f, 4.5f, 2f); line(9f, 21f, 12f, 15f, 15f, 17f, 16f, 21f); line(12f, 15f, 13f, 9f, 8f, 11f, 6f, 9f); line(13f, 9f, 16f, 12f, 19f, 11f) }
        Ic.DIET -> { drawPath(Path().apply { moveTo(12f * u, 21f * u); cubicTo(4f * u, 21f * u, 3f * u, 9f * u, 8f * u, 8f * u); cubicTo(10f * u, 7.5f * u, 11f * u, 9f * u, 12f * u, 9f * u); cubicTo(13f * u, 9f * u, 14f * u, 7.5f * u, 16f * u, 8f * u); cubicTo(21f * u, 9f * u, 20f * u, 21f * u, 12f * u, 21f * u) }, color, style = st)
            line(12f, 9f, 13f, 4f) }
        Ic.WEIGHT -> { line(4f, 20f, 20f, 20f, 18f, 8f, 6f, 8f, close = true); circle(12f, 13f, 3.2f); line(12f, 13f, 13.6f, 11.4f) }
        Ic.SLEEP -> drawPath(Path().apply { moveTo(15f * u, 3.5f * u); cubicTo(8f * u, 4f * u, 5f * u, 13f * u, 10f * u, 18f * u); cubicTo(13f * u, 21f * u, 18f * u, 20.5f * u, 20.5f * u, 17f * u); cubicTo(14f * u, 17f * u, 11f * u, 10f * u, 15f * u, 3.5f * u) }, color, style = st)
        Ic.SOCIAL -> { circle(9f, 8f, 3f); circle(16.5f, 9f, 2.4f)
            drawPath(Path().apply { moveTo(3f * u, 20f * u); cubicTo(3f * u, 14f * u, 15f * u, 14f * u, 15f * u, 20f * u) }, color, style = st)
            drawPath(Path().apply { moveTo(15.5f * u, 14.2f * u); cubicTo(19f * u, 14f * u, 21f * u, 16f * u, 21f * u, 19f * u) }, color, style = st) }
        Ic.STRESS -> line(13f, 2.5f, 6f, 13.5f, 11.5f, 13.5f, 10f, 21.5f, 18f, 10f, 12.5f, 10f, 13f, 2.5f, close = true)
        Ic.RISK -> { drawPath(Path().apply { moveTo(4f * u, 16f * u); cubicTo(4f * u, 8f * u, 9f * u, 5f * u, 13f * u, 5f * u); cubicTo(18f * u, 5f * u, 21f * u, 9f * u, 21f * u, 14f * u); lineTo(21f * u, 16f * u); close() }, color, style = st)
            line(4f, 19f, 21f, 19f); line(13f, 9f, 13f, 16f) }
        Ic.HABITS -> { line(4f, 7f, 20f, 7f); line(4f, 12f, 20f, 12f); line(4f, 17f, 20f, 17f)
            drawCircle(color, 2.2f * u, Offset(9f * u, 7f * u)); drawCircle(color, 2.2f * u, Offset(15f * u, 12f * u)); drawCircle(color, 2.2f * u, Offset(7f * u, 17f * u)) }
        Ic.LOG -> { line(6f, 3f, 18f, 3f, 18f, 21f, 6f, 21f, close = true); line(9f, 8f, 15f, 8f); line(9f, 12f, 15f, 12f); line(9f, 16f, 13f, 16f) }
        Ic.HEART -> drawPath(Path().apply { moveTo(12f * u, 20f * u); cubicTo(2f * u, 13f * u, 4f * u, 4f * u, 12f * u, 8f * u); cubicTo(20f * u, 4f * u, 22f * u, 13f * u, 12f * u, 20f * u) }, color, style = st)
        Ic.INFO -> { circle(12f, 12f, 9f); line(12f, 11f, 12f, 17f); drawCircle(color, 1.2f * u, Offset(12f * u, 7.5f * u)) }
    }
}

/** A small one-shot message state. */
class Flag { var on by mutableStateOf(false) }
