package app.hourglass.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hourglass.data.Store
import app.hourglass.domain.Countries
import app.hourglass.domain.Life
import app.hourglass.domain.Lang
import app.hourglass.domain.fmt1
import app.hourglass.domain.gx
import app.hourglass.domain.signed
import app.hourglass.domain.tr
import app.hourglass.domain.years
import app.hourglass.domain.yearsWord
import kotlinx.coroutines.delay

/** «1,4 года» – a fractional number of years reads «года» in Russian. */
fun yearsOf(v: Double) = if (Lang.ru) "года" else "years"

@Composable
fun Play(store: Store) {
    val l = store.life
    if (l == null) { Ui.go(Screen.Home); return }
    val rev = store.rev
    val proj = remember(rev, l) { l.projection() }

    LaunchedEffect(Ui.flowing, l) {
        if (l.dead && "shelved" !in l.flags) { Ui.go(Screen.End(store.close(l))); return@LaunchedEffect }
        if (!Ui.flowing) return@LaunchedEffect
        while (l.chapterLeft > 0 && !l.dead) {
            delay(if (Still.on) 0L else longArrayOf(800, 420, 160)[store.speed.coerceIn(0, 2)])
            while (Ui.twinNews) delay(100)
            if (l.year()) Ui.twinNews = true
            store.touch()
        }
        if (l.dead) {
            delay(if (Still.on) 0 else 1500)
            Ui.flowing = false
            Ui.go(Screen.End(store.close(l)))
        } else {
            l.startChapter()
            Ui.flowing = false
            store.touch()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                title = l.setup.name.ifEmpty { tr("Ваша жизнь", "Your life") },
                right = {
                    RoundIcon(Ic.LOG) { Ui.panel = Panel.LOG }
                    RoundIcon(Ic.HABITS, enabled = !Ui.flowing && !l.dead) { Ui.panel = Panel.HABITS }
                },
            ) { Ui.flowing = false; Ui.go(Screen.Home) }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${l.age}", style = T.big)
                        Text(" " + yearsWord(l.age), style = T.h3.copy(color = C.text2), modifier = Modifier.padding(bottom = 3.dp))
                    }
                    Text("${l.year} · ${Countries.of(l.cc).name}", style = T.small.copy(color = C.text))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(tr("Силы", "Will"), style = T.tiny)
                    Spacer(Modifier.height(3.dp))
                    Dots(l.wp)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Ic.HEART, C.rose, 14.dp)
                        Spacer(Modifier.width(5.dp))
                        Bar(l.joy, C.rose, Modifier.width(70.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${l.joy}", style = T.tiny.copy(color = C.text))
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                Hourglass(
                    top = (proj.e - l.age).toFloat().coerceAtLeast(0f), strata = l.strata, flowing = Ui.flowing,
                    modifier = Modifier.align(Alignment.Center).fillMaxHeight().fillMaxWidth(0.72f).padding(vertical = 6.dp),
                )
                Column(Modifier.align(Alignment.TopEnd).padding(top = 22.dp), horizontalAlignment = Alignment.End) {
                    Text(tr("осталось", "left"), style = T.tiny)
                    Text("≈ " + years((proj.e - l.age).toInt().coerceAtLeast(0)), style = T.small.copy(color = C.sand))
                }
                Column(Modifier.align(Alignment.BottomEnd).padding(bottom = 22.dp), horizontalAlignment = Alignment.End) {
                    Text(tr("прожито", "lived"), style = T.tiny)
                    Text(years(l.age), style = T.small.copy(color = C.text))
                }
                Column(Modifier.align(Alignment.TopStart).padding(top = 22.dp)) {
                    Text(tr("прогноз", "forecast"), style = T.tiny)
                    Text(fmt1(proj.e), style = T.h3)
                    val d = proj.e - l.e0
                    Text(signed(d) + tr(" с начала", " since start"), style = T.tiny.copy(color = if (d >= 0) C.sage else C.rose))
                }
                Column(Modifier.align(Alignment.BottomStart).padding(bottom = 22.dp)) {
                    Text(tr("близнец", "twin"), style = T.tiny)
                    if (l.twinTold) Text(gx(tr("умер{|ла} в ${l.twinDeath.toInt()}", "died at ${l.twinDeath.toInt()}"), l.female), style = T.small.copy(color = C.text2))
                    else Text(tr("жив, прогноз ", "alive, ") + fmt1(l.e0), style = T.small.copy(color = C.text))
                }
            }

            when {
                Ui.flowing || l.dead -> Flowing(l)
                l.pending != null && l.chosen < 0 -> EventCard(store, l)
                else -> After(l)
            }
            Spacer(Modifier.height(8.dp))
        }

        AnimatedVisibility(Ui.twinNews, enter = fadeIn(), exit = fadeOut()) { TwinNews(l) }
    }
}

@Composable
private fun RoundIcon(ic: Ic, enabled: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).alpha(if (enabled) 1f else 0.35f).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(ic, C.brassLight, 22.dp)
    }
}

@Composable
private fun EventCard(store: Store, l: Life) {
    val e = l.event ?: return
    Paper(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(e.title.s(l.female), style = T.paperTitle)
                Spacer(Modifier.height(4.dp))
                Text(e.text.s(l.female), style = T.paperBody)
            }
            Spacer(Modifier.width(8.dp))
            ArtImage("ev/${e.id}", Modifier.size(84.dp))
        }
        Spacer(Modifier.height(10.dp))
        l.choices().forEachIndexed { i, c ->
            val can = c.wp <= l.wp
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 46.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(C.paper2.copy(alpha = 0.55f))
                    .border(1.dp, C.ink2.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .alpha(if (can) 1f else 0.45f)
                    .clickable(enabled = can) { l.choose(i); store.touch() }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(c.t.s(l.female), style = T.paperBody.copy(color = C.ink), modifier = Modifier.weight(1f))
                if (c.joy != 0) {
                    Icon(Ic.HEART, if (c.joy > 0) C.roseInk else C.ink2, 13.dp)
                    Text(if (c.joy > 0) "+" else "−", style = T.paperSmall.copy(color = if (c.joy > 0) C.roseInk else C.ink2))
                    Spacer(Modifier.width(8.dp))
                }
                if (c.wp > 0) Dots(c.wp, c.wp, 8.dp, C.brassDeep)
            }
        }
        if (l.choices().any { it.wp > 0 }) {
            Spacer(Modifier.height(8.dp))
            Text(tr("Точки – сколько сил стоит выбор. Как он скажется на годах, станет видно после.", "Dots are the willpower a choice costs. What it does to your years shows after."), style = T.paperSmall)
        }
    }
}

@Composable
private fun After(l: Life) {
    val o = l.lastOutcome
    val e = l.event
    Paper(Modifier.fillMaxWidth()) {
        if (o != null && e != null) {
            Text(e.title.s(l.female).uppercase(), style = T.caps.copy(color = C.ink2))
            Spacer(Modifier.height(4.dp))
            val color = if (o.dE >= 0.05) C.sageInk else if (o.dE <= -0.05) C.roseInk else C.ink2
            if (kotlin.math.abs(o.dE) < 0.05) Text(tr("Прогноз не изменился", "The forecast didn't change"), style = T.paperTitle.copy(color = color))
            else Row(verticalAlignment = Alignment.Bottom) {
                Text(signed(o.dE), style = T.big.copy(color = color))
                Text(" " + yearsOf(o.dE) + tr(" к прогнозу", " to the forecast"), style = T.paperBody.copy(color = color), modifier = Modifier.padding(bottom = 6.dp))
            }
            if (o.joy != 0) Text(tr("Радость ", "Joy ") + (if (o.joy > 0) "+" else "") + o.joy, style = T.paperSmall)
            o.note?.let {
                Spacer(Modifier.height(8.dp))
                Text(it.s(l.female), style = T.note)
            }
        } else {
            Text(tr("Спокойные годы", "Quiet years"), style = T.paperTitle)
            Spacer(Modifier.height(4.dp))
            Text(tr("Ничего особенного не случилось. Можно поменять привычки – или просто жить дальше.", "Nothing special happened. You can change your habits, or simply live on."), style = T.paperBody)
        }
    }
    Spacer(Modifier.height(10.dp))
    Btn(tr("Прожить ", "Live ") + years(l.chapterLeft) + " →", Modifier.fillMaxWidth(), sub = tr("привычки можно поменять сейчас", "habits can be changed now")) { Ui.flowing = true }
}

@Composable
private fun Flowing(l: Life) {
    Column(
        Modifier.fillMaxWidth().height(150.dp).leather().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        if (l.dead) {
            Text(tr("Песок закончился", "The sand has run out"), style = T.title, textAlign = TextAlign.Center)
        } else {
            Text("${l.year}", style = T.big)
            Text(tr("годы идут…", "the years go by…"), style = T.small)
        }
    }
}

@Composable
private fun TwinNews(l: Life) {
    Box(
        Modifier.fillMaxSize().background(Color(0xC0000000)).clickable(remember { MutableInteractionSource() }, null) {},
        contentAlignment = Alignment.Center,
    ) {
        Paper(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            Text(gx(tr("Не стало {вашего брата|вашей сестры}-близнеца", "Your twin has died"), l.female), style = T.paperTitle)
            Spacer(Modifier.height(8.dp))
            Text(
                gx(tr("{Ему|Ей} было ${l.twinDeath.toInt()}. {Он|Она} жил{|а} так же, как вы в начале, и ничего не менял{|а}. Судьба у вас одна и та же, разница только в решениях.",
                    "They were ${l.twinDeath.toInt()}. They lived as you did at the start and changed nothing. You share the same fate; the only difference is your choices."), l.female),
                style = T.paperBody,
            )
            Spacer(Modifier.height(6.dp))
            Text(tr("Причина: ", "Cause: ") + Life.causeText(l.twinCause, l.setup.tgt[app.hourglass.domain.F.RISK], l.female).s(l.female), style = T.paperSmall)
            Spacer(Modifier.height(14.dp))
            Btn(tr("Жить дальше", "Live on"), Modifier.fillMaxWidth()) { Ui.twinNews = false }
        }
    }
}
