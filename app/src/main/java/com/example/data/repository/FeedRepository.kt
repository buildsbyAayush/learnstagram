package com.example.data.repository

import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import com.example.data.local.CategoryWeightEntity
import com.example.data.local.LearnstagramDao
import com.example.data.local.DailyUsageEntity
import com.example.data.local.SeenPageEntity
import com.example.data.local.UserPreferencesEntity
import com.example.data.remote.KnowledgeApiClient
import com.example.data.taxonomy.TaxonomyCategory
import com.example.data.taxonomy.TaxonomyRepository
import com.example.domain.AgeCategory
import com.example.domain.LearnstagramCatalog
import com.example.domain.KnowledgeCard
import com.example.domain.KnowledgeSource
import com.example.domain.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FeedRepository(
    private val dao: LearnstagramDao,
    private val api: KnowledgeApiClient,
    private val taxonomy: TaxonomyRepository,
    private val imageLoader: ImageLoader
) {
    private val likedTitleNouns = mutableListOf<String>()
    private val stopWords = setOf(
        "the", "and", "for", "with", "from", "that", "this", "into", "about",
        "history", "list", "overview", "introduction", "study", "analysis",
        "using", "between", "under", "over", "after", "before", "great"
    )

    val primaryCategories: List<TaxonomyCategory>
        get() = taxonomy.primaryCategories

    val specializedCategories: List<TaxonomyCategory>
        get() = taxonomy.specializedCategories

    val allCategories: List<TaxonomyCategory>
        get() = taxonomy.allCategories

    val preferencesFlow: Flow<UserPreferences> = dao.observePreferences().map { entity ->
        (entity ?: UserPreferencesEntity()).toDomain()
    }

    val dailyUsageFlow: Flow<List<DailyUsageEntity>> = dao.observeRecentDailyUsage(30)

    suspend fun ensureDefaultsInitialized() {
        if (dao.getPreferencesOnce() == null) {
            dao.upsertPreferences(UserPreferencesEntity())
        }
    }

    suspend fun getPreferences(): UserPreferences {
        return (dao.getPreferencesOnce() ?: UserPreferencesEntity()).toDomain()
    }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        val current = getPreferences()
        val updated = transform(current)
        dao.upsertPreferences(updated.toEntity())
    }

    /**
     * Fast single-hop batch across Wikipedia, Wiktionary, Wikivoyage, and NASA.
     * Resolves specific engaging topics (processes, algorithms, paradoxes, experiments,
     * definitions, artifacts) inside selected categories/fields rather than bare overview articles.
     */
    suspend fun loadFastBatch(existingIds: Set<String>): List<KnowledgeCard> = withContext(Dispatchers.IO) {
        val prefs = getPreferences()
        val seenIds = dao.getAllSeenPageIds().toSet() + existingIds
        val seenTitlesLower = dao.getAllSeenTitles().map { it.lowercase() }.toSet()
        val allWeights = dao.getAllCategoryWeights().associate { it.category to it.score }
        val topCategories = dao.getTopCategories(3).map { it.category }

        val wikiHost = if (prefs.ageCategory == AgeCategory.KIDS) "simple.wikipedia.org" else "en.wikipedia.org"
        val enabledSources = prefs.enabledSources.ifEmpty { KnowledgeSource.entries.toSet() }
        val activeCategoryIds = prefs.enabledCategoryIds.ifEmpty { LearnstagramCatalog.defaultCategoryIds }
        val selectedCountry = LearnstagramCatalog.countries.firstOrNull { it.code == prefs.countryCode }
        val countrySearchTerm = selectedCountry?.searchTerm.orEmpty()

        val candidates = coroutineScope {
            val jobs = mutableListOf<kotlinx.coroutines.Deferred<List<KnowledgeCard>>>()

            if (prefs.serendipityMode) {
                jobs += async {
                    api.fetchWikiRandom(host = wikiHost, limit = 14, reasonTag = "Serendipity Mode")
                }
                if (KnowledgeSource.WIKTIONARY in enabledSources) {
                    val wordEntry = taxonomy.pickWordBankEntry(emptySet(), seenTitlesLower)
                    val catName = taxonomy.getCategoryById(wordEntry.categoryId)?.name ?: "Vocabulary"
                    jobs += async {
                        listOfNotNull(
                            api.fetchWiktionaryWordCard(
                                word = wordEntry.word,
                                imageHint = wordEntry.imageHint,
                                categoryName = catName,
                                fieldName = wordEntry.field,
                                reasonTag = "Word & Etymology"
                            )
                        )
                    }
                }
                if (KnowledgeSource.WIKIVOYAGE in enabledSources) {
                    jobs += async {
                        api.fetchWikiRandom(
                            host = "en.wikivoyage.org",
                            limit = 6,
                            reasonTag = "Serendipity • Places",
                            sourceOverride = KnowledgeSource.WIKIVOYAGE
                        )
                    }
                }
                if (KnowledgeSource.NASA in enabledSources) {
                    jobs += async {
                        api.fetchNasaCards(
                            query = listOf("supernova", "saturn", "comet", "apollo", "black hole", "galaxy").random(),
                            limit = 2,
                            page = (1..8).random(),
                            reasonTag = "Serendipity • Space"
                        )
                    }
                }
            } else {
                val targetContentTypes = listOf("process", "algorithm", "experiment", "paradox", "discovery", "artifact", "historical_event")
                    .shuffled()
                    .take(2)

                val planA = taxonomy.pickDiscoveryPlan(
                    enabledCategoryIds = activeCategoryIds,
                    enabledFields = prefs.enabledFields,
                    userInterests = prefs.interests,
                    excludeTitles = seenTitlesLower,
                    preferredContentTypeId = targetContentTypes[0]
                )
                val planB = taxonomy.pickDiscoveryPlan(
                    enabledCategoryIds = activeCategoryIds,
                    enabledFields = prefs.enabledFields,
                    userInterests = prefs.interests,
                    excludeTitles = seenTitlesLower,
                    preferredContentTypeId = targetContentTypes[1]
                )

                if (KnowledgeSource.WIKIPEDIA in enabledSources) {
                    // 1. Curated specific engaging topics inside selected categories/fields (e.g., Eutrophication, Dijkstra's algorithm)
                    val seedCandidates = taxonomy.document.seedTopics
                        .filter { seed ->
                            seed.categoryIds.any { it in activeCategoryIds } &&
                                (prefs.enabledFields.isEmpty() || seed.field in prefs.enabledFields) &&
                                seed.title.lowercase() !in seenTitlesLower
                        }
                        .ifEmpty {
                            taxonomy.document.seedTopics.filter {
                                it.categoryIds.any { c -> c in activeCategoryIds } &&
                                    it.title.lowercase() !in seenTitlesLower
                            }
                        }
                        .shuffled()
                        .take(3)

                    if (seedCandidates.isNotEmpty()) {
                        val typesByTitle = seedCandidates.associate {
                            it.title.lowercase() to taxonomy.contentTypeLabelFor(it.contentType)
                        }
                        val pathsByTitle = seedCandidates.associate { seed ->
                            val catName = taxonomy.getCategoryById(
                                seed.categoryIds.firstOrNull { it in activeCategoryIds } ?: seed.categoryIds.first()
                            )?.name ?: "Discovery"
                            seed.title.lowercase() to "$catName › ${seed.field}"
                        }
                        jobs += async {
                            api.fetchWikiExactTopics(
                                titles = seedCandidates.map { it.title },
                                host = wikiHost,
                                reasonTag = "Deep Topic: ${seedCandidates.first().field}",
                                contentTypeByTitle = typesByTitle,
                                taxonomyPathByTitle = pathsByTitle
                            )
                        }
                    }

                    // 2. CategoryMembers traversal inside a chosen field (never returns bare category overview)
                    jobs += async {
                        api.fetchWikiCategoryMembers(
                            category = planA.fieldName,
                            host = wikiHost,
                            limit = 8,
                            reasonTag = "${planA.fieldName} • ${planA.contentTypeLabel}",
                            contentTypeOverride = planA.contentTypeLabel,
                            taxonomyPath = "${planA.categoryName} › ${planA.fieldName}",
                            forbiddenTitles = planA.forbiddenOverviewTitles
                        )
                    }

                    // 3. Content-type angled subtopic search inside a specific field (never bare category/field search)
                    jobs += async {
                        api.fetchWikiSearch(
                            query = planB.subtopicSearchQuery,
                            host = wikiHost,
                            limit = 8,
                            offset = (0..25).random(),
                            reasonTag = "${planB.fieldName} • ${planB.contentTypeLabel}",
                            contentTypeOverride = planB.contentTypeLabel,
                            taxonomyPath = "${planB.categoryName} › ${planB.fieldName}",
                            forbiddenTitles = planB.forbiddenOverviewTitles
                        )
                    }

                    // 4. User custom interests (filtered away from generic overviews if possible)
                    if (prefs.interests.isNotEmpty()) {
                        val interest = prefs.interests.random()
                        val modifier = listOf("process", "mechanism", "history", "example", "discovery").random()
                        jobs += async {
                            api.fetchWikiSearch(
                                query = "\"$interest\" $modifier",
                                host = wikiHost,
                                limit = 5,
                                offset = (0..20).random(),
                                reasonTag = "Interest: $interest",
                                forbiddenTitles = setOf("outline of ${interest.lowercase()}")
                            )
                        }
                    }

                    // 5. Liked reinforcement
                    val likedNoun = likedTitleNouns.randomOrNull()
                    if (likedNoun != null) {
                        jobs += async {
                            api.fetchWikiSearch(
                                query = likedNoun,
                                host = wikiHost,
                                limit = 5,
                                offset = (0..20).random(),
                                reasonTag = "Inspired by $likedNoun"
                            )
                        }
                    } else if (topCategories.isNotEmpty()) {
                        val cat = topCategories.random()
                        jobs += async {
                            api.fetchWikiCategoryMembers(
                                category = cat,
                                host = wikiHost,
                                limit = 6,
                                reasonTag = "Because you liked $cat"
                            )
                        }
                    }

                    // 6. Infinite serendipity spark
                    jobs += async {
                        api.fetchWikiRandom(
                            host = wikiHost,
                            limit = 10,
                            reasonTag = "Open Discovery"
                        )
                    }
                }

                // 7. Wiktionary Word & Definition / Etymology card
                if (KnowledgeSource.WIKTIONARY in enabledSources) {
                    val wordEntry = taxonomy.pickWordBankEntry(activeCategoryIds, seenTitlesLower)
                    val catName = taxonomy.getCategoryById(wordEntry.categoryId)?.name ?: "Vocabulary"
                    jobs += async {
                        listOfNotNull(
                            api.fetchWiktionaryWordCard(
                                word = wordEntry.word,
                                imageHint = wordEntry.imageHint,
                                categoryName = catName,
                                fieldName = wordEntry.field,
                                reasonTag = "Word • ${wordEntry.field}"
                            )
                        )
                    }
                }

                // 8. Regional / Country or Places knowledge
                if (countrySearchTerm.isNotBlank()) {
                    val angle = listOf("landmark", "heritage", "festival", "architecture", "history", "river", "cuisine").random()
                    jobs += async {
                        api.fetchWikiSearch(
                            query = "$countrySearchTerm $angle",
                            host = wikiHost,
                            limit = 5,
                            offset = (0..20).random(),
                            reasonTag = "Local: $countrySearchTerm",
                            forbiddenTitles = setOf(countrySearchTerm.lowercase())
                        )
                    }
                } else if (KnowledgeSource.WIKIVOYAGE in enabledSources) {
                    val placeAngle = listOf("National park", "Ancient city", "Archipelago", "Mountain pass", "Heritage site").random()
                    jobs += async {
                        api.fetchWikiSearch(
                            query = placeAngle,
                            host = "en.wikivoyage.org",
                            limit = 4,
                            offset = (0..20).random(),
                            reasonTag = "World Places",
                            sourceOverride = KnowledgeSource.WIKIVOYAGE,
                            contentTypeOverride = "Place & Landmark"
                        )
                    }
                }

                // 9. NASA Space & Mission cards
                if (KnowledgeSource.NASA in enabledSources) {
                    val nasaQuery = listOf(
                        "nebula", "supernova", "exoplanet", "james webb",
                        "saturn rings", "mars rover", "solar flare", "aurora"
                    ).random()
                    jobs += async {
                        api.fetchNasaCards(
                            query = nasaQuery,
                            limit = 2,
                            page = (1..8).random(),
                            reasonTag = "NASA Open API"
                        )
                    }
                }
            }

            jobs.awaitAll().flatten()
        }

        var filtered = candidates
            .distinctBy { it.id }
            .filter { card ->
                card.id !in seenIds &&
                    card.imageUrls.isNotEmpty() &&
                    card.introDescription.length >= 180 &&
                    averageCategoryWeight(card.categories, allWeights) >= -3
            }

        if (filtered.size < 4) {
            val randomWave = api.fetchWikiRandom(
                host = wikiHost,
                limit = 18,
                reasonTag = if (prefs.serendipityMode) "Serendipity" else "Open Discovery"
            ).filter { it.id !in existingIds && it.imageUrls.isNotEmpty() && it.introDescription.isNotBlank() }
            filtered = (filtered + randomWave).distinctBy { it.id }
        }

        diversifyFeedOrder(filtered).take(9)
    }

    /**
     * Background multi-hop specialized enrichment (The Met, GBIF, Wikidata, OpenAlex, Wiktionary)
     * bounded by a strict timeout so scrolling remains fast.
     */
    suspend fun loadEnrichmentBatch(existingIds: Set<String>): List<KnowledgeCard> = withContext(Dispatchers.IO) {
        withTimeoutOrNull(4_200L) {
            val prefs = getPreferences()
            val seenIds = dao.getAllSeenPageIds().toSet() + existingIds
            val enabledSources = prefs.enabledSources.ifEmpty { KnowledgeSource.entries.toSet() }
            val activeCategoryIds = prefs.enabledCategoryIds.ifEmpty { LearnstagramCatalog.defaultCategoryIds }
            val selectedCountry = LearnstagramCatalog.countries.firstOrNull { it.code == prefs.countryCode }
            val countrySearchTerm = selectedCountry?.searchTerm.orEmpty()

            val plan = taxonomy.pickDiscoveryPlan(
                enabledCategoryIds = activeCategoryIds,
                enabledFields = prefs.enabledFields,
                userInterests = prefs.interests
            )

            val available = listOfNotNull(
                KnowledgeSource.THE_MET.takeIf { it in enabledSources },
                KnowledgeSource.GBIF.takeIf { it in enabledSources },
                KnowledgeSource.WIKIDATA.takeIf { it in enabledSources },
                KnowledgeSource.OPENALEX.takeIf {
                    it in enabledSources && (prefs.ageCategory == AgeCategory.ADULTS || prefs.ageCategory == AgeCategory.ACADEMIC || "science" in activeCategoryIds)
                }
            ).shuffled().take(2)

            val cards = coroutineScope {
                available.map { src ->
                    async {
                        when (src) {
                            KnowledgeSource.THE_MET -> {
                                val artQuery = countrySearchTerm.ifBlank {
                                    listOf("astrolabe", "bronze vessel", "calligraphy", "ceramic vase", "mosaic", "silk tapestry", "samurai armor").random()
                                }
                                api.fetchMetCards(query = artQuery, limit = 1, reasonTag = "The Met Open Access")
                            }
                            KnowledgeSource.GBIF -> {
                                val bioQuery = listOf("octopus", "nudibranch", "orchid", "snow leopard", "kingfisher", "atlas moth", "narwhal", "mantis").random()
                                api.fetchGbifCards(
                                    query = bioQuery,
                                    countryCode = prefs.countryCode,
                                    limit = 1,
                                    offset = (0..200).random(),
                                    reasonTag = if (prefs.countryCode != "GLOBAL") "Wildlife in ${prefs.countryCode}" else "GBIF Biodiversity"
                                )
                            }
                            KnowledgeSource.WIKIDATA -> {
                                val entityQuery = plan.exactTitleSeed ?: plan.fieldName
                                api.fetchWikidataEntities(query = entityQuery, reasonTag = "Wikidata • ${plan.fieldName}")
                            }
                            KnowledgeSource.OPENALEX -> {
                                api.fetchOpenAlexCards(
                                    query = plan.fieldName,
                                    limit = 1,
                                    page = (1..6).random(),
                                    reasonTag = "Research • ${plan.fieldName}"
                                )
                            }
                            else -> emptyList()
                        }
                    }
                }.awaitAll().flatten()
            }

            cards.distinctBy { it.id }.filter { it.id !in seenIds && it.imageUrls.isNotEmpty() && it.introDescription.isNotBlank() }
        }.orEmpty()
    }

    /**
     * Interleaves cards so consecutive items rotate across different content types
     * (Process, Algorithm, Word & Definition, Paradox, Experiment, Space, Species, etc.)
     * and different sources.
     */
    private fun diversifyFeedOrder(cards: List<KnowledgeCard>): List<KnowledgeCard> {
        if (cards.size <= 2) return cards
        val pool = cards.shuffled().toMutableList()
        val result = mutableListOf<KnowledgeCard>()

        // Prefer starting with a non-random affinity or specialized content type
        val firstIdx = pool.indexOfFirst {
            it.contentType != "Concept" || (it.reasonTag != "Open Discovery" && it.reasonTag != "Serendipity Mode")
        }.let { if (it >= 0) it else 0 }
        result += pool.removeAt(firstIdx)

        while (pool.isNotEmpty()) {
            val prev = result.last()
            val bestIdx = pool.indexOfFirst {
                it.contentType != prev.contentType && it.source != prev.source
            }.takeIf { it >= 0 }
                ?: pool.indexOfFirst { it.contentType != prev.contentType }.takeIf { it >= 0 }
                ?: pool.indexOfFirst { it.source != prev.source }.takeIf { it >= 0 }
                ?: 0
            result += pool.removeAt(bestIdx)
        }
        return result
    }

    suspend fun fetchSecondaryImage(card: KnowledgeCard): String? {
        val pageId = card.wikiPageId ?: return null
        return api.fetchSecondaryWikiImage(pageId, card.wikiHost)
    }

    suspend fun fetchFullDetails(card: KnowledgeCard): String {
        if (!card.extendedText.isNullOrBlank()) return card.extendedText
        val pageId = card.wikiPageId
        if (pageId != null) {
            val full = api.fetchFullWikiExtract(pageId, card.wikiHost)
            if (!full.isNullOrBlank()) return full
        }
        return card.introDescription
    }

    suspend fun findNearestCardForWord(word: String, ageCategory: AgeCategory): KnowledgeCard? {
        val host = if (ageCategory == AgeCategory.KIDS) "simple.wikipedia.org" else "en.wikipedia.org"
        return api.findNearestCardForWord(word, host)
    }

    suspend fun recordLike(card: KnowledgeCard) {
        card.categories.forEach { cat ->
            val current = dao.getCategoryWeight(cat)?.score ?: 0
            dao.upsertCategoryWeight(CategoryWeightEntity(cat, (current + 2).coerceAtMost(50)))
        }
        card.title.split(Regex("\\s+"))
            .map { it.replace(Regex("[^\\p{L}\\p{N}-]"), "") }
            .filter { it.length >= 4 && it.lowercase() !in stopWords }
            .take(2)
            .forEach { noun ->
                if (likedTitleNouns.size > 20) likedTitleNouns.removeAt(0)
                likedTitleNouns.add(noun)
            }
    }

    suspend fun recordDislike(card: KnowledgeCard) {
        card.categories.forEach { cat ->
            val current = dao.getCategoryWeight(cat)?.score ?: 0
            dao.upsertCategoryWeight(CategoryWeightEntity(cat, (current - 2).coerceAtLeast(-20)))
        }
    }

    suspend fun markCardSeen(card: KnowledgeCard) {
        val alreadySeen = dao.isPageSeen(card.id)
        dao.insertSeenPage(
            SeenPageEntity(
                pageId = card.id,
                title = card.title,
                source = card.source.name
            )
        )
        if (!alreadySeen) {
            val today = todayKey()
            val current = dao.getDailyUsage(today) ?: DailyUsageEntity(today)
            dao.upsertDailyUsage(current.copy(cardsViewed = current.cardsViewed + 1))
        }
    }

    suspend fun addTimeSpentSeconds(deltaSeconds: Long) {
        if (deltaSeconds <= 0) return
        val today = todayKey()
        val current = dao.getDailyUsage(today) ?: DailyUsageEntity(today)
        dao.upsertDailyUsage(current.copy(secondsSpent = current.secondsSpent + deltaSeconds))
    }

    @OptIn(ExperimentalCoilApi::class)
    fun purgeImageCacheForUrls(urls: List<String>) {
        urls.forEach { url ->
            imageLoader.memoryCache?.remove(coil3.memory.MemoryCache.Key(url))
            imageLoader.diskCache?.remove(url)
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearAllImageCache() {
        imageLoader.memoryCache?.clear()
        imageLoader.diskCache?.clear()
    }

    private fun averageCategoryWeight(categories: List<String>, weights: Map<String, Int>): Double {
        if (categories.isEmpty()) return 0.0
        val sum = categories.sumOf { weights[it] ?: 0 }
        return sum.toDouble() / categories.size.toDouble()
    }

    private fun todayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun UserPreferencesEntity.toDomain(): UserPreferences {
        val interests = interestsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val categoryIds = enabledCategoryIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
            .ifEmpty { LearnstagramCatalog.defaultCategoryIds }
        val fields = enabledFieldsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val sources = enabledSourcesCsv.split(",")
            .mapNotNull { name -> KnowledgeSource.entries.firstOrNull { it.name == name.trim() } }
            .toSet()
            .ifEmpty { KnowledgeSource.entries.toSet() }
        val age = AgeCategory.entries.firstOrNull { it.name == ageCategory } ?: AgeCategory.ADULTS
        return UserPreferences(
            interests = interests,
            enabledCategoryIds = categoryIds,
            enabledFields = fields,
            enabledSources = sources,
            countryCode = countryCode,
            ageCategory = age,
            darkModeOverride = darkModeOverride,
            serendipityMode = serendipityMode,
            hasSeenWelcome = hasSeenWelcome
        )
    }

    private fun UserPreferences.toEntity(): UserPreferencesEntity {
        return UserPreferencesEntity(
            id = 1,
            interestsCsv = interests.joinToString(","),
            enabledCategoryIdsCsv = enabledCategoryIds.joinToString(","),
            enabledFieldsCsv = enabledFields.joinToString(","),
            enabledSourcesCsv = enabledSources.joinToString(",") { it.name },
            countryCode = countryCode,
            ageCategory = ageCategory.name,
            darkModeOverride = darkModeOverride,
            serendipityMode = serendipityMode,
            hasSeenWelcome = hasSeenWelcome
        )
    }
}
