package com.example.domain

enum class KnowledgeSource(val label: String, val badgeColorHex: Long) {
    WIKIPEDIA("Wikipedia", 0xFF1F4E9E),
    WIKTIONARY("Wiktionary", 0xFF6B3FA0),
    WIKIDATA("Wikidata", 0xFF005B82),
    WIKIVOYAGE("Wikivoyage", 0xFF0D6659),
    NASA("NASA", 0xFF1A3A8F),
    THE_MET("The Met", 0xFF8F162B),
    GBIF("GBIF Wildlife", 0xFF1E6B24),
    OPENALEX("OpenAlex", 0xFF9A4D00)
}

enum class AgeCategory(val label: String, val subtitle: String) {
    KIDS("Kids (8–12)", "Simple explanations & wonder-filled topics"),
    TEENS("Teens (13–17)", "Clear, engaging science, arts & history"),
    ADULTS("Adults (18+)", "Full breadth of encyclopedic & cultural feeds"),
    ACADEMIC("Deep Dive", "Research-heavy & philosophical concepts")
}

data class CountryOption(
    val code: String,
    val name: String,
    val searchTerm: String,
    val region: String = "Global"
)

object LearnstagramCatalog {
    val defaultCategoryIds = setOf(
        "science",
        "space",
        "technology",
        "nature",
        "history",
        "philosophy",
        "environment",
        "culture",
        "art",
        "language",
        "mathematical",
        "mysteries"
    )

    val defaultFields = listOf(
        "Physics",
        "Quantum Mechanics",
        "Water Resources",
        "Climate Science",
        "Algorithms",
        "Ancient Civilizations",
        "Paradoxes",
        "Etymology"
    )

    val suggestedInterests = listOf(
        "Eutrophication",
        "Dijkstra's algorithm",
        "Double-slit experiment",
        "Antikythera mechanism",
        "Fermi paradox",
        "Bioluminescence",
        "Neuroplasticity",
        "Himalayas",
        "CRISPR",
        "Chiaroscuro",
        "Game Theory",
        "Origami Mathematics",
        "Solar Eclipses",
        "Stoicism"
    )

    val countries = listOf(
        CountryOption("GLOBAL", "Global (No Local Bias)", "", "Global"),

        // Asia (Comprehensive including Nepal)
        CountryOption("NP", "Nepal", "Nepal", "Asia"),
        CountryOption("IN", "India", "India", "Asia"),
        CountryOption("JP", "Japan", "Japan", "Asia"),
        CountryOption("CN", "China", "China", "Asia"),
        CountryOption("KR", "South Korea", "South Korea", "Asia"),
        CountryOption("BT", "Bhutan", "Bhutan", "Asia"),
        CountryOption("BD", "Bangladesh", "Bangladesh", "Asia"),
        CountryOption("PK", "Pakistan", "Pakistan", "Asia"),
        CountryOption("LK", "Sri Lanka", "Sri Lanka", "Asia"),
        CountryOption("MV", "Maldives", "Maldives", "Asia"),
        CountryOption("AF", "Afghanistan", "Afghanistan", "Asia"),
        CountryOption("TH", "Thailand", "Thailand", "Asia"),
        CountryOption("VN", "Vietnam", "Vietnam", "Asia"),
        CountryOption("ID", "Indonesia", "Indonesia", "Asia"),
        CountryOption("MY", "Malaysia", "Malaysia", "Asia"),
        CountryOption("SG", "Singapore", "Singapore", "Asia"),
        CountryOption("PH", "Philippines", "Philippines", "Asia"),
        CountryOption("MM", "Myanmar", "Myanmar", "Asia"),
        CountryOption("KH", "Cambodia", "Cambodia", "Asia"),
        CountryOption("LA", "Laos", "Laos", "Asia"),
        CountryOption("BN", "Brunei", "Brunei", "Asia"),
        CountryOption("TL", "Timor-Leste", "Timor-Leste", "Asia"),
        CountryOption("MN", "Mongolia", "Mongolia", "Asia"),
        CountryOption("TW", "Taiwan", "Taiwan", "Asia"),
        CountryOption("KZ", "Kazakhstan", "Kazakhstan", "Asia"),
        CountryOption("UZ", "Uzbekistan", "Uzbekistan", "Asia"),
        CountryOption("KG", "Kyrgyzstan", "Kyrgyzstan", "Asia"),
        CountryOption("TJ", "Tajikistan", "Tajikistan", "Asia"),
        CountryOption("TM", "Turkmenistan", "Turkmenistan", "Asia"),
        CountryOption("IR", "Iran", "Iran", "Asia"),
        CountryOption("IQ", "Iraq", "Iraq", "Asia"),
        CountryOption("TR", "Turkey", "Turkey", "Asia"),
        CountryOption("SA", "Saudi Arabia", "Saudi Arabia", "Asia"),
        CountryOption("AE", "United Arab Emirates", "United Arab Emirates", "Asia"),
        CountryOption("QA", "Qatar", "Qatar", "Asia"),
        CountryOption("OM", "Oman", "Oman", "Asia"),
        CountryOption("KW", "Kuwait", "Kuwait", "Asia"),
        CountryOption("BH", "Bahrain", "Bahrain", "Asia"),
        CountryOption("JO", "Jordan", "Jordan", "Asia"),
        CountryOption("LB", "Lebanon", "Lebanon", "Asia"),
        CountryOption("IL", "Israel", "Israel", "Asia"),
        CountryOption("SY", "Syria", "Syria", "Asia"),
        CountryOption("YE", "Yemen", "Yemen", "Asia"),
        CountryOption("GE", "Georgia", "Georgia", "Asia"),
        CountryOption("AM", "Armenia", "Armenia", "Asia"),
        CountryOption("AZ", "Azerbaijan", "Azerbaijan", "Asia"),

        // Europe
        CountryOption("GB", "United Kingdom", "United Kingdom", "Europe"),
        CountryOption("FR", "France", "France", "Europe"),
        CountryOption("DE", "Germany", "Germany", "Europe"),
        CountryOption("IT", "Italy", "Italy", "Europe"),
        CountryOption("ES", "Spain", "Spain", "Europe"),
        CountryOption("PT", "Portugal", "Portugal", "Europe"),
        CountryOption("NL", "Netherlands", "Netherlands", "Europe"),
        CountryOption("BE", "Belgium", "Belgium", "Europe"),
        CountryOption("CH", "Switzerland", "Switzerland", "Europe"),
        CountryOption("AT", "Austria", "Austria", "Europe"),
        CountryOption("GR", "Greece", "Greece", "Europe"),
        CountryOption("IE", "Ireland", "Ireland", "Europe"),
        CountryOption("PL", "Poland", "Poland", "Europe"),
        CountryOption("SE", "Sweden", "Sweden", "Europe"),
        CountryOption("NO", "Norway", "Norway", "Europe"),
        CountryOption("DK", "Denmark", "Denmark", "Europe"),
        CountryOption("FI", "Finland", "Finland", "Europe"),
        CountryOption("IS", "Iceland", "Iceland", "Europe"),
        CountryOption("CZ", "Czechia", "Czech Republic", "Europe"),
        CountryOption("HU", "Hungary", "Hungary", "Europe"),
        CountryOption("RO", "Romania", "Romania", "Europe"),
        CountryOption("BG", "Bulgaria", "Bulgaria", "Europe"),
        CountryOption("HR", "Croatia", "Croatia", "Europe"),
        CountryOption("RS", "Serbia", "Serbia", "Europe"),
        CountryOption("SI", "Slovenia", "Slovenia", "Europe"),
        CountryOption("SK", "Slovakia", "Slovakia", "Europe"),
        CountryOption("UA", "Ukraine", "Ukraine", "Europe"),
        CountryOption("LT", "Lithuania", "Lithuania", "Europe"),
        CountryOption("LV", "Latvia", "Latvia", "Europe"),
        CountryOption("EE", "Estonia", "Estonia", "Europe"),
        CountryOption("LU", "Luxembourg", "Luxembourg", "Europe"),
        CountryOption("MT", "Malta", "Malta", "Europe"),
        CountryOption("CY", "Cyprus", "Cyprus", "Europe"),
        CountryOption("AL", "Albania", "Albania", "Europe"),
        CountryOption("BA", "Bosnia and Herzegovina", "Bosnia and Herzegovina", "Europe"),
        CountryOption("ME", "Montenegro", "Montenegro", "Europe"),
        CountryOption("MK", "North Macedonia", "North Macedonia", "Europe"),
        CountryOption("MD", "Moldova", "Moldova", "Europe"),
        CountryOption("BY", "Belarus", "Belarus", "Europe"),
        CountryOption("MC", "Monaco", "Monaco", "Europe"),
        CountryOption("AD", "Andorra", "Andorra", "Europe"),

        // Americas
        CountryOption("US", "United States", "United States", "Americas"),
        CountryOption("CA", "Canada", "Canada", "Americas"),
        CountryOption("MX", "Mexico", "Mexico", "Americas"),
        CountryOption("BR", "Brazil", "Brazil", "Americas"),
        CountryOption("AR", "Argentina", "Argentina", "Americas"),
        CountryOption("CL", "Chile", "Chile", "Americas"),
        CountryOption("CO", "Colombia", "Colombia", "Americas"),
        CountryOption("PE", "Peru", "Peru", "Americas"),
        CountryOption("EC", "Ecuador", "Ecuador", "Americas"),
        CountryOption("BO", "Bolivia", "Bolivia", "Americas"),
        CountryOption("UY", "Uruguay", "Uruguay", "Americas"),
        CountryOption("PY", "Paraguay", "Paraguay", "Americas"),
        CountryOption("VE", "Venezuela", "Venezuela", "Americas"),
        CountryOption("CR", "Costa Rica", "Costa Rica", "Americas"),
        CountryOption("PA", "Panama", "Panama", "Americas"),
        CountryOption("GT", "Guatemala", "Guatemala", "Americas"),
        CountryOption("CU", "Cuba", "Cuba", "Americas"),
        CountryOption("DO", "Dominican Republic", "Dominican Republic", "Americas"),
        CountryOption("JM", "Jamaica", "Jamaica", "Americas"),
        CountryOption("HT", "Haiti", "Haiti", "Americas"),
        CountryOption("HN", "Honduras", "Honduras", "Americas"),
        CountryOption("NI", "Nicaragua", "Nicaragua", "Americas"),
        CountryOption("SV", "El Salvador", "El Salvador", "Americas"),
        CountryOption("BZ", "Belize", "Belize", "Americas"),
        CountryOption("BS", "Bahamas", "Bahamas", "Americas"),
        CountryOption("BB", "Barbados", "Barbados", "Americas"),
        CountryOption("TT", "Trinidad and Tobago", "Trinidad and Tobago", "Americas"),
        CountryOption("GY", "Guyana", "Guyana", "Americas"),
        CountryOption("SR", "Suriname", "Suriname", "Americas"),

        // Africa & Oceania
        CountryOption("EG", "Egypt", "Egypt", "Africa"),
        CountryOption("MA", "Morocco", "Morocco", "Africa"),
        CountryOption("KE", "Kenya", "Kenya", "Africa"),
        CountryOption("ZA", "South Africa", "South Africa", "Africa"),
        CountryOption("NG", "Nigeria", "Nigeria", "Africa"),
        CountryOption("ET", "Ethiopia", "Ethiopia", "Africa"),
        CountryOption("TZ", "Tanzania", "Tanzania", "Africa"),
        CountryOption("GH", "Ghana", "Ghana", "Africa"),
        CountryOption("TN", "Tunisia", "Tunisia", "Africa"),
        CountryOption("DZ", "Algeria", "Algeria", "Africa"),
        CountryOption("SN", "Senegal", "Senegal", "Africa"),
        CountryOption("UG", "Uganda", "Uganda", "Africa"),
        CountryOption("RW", "Rwanda", "Rwanda", "Africa"),
        CountryOption("NA", "Namibia", "Namibia", "Africa"),
        CountryOption("BW", "Botswana", "Botswana", "Africa"),
        CountryOption("MG", "Madagascar", "Madagascar", "Africa"),
        CountryOption("AU", "Australia", "Australia", "Oceania"),
        CountryOption("NZ", "New Zealand", "New Zealand", "Oceania"),
        CountryOption("FJ", "Fiji", "Fiji", "Oceania"),
        CountryOption("PG", "Papua New Guinea", "Papua New Guinea", "Oceania"),
        CountryOption("WS", "Samoa", "Samoa", "Oceania")
    )
}

data class KnowledgeCard(
    val id: String,
    val title: String,
    val introDescription: String,
    val imageUrls: List<String>,
    val source: KnowledgeSource,
    val categories: List<String>,
    val reasonTag: String,
    val originalUrl: String,
    val contentType: String = "Concept",
    val taxonomyPath: String? = null,
    val wikiPageId: Int? = null,
    val wikiHost: String = "en.wikipedia.org",
    val extendedText: String? = null,
    val isLoadingDetails: Boolean = false,
    val isLiked: Boolean = false,
    val isDisliked: Boolean = false,
    val hasFetchedExtraImages: Boolean = false
)

data class UserPreferences(
    val interests: List<String>,
    val enabledCategoryIds: Set<String> = LearnstagramCatalog.defaultCategoryIds,
    val enabledFields: Set<String>,
    val enabledSources: Set<KnowledgeSource>,
    val countryCode: String,
    val ageCategory: AgeCategory,
    val darkModeOverride: Boolean?,
    val serendipityMode: Boolean,
    val hasSeenWelcome: Boolean = false
)

data class DailyInsightPoint(
    val label: String,
    val minutesSpent: Float,
    val cardsViewed: Int
)
