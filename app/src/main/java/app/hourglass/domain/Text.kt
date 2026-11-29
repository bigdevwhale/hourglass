package app.hourglass.domain

import kotlin.math.abs
import kotlin.math.roundToLong

/** The language the app speaks right now (set from the activity's locale). */
object Lang { @Volatile var ru = true }

/**
 * A line in both languages. Russian may carry gender marks `{he|she}`, e.g. «бросил{|а}», «пош{ёл|ла}»,
 * resolved by [s] for the person the line is about.
 */
class Txt(val ru: String, val en: String) {
    fun s(female: Boolean = false): String = if (Lang.ru) gx(ru, female) else en
    override fun toString() = s()
}

fun t(ru: String, en: String) = Txt(ru, en)
fun tr(ru: String, en: String) = if (Lang.ru) ru else en

private val mark = Regex("\\{([^|}]*)\\|([^}]*)\\}")
fun gx(s: String, female: Boolean) = s.replace(mark) { if (female) it.groupValues[2] else it.groupValues[1] }

fun plural(n: Long, one: String, few: String, many: String): String {
    val a = abs(n) % 100; val b = a % 10
    return if (a in 11..14) many else when (b) { 1L -> one; 2L, 3L, 4L -> few; else -> many }
}

/** «84 года» / «84 years». */
fun years(n: Int) = if (Lang.ru) "$n ${plural(n.toLong(), "год", "года", "лет")}" else "$n ${if (n == 1) "year" else "years"}"
fun yearsWord(n: Int) = if (Lang.ru) plural(n.toLong(), "год", "года", "лет") else if (n == 1) "year" else "years"

/** One decimal, the decimal comma in Russian: 81,4. */
fun fmt1(v: Double): String {
    val r = (abs(v) * 10).roundToLong()
    val s = "${r / 10}${if (Lang.ru) "," else "."}${r % 10}"
    return if (v < 0 && r != 0L) "−$s" else s
}

/** A change in years with its sign: «+1,4», «−6,8». */
fun signed(v: Double): String = if (v >= 0.05) "+" + fmt1(v) else if (v <= -0.05) fmt1(v) else "±0"
