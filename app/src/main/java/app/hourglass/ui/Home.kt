package app.hourglass.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hourglass.data.Store
import app.hourglass.domain.Life
import app.hourglass.domain.Medals
import app.hourglass.domain.tr
import app.hourglass.domain.years

/** Seed of today's life: the same fate for everyone today. */
fun dailySeed(day: Long) = day * 31 + 7

@Composable
fun Home(store: Store) {
    val me = store.me
    val mine = remember(me, store.rev) { me?.projection() }
    val life = store.life?.takeIf { !it.dead }
    val strata = remember(store.rev) {
        store.shelf.firstOrNull()?.strata?.toList() ?: life?.strata?.toList() ?: List(34) { Life.pre(it) }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.align(Alignment.TopEnd).size(46.dp).clip(CircleShape).clickable { Ui.go(Screen.Settings) }, contentAlignment = Alignment.Center) {
                Icon(Ic.GEAR, C.brassLight, 24.dp)
            }
            Text(tr("Песочные часы", "Hourglass"), style = T.big, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(top = 30.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            tr("Сколько вам отмерено по статистике – и сколько можно выиграть своими решениями",
                "How long statistics give you – and how much your choices can win back"),
            style = T.small, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 18.dp),
        )
        Hourglass(
            top = if (mine != null && me != null) (mine.e - me.age).toFloat() else 46f, strata = if (me != null) List(me.age) { Life.pre(it) } else strata,
            flowing = true, modifier = Modifier.weight(1f).fillMaxWidth(0.9f).padding(vertical = 8.dp),
        )
        if (mine != null) {
            Text(tr("Ваш прогноз: ", "Your forecast: ") + years(mine.e.toInt()), style = T.small)
            Spacer(Modifier.height(10.dp))
        }
        if (life != null) {
            Btn(
                tr("Продолжить жизнь", "Continue the life"), Modifier.fillMaxWidth(),
                sub = (life.setup.name.ifEmpty { tr("Вы", "You") }) + ", " + years(life.age),
            ) { Ui.go(Screen.Play) }
            Spacer(Modifier.height(10.dp))
        }
        val firstLabel = if (me == null) tr("Узнать свой срок", "Find out your span") else tr("Мой прогноз", "My forecast")
        if (life == null) Btn(firstLabel, Modifier.fillMaxWidth()) { openMine(store) }
        else Ghost(firstLabel, Modifier.fillMaxWidth()) { openMine(store) }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ghost(tr("Готовые жизни", "Ready lives"), Modifier.weight(1f).fillMaxHeight()) { Ui.go(Screen.Presets) }
            Ghost(tr("Жизнь дня", "Life of the day"), Modifier.weight(1f).fillMaxHeight()) { openDaily(store) }
            Ghost(tr("Полка", "Shelf") + if (store.shelf.isNotEmpty()) " · ${store.shelf.size}" else "", Modifier.weight(1f).fillMaxHeight()) { Ui.go(Screen.Shelf) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Link(tr("Медали: ${store.medals.size} из ${Medals.all.size}", "Medals: ${store.medals.size} of ${Medals.all.size}")) { Ui.go(Screen.Medals) }
            Link(tr("Как это считается", "How it works")) { Ui.panel = Panel.ABOUT }
        }
        Spacer(Modifier.height(4.dp))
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
