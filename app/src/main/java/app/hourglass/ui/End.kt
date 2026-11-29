package app.hourglass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hourglass.data.Store
import app.hourglass.domain.Events
import app.hourglass.domain.F
import app.hourglass.domain.Life
import app.hourglass.domain.Medals
import app.hourglass.domain.fmt1
import app.hourglass.domain.gx
import app.hourglass.domain.signed
import app.hourglass.domain.tr
import app.hourglass.domain.yearsWord

/** The life is over: the age, the cause, the epitaph, how the forecast moved, and what helped most. */
@Composable
fun End(store: Store, s: Screen.End) {
    val l = store.life
    if (l == null || !l.dead) { Ui.go(Screen.Home); return }
    val death = l.deathAge.toInt()
    val born = Life.BASE_YEAR - l.startAge
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar(l.setup.name.ifEmpty { tr("Ваша жизнь", "Your life") }) { Ui.go(Screen.Home) }
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$death", style = T.huge)
            Text(" " + yearsWord(death), style = T.title.copy(color = C.text2), modifier = Modifier.padding(bottom = 8.dp))
        }
        Text("$born – ${born + death} · " + Life.causeText(l.cause, l.tgt[F.RISK], l.female).s(l.female), style = T.small)
        val ep = l.epitaph()
        if (ep.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                ep.joinToString("; ") { it.s(l.female) }.replaceFirstChar { it.uppercase() } + ".",
                style = T.note.copy(color = C.text), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Chart(l, Modifier.fillMaxWidth().weight(1f))
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.Center) {
            Text("— " + tr("прогноз по годам", "forecast by year") + "    - - " + tr("близнец", "twin"), style = T.tiny)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            Stat(fmt1(l.e0), tr("прогноз в начале", "first forecast"), Modifier.weight(1f))
            Stat("${l.twinDeath.toInt()}", tr("близнец", "twin"), Modifier.weight(1f), if (l.deathAge >= l.twinDeath) C.sage else C.rose)
            Stat("${(l.healthy + l.startAge * 0.98).toInt()}", tr("лет здоровья", "healthy years"), Modifier.weight(1f))
            Stat("${l.joyAvg}", tr("радость", "joy"), Modifier.weight(1f))
        }
        val best = l.best()
        if (best.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(tr("Больше всего лет дали", "What gave the most years").uppercase(), style = T.caps)
            Spacer(Modifier.height(4.dp))
            for (e in best) {
                val ev = Events.of(e.ev)
                val what = if (ev == null) tr("смена привычек в ${e.age}", "changing habits at ${e.age}")
                else ev.title.s(l.female) + ": " + ev.ch(l).getOrNull(e.ch)?.t?.s(l.female)?.replaceFirstChar { it.lowercase() }
                Text(gx(what, l.female) + "  " + signed(e.dE), style = T.small.copy(color = C.text), textAlign = TextAlign.Center, maxLines = 1)
            }
        }
        if (s.fresh.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                for (id in s.fresh.take(4)) Coin(id, true, 42.dp)
                Spacer(Modifier.width(2.dp))
                Text(
                    (if (s.fresh.size == 1) tr("Новая медаль: ", "New medal: ") else tr("Новые медали: ", "New medals: ")) +
                        s.fresh.mapNotNull { Medals.of(it)?.name?.s(l.female) }.joinToString(", "),
                    style = T.small.copy(color = C.brassLight), maxLines = 2, modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Btn(tr("Та же судьба, другие решения", "Same fate, other choices"), Modifier.fillMaxWidth()) {
            store.start(l.setup, l.seed, l.daily); Ui.go(Screen.Play)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ghost(tr("Новая судьба", "A new fate"), Modifier.weight(1f)) { store.start(l.setup); Ui.go(Screen.Play) }
            Ghost(tr("Полка", "Shelf"), Modifier.weight(1f)) { Ui.go(Screen.Shelf) }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun Stat(v: String, label: String, modifier: Modifier, color: androidx.compose.ui.graphics.Color = C.text) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(v, style = T.h3.copy(color = color))
        Text(label, style = T.tiny, textAlign = TextAlign.Center)
    }
}

/** The forecast over the years (brass) against the twin's unchanged one (dashed), each ending where its sand ran out. */
@Composable
private fun Chart(l: Life, modifier: Modifier) {
    Canvas(modifier) {
        val pts = l.ehist
        val x0 = l.startAge.toFloat()
        val x1 = maxOf(l.deathAge, l.twinDeath).toFloat() + 2
        val ys = pts.map { it.second } + l.e0.toFloat()
        val yMin = ys.min() - 3
        val yMax = ys.max() + 3
        val pad = 6f
        fun px(x: Float) = pad + (x - x0) / (x1 - x0) * (size.width - 2 * pad)
        fun py(y: Float) = size.height - pad - (y - yMin) / (yMax - yMin) * (size.height - 2 * pad)
        // the twin: the first forecast held, until their death
        drawLine(C.text2, Offset(px(x0), py(l.e0.toFloat())), Offset(px(l.twinDeath.toFloat()), py(l.e0.toFloat())), strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        drawCircle(C.text2, 6f, Offset(px(l.twinDeath.toFloat()), py(l.e0.toFloat())))
        val path = Path()
        pts.forEachIndexed { i, (a, e) -> if (i == 0) path.moveTo(px(a.toFloat()), py(e)) else path.lineTo(px(a.toFloat()), py(e)) }
        path.lineTo(px(l.deathAge.toFloat()), py(pts.last().second))
        drawPath(path, C.brassLight, style = Stroke(width = 4f))
        drawCircle(C.rose, 9f, Offset(px(l.deathAge.toFloat()), py(pts.last().second)))
    }
}
