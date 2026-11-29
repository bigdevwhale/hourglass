package app.hourglass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hourglass.currentLanguage
import app.hourglass.data.Store
import app.hourglass.domain.Countries
import app.hourglass.domain.Events
import app.hourglass.domain.F
import app.hourglass.domain.Life
import app.hourglass.domain.Medals
import app.hourglass.domain.Model
import app.hourglass.domain.fmt1
import app.hourglass.domain.gx
import app.hourglass.domain.signed
import app.hourglass.domain.tr
import app.hourglass.domain.years
import app.hourglass.setLanguage

@Composable
fun BoxScope.Panels(store: Store) {
    val p = Ui.panel
    val close = { Ui.panel = Panel.NONE }
    Sheet(p != Panel.NONE, close) {
        when (p) {
            Panel.HABITS -> store.life?.let { GameHabits(store, it) }
            Panel.SANDBOX -> (Ui.screen as? Screen.Verdict)?.let { Sandbox(it) }
            Panel.LEDGER -> (Ui.screen as? Screen.Verdict)?.let { Ledger(it) }
            Panel.LOG -> store.life?.let { Log(it) }
            Panel.ABOUT -> About()
            Panel.SHELVED -> Ui.shelved?.let { Shelved(store, it) }
            Panel.MEDAL -> Medals.of(Ui.medal)?.let { m ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Coin(m.id, m.id in store.medals, 140.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(m.name.s(), style = T.title)
                    Spacer(Modifier.height(4.dp))
                    Text(m.how.s(), style = T.body.copy(color = C.text2), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(if (m.id in store.medals) tr("Получена", "Earned") else tr("Пока не получена", "Not earned yet"), style = T.small.copy(color = if (m.id in store.medals) C.brassLight else C.faint))
                    Spacer(Modifier.height(10.dp))
                }
            }
            Panel.NONE -> {}
        }
    }
}

/** One factor with arrows through the levels allowed. */
@Composable
private fun HabitRow(f: Int, level: Int, allowed: List<Int>, female: Boolean, changed: Boolean, onSet: (Int) -> Unit) {
    val i = allowed.indexOf(level)
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(factorIcon(f), if (changed) C.brassLight else C.text2, 20.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(F.all[f].name.s(female), style = T.tiny)
            Text(F.all[f].levels[level].label.s(female), style = T.bodyM.copy(color = if (changed) C.brassLight else C.text))
        }
        Arrow(Ic.LEFT, i > 0) { onSet(allowed[i - 1]) }
        Arrow(Ic.RIGHT, i in 0 until allowed.lastIndex) { onSet(allowed[i + 1]) }
    }
}

@Composable
private fun Arrow(ic: Ic, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).alpha(if (enabled) 1f else 0.25f).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(ic, C.brassLight, 20.dp) }
}

@Composable
private fun GameHabits(store: Store, l: Life) {
    var to by remember(store.rev) { mutableStateOf(l.tgt.copyOf()) }
    val cost = l.cost(to)
    val now = remember(store.rev) { l.forecast }
    val then = remember(to.toList(), store.rev) { l.preview(to) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Привычки", "Habits"), style = T.title, modifier = Modifier.weight(1f))
        Text(tr("Силы ", "Will "), style = T.small)
        Dots(l.wp)
    }
    Text(tr("Шаг к здоровью стоит силу (бросить курить – две). Шаг назад – даром. Тело догоняет решение не сразу.", "A step towards health costs will (quitting smoking, two). A step back is free. The body catches up gradually."), style = T.small)
    Spacer(Modifier.height(8.dp))
    for (f in 0 until F.n) HabitRow(f, to[f], l.allowed(f), l.female, to[f] != l.tgt[f]) { v -> to = to.copyOf().also { it[f] = v } }
    Spacer(Modifier.height(8.dp))
    Text(tr("Прогноз: ", "Forecast: ") + fmt1(now) + " → " + fmt1(then) + "  (" + signed(then - now) + ")", style = T.bodyM.copy(color = if (then >= now) C.sage else C.rose))
    Spacer(Modifier.height(10.dp))
    Btn(
        if (cost == 0) tr("Принять", "Apply") else tr("Принять за ", "Apply for ") + cost + tr(" сил", " will"),
        Modifier.fillMaxWidth(), enabled = cost <= l.wp && !to.contentEquals(l.tgt),
        sub = if (cost > l.wp) tr("не хватает сил: накопятся к следующей главе", "not enough will: more comes next chapter") else null,
    ) {
        if (l.applyHabits(to)) { store.touch(); Ui.panel = Panel.NONE }
    }
}

@Composable
private fun Sandbox(v: Screen.Verdict) {
    val to = Ui.sandbox ?: v.setup.tgt
    Text(tr("Что если…", "What if…"), style = T.title)
    Text(tr("Меняйте привычки и смотрите на прогноз. Это ничего не сохраняет.", "Change habits and watch the forecast. Nothing is saved."), style = T.small)
    Spacer(Modifier.height(8.dp))
    for (f in 0 until F.n) {
        val lv = if (to[f] < 0) Life.DEFAULT[f] else to[f]
        HabitRow(f, lv, F.all[f].levels.indices.toList(), v.setup.female, lv != v.setup.tgt[f]) { x -> Ui.sandbox = to.copyOf().also { it[f] = x } }
    }
    val e = Model.project(v.setup.age, v.setup.female, v.setup.cc, to).e
    val was = remember(v) { v.setup.projection().e }
    Spacer(Modifier.height(8.dp))
    Text(tr("Прогноз: ", "Forecast: ") + fmt1(e) + "  (" + signed(e - was) + ")", style = T.h3.copy(color = if (e >= was) C.sage else C.rose))
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Ghost(tr("Вернуть как было", "Reset"), Modifier.weight(1f)) { Ui.sandbox = null; Ui.panel = Panel.NONE }
        Btn(tr("Готово", "Done"), Modifier.weight(1f)) { Ui.panel = Panel.NONE }
    }
}

@Composable
private fun Ledger(v: Screen.Verdict) {
    val s = v.setup
    val tgt = Ui.sandbox ?: s.tgt
    val base = remember(v) { Model.project(s.age, s.female, s.cc, IntArray(F.n) { -1 }).e }
    val ledger = remember(tgt.toList(), v) { Model.ledger(s.age, s.female, s.cc, tgt) }
    Text(tr("Из чего сложилось", "What it's made of"), style = T.title)
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(gx(tr("Средн{ий мужчина|яя женщина} ${years(s.age)}, ", "An average ${if (s.female) "woman" else "man"} of ${s.age}, "), s.female) + Countries.of(s.cc).name, style = T.body, modifier = Modifier.weight(1f))
        Text(fmt1(base), style = T.bodyM)
    }
    for ((f, d) in ledger) Chip(f, tgt[f], d, s.female, Modifier.fillMaxWidth().padding(bottom = 6.dp))
    Spacer(Modifier.height(6.dp))
    Text(
        tr("Каждая привычка умножает риск умереть в данном возрасте на число из больших исследований. Годы считаются по отношению к среднему человеку и складываются не точно – вместе привычки влияют чуть иначе.",
            "Each habit multiplies the risk of dying at a given age by a figure from large studies. Years are against an average person and don't add up exactly: together habits act a little differently."),
        style = T.tiny,
    )
}

@Composable
private fun Log(l: Life) {
    Text(tr("Журнал решений", "Decisions"), style = T.title)
    Spacer(Modifier.height(6.dp))
    if (l.log.isEmpty()) Text(tr("Решений пока не было.", "No decisions yet."), style = T.small)
    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
        for (e in l.log.reversed()) {
            val ev = Events.of(e.ev)
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${e.age}", style = T.h3.copy(color = C.text2), modifier = Modifier.width(44.dp))
                Column(Modifier.weight(1f)) {
                    Text(ev?.title?.s(l.female) ?: tr("Привычки", "Habits"), style = T.bodyM)
                    ev?.ch?.invoke(l)?.getOrNull(e.ch)?.let { Text(it.t.s(l.female), style = T.small) }
                }
                Text(signed(e.dE), style = T.bodyM.copy(color = if (e.dE >= 0.05) C.sage else if (e.dE <= -0.05) C.rose else C.text2))
            }
        }
    }
}

@Composable
private fun About() {
    Column(Modifier.heightIn(max = 600.dp).verticalScroll(rememberScrollState())) {
        Text(tr("Как это считается", "How it works"), style = T.title)
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Риск умереть растёт с возрастом примерно на 9% в год – это закон Гомпертца, ему подчиняются люди во всех странах. Модель подогнана так, чтобы средний человек жил столько, сколько в среднем живут в его стране (оценки ООН и ВОЗ около 2023 года).\n\n" +
                "Каждая привычка умножает этот риск на число из больших исследований: курение – примерно вдвое, регулярное движение снижает его на 20–30%, крепкие связи с людьми – ещё на 10–15%. После решения тело перестраивается постепенно: после отказа от курения риск снижается около 10 лет.\n\n" +
                "Каждый год жизни – честный бросок судьбы. Близнец живёт вашу начальную жизнь с теми же бросками, поэтому разница между вами – только в решениях.\n\n" +
                "Это игра на средних цифрах, а не медицинский прогноз. Гены, болезни и случай у каждого свои.",
                "The risk of dying rises about 9% with every year of age – Gompertz's law, true in every country. The model is fitted so that an average person lives as long as the average in their country (UN and WHO estimates around 2023).\n\n" +
                    "Each habit multiplies that risk by a figure from large studies: smoking roughly doubles it, regular exercise cuts it by 20–30%, strong ties with people by another 10–15%. After a choice the body adapts gradually: after quitting smoking the risk falls over about 10 years.\n\n" +
                    "Every year of life is an honest roll of fate. Your twin lives your starting life under the same rolls, so the only difference between you is your choices.\n\n" +
                    "This is a game on average figures, not a medical forecast. Genes, illness and chance are different for everyone."),
            style = T.body.copy(color = C.text2),
        )
        Spacer(Modifier.height(14.dp))
        Text(tr("Язык", "Language"), style = T.caps)
        Spacer(Modifier.height(6.dp))
        val cur = currentLanguage()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((tag, name) in listOf("" to tr("Как в системе", "System"), "ru" to "Русский", "en" to "English")) {
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(if (cur == tag) C.brass.copy(alpha = 0.3f) else C.panel)
                        .clickable { setLanguage(tag) }.padding(horizontal = 14.dp, vertical = 10.dp),
                ) { Text(name, style = T.small.copy(color = C.text)) }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun Shelved(store: Store, s: app.hourglass.data.Shelved) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MiniGlass(0f, s.strata.toList(), Modifier.width(84.dp).height(120.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(years(s.death.toInt()), style = T.title)
            Text(s.name.ifEmpty { who(s.setup) }, style = T.small)
            Text(Life.causeText(s.cause, s.risk, s.setup.female).s(s.setup.female), style = T.small)
            val ep = if (app.hourglass.domain.Lang.ru) s.epRu else s.epEn
            if (ep.isNotEmpty()) Text(ep.replaceFirstChar { it.uppercase() } + ".", style = T.note.copy(color = C.text))
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth()) {
        MiniStat(fmt1(s.e0), tr("прогноз", "forecast"), Modifier.weight(1f))
        MiniStat("${s.twin.toInt()}", tr("близнец", "twin"), Modifier.weight(1f))
        MiniStat("${s.healthy}", tr("лет здоровья", "healthy"), Modifier.weight(1f))
        MiniStat("${s.joy}", tr("радость", "joy"), Modifier.weight(1f))
    }
    if (s.medals.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (m in s.medals.take(6)) Coin(m, true, 36.dp) }
    }
    Spacer(Modifier.height(12.dp))
    Btn(tr("Прожить с той же судьбой", "Live it with the same fate"), Modifier.fillMaxWidth()) {
        store.start(s.setup, s.seed, s.daily); Ui.go(Screen.Play)
    }
}

@Composable
private fun MiniStat(v: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(v, style = T.h3)
        Text(label, style = T.tiny)
    }
}
