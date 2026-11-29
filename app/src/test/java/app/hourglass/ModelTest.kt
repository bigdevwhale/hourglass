package app.hourglass

import app.hourglass.domain.Countries
import app.hourglass.domain.Events
import app.hourglass.domain.F
import app.hourglass.domain.Life
import app.hourglass.domain.Model
import app.hourglass.domain.Setup
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    private val avg = IntArray(F.n) { -1 }

    @Test fun averagePersonMatchesCountry() {
        for (c in Countries.all) for (female in listOf(false, true)) {
            // conditional on reaching 20, a little above the at-birth figure
            val e = Model.project(20, female, c.code, avg).e
            val le = c.le(female)
            assertTrue("${c.code} $female: $e vs $le", e in le - 0.5..le + 4.0)
        }
    }

    @Test fun smokingCostsAboutTenYears() {
        val never = avg.copyOf().also { it[F.SMOKE] = 0 }
        val heavy = avg.copyOf().also { it[F.SMOKE] = 4 }
        val d = Model.project(30, false, "GB", never).e - Model.project(30, false, "GB", heavy).e
        println("smoking gap $d")
        assertTrue("gap $d", d in 7.0..13.0)
    }

    @Test fun replayIsDeterministic() {
        val s = Setup(false, 35, "RU", intArrayOf(4, 3, 0, 1, 3, 1, 1, 0, 1))
        fun play(): Pair<Double, String> {
            val l = Life(42L, s).begin()
            while (!l.dead) {
                if (!l.canLive) l.choose(0)
                if (l.chapterLeft <= 0) l.startChapter()
                l.year()
                if (!l.dead && l.chapterLeft <= 0) l.startChapter()
            }
            return l.deathAge to l.cause
        }
        assertEquals(play(), play())
    }

    @Test fun saveAndLoad() {
        val l = Life(7L, Setup(true, 30, "JP", intArrayOf(0, 1, 2, 2, 1, 2, 1, 1, 1))).begin()
        if (l.pending != null) l.choose(0)
        repeat(5) { l.year() }
        val back = Life.of(JSONObject(l.toJson().toString()))
        assertEquals(l.age, back.age)
        assertEquals(l.forecast, back.forecast, 1e-9)
        assertEquals(l.strata, back.strata)
    }

    /** Many lives played with random choices: every event's choices resolve, and lifespans look human. */
    @Test fun manyLives() {
        val r = java.util.Random(1)
        val ages = ArrayList<Double>()
        val seen = HashSet<String>()
        repeat(400) { n ->
            val s = Setup(r.nextBoolean(), 18 + r.nextInt(50), Countries.all[r.nextInt(Countries.all.size)].code, IntArray(F.n) { r.nextInt(F.all[it].levels.size) })
            val l = Life(n.toLong(), s).begin()
            var guard = 0
            while (!l.dead && guard++ < 200) {
                if (!l.canLive) {
                    val ch = l.choices()
                    seen += l.pending!!
                    val ok = ch.indices.filter { ch[it].wp <= l.wp }
                    l.choose(if (ok.isEmpty()) ch.lastIndex else ok[r.nextInt(ok.size)])
                    if (!l.canLive) l.choose(ch.indices.first { ch[it].wp == 0 })
                }
                l.year()
                if (!l.dead && l.chapterLeft <= 0) l.startChapter()
            }
            assertTrue(l.dead)
            ages += l.deathAge
            l.epitaph()
        }
        ages.sort()
        println("median ${ages[ages.size / 2]}, p10 ${ages[ages.size / 10]}, p90 ${ages[ages.size * 9 / 10]}, events seen ${seen.size}/${Events.all.size}")
        println("never seen: ${Events.all.map { it.id } - seen}")
        assertTrue(ages[ages.size / 2] in 65.0..92.0)
    }
}
