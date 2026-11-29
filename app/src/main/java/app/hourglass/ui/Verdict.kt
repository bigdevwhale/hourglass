package app.hourglass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.hourglass.data.Store
import app.hourglass.domain.Countries
import app.hourglass.domain.F
import app.hourglass.domain.Life
import app.hourglass.domain.Model
import app.hourglass.domain.Presets
import app.hourglass.domain.Setup
import app.hourglass.domain.fmt1
import app.hourglass.domain.signed
import app.hourglass.domain.tr
import app.hourglass.domain.years
import app.hourglass.domain.yearsWord
import kotlin.math.roundToInt

/** The forecast: how long statistics give this person, what it's made of, and the way into the game. */
@Composable
fun Verdict(store: Store, v: Screen.Verdict) {
    val base = v.setup
    val tgt = Ui.sandbox ?: base.tgt
    val setup = Setup(base.female, base.age, base.cc, tgt, base.name)
    val proj = remember(tgt.toList(), base) { setup.projection() }
    val ledger = remember(tgt.toList(), base) { Model.ledger(base.age, base.female, base.cc, tgt) }
    val preset = Presets.all.firstOrNull { it.id == v.preset }
    val day = java.time.LocalDate.now().toEpochDay()

    Column(Modifier.fillMaxSize()) {
        TopBar(when (v.kind) {
            Kind.MINE -> tr("Ваш прогноз", "Your forecast")
            Kind.PRESET -> preset?.name?.s() ?: ""
            Kind.DAILY -> tr("Жизнь дня", "Life of the day")
        }) { Ui.go(if (v.kind == Kind.PRESET) Screen.Presets else Screen.Home) }

        if (v.kind != Kind.MINE) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (preset != null) {
                    ArtImage("person/${preset.id}", Modifier.size(64.dp).clip(CircleShape), ContentScale.Crop)
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(preset?.about?.s(base.female) ?: who(base), style = T.body)
                    if (v.kind == Kind.DAILY) Text(
                        tr("Сегодня у всех одна и та же жизнь и одна судьба. Задача – прожить дольше своего близнеца, и чем дольше, тем лучше.",
                            "Everyone gets the same life and fate today. The goal: outlive your twin by as much as you can.") +
                            (if (!store.dailyBest.isNaN()) tr(" Ваш лучший результат: ", " Your best: ") + signed(store.dailyBest) else ""),
                        style = T.small,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Hourglass(
                top = (proj.e - base.age).toFloat(), strata = List(base.age) { Life.pre(it) }, flowing = true,
                modifier = Modifier.weight(0.5f).fillMaxHeight().padding(vertical = 8.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(0.5f)) {
                if (Ui.sandbox != null) Text(tr("ЧТО ЕСЛИ", "WHAT IF"), style = T.caps.copy(color = C.brassLight))
                Text("${proj.e.toInt()}", style = T.huge.copy(color = C.sand))
                Text(yearsWord(proj.e.toInt()) + tr(" – столько в среднем", " – the average"), style = T.h3.copy(color = C.text2))
                Spacer(Modifier.height(10.dp))
                Text(
                    tr("8 из 10 таких людей проживут от ${proj.p10} до ${proj.p90} лет.", "8 in 10 such people live from ${proj.p10} to ${proj.p90}."),
                    style = T.small,
                )
                Spacer(Modifier.height(6.dp))
                val p90 = (proj.reach(90) * 100).roundToInt()
                Text(tr("Шанс дожить до 90: $p90%", "Chance to reach 90: $p90%"), style = T.small)
                if (Ui.sandbox != null) {
                    val was = remember(base) { base.projection().e }
                    Text(tr("Было: ", "Was: ") + fmt1(was) + " (" + signed(proj.e - was) + ")", style = T.small.copy(color = C.brassLight))
                }
            }
        }

        // what it's made of: the three biggest as plain lines, the rest on tap
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { Ui.panel = Panel.LEDGER }.padding(vertical = 4.dp)) {
            for ((f, d) in ledger.take(3)) LedgerLine(f, tgt[f], d, base.female)
            Text(tr("Из чего ещё сложилось  ›", "What else it's made of  ›"), style = T.tiny.copy(color = C.brass), modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(12.dp))
        val live = store.life?.takeIf { !it.dead }
        Btn(
            tr("Прожить эту жизнь", "Live this life"), Modifier.fillMaxWidth(),
            sub = if (live != null) tr("начатая жизнь (${years(live.age)}) пропадёт", "the unfinished life (age ${live.age}) will be dropped") else
                tr("по ходу – решения, в конце – итог", "choices along the way, the result at the end"),
        ) {
            Ui.sandbox = null
            if (v.kind == Kind.DAILY) store.start(base, dailySeed(day), daily = true) else store.start(base)
            Ui.go(Screen.Play)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Link(tr("Что если…", "What if…"), color = C.brassLight) {
                if (Ui.sandbox == null) Ui.sandbox = base.tgt.copyOf()
                Ui.panel = Panel.SANDBOX
            }
            when (v.kind) {
                Kind.MINE -> Link(tr("Изменить ответы", "Change answers"), color = C.brassLight) { Ui.askFresh(base) }
                Kind.PRESET -> Link(tr("Другие жизни", "Other lives"), color = C.brassLight) { Ui.go(Screen.Presets) }
                Kind.DAILY -> Link(tr("Домой", "Home"), color = C.brassLight) { Ui.go(Screen.Home) }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

/** «Woman, 34, Kazakhstan». */
fun who(s: Setup) = (if (s.female) tr("Женщина", "Woman") else tr("Мужчина", "Man")) + ", " + years(s.age) + ", " + Countries.of(s.cc).name

/** A plain ledger line: icon, answer, years in colour. */
@Composable
fun LedgerLine(f: Int, level: Int, d: Double, female: Boolean) {
    val color = if (d >= 0.05) C.sage else if (d <= -0.05) C.rose else C.text2
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(factorIcon(f), C.text2, 18.dp)
        Spacer(Modifier.width(10.dp))
        Text(F.all[f].levels.getOrNull(level)?.label?.s(female) ?: "", style = T.body, modifier = Modifier.weight(1f), maxLines = 1)
        Text(if (kotlin.math.abs(d) < 0.05) "±0" else signed(d) + " " + yearsOf(d), style = T.bodyM.copy(color = color))
    }
}

/** An answer and what it does: «Smoke a pack a day −8,1». */
@Composable
fun Chip(f: Int, level: Int, d: Double, female: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val color = if (d >= 0.05) C.sage else if (d <= -0.05) C.rose else C.text2
    Row(
        modifier.leather(corner = 10.dp)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(factorIcon(f), C.text2, 16.dp)
        Spacer(Modifier.width(7.dp))
        Text(F.all[f].hr(level).let { F.all[f].levels.getOrNull(level)?.label?.s(female) ?: "" }, style = T.tiny.copy(color = C.text), maxLines = 2, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(4.dp))
        Box { Text(signed(d), style = T.small.copy(color = color)) }
    }
}
