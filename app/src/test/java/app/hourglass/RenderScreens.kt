package app.hourglass

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import app.hourglass.data.Demo
import app.hourglass.data.Store
import app.hourglass.domain.Lang
import app.hourglass.domain.Life
import app.hourglass.domain.Presets
import app.hourglass.ui.HourglassTheme
import app.hourglass.ui.Kind
import app.hourglass.ui.Panel
import app.hourglass.ui.Root
import app.hourglass.ui.Screen
import app.hourglass.ui.Still
import app.hourglass.ui.Ui
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The main screens over demo data, drawn to PNGs (run with `-Prender --tests '*RenderScreens*'`). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi", sdk = [34])
abstract class ScreensBase {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    abstract val lang: String
    private val out by lazy { File(System.getProperty("render.out") ?: "build/art", "screens-$lang").apply { mkdirs() } }
    private lateinit var store: Store

    @Before fun setUp() {
        Still.on = true
        Lang.ru = lang == "ru"
        store = Store(null, CoroutineScope(Dispatchers.Unconfined))
        Demo.seedIfEmpty(store)
        Ui.screen = Screen.Home; Ui.panel = Panel.NONE; Ui.flowing = false; Ui.twinNews = false; Ui.sandbox = null
    }

    private fun shot(name: String, setup: () -> Unit = {}) {
        setup()
        rule.mainClock.autoAdvance = false
        rule.setContent { HourglassTheme { Root(store) } }
        rule.mainClock.advanceTimeBy(3_000)
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(2_000)
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val image = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(out, "$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun home() = shot("01-home")
    @Test fun askFactor() = shot("02-ask") { Ui.askFresh(store.me); Ui.step = 3 }
    @Test fun askAge() = shot("03-ask-age") { Ui.askFresh(store.me); Ui.step = 1 }
    @Test fun verdict() = shot("04-verdict") { Ui.screen = Screen.Verdict(store.me!!, Kind.MINE) }
    @Test fun ledger() = shot("05-ledger") { Ui.screen = Screen.Verdict(store.me!!, Kind.MINE); Ui.panel = Panel.LEDGER }
    @Test fun preset() = shot("06-preset") { val p = Presets.all[0]; Ui.screen = Screen.Verdict(p.setup, Kind.PRESET, p.id) }
    @Test fun daily() = shot("07-daily") { Ui.screen = Screen.Verdict(Life.dailySetup(20000), Kind.DAILY) }
    @Test fun playEvent() = shot("08-play") {
        val l = store.life!!
        while (l.pending == null || l.chosen >= 0) { while (l.chapterLeft > 0 && !l.dead) l.year(); l.startChapter() }
        Ui.screen = Screen.Play
    }
    @Test fun playAfter() = shot("09-play-after") {
        val l = store.life!!
        while (l.pending == null || l.chosen >= 0) { while (l.chapterLeft > 0 && !l.dead) l.year(); l.startChapter() }
        l.choose(0)
        Ui.screen = Screen.Play
    }
    @Test fun playDog() = shot("19-play-dog") {
        val l = store.life!!
        l.pending = "dog"; l.chosen = -1; l.lastOutcome = null
        Ui.screen = Screen.Play
    }
    @Test fun habits() = shot("10-habits") { Ui.screen = Screen.Play; Ui.panel = Panel.HABITS }
    @Test fun twin() = shot("11-twin") { Ui.screen = Screen.Play; Ui.twinNews = true }
    @Test fun end() = shot("12-end") {
        val l = store.life!!
        while (!l.dead) { if (!l.canLive) l.choose(0); l.year(); if (!l.dead && l.chapterLeft <= 0) l.startChapter() }
        Ui.screen = Screen.End(store.close(l))
    }
    @Test fun shelf() = shot("13-shelf") { Ui.screen = Screen.Shelf }
    @Test fun medals() = shot("14-medals") { Ui.screen = Screen.Medals }
    @Test fun presets() = shot("15-presets") { Ui.screen = Screen.Presets }
    @Test fun about() = shot("16-about") { Ui.panel = Panel.ABOUT }
    @Test fun settings() = shot("17-settings") { Ui.screen = Screen.Settings }
    @Test fun food() = shot("18-food") { Ui.askFresh(store.me); Ui.step = 6; Ui.food = setOf("veg", "meat", "sweet") }
}

class RenderScreensRu : ScreensBase() { override val lang = "ru" }
class RenderScreensEn : ScreensBase() { override val lang = "en" }
