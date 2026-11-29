package app.hourglass.domain

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

/** Who you start as: the answers of the questionnaire, or a ready-made life. */
class Setup(val female: Boolean, val age: Int, val cc: String, val tgt: IntArray, val name: String = "", val food: Set<String> = emptySet()) {
    fun projection() = Model.project(age, female, cc, tgt)

    fun toJson() = JSONObject().put("f", female).put("a", age).put("cc", cc).put("t", JSONArray(tgt.toList())).put("n", name)
        .put("food", JSONArray(food.toList()))

    companion object {
        fun of(o: JSONObject) = Setup(
            o.getBoolean("f"), o.getInt("a"), o.getString("cc"),
            o.getJSONArray("t").let { a -> IntArray(a.length()) { a.getInt(it) } }, o.optString("n"),
            o.optJSONArray("food")?.let { a -> List(a.length()) { a.getString(it) }.toSet() } ?: emptySet(),
        )
    }
}

/** An illness carried: its extra hazard; treated ones weigh little. */
class Cond(val id: String, var hr: Double, var treated: Boolean)

/** A decision: at [age], in event [ev] ("habits" for changes made by hand), choice [ch], and what it did to the forecast. */
class Entry(val age: Int, val ev: String, val ch: Int, val dE: Double)

/** What a choice brought, shown on the card's back. */
class Outcome(val dE: Double, val joy: Int, val wp: Int, val note: Txt?)

/**
 * One life played chapter by chapter. Everything random comes from [seed]: the event drawn at an age, and the
 * fate roll of each year of age ([die]), so the twin and a replay meet exactly the same fate.
 */
class Life(val seed: Long, val setup: Setup, val daily: Boolean = false) {
    val female = setup.female
    val startAge = setup.age
    var cc = setup.cc
    var age = setup.age
    val tgt = setup.tgt.copyOf().also { t -> for (i in t.indices) if (t[i] < 0) t[i] = DEFAULT[i] }
    var eff = Model.effOf(tgt)
    val conds = ArrayList<Cond>()
    var joy = 60
    var wp = 3
    var quitAge = -100
    /** The colour of every lived year, the strata of the lower bulb. */
    val strata = ArrayList<Int>()
    val log = ArrayList<Entry>()
    val flags = HashSet<String>()
    /** Event id → age last shown. */
    val used = HashMap<String, Int>()
    /** The forecast at each age, for the closing chart. */
    val ehist = ArrayList<Pair<Int, Float>>()
    var e0 = 0.0
    var twinDeath = 0.0
    var twinCause = ""
    var twinTold = false
    var joySum = 0L
    var lived = 0
    var healthy = 0.0
    var activeYears = 0
    var dead = false
    var deathAge = 0.0
    var cause = ""
    /** The chapter's event and the choice made (-1 = not yet). */
    var pending: String? = null
    var chosen = -1
    var chapterLeft = 0
    var lastOutcome: Outcome? = null

    val condHr get() = conds.fold(1.0) { a, c -> a * c.hr }
    fun hrNow() = Model.hr(eff, condHr, joy)
    fun projection() = Model.project(age, female, cc, tgt, eff, condHr, joy, quitAge)
    val forecast get() = projection().e
    val joyAvg get() = if (lived == 0) joy else (joySum / lived).toInt()
    val ageNow get() = if (dead) deathAge else age.toDouble()
    val year get() = BASE_YEAR + (age - startAge)

    fun begin(): Life {
        if (setup.tgt[F.SMOKE] >= 3) flags += "smoked"
        e0 = forecast
        val (d, c) = twin()
        twinDeath = d; twinCause = c
        repeat(age) { strata += pre(it) }
        ehist += age to e0.toFloat()
        startChapter(first = true)
        return this
    }

    // ——— randomness ———

    /** The fate roll for a year of age: the same for every replay of this seed. */
    fun die(x: Int) = java.util.Random(seed * 1_000_003L + x * 7_919L).nextDouble()
    /** A roll for something at the current age. */
    fun rnd(salt: Int) = java.util.Random(seed * 999_983L + age * 131L + salt * 17L).nextDouble()

    // ——— habits, used by events ———

    fun lv(f: Int) = tgt[f]
    fun set(f: Int, level: Int) {
        if (f == F.SMOKE && level >= 3) flags += "smoked"
        if (f == F.SMOKE && tgt[f] >= 3 && level <= 2) { quitAge = age; flags += "quit" }
        tgt[f] = level
    }
    fun better(f: Int) = set(f, F.better(f, tgt[f]))
    fun worse(f: Int) = set(f, F.worse(f, tgt[f]))
    fun quit() { if (tgt[F.SMOKE] >= 3) set(F.SMOKE, 2) }
    fun has(id: String) = conds.any { it.id == id }
    fun addCond(id: String, hr: Double, treated: Boolean = false) {
        conds.removeAll { it.id == id }
        conds += Cond(id, hr, treated)
    }
    /** A check-up catches what is untreated and halves its harm. */
    fun checkup() {
        for (c in conds) if (!c.treated && c.hr > 1.0) { c.hr = 1 + (c.hr - 1) * 0.5; c.treated = true }
        flags += "checked"
    }

    /** Countries with clearly longer lives, for the letter from abroad (the same three for this seed and age). */
    fun betterCountries(): List<Country> {
        val here = Countries.of(cc).le(female)
        val pool = Countries.all.filter { it.le(female) > here + 1.5 }
        val r = java.util.Random(seed + age * 31L)
        return pool.shuffled(r).take(3)
    }

    // ——— chapters ———

    private fun chapterYears() = if (age >= 85) 3 else 5

    fun startChapter(first: Boolean = false) {
        if (!first) wp = (wp + 2).coerceAtMost(MAX_WP)
        chapterLeft = chapterYears()
        chosen = -1
        lastOutcome = null
        pending = draw()?.id
        pending?.let { used[it] = age }
    }

    private fun eligible(e: Ev) = age in e.from..e.to && e.ok(this) &&
        used[e.id].let { last -> last == null || (!e.once && age - last >= Events.REPEAT) }

    private fun pick(list: List<Ev>, r: Double): Ev? {
        val ws = list.map { it.w(this).coerceAtLeast(0.0) }
        val sum = ws.sum()
        if (sum <= 0) return null
        var x = r * sum
        for (i in list.indices) { x -= ws[i]; if (x <= 0) return list[i] }
        return list.last()
    }

    private fun draw(): Ev? {
        val r1 = rnd(1); val r2 = rnd(2); val r3 = rnd(3)
        if (age >= 35) {
            val p = (0.06 * exp(0.05 * (age - 45)) * hrNow().pow(0.9)).coerceIn(0.0, 0.55)
            if (r1 < p) pick(Events.all.filter { it.dz && eligible(it) }, r2)?.let { return it }
        }
        return pick(Events.all.filter { !it.dz && eligible(it) }, r3)
    }

    val event get() = Events.of(pending)
    fun choices() = event?.ch?.invoke(this).orEmpty()

    fun choose(i: Int): Outcome? {
        val e = event ?: return null
        val c = choices().getOrNull(i) ?: return null
        if (c.wp > wp || chosen >= 0) return null
        val before = forecast
        val j0 = joy
        wp -= c.wp
        joy = (joy + c.joy).coerceIn(0, 100)
        c.fx(this)
        val dE = forecast - before
        log += Entry(age, e.id, i, dE)
        chosen = i
        ehist += age to forecast.toFloat()
        return Outcome(dE, joy - j0, -c.wp, c.note).also { lastOutcome = it }
    }

    /** No event this chapter (nothing fitted), or it's been answered: time can run. */
    val canLive get() = !dead && (pending == null || chosen >= 0)

    // ——— habits by hand ———

    /** Levels you can pick for a factor in the game: no unsmoking, and quitting lands on "quit recently". */
    fun allowed(f: Int): List<Int> = if (f == F.SMOKE) {
        val cur = tgt[F.SMOKE]
        (setOf(cur, 3, 4) + if (cur >= 3) setOf(2) else emptySet()).sorted()
    } else F.all[f].levels.indices.toList()

    /** Willpower to move to [to]: one per step towards less risk (two for smoking), nothing for worse. */
    fun cost(to: IntArray): Int = (0 until F.n).sumOf { f ->
        val a = tgt[f]; val b = to[f]
        if (F.all[f].hr(b) < F.all[f].hr(a)) kotlin.math.abs(b - a) * (if (f == F.SMOKE) 2 else 1) else 0
    }

    fun preview(to: IntArray) = Model.project(age, female, cc, to, eff, condHr, joy, if (to[F.SMOKE] == 2 && tgt[F.SMOKE] >= 3) age else quitAge).e

    fun applyHabits(to: IntArray): Boolean {
        val c = cost(to)
        if (c > wp) return false
        val before = forecast
        wp -= c
        for (f in 0 until F.n) if (to[f] != tgt[f]) set(f, to[f])
        val dE = forecast - before
        if (kotlin.math.abs(dE) > 0.01) log += Entry(age, "habits", -1, dE)
        ehist += age to forecast.toFloat()
        return true
    }

    // ——— a year passes ———

    /** Lives one year. Returns true if the twin died during it (to tell the player). */
    fun year(): Boolean {
        if (dead) return false
        val b = Model.base(cc, female)
        val h = hrNow()
        val mu = Model.mu(b, age + 0.5, h, eff[F.RISK])
        val q = 1 - exp(-mu)
        val u = die(age)
        if (u < q || age >= Model.MAX_AGE) {
            dead = true
            deathAge = age + (if (q > 0) (u / q).coerceIn(0.05, 0.95) else 0.5)
            cause = causeOf(eff, tgt, conds.map { it.id }, age, b.a * eff[F.RISK] / mu)
            return false
        }
        lived++
        joySum += joy
        healthy += healthyShare(age, h)
        if (tgt[F.ACTIVITY] >= 2) activeYears++
        if ((0 until F.n).all { tgt[it] == F.all[it].best }) flags += "blue"
        strata += yearColor(h, joy, conds.any { !it.treated && it.hr > 1.2 }, seed + age)
        Model.step(eff, tgt)
        age++
        if (tgt[F.SMOKE] == 2 && age - quitAge >= 10) tgt[F.SMOKE] = 1
        joy = (joy + ((joyBase() - joy) * 0.12).toInt()).coerceIn(0, 100)
        chapterLeft--
        ehist += age to forecast.toFloat()
        if (!twinTold && twinDeath < age) { twinTold = true; return true }
        return false
    }

    /** Where joy settles over the years: close people, calm and a partner hold it up. */
    private fun joyBase() = 50 + (tgt[F.SOCIAL] - 1) * 8 + (tgt[F.STRESS] - 1) * 6 + (if ("partner" in flags) 5 else 0)

    /** The twin lives your starting life unchanged, under the same fate rolls. */
    private fun twin(): Pair<Double, String> {
        val b = Model.base(setup.cc, female)
        val e = Model.effOf(tgt)
        val h = Model.hr(e, 1.0, 60)
        for (x in startAge until Model.MAX_AGE) {
            val mu = Model.mu(b, x + 0.5, h, e[F.RISK])
            val q = 1 - exp(-mu)
            val u = die(x)
            if (u < q) return (x + (u / q).coerceIn(0.05, 0.95)) to causeOf(e, tgt, emptyList(), x, b.a * e[F.RISK] / mu)
        }
        return Model.MAX_AGE.toDouble() to "old"
    }

    fun finished() = dead

    /** The decisions that moved the forecast most, best first. */
    fun best(n: Int = 3) = log.filter { it.dE > 0.25 }.sortedByDescending { it.dE }.take(n)

    /** Up to two lines for the epitaph: the choice that helped most, then the latest other one. */
    fun epitaph(): List<Txt> {
        val eps = log.mapNotNull { e -> Events.of(e.ev)?.let { ev -> ev.ch(this).getOrNull(e.ch)?.ep?.let { e to it } } }
        if (eps.isEmpty()) return emptyList()
        val first = eps.maxBy { it.first.dE }
        val second = eps.lastOrNull { it.second.ru != first.second.ru }
        return listOfNotNull(first.second, second?.second)
    }

    // ——— saving ———

    fun toJson(): JSONObject = JSONObject().apply {
        put("seed", seed); put("setup", setup.toJson()); put("daily", daily)
        put("cc", cc); put("age", age); put("tgt", JSONArray(tgt.toList())); put("eff", JSONArray(eff.toList()))
        put("conds", JSONArray().apply { conds.forEach { put(JSONArray().put(it.id).put(it.hr).put(it.treated)) } })
        put("joy", joy); put("wp", wp); put("quit", quitAge)
        put("strata", JSONArray(strata))
        put("log", JSONArray().apply { log.forEach { put(JSONArray().put(it.age).put(it.ev).put(it.ch).put(it.dE)) } })
        put("flags", JSONArray(flags.toList()))
        put("used", JSONObject(used as Map<*, *>))
        put("ehist", JSONArray().apply { ehist.forEach { put(JSONArray().put(it.first).put(it.second.toDouble())) } })
        put("e0", e0); put("twin", twinDeath); put("twinCause", twinCause); put("twinTold", twinTold)
        put("joySum", joySum); put("lived", lived); put("healthy", healthy); put("active", activeYears)
        put("dead", dead); put("death", deathAge); put("cause", cause)
        put("pending", pending ?: ""); put("chosen", chosen); put("left", chapterLeft)
    }

    companion object {
        const val MAX_WP = 6
        val BASE_YEAR = java.time.LocalDate.now().year
        /** Average answers for anything left unanswered. */
        val DEFAULT = intArrayOf(1, 2, 1, 1, 2, 2, 1, 1, 1)

        fun of(o: JSONObject): Life {
            val l = Life(o.getLong("seed"), Setup.of(o.getJSONObject("setup")), o.optBoolean("daily"))
            l.cc = o.getString("cc"); l.age = o.getInt("age")
            o.getJSONArray("tgt").let { a -> for (i in 0 until minOf(a.length(), F.n)) l.tgt[i] = a.getInt(i) }
            o.getJSONArray("eff").let { a -> l.eff = DoubleArray(F.n) { if (it < a.length()) a.getDouble(it) else 1.0 } }
            o.getJSONArray("conds").let { a -> for (i in 0 until a.length()) a.getJSONArray(i).let { c -> l.conds += Cond(c.getString(0), c.getDouble(1), c.getBoolean(2)) } }
            l.joy = o.getInt("joy"); l.wp = o.getInt("wp"); l.quitAge = o.getInt("quit")
            o.getJSONArray("strata").let { a -> for (i in 0 until a.length()) l.strata += a.getInt(i) }
            o.getJSONArray("log").let { a -> for (i in 0 until a.length()) a.getJSONArray(i).let { e -> l.log += Entry(e.getInt(0), e.getString(1), e.getInt(2), e.getDouble(3)) } }
            o.getJSONArray("flags").let { a -> for (i in 0 until a.length()) l.flags += a.getString(i) }
            o.getJSONObject("used").let { u -> u.keys().forEach { k -> l.used[k] = u.getInt(k) } }
            o.getJSONArray("ehist").let { a -> for (i in 0 until a.length()) a.getJSONArray(i).let { p -> l.ehist += p.getInt(0) to p.getDouble(1).toFloat() } }
            l.e0 = o.getDouble("e0"); l.twinDeath = o.getDouble("twin"); l.twinCause = o.getString("twinCause"); l.twinTold = o.getBoolean("twinTold")
            l.joySum = o.getLong("joySum"); l.lived = o.getInt("lived"); l.healthy = o.getDouble("healthy"); l.activeYears = o.getInt("active")
            l.dead = o.getBoolean("dead"); l.deathAge = o.getDouble("death"); l.cause = o.getString("cause")
            l.pending = o.getString("pending").ifEmpty { null }; l.chosen = o.getInt("chosen"); l.chapterLeft = o.getInt("left")
            return l
        }

        /** The share of a year lived in health: falls with age and risk. */
        fun healthyShare(x: Int, hr: Double) = 1 - (0.01 * exp(0.07 * (x - 40)) * hr.pow(0.7)).coerceIn(0.0, 0.95)

        /** The likeliest cause of death for this body at this age. [accident] is the accidental share of risk. */
        fun causeOf(eff: DoubleArray, tgt: IntArray, conds: List<String>, age: Int, accident: Double): String {
            val w = linkedMapOf(
                "heart" to 0.35 + (eff[F.ACTIVITY] - 1) + (eff[F.DIET] - 1) + (eff[F.WEIGHT] - 1) + (eff[F.STRESS] - 1) * 1.5 + (eff[F.SMOKE] - 1) * 0.6 +
                    (if ("heart" in conds) 0.8 else 0.0) + (if ("pressure" in conds) 0.3 else 0.0) + (if ("diabetes" in conds) 0.3 else 0.0),
                "cancer" to 0.3 + (eff[F.ALCOHOL] - 1) * 0.6 + (eff[F.WEIGHT] - 1) * 0.5 + (if ("cancer" in conds) 0.8 else 0.0),
                "lungs" to (if (tgt[F.SMOKE] >= 2) (eff[F.SMOKE] - 1) * 1.2 else 0.0) + (if ("copd" in conds) 0.8 else 0.0),
                "liver" to (if (tgt[F.ALCOHOL] >= 4) (eff[F.ALCOHOL] - 1) * 1.2 else 0.0) + (if ("liver" in conds) 0.9 else 0.0),
                "accident" to accident * 3,
                "old" to if (age >= 86) (age - 84) / 6.0 else 0.0,
            )
            return w.maxBy { it.value }.key
        }

        fun causeText(id: String, risk: Int, female: Boolean): Txt = when (id) {
            "heart" -> t("Сердце", "Heart")
            "cancer" -> t("Рак", "Cancer")
            "lungs" -> t("Лёгкие", "Lungs")
            "liver" -> t("Печень", "Liver")
            "accident" -> if (risk >= 2) t("Авария на мотоцикле", "A motorbike crash") else t("Несчастный случай", "An accident")
            else -> t("Во сне, от старости", "In sleep, of old age")
        }

        // ——— colours of the strata ———

        private fun mix(a: Int, b: Int, k: Double): Int {
            val kk = k.coerceIn(0.0, 1.0)
            fun ch(s: Int) = (((a shr s) and 255) * (1 - kk) + ((b shr s) and 255) * kk).toInt()
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
        private fun jitter(c: Int, seed: Long): Int {
            val d = (java.util.Random(seed).nextInt(13) - 6)
            fun ch(s: Int) = (((c shr s) and 255) + d).coerceIn(0, 255)
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }

        const val GOLD = 0xFFDCB877.toInt()
        const val ASH = 0xFF857C72.toInt()
        const val ROSE = 0xFFD39A86.toInt()
        const val PALE = 0xFFE6D3A8.toInt()

        /** Golden for a healthy year, ashen for a risky one, rosy for a happy one, darker when ill and untreated. */
        fun yearColor(hr: Double, joy: Int, sick: Boolean, seed: Long): Int {
            var c = mix(GOLD, ASH, (ln(hr) + 0.25) / 1.1)
            if (joy > 68) c = mix(c, ROSE, (joy - 68) / 55.0)
            if (sick) c = mix(c, 0xFF4A4038.toInt(), 0.25)
            return jitter(c, seed)
        }

        /** The years before the game: pale childhood sand. */
        fun pre(i: Int) = jitter(PALE, i * 977L)

        /** Today's life, the same for everyone: a random person from a random country. */
        fun dailySetup(day: Long): Setup {
            val r = java.util.Random(day * 7_777L + 13)
            val female = r.nextBoolean()
            val age = 18 + r.nextInt(45)
            val cc = Countries.all[r.nextInt(Countries.all.size)].code
            val tgt = IntArray(F.n) { r.nextInt(F.all[it].levels.size) }
            if (r.nextDouble() < 0.6) tgt[F.SMOKE] = if (r.nextBoolean()) 3 else 4
            if (tgt[F.SMOKE] == 2 || tgt[F.SMOKE] == 1) tgt[F.SMOKE] = 0
            return Setup(female, age, cc, tgt)
        }
    }
}

/** Ready-made lives to try. */
object Presets {
    class Preset(val id: String, val name: Txt, val about: Txt, val setup: Setup)

    private fun p(id: String, ru: String, en: String, aRu: String, aEn: String, female: Boolean, age: Int, cc: String, vararg lv: Int) =
        Preset(id, t(ru, en), t(aRu, aEn), Setup(female, age, cc, lv, if (Lang.ru) ru else en))

    val all get() = listOf(
        p("andrey", "Андрей", "Andrey", "42 года, Россия. Пачка в день, пиво по пятницам, диван.", "42, Russia. A pack a day, Friday beers, the sofa.",
            false, 42, "RU", 4, 4, 0, 1, 3, 1, 1, 0, 1),
        p("hanako", "Ханако", "Hanako", "30 лет, Япония. Работа до ночи, сон по пять часов.", "30, Japan. Work till late, five hours of sleep.",
            true, 30, "JP", 0, 1, 1, 2, 1, 0, 1, 0, 0),
        p("jake", "Джейк", "Jake", "25 лет, США. Фастфуд, мотоцикл и никакого спорта.", "25, USA. Fast food, a motorbike and no exercise.",
            false, 25, "US", 0, 4, 0, 0, 3, 1, 2, 1, 2),
        p("marta", "Марта", "Marta", "65 лет, Германия. Овдовела, живёт одна.", "65, Germany. Widowed, lives alone.",
            true, 65, "DE", 1, 1, 1, 1, 2, 2, 0, 1, 0),
        p("aigul", "Айгуль", "Aigul", "19 лет, Казахстан. Студентка, вся жизнь впереди.", "19, Kazakhstan. A student with her whole life ahead.",
            true, 19, "KZ", 0, 1, 1, 1, 1, 1, 2, 1, 1),
        p("luca", "Лука", "Luca", "50 лет, Италия. Паста, вино, сигареты и большая семья.", "50, Italy. Pasta, wine, cigarettes and a big family.",
            false, 50, "IT", 3, 3, 1, 3, 2, 2, 2, 1, 1),
        p("olu", "Олу", "Olu", "28 лет, Нигерия. Спорт и семья, но в стране живут недолго.", "28, Nigeria. Sport, family and short statistics.",
            false, 28, "NG", 0, 1, 3, 2, 1, 2, 2, 1, 1),
    )
}
