package app.hourglass.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hourglass.data.Store
import app.hourglass.domain.Life
import app.hourglass.domain.Medals
import app.hourglass.domain.tr
import app.hourglass.domain.years
import app.hourglass.domain.yearsWord

/** Seed of today's life: the same fate for everyone today. */
fun dailySeed(day: Long) = day * 31 + 7

/** One hero (the hourglass), one number, one button; the rest is a quiet row of icons. */
@Composable
fun Home(store: Store) {
    val me = store.me
    val mine = remember(me, store.rev) { me?.projection() }
    val life = store.life?.takeIf { !it.dead }
    val strata = remember(store.rev) { store.shelf.firstOrNull()?.strata?.toList() ?: List(34) { Life.pre(it) } }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.align(Alignment.TopEnd).size(46.dp).clip(CircleShape).clickable { Ui.go(Screen.Settings) }, contentAlignment = Alignment.Center) {
                Icon(Ic.GEAR, C.text2, 22.dp)
            }
            Text(tr("Песочные часы", "Hourglass"), style = T.title.copy(color = C.text2), textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(top = 10.dp))
        }
        Hourglass(
            top = if (mine != null && me != null) (mine.e - me.age).toFloat() else 46f,
            strata = if (me != null) List(me.age) { Life.pre(it) } else strata,
            flowing = true, modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
        )
        // the one number
        Column(
            Modifier.clip(RoundedCornerShape(12.dp)).clickable { openMine(store) }.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (mine != null) {
                Text(tr("ВАШ ПРОГНОЗ", "YOUR FORECAST"), style = T.caps)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${mine.e.toInt()}", style = T.big.copy(color = C.sand))
                    Text(" " + yearsWord(mine.e.toInt()), style = T.h3.copy(color = C.text2), modifier = Modifier.padding(bottom = 5.dp))
                }
            } else {
                Text(
                    tr("Сколько вам отмерено по статистике – и сколько можно выиграть своими решениями",
                        "How long statistics give you – and how much your choices can win back"),
                    style = T.body.copy(color = C.text2), textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        when {
            life != null -> Btn(tr("Продолжить жизнь", "Continue the life"), Modifier.fillMaxWidth(), sub = (life.setup.name.ifEmpty { tr("Вы", "You") }) + ", " + years(life.age)) { Ui.go(Screen.Play) }
            me == null -> Btn(tr("Узнать свой срок", "Find out your span"), Modifier.fillMaxWidth()) { openMine(store) }
            else -> Btn(tr("Прожить свою жизнь", "Live your life"), Modifier.fillMaxWidth()) { openMine(store) }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Nav(Ic.SOCIAL, tr("Готовые\nжизни", "Ready\nlives")) { Ui.go(Screen.Presets) }
            Nav(Ic.SUN, tr("Жизнь\nдня", "Life of\nthe day")) { openDaily(store) }
            Nav(Ic.SHELF, tr("Полка", "Shelf") + "\n" + store.shelf.size) { Ui.go(Screen.Shelf) }
            Nav(Ic.MEDAL, tr("Медали", "Medals") + "\n${store.medals.size}/${Medals.all.size}") { Ui.go(Screen.Medals) }
        }
        Spacer(Modifier.height(6.dp))
    }
}

/** An icon with a two-line caption, no box. */
@Composable
fun Nav(ic: Ic, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(ic, C.brassLight, 26.dp)
        Spacer(Modifier.height(5.dp))
        Text(label, style = T.tiny.copy(color = C.text2), textAlign = TextAlign.Center)
    }
}

fun openMine(store: Store) {
    val me = store.me
    if (me == null) Ui.askFresh() else Ui.go(Screen.Verdict(me, Kind.MINE))
}

fun openDaily(store: Store) {
    val day = java.time.LocalDate.now().toEpochDay()
    if (store.dailyDay != day) { store.dailyDay = day; store.dailyBest = Double.NaN; store.touch() }
    Ui.go(Screen.Verdict(Life.dailySetup(day), Kind.DAILY))
}
