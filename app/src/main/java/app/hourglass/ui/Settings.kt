package app.hourglass.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hourglass.BuildConfig
import app.hourglass.currentLanguage
import app.hourglass.data.Store
import app.hourglass.domain.tr
import app.hourglass.setLanguage

/** The StillCraft bot: deep links file a bug or an idea for this app, or follow its releases. */
object Community {
    private const val BOT = "https://t.me/ArcaneWhisperBot?start="
    const val SLUG = "hourglass"
    const val BUG = "${BOT}bug_$SLUG"
    const val IDEA = "${BOT}wish_$SLUG"
    const val FOLLOW = "${BOT}f_$SLUG"
    const val CHAT = "https://t.me/+Q4gFEDk8O842OGVi"
    const val SUPPORT = "https://bigdevwhale.github.io/stillcraft/support/"
}

@Composable
fun SettingsScreen(store: Store) {
    val ctx = LocalContext.current
    fun open(url: String) = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    var wipe by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Настройки", "Settings")) { Ui.go(Screen.Home) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Section(tr("Язык", "Language"))
            val cur = currentLanguage()
            Segments(listOf("" to tr("Как в системе", "System"), "ru" to "Русский", "en" to "English"), cur) { setLanguage(it) }

            Section(tr("Как быстро идут годы", "How fast the years go"))
            Segments(listOf(0 to tr("Медленно", "Slow"), 1 to tr("Обычно", "Normal"), 2 to tr("Быстро", "Fast")), store.speed) { store.speed = it; store.touch() }

            Section(tr("Мои ответы", "My answers"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ghost(tr("Ответить заново", "Answer again"), Modifier.weight(1f)) { Ui.askFresh(store.me) }
                Ghost(tr("Как это считается", "How it works"), Modifier.weight(1f)) { Ui.panel = Panel.ABOUT }
            }

            Section(tr("Связь", "Get in touch"))
            Line(tr("Сообщить об ошибке", "Report a bug")) { open(Community.BUG) }
            Line(tr("Предложить идею", "Suggest an idea")) { open(Community.IDEA) }
            Line(tr("Следить за обновлениями", "Follow updates")) { open(Community.FOLLOW) }
            Line(tr("Чат StillCraft в Telegram", "StillCraft chat on Telegram")) { open(Community.CHAT) }
            Line(tr("Поддержать проект", "Support the project")) { open(Community.SUPPORT) }

            Section(tr("Данные", "Data"))
            Ghost(
                if (wipe) tr("Нажмите ещё раз: полка и медали исчезнут", "Tap again: the shelf and medals will be gone") else tr("Очистить полку и медали", "Clear the shelf and medals"),
                Modifier.fillMaxWidth(),
            ) {
                if (!wipe) wipe = true
                else { store.wipe(); wipe = false }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                tr("Песочные часы ${BuildConfig.VERSION_NAME} · StillCraft\nИгра на средних цифрах, а не медицинский прогноз.", "Hourglass ${BuildConfig.VERSION_NAME} · StillCraft\nA game on average figures, not a medical forecast."),
                style = T.tiny, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(18.dp))
    Text(title.uppercase(), style = T.caps)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun <K> Segments(items: List<Pair<K, String>>, cur: K, onPick: (K) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((k, name) in items) {
            Box(
                Modifier.weight(1f).heightIn(min = 46.dp).leather(cur == k, 10.dp).clickable { onPick(k) },
                contentAlignment = Alignment.Center,
            ) { Text(name, style = T.small.copy(color = if (cur == k) C.brassLight else C.text), textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun Line(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp).heightIn(min = 48.dp).leather(corner = 10.dp).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = T.bodyM, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Icon(Ic.RIGHT, C.brass, 18.dp)
    }
}
