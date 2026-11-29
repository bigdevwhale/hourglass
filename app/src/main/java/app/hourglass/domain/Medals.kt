package app.hourglass.domain

/** A medal for a finished life. [glyph] is what is struck on the brass. */
class Medal(val id: String, val name: Txt, val how: Txt, val glyph: String, val check: (Life) -> Boolean)

object Medals {
    val all = listOf(
        Medal("hundred", t("Сто лет", "A hundred"), t("Дожить до 100 лет.", "Live to 100."), "100") { it.deathAge >= 100 },
        Medal("forecast", t("Наперекор прогнозу", "Against the odds"), t("Прожить на 5 лет дольше первого прогноза.", "Outlive the first forecast by 5 years."), "+5") { it.deathAge >= it.e0 + 5 },
        Medal("twin", t("Лучше близнеца", "Beat the twin"), t("Пережить близнеца на 10 лет.", "Outlive your twin by 10 years."), "II") { it.deathAge >= it.twinDeath + 10 },
        Medal("quit", t("Бросил", "Quitter"), t("Бросить курить и не сорваться.", "Quit smoking and stay quit."), "Ø") { "smoked" in it.flags && it.tgt[F.SMOKE] <= 2 },
        Medal("active", t("Всю жизнь в движении", "Always moving"), t("25 лет подряд или вразбивку двигаться пару часов в неделю.", "Spend 25 years active a couple of hours a week."), "25") { it.activeYears >= 25 },
        Medal("blue", t("Голубая зона", "Blue zone"), t("Держать все привычки на лучшем уровне одновременно.", "Hold every habit at its best at once."), "◎") { "blue" in it.flags },
        Medal("joy", t("Жизнь в радость", "A joyful life"), t("Средняя радость за жизнь 70 и выше.", "Average joy of 70 or more."), "♥") { it.joyAvg >= 70 && it.lived >= 10 },
        Medal("underdog", t("Вопреки", "Underdog"), t("Начать с прогнозом меньше 70 и дожить до 85.", "Start with a forecast under 70 and reach 85."), "85") { it.e0 < 70 && it.deathAge >= 85 },
        Medal("bright", t("Коротко, но ярко", "Short but bright"), t("Не дожить до 65, но с радостью 80 и выше.", "Die before 65, but with joy of 80 or more."), "✦") { it.deathAge < 65 && it.joyAvg >= 80 },
        Medal("grand", t("Внуки", "Grandchildren"), t("Дождаться внуков.", "Live to see grandchildren."), "∞") { "grand" in it.flags },
        Medal("moved", t("Новая родина", "A new home"), t("Переехать в другую страну.", "Move to another country."), "→") { "moved" in it.flags },
        Medal("marathon", t("Марафонец", "Marathoner"), t("Пробежать марафон.", "Run a marathon."), "42") { "marathon" in it.flags },
        Medal("daily", t("Жизнь дня", "Life of the day"), t("Прожить жизнь дня до конца.", "Finish the life of the day."), "☼") { it.daily },
        Medal("ten", t("Десять жизней", "Ten lives"), t("Собрать на полке 10 жизней.", "Collect 10 lives on the shelf."), "X") { false },
    )
    private val byId = all.associateBy { it.id }
    fun of(id: String) = byId[id]
}
