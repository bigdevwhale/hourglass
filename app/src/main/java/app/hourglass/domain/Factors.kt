package app.hourglass.domain

/**
 * One answer to a lifestyle question and the hazard ratio it carries against an average person of the same
 * age, sex and country (1.0 = like most people). Ratios are rounded from large cohort studies and meta-analyses.
 */
class Level(val label: Txt, val hr: Double)

/**
 * A lifestyle factor. [worse] and [better] are the yearly share of the way the body moves to a new level's risk:
 * quitting smoking pays back over a decade, starting to exercise within a year or two.
 */
class Factor(
    val id: String,
    val name: Txt,
    val question: Txt,
    val hint: Txt,
    val levels: List<Level>,
    val worse: Double,
    val better: Double,
) {
    val best: Int get() = levels.indices.minBy { levels[it].hr }
    fun hr(level: Int) = if (level < 0) 1.0 else levels[level].hr
}

object F {
    const val SMOKE = 0
    const val ALCOHOL = 1
    const val ACTIVITY = 2
    const val DIET = 3
    const val WEIGHT = 4
    const val SLEEP = 5
    const val SOCIAL = 6
    const val STRESS = 7
    /** Not a hazard on illness but on accidents: it scales the age-free part of mortality. */
    const val RISK = 8

    val all = listOf(
        Factor(
            "smoke", t("Курение", "Smoking"), t("Вы курите?", "Do you smoke?"),
            t("Сигареты, папиросы, кальян – всё считается.", "Cigarettes, cigars, hookah – it all counts."),
            listOf(
                Level(t("Никогда не курил{|а}", "Never smoked"), 0.88),
                Level(t("Бросил{|а} давно", "Quit long ago"), 0.95),
                Level(t("Бросил{|а} недавно", "Quit recently"), 1.2),
                Level(t("Курю немного", "Smoke a little"), 1.6),
                Level(t("Пачка в день и больше", "A pack a day or more"), 2.2),
            ), worse = 0.5, better = 0.15,
        ),
        Factor(
            "alcohol", t("Алкоголь", "Alcohol"), t("Как часто вы пьёте?", "How much do you drink?"),
            t("Бокал вина, бутылка пива или рюмка – это одна порция.", "A glass of wine, a beer or a shot is one drink."),
            listOf(
                Level(t("Не пью", "Never"), 1.0),
                Level(t("Изредка, по праздникам", "Now and then, on holidays"), 0.97),
                Level(t("1–2 раза в неделю", "Once or twice a week"), 1.0),
                Level(t("Порция-две почти каждый день", "One or two most days"), 1.07),
                Level(t("Часто и помногу", "Often and a lot"), 1.35),
                Level(t("Каждый день много", "Heavily every day"), 1.9),
            ), worse = 0.4, better = 0.3,
        ),
        Factor(
            "activity", t("Движение", "Activity"), t("Сколько вы двигаетесь?", "How active are you?"),
            t("Быстрая ходьба тоже считается.", "Brisk walking counts too."),
            listOf(
                Level(t("Почти не двигаюсь", "Hardly move"), 1.3),
                Level(t("Немного хожу", "Walk a little"), 1.05),
                Level(t("Пара часов в неделю", "A couple of hours a week"), 0.82),
                Level(t("Спорт почти каждый день", "Sport most days"), 0.72),
            ), worse = 0.6, better = 0.5,
        ),
        Factor(
            "diet", t("Питание", "Food"), t("Как вы едите?", "How do you eat?"),
            t("Как обычно, а не в лучшую неделю.", "As usual, not on your best week."),
            listOf(
                Level(t("Фастфуд и сладкое", "Fast food and sweets"), 1.2),
                Level(t("Как придётся", "Whatever comes"), 1.0),
                Level(t("Много овощей", "Lots of vegetables"), 0.9),
                Level(t("Овощи, рыба, оливковое масло", "Vegetables, fish, olive oil"), 0.84),
            ), worse = 0.4, better = 0.3,
        ),
        Factor(
            "weight", t("Вес", "Weight"), t("Какой у вас вес?", "What is your weight like?"),
            t("Норма – индекс массы тела от 18,5 до 25.", "Normal is a body mass index of 18.5 to 25."),
            listOf(
                Level(t("Худоба", "Underweight"), 1.25),
                Level(t("Норма", "Normal"), 0.96),
                Level(t("Лишний вес", "Overweight"), 1.03),
                Level(t("Ожирение", "Obese"), 1.3),
                Level(t("Сильное ожирение", "Severely obese"), 1.8),
            ), worse = 0.3, better = 0.25,
        ),
        Factor(
            "sleep", t("Сон", "Sleep"), t("Сколько вы спите?", "How long do you sleep?"),
            t("В обычную ночь, не считая выходных.", "On an ordinary night."),
            listOf(
                Level(t("Меньше 6 часов", "Under 6 hours"), 1.12),
                Level(t("6–7 часов", "6–7 hours"), 1.03),
                Level(t("7–8 часов", "7–8 hours"), 0.97),
                Level(t("Больше 9 часов", "Over 9 hours"), 1.18),
            ), worse = 0.8, better = 0.8,
        ),
        Factor(
            "social", t("Близкие", "People"), t("Сколько у вас близких людей?", "How many close people do you have?"),
            t("Тех, кому можно позвонить среди ночи.", "People you could call at night."),
            listOf(
                Level(t("Почти никого", "Hardly anyone"), 1.3),
                Level(t("Пара близких", "A couple"), 1.0),
                Level(t("Много близких людей", "Many close people"), 0.87),
            ), worse = 0.5, better = 0.4,
        ),
        Factor(
            "stress", t("Стресс", "Stress"), t("Сколько в жизни стресса?", "How much stress is in your life?"),
            t("Работа, деньги, дом – всё вместе.", "Work, money, home – all together."),
            listOf(
                Level(t("Постоянно на нервах", "Constantly on edge"), 1.2),
                Level(t("Бывает", "Sometimes"), 1.0),
                Level(t("Почти спокойно", "Mostly calm"), 0.94),
            ), worse = 0.7, better = 0.5,
        ),
        Factor(
            "risk", t("Риск", "Risk"), t("Как вы относитесь к риску?", "How do you take risks?"),
            t("За рулём, в спорте, в развлечениях.", "Driving, sports, on the road."),
            listOf(
                Level(t("Осторожно", "Carefully"), 0.75),
                Level(t("Как все", "Like most people"), 1.0),
                Level(t("Мотоцикл, экстрим", "Motorbike, extreme sports"), 2.6),
            ), worse = 1.0, better = 1.0,
        ),
    )

    val n = all.size

    /** The neighbour level with the lowest risk below the current one, or the same level. */
    fun better(f: Int, level: Int): Int {
        val fa = all[f]
        if (f == SMOKE) return when (level) { 4 -> 3; 3 -> 2; else -> level }
        return listOf(level - 1, level + 1).filter { it in fa.levels.indices && fa.hr(it) < fa.hr(level) }
            .minByOrNull { fa.hr(it) } ?: level
    }

    /** The gentlest step up in risk, or the same level. */
    fun worse(f: Int, level: Int): Int {
        val fa = all[f]
        if (f == SMOKE) return when (level) { 0, 1, 2 -> 3; else -> 4 }
        return listOf(level + 1, level - 1).filter { it in fa.levels.indices && fa.hr(it) > fa.hr(level) }
            .minByOrNull { fa.hr(it) } ?: level
    }
}

/**
 * Food is asked as a checklist of what you usually eat; the diet level comes from the points:
 * vegetables, fish, whole grains, nuts and olive oil count for, processed meat, fast food, sweets and soda against.
 */
object Food {
    class Item(val id: String, val label: Txt, val points: Int)

    val items = listOf(
        Item("veg", t("Овощи и фрукты каждый день", "Vegetables and fruit every day"), 2),
        Item("fish", t("Рыба раз в неделю и чаще", "Fish once a week or more"), 1),
        Item("grain", t("Каши и цельнозерновой хлеб", "Porridge and wholegrain bread"), 1),
        Item("nuts", t("Орехи, фасоль, чечевица", "Nuts, beans, lentils"), 1),
        Item("oil", t("Оливковое масло", "Olive oil"), 1),
        Item("meat", t("Колбаса, сосиски, бекон", "Sausages, ham, bacon"), -1),
        Item("fast", t("Фастфуд раз в неделю и чаще", "Fast food once a week or more"), -2),
        Item("sweet", t("Сладкое и выпечка каждый день", "Sweets and pastries every day"), -1),
        Item("soda", t("Сладкая газировка", "Sugary soda"), -1),
    )

    fun level(picked: Set<String>): Int {
        val s = items.filter { it.id in picked }.sumOf { it.points }
        return when {
            s <= -2 -> 0
            s <= 1 -> 1
            s <= 3 -> 2
            else -> 3
        }
    }
}
