package app.hourglass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hourglass.data.Store
import app.hourglass.domain.Countries
import app.hourglass.domain.F
import app.hourglass.domain.Food
import app.hourglass.domain.Life
import app.hourglass.domain.Model
import app.hourglass.domain.gx
import app.hourglass.domain.tr
import app.hourglass.domain.years
import app.hourglass.domain.yearsWord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val STEPS = 3 + 9

/** The questionnaire, one question a screen; the hourglass above recounts after every answer. */
@Composable
fun Ask(store: Store) {
    val scope = rememberCoroutineScope()
    val step = Ui.step
    val known = Ui.female != null && Ui.cc != null
    val proj = remember(Ui.female, Ui.age, Ui.cc, Ui.tgt) { if (known) Model.project(Ui.age, Ui.female!!, Ui.cc!!, Ui.tgt) else null }

    fun next() {
        if (step < STEPS - 1) Ui.step = step + 1
        else {
            val s = Ui.askedSetup()
            store.me = s
            store.touch()
            Ui.go(Screen.Verdict(s, Kind.MINE))
        }
    }
    fun pickLater(apply: () -> Unit) {
        apply()
        scope.launch { delay(if (Still.on) 0 else 220); next() }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(right = { Text("${step + 1} / $STEPS", style = T.small, modifier = Modifier.padding(end = 6.dp)) }) {
            if (step > 0) Ui.step = step - 1 else Ui.go(Screen.Home)
        }
        Bar((step + 1) * 100 / STEPS, C.brass, Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().height(128.dp), verticalAlignment = Alignment.CenterVertically) {
            Hourglass(
                top = proj?.let { (it.e - Ui.age).toFloat() } ?: 0f, strata = List(Ui.age) { Life.pre(it) }, flowing = proj != null,
                modifier = Modifier.width(86.dp).height(124.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                if (proj != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("≈ ${proj.e.toInt()}", style = T.big)
                        Text(" " + yearsWord(proj.e.toInt()), style = T.h3.copy(color = C.text2), modifier = Modifier.padding(bottom = 4.dp))
                    }
                    Text(tr("столько в среднем живут люди с такими ответами", "is how long people with these answers live on average"), style = T.small)
                } else {
                    Text(tr("Ответьте на первые три вопроса – и часы начнут считать.", "Answer the first three questions and the hourglass starts counting."), style = T.small)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        val female = Ui.female ?: false
        when (step) {
            0 -> {
                Question(tr("Вы мужчина или женщина?", "Are you a man or a woman?"), tr("Женщины в среднем живут на 5–10 лет дольше.", "Women live 5–10 years longer on average."))
                Option(tr("Мужчина", "Man"), Ui.female == false) { pickLater { Ui.female = false } }
                Option(tr("Женщина", "Woman"), Ui.female == true) { pickLater { Ui.female = true } }
            }
            1 -> {
                Question(tr("Сколько вам лет?", "How old are you?"), tr("Чем дольше прожито, тем выше шанс дожить до старости.", "The longer you've lived, the better your odds of old age."))
                Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Round("−") { Ui.age = (Ui.age - 1).coerceAtLeast(16) }
                        Text("${Ui.age}", style = T.huge, textAlign = TextAlign.Center, modifier = Modifier.width(140.dp))
                        Round("+") { Ui.age = (Ui.age + 1).coerceAtMost(95) }
                    }
                    Text(yearsWord(Ui.age), style = T.small)
                    Slider(
                        Ui.age.toFloat(), { Ui.age = it.toInt() }, valueRange = 16f..95f,
                        colors = SliderDefaults.colors(thumbColor = C.brassLight, activeTrackColor = C.brass, inactiveTrackColor = C.line),
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                Btn(tr("Дальше", "Next"), Modifier.fillMaxWidth()) { next() }
                Spacer(Modifier.height(8.dp))
            }
            2 -> {
                Question(tr("В какой стране вы живёте?", "Which country do you live in?"), tr("Страна задаёт среднюю продолжительность жизни.", "The country sets the average lifespan."))
                CountryPicker(Modifier.weight(1f)) { code -> pickLater { Ui.cc = code } }
            }
            3 + F.DIET -> {
                Question(tr("Что из этого вы едите обычно?", "Which of these do you usually eat?"), tr("Отметьте всё, что подходит. Уровень питания посчитается сам.", "Tick everything that fits. Your diet level is worked out from it."))
                Column(Modifier.weight(1f)) {
                    for (item in Food.items) Check(item.label.s(female), item.id in Ui.food, item.points > 0) {
                        Ui.food = if (item.id in Ui.food) Ui.food - item.id else Ui.food + item.id
                        Ui.tgt = Ui.tgt.copyOf().also { it[F.DIET] = Food.level(Ui.food) }
                    }
                }
                val lv = Food.level(Ui.food)
                Text(tr("Получается: ", "That makes: ") + F.all[F.DIET].levels[lv].label.s(female).replaceFirstChar { it.lowercase() }, style = T.small.copy(color = C.brassLight))
                Spacer(Modifier.height(8.dp))
                Btn(tr("Дальше", "Next"), Modifier.fillMaxWidth()) {
                    Ui.tgt = Ui.tgt.copyOf().also { it[F.DIET] = lv }
                    next()
                }
                Spacer(Modifier.height(8.dp))
            }
            else -> {
                val fi = step - 3
                val f = F.all[fi]
                Question(f.question.s(female), f.hint.s(female))
                f.levels.forEachIndexed { i, lv ->
                    Option(lv.label.s(female), Ui.tgt[fi] == i, factorIcon(fi)) {
                        pickLater { Ui.tgt = Ui.tgt.copyOf().also { it[fi] = i } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Question(q: String, hint: String) {
    Text(q, style = T.title)
    Spacer(Modifier.height(4.dp))
    Text(hint, style = T.small)
    Spacer(Modifier.height(14.dp))
}

@Composable
fun Option(text: String, selected: Boolean, icon: Ic? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .heightIn(min = 52.dp)
            .leather(selected)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, if (selected) C.brassLight else C.text2, 20.dp); Spacer(Modifier.width(12.dp)) }
        Text(text, style = T.bodyM)
    }
}

@Composable
private fun Round(label: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).border(1.dp, C.brass.copy(alpha = 0.6f), CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, style = T.title.copy(color = C.brassLight))
    }
}

@Composable
private fun CountryPicker(modifier: Modifier, onPick: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    val list = remember(q) { Countries.sorted().filter { q.isBlank() || it.ru.contains(q, true) || it.en.contains(q, true) } }
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().leather().padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            if (q.isEmpty()) Text(tr("Поиск страны", "Search a country"), style = T.body.copy(color = C.faint))
            BasicTextField(q, { q = it }, textStyle = T.body, singleLine = true, cursorBrush = SolidColor(C.brassLight), modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(list, key = { it.code }) { c ->
                val female = Ui.female ?: false
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(if (Ui.cc == c.code) C.brass.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { onPick(c.code) }.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(c.name, style = T.bodyM, modifier = Modifier.weight(1f))
                    Text(gx(tr("в среднем ", "average ") + years(c.le(female).toInt()), female), style = T.small)
                }
            }
        }
    }
}

/** A tick box row for the food checklist; good things get a green mark, the rest a red one. */
@Composable
private fun Check(text: String, on: Boolean, good: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 5.dp).heightIn(min = 42.dp).leather(on, 10.dp)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).border(1.5.dp, if (on) C.brassLight else C.faint, RoundedCornerShape(5.dp))
                .background(if (on) C.brass else androidx.compose.ui.graphics.Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { if (on) Text("✓", style = T.small.copy(color = C.ink)) }
        Spacer(Modifier.width(12.dp))
        Text(text, style = T.bodyM, modifier = Modifier.weight(1f))
        Box(Modifier.size(7.dp).clip(CircleShape).background(if (good) C.sage else C.rose))
    }
}
