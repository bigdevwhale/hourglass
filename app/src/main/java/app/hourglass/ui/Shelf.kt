package app.hourglass.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hourglass.data.Store
import app.hourglass.domain.Countries
import app.hourglass.domain.Medals
import app.hourglass.domain.Presets
import app.hourglass.domain.tr
import app.hourglass.domain.years

@Composable
fun ShelfScreen(store: Store) {
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Полка", "Shelf")) { Ui.go(Screen.Home) }
        if (store.shelf.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    tr("Здесь будут стоять прожитые жизни: у каждой свои песочные часы со слоями лет.", "Lives you finish stand here, each in its own hourglass of years."),
                    style = T.body.copy(color = C.text2), textAlign = TextAlign.Center, modifier = Modifier.padding(30.dp),
                )
            }
            return
        }
        Text(
            tr("Внизу каждых часов – годы жизни: золотые здоровые, пепельные с риском, розовые счастливые.", "Each hourglass holds the years: golden healthy, ashen risky, rosy happy."),
            style = T.small,
        )
        Spacer(Modifier.height(10.dp))
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(store.shelf) { s ->
                Column(
                    Modifier.clip(RoundedCornerShape(10.dp)).clickable { Ui.shelved = s; Ui.panel = Panel.SHELVED }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MiniGlass(0f, s.strata.toList(), Modifier.width(78.dp).height(112.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("${s.death.toInt()}", style = T.h3)
                    Text(s.name.ifEmpty { Countries.of(s.setup.cc).name }, style = T.tiny, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun MedalsScreen(store: Store) {
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Медали", "Medals"), right = { Text("${store.medals.size} / ${Medals.all.size}", style = T.small, modifier = Modifier.padding(end = 8.dp)) }) { Ui.go(Screen.Home) }
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Medals.all, key = { it.id }) { m ->
                val has = m.id in store.medals
                Column(
                    Modifier.clip(RoundedCornerShape(10.dp)).clickable { Ui.medal = m.id; Ui.panel = Panel.MEDAL }.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Coin(m.id, has, 84.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(m.name.s(), style = T.tiny.copy(color = if (has) C.text else C.faint), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
fun PresetsScreen(store: Store) {
    val list = remember(store.rev) { Presets.all.map { it to it.setup.projection().e } }
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Готовые жизни", "Ready lives")) { Ui.go(Screen.Home) }
        Text(tr("Чужие привычки и чужая страна. Попробуйте прожить такую жизнь дольше, чем говорит статистика.", "Someone else's habits and country. Try to live longer than statistics say."), style = T.small)
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.first.id }) { (p, e) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.panel.copy(alpha = 0.8f))
                        .clickable { Ui.go(Screen.Verdict(p.setup, Kind.PRESET, p.id)) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(58.dp).clip(CircleShape).background(C.paper)) { ArtImage("person/${p.id}", Modifier.size(58.dp), ContentScale.Crop) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name.s(), style = T.h3)
                        Text(p.about.s(p.setup.female), style = T.small, maxLines = 2)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${e.toInt()}", style = T.title.copy(color = C.sand))
                        Text(tr("прогноз", "forecast"), style = T.tiny)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

/** «84 года, Япония». */
fun shelvedLine(age: Double, cc: String) = years(age.toInt()) + ", " + Countries.of(cc).name
