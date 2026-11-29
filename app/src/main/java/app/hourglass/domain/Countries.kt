package app.hourglass.domain

/**
 * Life expectancy at birth by sex, rounded estimates around 2023 (UN World Population Prospects,
 * WHO and national statistics). They set the baseline the model is calibrated to.
 */
class Country(val code: String, val ru: String, val en: String, val male: Double, val female: Double) {
    val name get() = if (Lang.ru) ru else en
    fun le(female: Boolean) = if (female) this.female else male
}

object Countries {
    val all = listOf(
        Country("RU", "Россия", "Russia", 68.0, 78.7),
        Country("UA", "Украина", "Ukraine", 64.0, 74.0),
        Country("BY", "Беларусь", "Belarus", 69.0, 79.0),
        Country("KZ", "Казахстан", "Kazakhstan", 70.5, 78.5),
        Country("UZ", "Узбекистан", "Uzbekistan", 71.0, 75.5),
        Country("KG", "Киргизия", "Kyrgyzstan", 68.5, 76.5),
        Country("TJ", "Таджикистан", "Tajikistan", 69.0, 74.0),
        Country("AM", "Армения", "Armenia", 71.5, 79.5),
        Country("GE", "Грузия", "Georgia", 69.5, 78.5),
        Country("AZ", "Азербайджан", "Azerbaijan", 70.5, 76.5),
        Country("MD", "Молдова", "Moldova", 66.5, 75.5),
        Country("EE", "Эстония", "Estonia", 74.5, 82.5),
        Country("LV", "Латвия", "Latvia", 70.5, 79.5),
        Country("LT", "Литва", "Lithuania", 71.5, 81.0),
        Country("PL", "Польша", "Poland", 74.5, 82.0),
        Country("CZ", "Чехия", "Czechia", 76.5, 82.5),
        Country("SK", "Словакия", "Slovakia", 74.0, 80.5),
        Country("HU", "Венгрия", "Hungary", 73.0, 79.5),
        Country("RS", "Сербия", "Serbia", 73.0, 78.5),
        Country("BG", "Болгария", "Bulgaria", 71.0, 78.5),
        Country("RO", "Румыния", "Romania", 72.0, 79.5),
        Country("DE", "Германия", "Germany", 78.5, 83.2),
        Country("AT", "Австрия", "Austria", 79.0, 84.0),
        Country("CH", "Швейцария", "Switzerland", 82.0, 85.8),
        Country("FR", "Франция", "France", 79.8, 85.7),
        Country("BE", "Бельгия", "Belgium", 79.5, 84.0),
        Country("NL", "Нидерланды", "Netherlands", 80.3, 83.4),
        Country("GB", "Великобритания", "United Kingdom", 79.0, 82.8),
        Country("IE", "Ирландия", "Ireland", 80.5, 84.0),
        Country("ES", "Испания", "Spain", 80.5, 86.0),
        Country("PT", "Португалия", "Portugal", 78.8, 84.3),
        Country("IT", "Италия", "Italy", 81.0, 85.3),
        Country("GR", "Греция", "Greece", 78.5, 83.5),
        Country("SE", "Швеция", "Sweden", 81.3, 84.8),
        Country("NO", "Норвегия", "Norway", 81.6, 84.9),
        Country("FI", "Финляндия", "Finland", 79.2, 84.4),
        Country("DK", "Дания", "Denmark", 79.8, 83.6),
        Country("IS", "Исландия", "Iceland", 81.5, 84.5),
        Country("TR", "Турция", "Türkiye", 75.0, 80.5),
        Country("IL", "Израиль", "Israel", 81.0, 85.0),
        Country("CY", "Кипр", "Cyprus", 79.5, 84.0),
        Country("AE", "ОАЭ", "UAE", 78.5, 81.0),
        Country("SA", "Саудовская Аравия", "Saudi Arabia", 76.0, 79.0),
        Country("IR", "Иран", "Iran", 72.5, 77.0),
        Country("EG", "Египет", "Egypt", 69.0, 74.0),
        Country("IN", "Индия", "India", 69.5, 72.5),
        Country("CN", "Китай", "China", 75.5, 81.0),
        Country("JP", "Япония", "Japan", 81.1, 87.1),
        Country("KR", "Южная Корея", "South Korea", 80.6, 86.4),
        Country("SG", "Сингапур", "Singapore", 81.4, 85.9),
        Country("TH", "Таиланд", "Thailand", 75.0, 83.0),
        Country("VN", "Вьетнам", "Vietnam", 70.0, 79.0),
        Country("ID", "Индонезия", "Indonesia", 69.0, 73.5),
        Country("AU", "Австралия", "Australia", 81.3, 85.3),
        Country("NZ", "Новая Зеландия", "New Zealand", 80.5, 84.0),
        Country("US", "США", "United States", 74.8, 80.2),
        Country("CA", "Канада", "Canada", 79.5, 84.0),
        Country("MX", "Мексика", "Mexico", 72.0, 78.0),
        Country("BR", "Бразилия", "Brazil", 72.6, 79.3),
        Country("AR", "Аргентина", "Argentina", 74.0, 80.5),
        Country("CL", "Чили", "Chile", 78.0, 83.0),
        Country("CO", "Колумбия", "Colombia", 74.0, 80.0),
        Country("CU", "Куба", "Cuba", 75.5, 80.5),
        Country("ZA", "ЮАР", "South Africa", 62.0, 68.0),
        Country("NG", "Нигерия", "Nigeria", 53.0, 55.0),
        Country("KE", "Кения", "Kenya", 61.0, 66.0),
    )
    private val byCode = all.associateBy { it.code }
    fun of(code: String) = byCode[code] ?: byCode.getValue("RU")

    /** Sorted by name in the current language, for the picker. */
    fun sorted() = all.sortedBy { it.name }
}
