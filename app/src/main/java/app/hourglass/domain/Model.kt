package app.hourglass.domain

import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Gompertz–Makeham mortality: μ(x) = A·risk + B·e^(C·x)·HR.
 * C is the classic slope (about 9% more risk each year of age); A, the age-free part (accidents), grows where
 * life is short; B is fitted so that an average person (HR = 1) has the country's life expectancy at birth.
 * Lifestyle multiplies the age-driven part by its hazard ratio, which is how cohort studies report it.
 */
object Model {
    const val MAX_AGE = 122

    class Base(val a: Double, val b: Double, val c: Double)

    private val cache = HashMap<String, Base>()

    fun slope(female: Boolean) = if (female) 0.094 else 0.087

    fun base(cc: String, female: Boolean): Base = synchronized(cache) {
        cache.getOrPut("$cc$female") {
            val le = Countries.of(cc).le(female)
            val c = slope(female)
            val a = 0.0002 + maxOf(0.0, 78.0 - le) * 0.00012
            var lo = 1e-8; var hi = 1e-2
            repeat(70) {
                val mid = sqrt(lo * hi)
                if (leBirth(a, mid, c) > le) lo = mid else hi = mid
            }
            Base(a, sqrt(lo * hi), c)
        }
    }

    private fun leBirth(a: Double, b: Double, c: Double): Double {
        var s = 1.0; var e = 0.0
        for (x in 0 until MAX_AGE) {
            val q = 1 - exp(-(a + b * exp(c * (x + 0.5))))
            e += s * (1 - q / 2); s *= 1 - q
        }
        return e
    }

    /** Joy softens or sharpens stress on the body a little: ±10% at the ends of the scale. */
    fun joyHr(joy: Int) = 1 + (50 - joy) / 500.0

    /** The hazard ratio on illness: every factor but risk, the illnesses carried, and joy. Kept within sane bounds. */
    fun hr(eff: DoubleArray, cond: Double, joy: Int): Double {
        var h = cond * joyHr(joy)
        for (i in 0 until F.n) if (i != F.RISK) h *= eff[i]
        return h.coerceIn(0.4, 8.0)
    }

    fun mu(b: Base, age: Double, hr: Double, risk: Double) = b.a * risk + b.b * exp(b.c * age) * hr

    /** The body at equilibrium with these answers (unknown answers count as average). */
    fun effOf(tgt: IntArray) = DoubleArray(F.n) { F.all[it].hr(tgt[it]) }

    /** One year of the body moving towards the risk of the chosen levels. */
    fun step(eff: DoubleArray, tgt: IntArray) {
        for (i in 0 until F.n) {
            if (tgt[i] < 0) continue
            val goal = F.all[i].hr(tgt[i])
            val k = if (goal > eff[i]) F.all[i].worse else F.all[i].better
            eff[i] += (goal - eff[i]) * k
        }
    }

    class Projection(
        /** Expected age at death. */
        val e: Double,
        val from: Int,
        /** Survival to each age from [from] (index 0 = 1.0). */
        val surv: FloatArray,
    ) {
        /** The age by which a share [p] of such people have died. */
        fun quantile(p: Double): Int {
            for (i in surv.indices) if (surv[i] < 1 - p) return from + i
            return from + surv.size
        }
        val p10 get() = quantile(0.1)
        val p90 get() = quantile(0.9)
        /** Chance to live to [age]. */
        fun reach(age: Int) = surv.getOrElse(age - from) { 0f }.toDouble()
    }

    /**
     * Life expectancy if today's choices hold: the body keeps moving towards them, and a recent quitter becomes a
     * long-ago quitter ten years after [quitAge].
     */
    fun project(
        age: Int, female: Boolean, cc: String, tgt: IntArray, eff: DoubleArray = effOf(tgt),
        cond: Double = 1.0, joy: Int = 55, quitAge: Int = -100,
    ): Projection {
        val b = base(cc, female)
        val e2 = eff.copyOf(); val t2 = tgt.copyOf()
        val surv = FloatArray(MAX_AGE - age + 1)
        var s = 1.0; var e = 0.0
        for (x in age until MAX_AGE) {
            if (t2[F.SMOKE] == 2 && x - quitAge >= 10) t2[F.SMOKE] = 1
            surv[x - age] = s.toFloat()
            val q = 1 - exp(-mu(b, x + 0.5, hr(e2, cond, joy), e2[F.RISK]))
            e += s * (1 - q / 2); s *= 1 - q
            step(e2, t2)
        }
        return Projection(age + e, age, surv)
    }

    /** What each answer adds or takes away, in years, against an average answer (sorted by size). */
    fun ledger(age: Int, female: Boolean, cc: String, tgt: IntArray): List<Pair<Int, Double>> {
        val all = project(age, female, cc, tgt).e
        return (0 until F.n).filter { tgt[it] >= 0 }.map { i ->
            val avg = tgt.copyOf().also { it[i] = -1 }
            i to all - project(age, female, cc, avg).e
        }.sortedByDescending { kotlin.math.abs(it.second) }
    }
}
