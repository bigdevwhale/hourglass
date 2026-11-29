package app.hourglass.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import app.hourglass.domain.F
import app.hourglass.domain.Life
import app.hourglass.domain.Medals
import app.hourglass.domain.Setup
import app.hourglass.domain.gx
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A finished life on the shelf: enough to draw its hourglass, tell its story and replay its fate. */
class Shelved(
    val seed: Long,
    val setup: Setup,
    val name: String,
    val death: Double,
    val e0: Double,
    val twin: Double,
    val strata: IntArray,
    val joy: Int,
    val healthy: Int,
    val cause: String,
    val risk: Int,
    val epRu: String,
    val epEn: String,
    val medals: List<String>,
    val daily: Boolean,
    val at: Long,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("seed", seed); put("setup", setup.toJson()); put("name", name); put("death", death); put("e0", e0); put("twin", twin)
        put("strata", JSONArray(strata.toList())); put("joy", joy); put("healthy", healthy); put("cause", cause); put("risk", risk)
        put("epRu", epRu); put("epEn", epEn); put("medals", JSONArray(medals)); put("daily", daily); put("at", at)
    }

    companion object {
        fun of(o: JSONObject) = Shelved(
            o.getLong("seed"), Setup.of(o.getJSONObject("setup")), o.optString("name"), o.getDouble("death"), o.getDouble("e0"), o.getDouble("twin"),
            o.getJSONArray("strata").let { a -> IntArray(a.length()) { a.getInt(it) } }, o.getInt("joy"), o.getInt("healthy"),
            o.getString("cause"), o.optInt("risk", 1), o.optString("epRu"), o.optString("epEn"),
            o.getJSONArray("medals").let { a -> List(a.length()) { a.getString(it) } }, o.optBoolean("daily"), o.getLong("at"),
        )
    }
}

/**
 * Everything kept: your own answers, the life in progress, the shelf and the medals. One JSON file,
 * written a moment after each change. Screens read [rev] to redraw after a change made in place.
 */
class Store(private val app: Context?, private val scope: CoroutineScope) {
    private val file = app?.let { File(it.filesDir, "hourglass.json") }

    var rev by mutableIntStateOf(0)
        private set

    var me: Setup? = null
    var life: Life? = null
    val shelf = ArrayList<Shelved>()
    val medals = LinkedHashSet<String>()
    var dailyDay = -1L
    var dailyBest = Double.NaN
    var lives = 0
    /** How fast the years run in the game: 0 slow, 1 normal, 2 fast. */
    var speed = 1

    fun load() {
        val o = runCatching { JSONObject(file!!.readText()) }.getOrNull() ?: return
        me = o.optJSONObject("me")?.let { runCatching { Setup.of(it) }.getOrNull() }
        life = o.optJSONObject("life")?.let { runCatching { Life.of(it) }.getOrNull() }
        o.optJSONArray("shelf")?.let { a -> for (i in 0 until a.length()) runCatching { shelf += Shelved.of(a.getJSONObject(i)) } }
        o.optJSONArray("medals")?.let { a -> for (i in 0 until a.length()) medals += a.getString(i) }
        dailyDay = o.optLong("dailyDay", -1); dailyBest = o.optDouble("dailyBest", Double.NaN)
        lives = o.optInt("lives", shelf.size)
        speed = o.optInt("speed", 1)
        rev++
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("v", 1)
        me?.let { put("me", it.toJson()) }
        life?.let { put("life", it.toJson()) }
        put("shelf", JSONArray().apply { shelf.forEach { put(it.toJson()) } })
        put("medals", JSONArray(medals.toList()))
        put("dailyDay", dailyDay); if (!dailyBest.isNaN()) put("dailyBest", dailyBest)
        put("lives", lives)
        put("speed", speed)
    }

    /** After any change: redraw and save soon. */
    fun touch() {
        rev++
        save()
    }

    private var saving: Job? = null
    private fun save() {
        val f = file ?: return
        saving?.cancel()
        saving = scope.launch(Dispatchers.IO) {
            delay(300)
            val text = toJson().toString()
            synchronized(f) {
                val tmp = File(f.path + ".tmp")
                tmp.writeText(text)
                if (!tmp.renameTo(f)) f.writeText(text)
            }
        }
    }

    /** Clears the shelf, the medals and the life in progress; your answers stay. */
    fun wipe() {
        shelf.clear(); medals.clear(); life = null; lives = 0; dailyBest = Double.NaN
        touch()
    }

    fun start(setup: Setup, seed: Long = System.nanoTime() xor 0x5DEECE66DL, daily: Boolean = false): Life {
        val l = Life(seed, setup, daily).begin()
        life = l
        touch()
        return l
    }

    /** A life has ended: shelve it, award medals. Returns the medals new to this player. */
    fun close(l: Life): List<String> {
        if ("shelved" in l.flags) return emptyList()
        l.flags += "shelved"
        val earned = Medals.all.filter { it.check(l) }.map { it.id }.toMutableList()
        lives++
        if (shelf.size + 1 >= 10) earned += "ten"
        val fresh = earned.filter { it !in medals }
        medals += earned
        val ep = l.epitaph()
        shelf.add(0, Shelved(
            l.seed, l.setup, l.setup.name, l.deathAge, l.e0, l.twinDeath, l.strata.toIntArray(), l.joyAvg,
            (l.healthy + l.startAge * 0.98).toInt(), l.cause, l.tgt[F.RISK],
            ep.joinToString("; ") { gx(it.ru, l.female) }, ep.joinToString("; ") { it.en },
            earned, l.daily, System.currentTimeMillis(),
        ))
        while (shelf.size > 80) shelf.removeAt(shelf.size - 1)
        if (l.daily && l.dailyScore() > (if (dailyBest.isNaN()) Double.NEGATIVE_INFINITY else dailyBest)) dailyBest = l.dailyScore()
        touch()
        return fresh
    }
}

/** The life-of-the-day score: years lived beyond the twin. */
fun Life.dailyScore() = deathAge - twinDeath
