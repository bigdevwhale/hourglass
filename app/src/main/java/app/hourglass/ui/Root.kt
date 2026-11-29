package app.hourglass.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.hourglass.data.Shelved
import app.hourglass.data.Store
import app.hourglass.domain.F
import app.hourglass.domain.Setup

/** Where the questionnaire's answer came from: your own, a ready-made life, or the life of the day. */
enum class Kind { MINE, PRESET, DAILY }

sealed class Screen {
    data object Home : Screen()
    data object Ask : Screen()
    class Verdict(val setup: Setup, val kind: Kind, val preset: String = "") : Screen()
    data object Play : Screen()
    class End(val fresh: List<String>) : Screen()
    data object Shelf : Screen()
    data object Medals : Screen()
    data object Presets : Screen()
    data object Settings : Screen()
}

enum class Panel { NONE, HABITS, SANDBOX, LEDGER, LOG, ABOUT, SHELVED, MEDAL }

/** The app's moment-to-moment UI state. */
object Ui {
    var screen by mutableStateOf<Screen>(Screen.Home)
    var panel by mutableStateOf(Panel.NONE)
    var shelved by mutableStateOf<Shelved?>(null)
    var medal by mutableStateOf("")
    /** The questionnaire in progress. */
    var step by mutableIntStateOf(0)
    var female by mutableStateOf<Boolean?>(null)
    var age by mutableIntStateOf(30)
    var cc by mutableStateOf<String?>(null)
    var tgt by mutableStateOf(IntArray(F.n) { -1 })
    var food by mutableStateOf(emptySet<String>())
    /** Years are running in the game. */
    var flowing by mutableStateOf(false)
    var twinNews by mutableStateOf(false)
    /** «What if» answers tried on the forecast screen, not saved. */
    var sandbox by mutableStateOf<IntArray?>(null)

    fun go(s: Screen) { panel = Panel.NONE; sandbox = null; screen = s }

    fun askFresh(from: Setup? = null) {
        step = 0
        female = from?.female; age = from?.age ?: 30; cc = from?.cc
        tgt = from?.tgt?.copyOf() ?: IntArray(F.n) { -1 }
        food = from?.food ?: emptySet()
        go(Screen.Ask)
    }

    fun askedSetup() = Setup(female ?: false, age, cc ?: "RU", tgt.copyOf(), food = food)
}

@Composable
fun Root(store: Store) {
    @Suppress("UNUSED_VARIABLE") val rev = store.rev
    BackHandler(enabled = Ui.screen != Screen.Home && Ui.panel == Panel.NONE) {
        when (val s = Ui.screen) {
            is Screen.Ask -> if (Ui.step > 0) Ui.step-- else Ui.go(Screen.Home)
            is Screen.End -> Ui.go(Screen.Home)
            else -> { if (s == Screen.Play) Ui.flowing = false; Ui.go(Screen.Home) }
        }
    }
    Box(Modifier.fillMaxSize().background(C.bg)) {
        ArtImage("bg", Modifier.fillMaxSize(), ContentScale.Crop, alpha = 0.9f)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66000000), Color(0x22000000), Color(0x77000000), Color(0xB00E1014)))))
        Crossfade(Ui.screen, animationSpec = tween(if (Still.on) 0 else 350), label = "screen") { s ->
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
                when (s) {
                    Screen.Home -> Home(store)
                    Screen.Ask -> Ask(store)
                    is Screen.Verdict -> Verdict(store, s)
                    Screen.Play -> Play(store)
                    is Screen.End -> End(store, s)
                    Screen.Shelf -> ShelfScreen(store)
                    Screen.Medals -> MedalsScreen(store)
                    Screen.Presets -> PresetsScreen(store)
                    Screen.Settings -> SettingsScreen(store)
                }
            }
        }
        Panels(store)
    }
}
