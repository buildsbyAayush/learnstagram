package com.example.data.remote

import com.example.domain.KnowledgeCard
import com.example.domain.KnowledgeSource
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder

class KnowledgeApiClient {

    val httpClient: HttpClient = HttpClient(Android) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    coerceInputValues = true
                }
            )
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 6_500
            connectTimeoutMillis = 4_500
            socketTimeoutMillis = 6_500
        }
        defaultRequest {
            header(
                "User-Agent",
                "LearnstagramApp/1.0 (https://learnstagram.app; contact@learnstagram.app)"
            )
        }
    }

    // --- WIKIPEDIA / WIKIVOYAGE (FAST SINGLE-HOP CALLS) ---

    suspend fun fetchWikiExactTopics(
        titles: List<String>,
        host: String = "en.wikipedia.org",
        reasonTag: String,
        contentTypeByTitle: Map<String, String> = emptyMap(),
        taxonomyPathByTitle: Map<String, String> = emptyMap()
    ): List<KnowledgeCard> = runCatching {
        if (titles.isEmpty()) return emptyList()
        val response: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("titles", titles.take(6).joinToString("|"))
            parameter("redirects", "1")
            parameter("prop", "extracts|pageimages|categories|info")
            parameter("exintro", "1")
            parameter("exchars", "2200")
            parameter("explaintext", "1")
            parameter("exsectionformat", "plain")
            parameter("pithumbsize", "800")
            parameter("clshow", "!hidden")
            parameter("cllimit", "5")
            parameter("inprop", "url")
        }.body()
        mapWikiPages(
            response = response,
            host = host,
            reasonTag = reasonTag,
            contentTypeByTitle = contentTypeByTitle,
            taxonomyPathByTitle = taxonomyPathByTitle
        )
    }.getOrDefault(emptyList())

    suspend fun fetchWikiCategoryMembers(
        category: String,
        host: String = "en.wikipedia.org",
        limit: Int = 10,
        reasonTag: String,
        contentTypeOverride: String? = null,
        taxonomyPath: String? = null,
        forbiddenTitles: Set<String> = emptySet()
    ): List<KnowledgeCard> = runCatching {
        val cleanCat = if (category.startsWith("Category:")) category else "Category:$category"
        val response: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("generator", "categorymembers")
            parameter("gcmtitle", cleanCat)
            parameter("gcmnamespace", "0")
            parameter("gcmlimit", limit)
            parameter("gcmsort", listOf("timestamp", "sortkey").random())
            parameter("gcmdir", listOf("asc", "desc").random())
            parameter("prop", "extracts|pageimages|categories|info")
            parameter("exintro", "1")
            parameter("exchars", "2200")
            parameter("explaintext", "1")
            parameter("exsectionformat", "plain")
            parameter("pithumbsize", "800")
            parameter("clshow", "!hidden")
            parameter("cllimit", "5")
            parameter("inprop", "url")
        }.body()
        mapWikiPages(
            response = response,
            host = host,
            reasonTag = reasonTag,
            contentTypeOverride = contentTypeOverride,
            taxonomyPathOverride = taxonomyPath,
            forbiddenTitles = forbiddenTitles
        )
    }.getOrDefault(emptyList())

    suspend fun fetchWikiSearch(
        query: String,
        host: String = "en.wikipedia.org",
        limit: Int = 8,
        offset: Int = 0,
        reasonTag: String,
        sourceOverride: KnowledgeSource? = null,
        contentTypeOverride: String? = null,
        taxonomyPath: String? = null,
        forbiddenTitles: Set<String> = emptySet()
    ): List<KnowledgeCard> = runCatching {
        val response: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("generator", "search")
            parameter("gsrsearch", query)
            parameter("gsrnamespace", "0")
            parameter("gsrlimit", limit)
            if (offset > 0) parameter("gsroffset", offset)
            parameter("prop", "extracts|pageimages|categories|info")
            parameter("exintro", "1")
            parameter("exchars", "2200")
            parameter("explaintext", "1")
            parameter("exsectionformat", "plain")
            parameter("pithumbsize", "800")
            parameter("clshow", "!hidden")
            parameter("cllimit", "5")
            parameter("inprop", "url")
        }.body()
        mapWikiPages(
            response = response,
            host = host,
            reasonTag = reasonTag,
            sourceOverride = sourceOverride,
            contentTypeOverride = contentTypeOverride,
            taxonomyPathOverride = taxonomyPath,
            forbiddenTitles = forbiddenTitles
        )
    }.getOrDefault(emptyList())

    suspend fun fetchWikiRandom(
        host: String = "en.wikipedia.org",
        limit: Int = 14,
        reasonTag: String = "Random Discovery",
        sourceOverride: KnowledgeSource? = null
    ): List<KnowledgeCard> = runCatching {
        val response: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("generator", "random")
            parameter("grnnamespace", "0")
            parameter("grnlimit", limit)
            parameter("prop", "extracts|pageimages|categories|info")
            parameter("exintro", "1")
            parameter("exchars", "2200")
            parameter("explaintext", "1")
            parameter("exsectionformat", "plain")
            parameter("pithumbsize", "800")
            parameter("clshow", "!hidden")
            parameter("cllimit", "5")
            parameter("inprop", "url")
        }.body()
        mapWikiPages(response, host, reasonTag, sourceOverride)
    }.getOrDefault(emptyList())

    // --- WIKTIONARY (WORD DEFINITIONS, ETYMOLOGY & EXAMPLES) ---

    suspend fun fetchWiktionaryWordCard(
        word: String,
        imageHint: String,
        categoryName: String,
        fieldName: String,
        reasonTag: String
    ): KnowledgeCard? = runCatching {
        val cleanWord = word.trim().lowercase()
        val encoded = URLEncoder.encode(cleanWord, "UTF-8").replace("+", "%20")

        coroutineScope {
            val defDeferred = async {
                runCatching {
                    httpClient.get("https://en.wiktionary.org/api/rest_v1/page/definition/$encoded")
                        .body<Map<String, List<WiktionaryPartOfSpeechDto>>>()
                }.getOrNull()
            }
            val wikiContextDeferred = async {
                runCatching {
                    val resp: WikiApiResponse = httpClient.get("https://en.wikipedia.org/w/api.php") {
                        parameter("action", "query")
                        parameter("format", "json")
                        parameter("titles", cleanWord)
                        parameter("redirects", "1")
                        parameter("prop", "extracts|pageimages")
                        parameter("exintro", "1")
                        parameter("exchars", "1200")
                        parameter("explaintext", "1")
                        parameter("exsectionformat", "plain")
                        parameter("pithumbsize", "800")
                    }.body()
                    resp.query?.pages?.values?.firstOrNull()
                }.getOrNull()
            }
            val etymologyDeferred = async {
                runCatching {
                    val resp: WikiApiResponse = httpClient.get("https://en.wiktionary.org/w/api.php") {
                        parameter("action", "query")
                        parameter("format", "json")
                        parameter("titles", cleanWord)
                        parameter("prop", "extracts")
                        parameter("explaintext", "1")
                        parameter("exchars", "1000")
                    }.body()
                    resp.query?.pages?.values?.firstOrNull()?.extract
                }.getOrNull()
            }

            val defMap = defDeferred.await() ?: return@coroutineScope null
            val englishEntries = defMap["en"].orEmpty()
            if (englishEntries.isEmpty()) return@coroutineScope null

            val wikiPage = wikiContextDeferred.await()
            val rawWiktExtract = etymologyDeferred.await().orEmpty()

            val imageUrl = (wikiPage?.thumbnail?.source ?: wikiPage?.original?.source)
                ?.replace("http://", "https://")
                ?.takeIf { it.isNotBlank() && !it.endsWith(".svg", ignoreCase = true) }
                ?: searchCommonsImage(imageHint)
                ?: searchCommonsImage(cleanWord)
                ?: return@coroutineScope null

            val defLines = mutableListOf<String>()
            val exampleLines = mutableListOf<String>()
            englishEntries.take(2).forEach { pos ->
                val part = pos.partOfSpeech.ifBlank { "Term" }
                pos.definitions.take(2).forEachIndexed { idx, defDto ->
                    val plainDef = stripHtml(defDto.definition)
                    if (plainDef.isNotBlank()) {
                        val prefix = if (idx == 0) "$part:" else "Also ($part):"
                        defLines += "$prefix $plainDef"
                    }
                    defDto.examples.take(1).forEach { ex ->
                        val cleanEx = stripHtml(ex)
                        if (cleanEx.length > 15) exampleLines += "\"$cleanEx\""
                    }
                }
            }
            if (defLines.isEmpty()) return@coroutineScope null

            val etymologySentence = extractEtymologySnippet(rawWiktExtract)
            val wikiContext = wikiPage?.extract?.let { cleanWikiProse(it) }
                ?.takeIf { it.length >= 120 && !isDisambiguation(it) }
                ?.let { shortenToParagraphSentences(it, maxSentences = 5, maxChars = 750) }

            val combined = buildString {
                append(defLines.joinToString(" "))
                if (!etymologySentence.isNullOrBlank()) {
                    append("\n\nOrigin & Etymology: ")
                    append(etymologySentence)
                }
                if (exampleLines.isNotEmpty()) {
                    append("\n\nUsage Example: ")
                    append(exampleLines.first())
                }
                if (!wikiContext.isNullOrBlank()) {
                    append("\n\nIn Context: ")
                    append(wikiContext)
                }
            }

            if (combined.length < 180) return@coroutineScope null

            val displayTitle = cleanWord.replaceFirstChar { it.uppercase() }
            KnowledgeCard(
                id = "wiktionary:$cleanWord",
                title = displayTitle,
                introDescription = shortenToParagraphSentences(combined, maxSentences = 13, maxChars = 1900),
                imageUrls = listOf(imageUrl),
                source = KnowledgeSource.WIKTIONARY,
                categories = listOf(categoryName, fieldName, "Vocabulary & Etymology").distinct(),
                reasonTag = reasonTag,
                originalUrl = "https://en.wiktionary.org/wiki/$encoded",
                contentType = "Word & Definition",
                taxonomyPath = "$categoryName › $fieldName",
                extendedText = combined
            )
        }
    }.getOrNull()

    private suspend fun fetchTopicOverviewByTitle(
        title: String,
        host: String = "en.wikipedia.org"
    ): String? = runCatching {
        val response: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("titles", title)
            parameter("redirects", "1")
            parameter("prop", "extracts")
            parameter("exintro", "1")
            parameter("exchars", "2000")
            parameter("explaintext", "1")
            parameter("exsectionformat", "plain")
        }.body()
        val raw = response.query?.pages?.values?.firstOrNull()?.extract?.trim() ?: return null
        val cleaned = cleanWikiProse(raw)
        if (cleaned.length >= 220 && !isDisambiguation(cleaned)) {
            shortenToParagraphSentences(cleaned, maxSentences = 14, maxChars = 2000)
        } else null
    }.getOrNull()

    private suspend fun fetchTopicOverviewBySearch(
        query: String,
        host: String = "en.wikipedia.org"
    ): String? = runCatching {
        val response: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("generator", "search")
            parameter("gsrsearch", query)
            parameter("gsrnamespace", "0")
            parameter("gsrlimit", "2")
            parameter("prop", "extracts")
            parameter("exintro", "1")
            parameter("exchars", "1800")
            parameter("explaintext", "1")
            parameter("exsectionformat", "plain")
        }.body()
        response.query?.pages?.values
            ?.mapNotNull { it.extract?.trim() }
            ?.map { cleanWikiProse(it) }
            ?.firstOrNull { it.length >= 220 && !isDisambiguation(it) }
            ?.let { shortenToParagraphSentences(it, maxSentences = 12, maxChars = 1900) }
    }.getOrNull()

    /**
     * Lightweight secondary query to resolve a 2nd crisp non-SVG photo for the horizontal card pager.
     */
    suspend fun fetchSecondaryWikiImage(pageId: Int, host: String = "en.wikipedia.org"): String? = runCatching {
        val imagesResp: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("pageids", pageId)
            parameter("prop", "images")
            parameter("imlimit", "6")
        }.body()

        val imageTitle = imagesResp.query?.pages?.values?.firstOrNull()?.images
            ?.map { it.title }
            ?.firstOrNull { title ->
                val lower = title.lowercase()
                (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")) &&
                    !lower.contains("commons-logo") &&
                    !lower.contains("flag_of") &&
                    !lower.contains("icon") &&
                    !lower.contains("ambox")
            } ?: return null

        val infoResp: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("titles", imageTitle)
            parameter("prop", "imageinfo")
            parameter("iiprop", "url|mime")
            parameter("iiurlwidth", "800")
        }.body()

        val info = infoResp.query?.pages?.values?.firstOrNull()?.imageinfo?.firstOrNull()
        val url = info?.thumburl ?: info?.url
        if (url != null && !url.endsWith(".svg", ignoreCase = true)) {
            url.replace("http://", "https://")
        } else null
    }.getOrNull()

    /**
     * Lazy full-text fetch ONLY invoked when the user taps "Read more".
     * Formats section headings cleanly without raw `==` signs.
     */
    suspend fun fetchFullWikiExtract(pageId: Int, host: String = "en.wikipedia.org"): String? = runCatching {
        val response: WikiApiResponse = httpClient.get("https://$host/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("pageids", pageId)
            parameter("prop", "extracts")
            parameter("explaintext", "1")
            parameter("exchars", "7000")
        }.body()
        val raw = response.query?.pages?.values?.firstOrNull()?.extract?.trim() ?: return null
        formatReadMoreArticle(raw)
    }.getOrNull()

    // --- WIKIDATA + WIKIMEDIA COMMONS ---

    suspend fun fetchWikidataEntities(query: String, reasonTag: String): List<KnowledgeCard> = runCatching {
        val searchResp: WikidataSearchResponse = httpClient.get("https://www.wikidata.org/w/api.php") {
            parameter("action", "wbsearchentities")
            parameter("format", "json")
            parameter("language", "en")
            parameter("type", "item")
            parameter("limit", "3")
            parameter("search", query)
        }.body()

        val ids = searchResp.search.map { it.id }.filter { it.isNotBlank() }
        if (ids.isEmpty()) return emptyList()

        val entityResp: WikidataEntityResponse = httpClient.get("https://www.wikidata.org/w/api.php") {
            parameter("action", "wbgetentities")
            parameter("format", "json")
            parameter("ids", ids.joinToString("|"))
            parameter("languages", "en")
            parameter("props", "labels|descriptions|claims|sitelinks")
        }.body()

        coroutineScope {
            entityResp.entities.values.take(2).map { entity ->
                async {
                    val label = entity.labels["en"]?.value?.takeIf { it.isNotBlank() } ?: return@async null
                    val shortDesc = entity.descriptions["en"]?.value?.takeIf { it.isNotBlank() } ?: return@async null
                    val imageFile = entity.claims["P18"]
                        ?.firstOrNull()
                        ?.mainsnak
                        ?.datavalue
                        ?.value
                        ?.jsonPrimitive
                        ?.content
                        ?: return@async null

                    val imageUrl = resolveCommonsImageUrl(imageFile) ?: return@async null
                    val wikiTitle = entity.sitelinks["enwiki"]?.title ?: label
                    val richOverview = fetchTopicOverviewByTitle(wikiTitle)
                        ?: fetchTopicOverviewBySearch(label)
                        ?: return@async null

                    val url = if (!entity.sitelinks["enwiki"]?.title.isNullOrBlank()) {
                        "https://en.wikipedia.org/wiki/${URLEncoder.encode(wikiTitle.replace(" ", "_"), "UTF-8")}"
                    } else {
                        "https://www.wikidata.org/wiki/${entity.id}"
                    }

                    val combinedIntro = if (richOverview.startsWith(label, ignoreCase = true)) {
                        richOverview
                    } else {
                        "$label ($shortDesc). $richOverview"
                    }

                    KnowledgeCard(
                        id = "wikidata:${entity.id}",
                        title = label,
                        introDescription = shortenToParagraphSentences(combinedIntro, maxSentences = 14, maxChars = 2000),
                        imageUrls = listOf(imageUrl),
                        source = KnowledgeSource.WIKIDATA,
                        categories = listOf(query, "Knowledge Graph"),
                        reasonTag = reasonTag,
                        originalUrl = url,
                        contentType = inferContentType(label, combinedIntro, listOf(query), KnowledgeSource.WIKIDATA),
                        taxonomyPath = "Knowledge Graph › $query"
                    )
                }
            }.awaitAll().filterNotNull()
        }
    }.getOrDefault(emptyList())

    private suspend fun resolveCommonsImageUrl(filename: String): String? = runCatching {
        val lower = filename.lowercase()
        if (lower.endsWith(".svg") || lower.endsWith(".ogg") || lower.endsWith(".webm")) return null
        val resp: WikiApiResponse = httpClient.get("https://commons.wikimedia.org/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("titles", "File:$filename")
            parameter("prop", "imageinfo")
            parameter("iiprop", "url")
            parameter("iiurlwidth", "800")
        }.body()
        val info = resp.query?.pages?.values?.firstOrNull()?.imageinfo?.firstOrNull()
        (info?.thumburl ?: info?.url)?.replace("http://", "https://")
    }.getOrNull()

    private suspend fun searchCommonsImage(query: String): String? = runCatching {
        val resp: WikiApiResponse = httpClient.get("https://commons.wikimedia.org/w/api.php") {
            parameter("action", "query")
            parameter("format", "json")
            parameter("generator", "search")
            parameter("gsrsearch", "$query filetype:bitmap")
            parameter("gsrnamespace", "6")
            parameter("gsrlimit", "3")
            parameter("prop", "imageinfo")
            parameter("iiprop", "url")
            parameter("iiurlwidth", "800")
        }.body()
        resp.query?.pages?.values
            ?.mapNotNull { it.imageinfo.firstOrNull()?.let { info -> info.thumburl ?: info.url } }
            ?.firstOrNull { !it.endsWith(".svg", ignoreCase = true) }
            ?.replace("http://", "https://")
    }.getOrNull()

    // --- NASA IMAGE & VIDEO LIBRARY ---

    suspend fun fetchNasaCards(
        query: String,
        limit: Int = 3,
        page: Int = (1..6).random(),
        reasonTag: String
    ): List<KnowledgeCard> = runCatching {
        val resp: NasaSearchResponse = httpClient.get("https://images-api.nasa.gov/search") {
            parameter("q", query)
            parameter("media_type", "image")
            parameter("page", page)
        }.body()

        resp.collection?.items.orEmpty()
            .shuffled()
            .asSequence()
            .mapNotNull { item ->
                val data = item.data.firstOrNull() ?: return@mapNotNull null
                val imageHref = item.links.firstOrNull { it.render == "image" || it.rel == "preview" }?.href
                    ?: item.links.firstOrNull()?.href
                    ?: return@mapNotNull null
                val rawDesc = data.description?.replace(Regex("<[^>]*>"), "")?.trim().orEmpty()
                val cleanedDesc = cleanNasaDescription(rawDesc)
                if (data.title.isBlank() || cleanedDesc.length < 280) return@mapNotNull null

                val shortIntro = shortenToParagraphSentences(cleanedDesc, maxSentences = 14, maxChars = 2000)
                val cats = (data.keywords.take(2) + "Astronomy & Space").distinct()
                KnowledgeCard(
                    id = "nasa:${data.nasaId}",
                    title = data.title.trim(),
                    introDescription = shortIntro,
                    imageUrls = listOf(imageHref.replace("http://", "https://")),
                    source = KnowledgeSource.NASA,
                    categories = cats,
                    reasonTag = reasonTag,
                    originalUrl = "https://images.nasa.gov/details/${data.nasaId}",
                    contentType = "Space & Mission",
                    taxonomyPath = "Space & Astronomy › ${data.keywords.firstOrNull() ?: "Deep Space"}",
                    extendedText = cleanedDesc
                )
            }
            .take(limit)
            .toList()
    }.getOrDefault(emptyList())

    private fun cleanNasaDescription(raw: String): String {
        return raw
            .replace(Regex("(Image\\s*)?Credit:.*$", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)), "")
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("[ \t]+"), " ")
            .trim()
    }

    // --- THE METROPOLITAN MUSEUM OF ART OPEN ACCESS ---

    suspend fun fetchMetCards(query: String, limit: Int = 2, reasonTag: String): List<KnowledgeCard> = runCatching {
        val searchResp: MetSearchResponse = httpClient.get(
            "https://collectionapi.metmuseum.org/public/collection/v1/search"
        ) {
            parameter("hasImages", "true")
            parameter("q", query)
        }.body()

        val selectedIds = searchResp.objectIDs.orEmpty().shuffled().take(limit + 2)
        coroutineScope {
            selectedIds.map { objId ->
                async {
                    runCatching {
                        val obj: MetObjectDto = httpClient.get(
                            "https://collectionapi.metmuseum.org/public/collection/v1/objects/$objId"
                        ).body()
                        val img = obj.primaryImageSmall.ifBlank { obj.primaryImage }
                        if (img.isBlank() || obj.title.isBlank()) return@runCatching null

                        val images = (listOf(img) + obj.additionalImages.take(1))
                            .filter { it.isNotBlank() }
                            .map { it.replace("http://", "https://") }

                        val introParts = listOfNotNull(
                            obj.artistDisplayName.takeIf { it.isNotBlank() }?.let { "Created by $it" },
                            obj.objectDate.takeIf { it.isNotBlank() }?.let { "dated $it" },
                            obj.medium.takeIf { it.isNotBlank() }?.let { "crafted in $it" },
                            obj.culture.takeIf { it.isNotBlank() }?.let { "associated with $it culture" }
                        )
                        val artifactLine = if (introParts.isNotEmpty()) {
                            "${obj.title} is a historical work ${introParts.joinToString(", ")}, preserved in the ${obj.department.ifBlank { "museum" }} collection."
                        } else {
                            "${obj.title} is an artwork preserved in the ${obj.department.ifBlank { "museum" }} collection."
                        }

                        val contextLookup = obj.artistDisplayName.takeIf { it.isNotBlank() }
                            ?: obj.culture.takeIf { it.isNotBlank() }
                            ?: obj.classification.takeIf { it.isNotBlank() }
                            ?: obj.title
                        val backgroundContext = fetchTopicOverviewBySearch(contextLookup).orEmpty()

                        val fullIntro = buildString {
                            append(artifactLine)
                            if (obj.artistDisplayBio.isNotBlank()) {
                                append(" Artist background: ${obj.artistDisplayBio}.")
                            }
                            if (backgroundContext.isNotBlank()) {
                                append("\n\n")
                                append(backgroundContext)
                            }
                        }

                        if (fullIntro.length < 240) return@runCatching null

                        KnowledgeCard(
                            id = "met:${obj.objectID}",
                            title = obj.title,
                            introDescription = shortenToParagraphSentences(fullIntro, maxSentences = 14, maxChars = 2000),
                            imageUrls = images,
                            source = KnowledgeSource.THE_MET,
                            categories = listOfNotNull(
                                obj.department.takeIf { it.isNotBlank() },
                                obj.culture.takeIf { it.isNotBlank() },
                                "Art & Museums"
                            ).distinct(),
                            reasonTag = reasonTag,
                            originalUrl = obj.objectURL.ifBlank { "https://www.metmuseum.org/art/collection/search/${obj.objectID}" },
                            contentType = if (obj.classification.contains("Sculpture", true) || obj.classification.contains("Ceramics", true)) "Artifact" else "Artwork & Style",
                            taxonomyPath = "Art & Visual Culture › ${obj.department.ifBlank { "Museum Collection" }}",
                            extendedText = fullIntro
                        )
                    }.getOrNull()
                }
            }.awaitAll().filterNotNull().take(limit)
        }
    }.getOrDefault(emptyList())

    // --- GBIF BIODIVERSITY ---

    suspend fun fetchGbifCards(
        query: String,
        countryCode: String? = null,
        limit: Int = 2,
        offset: Int = (0..180).random(),
        reasonTag: String
    ): List<KnowledgeCard> = runCatching {
        val resp: GbifOccurrenceResponse = httpClient.get("https://api.gbif.org/v1/occurrence/search") {
            parameter("mediaType", "StillImage")
            parameter("limit", "8")
            parameter("offset", offset)
            if (!countryCode.isNullOrBlank() && countryCode != "GLOBAL") {
                parameter("country", countryCode)
            } else {
                parameter("q", query)
            }
        }.body()

        coroutineScope {
            resp.results.distinctBy { it.species ?: it.scientificName }.take(limit + 1).map { occ ->
                async {
                    val imgUrl = occ.media.firstOrNull {
                        val id = it.identifier.orEmpty().lowercase()
                        id.startsWith("http") && !id.endsWith(".svg")
                    }?.identifier?.replace("http://", "https://") ?: return@async null

                    val title = occ.vernacularName?.takeIf { it.isNotBlank() }
                        ?: occ.species?.takeIf { it.isNotBlank() }
                        ?: occ.scientificName?.takeIf { it.isNotBlank() }
                        ?: return@async null

                    val scientific = occ.species ?: occ.scientificName ?: title
                    val speciesOverview = fetchTopicOverviewByTitle(scientific)
                        ?: fetchTopicOverviewBySearch(title)
                        ?: return@async null

                    val place = listOfNotNull(
                        occ.locality?.takeIf { it.isNotBlank() },
                        occ.country?.takeIf { it.isNotBlank() }
                    ).joinToString(", ")

                    val intro = buildString {
                        append(speciesOverview)
                        if (place.isNotBlank()) {
                            append("\n\nThis photographed specimen was documented in $place")
                            if (!occ.family.isNullOrBlank()) append(" (family ${occ.family})")
                            append(".")
                        }
                    }

                    KnowledgeCard(
                        id = "gbif:${occ.key}",
                        title = title,
                        introDescription = shortenToParagraphSentences(intro, maxSentences = 14, maxChars = 2000),
                        imageUrls = listOf(imgUrl),
                        source = KnowledgeSource.GBIF,
                        categories = listOfNotNull(occ.family, occ.kingdom, "Nature & Wildlife").distinct(),
                        reasonTag = reasonTag,
                        originalUrl = "https://www.gbif.org/occurrence/${occ.key}",
                        contentType = "Species",
                        taxonomyPath = "Nature & Wildlife › ${occ.family ?: occ.kingdom ?: "Biodiversity"}",
                        extendedText = intro
                    )
                }
            }.awaitAll().filterNotNull().take(limit)
        }
    }.getOrDefault(emptyList())

    // --- OPENALEX SCIENTIFIC RESEARCH ---

    suspend fun fetchOpenAlexCards(
        query: String,
        limit: Int = 1,
        page: Int = (1..6).random(),
        reasonTag: String
    ): List<KnowledgeCard> = runCatching {
        val resp: OpenAlexWorksResponse = httpClient.get("https://api.openalex.org/works") {
            parameter("search", query)
            parameter("filter", "has_abstract:true")
            parameter("per-page", limit + 1)
            parameter("page", page)
        }.body()

        coroutineScope {
            resp.results.take(limit + 1).map { work ->
                async {
                    val title = work.title?.takeIf { it.isNotBlank() } ?: return@async null
                    val abstractText = reconstructAbstract(work.abstractInvertedIndex)
                        ?.removePrefix("Abstract")
                        ?.trim()
                        ?: return@async null
                    if (abstractText.length < 280) return@async null

                    val topConcept = work.concepts.firstOrNull()?.displayName ?: query
                    val imgUrl = searchCommonsImage(topConcept) ?: searchCommonsImage("science research")
                    ?: return@async null

                    val shortIntro = shortenToParagraphSentences(abstractText, maxSentences = 14, maxChars = 2000)
                    val venue = work.primaryLocation?.source?.displayName
                    val url = work.primaryLocation?.landingPageUrl
                        ?: work.doi
                        ?: work.id

                    KnowledgeCard(
                        id = "openalex:${work.id.substringAfterLast('/')}",
                        title = title,
                        introDescription = shortIntro,
                        imageUrls = listOf(imgUrl),
                        source = KnowledgeSource.OPENALEX,
                        categories = (work.concepts.mapNotNull { it.displayName }.take(2) + "Research").distinct(),
                        reasonTag = reasonTag,
                        originalUrl = url,
                        contentType = "Research",
                        taxonomyPath = "Research › $topConcept",
                        extendedText = buildString {
                            append(abstractText)
                            if (venue != null || work.publicationYear != null) {
                                append("\n\nPublished")
                                if (work.publicationYear != null) append(" (${work.publicationYear})")
                                if (venue != null) append(" in $venue")
                            }
                        }
                    )
                }
            }.awaitAll().filterNotNull().take(limit)
        }
    }.getOrDefault(emptyList())

    // --- WORD LONG-PRESS NEAREST CARD LOOKUP ---

    suspend fun findNearestCardForWord(word: String, host: String = "en.wikipedia.org"): KnowledgeCard? {
        val cleanWord = word.trim().replace(Regex("[^\\p{L}\\p{N}\\s-]"), "")
        if (cleanWord.length < 2) return null

        val wikiHits = fetchWikiSearch(
            query = cleanWord,
            host = host,
            limit = 6,
            reasonTag = "Explored word: \"$cleanWord\""
        )
        if (wikiHits.isNotEmpty()) {
            return wikiHits.firstOrNull { it.title.equals(cleanWord, ignoreCase = true) }
                ?: wikiHits.firstOrNull { it.title.startsWith(cleanWord, ignoreCase = true) }
                ?: wikiHits.first()
        }

        val wikidataHits = fetchWikidataEntities(cleanWord, "Explored word: \"$cleanWord\"")
        if (wikidataHits.isNotEmpty()) return wikidataHits.first()

        return fetchNasaCards(cleanWord, limit = 1, page = 1, reasonTag = "Explored word: \"$cleanWord\"").firstOrNull()
    }

    // --- HELPERS & CLEANERS ---

    private fun mapWikiPages(
        response: WikiApiResponse,
        host: String,
        reasonTag: String,
        sourceOverride: KnowledgeSource? = null,
        contentTypeOverride: String? = null,
        taxonomyPathOverride: String? = null,
        forbiddenTitles: Set<String> = emptySet(),
        contentTypeByTitle: Map<String, String> = emptyMap(),
        taxonomyPathByTitle: Map<String, String> = emptyMap()
    ): List<KnowledgeCard> {
        val source = sourceOverride ?: if (host.contains("wikivoyage")) {
            KnowledgeSource.WIKIVOYAGE
        } else {
            KnowledgeSource.WIKIPEDIA
        }

        return response.query?.pages?.values.orEmpty().mapNotNull { page ->
            val lowerTitle = page.title.trim().lowercase()
            if (lowerTitle in forbiddenTitles ||
                lowerTitle.startsWith("list of ") ||
                lowerTitle.startsWith("outline of ") ||
                lowerTitle.startsWith("index of ")
            ) {
                return@mapNotNull null
            }

            val thumb = (page.thumbnail?.source ?: page.original?.source)
                ?.replace("http://", "https://")
                ?.takeIf { it.isNotBlank() && !it.endsWith(".svg", ignoreCase = true) }
                ?: return@mapNotNull null

            val rawExtract = page.extract?.trim().orEmpty()
            if (rawExtract.isBlank() || isDisambiguation(rawExtract)) return@mapNotNull null

            val cleanProse = cleanWikiProse(rawExtract)
            if (cleanProse.length < 220) return@mapNotNull null

            val categories = page.categories
                .map { it.title.removePrefix("Category:").trim() }
                .filter {
                    it.isNotBlank() &&
                        !it.contains("Articles", ignoreCase = true) &&
                        !it.contains("Wikipedia", ignoreCase = true) &&
                        !it.contains("CS1", ignoreCase = true) &&
                        !it.contains("Commons", ignoreCase = true)
                }
                .take(3)
                .ifEmpty { listOf(source.label) }

            val url = page.fullurl
                ?: "https://$host/wiki/${URLEncoder.encode(page.title.replace(" ", "_"), "UTF-8")}"

            val resolvedType = contentTypeByTitle[lowerTitle]
                ?: contentTypeOverride
                ?: inferContentType(page.title, cleanProse, categories, source)

            val resolvedPath = taxonomyPathByTitle[lowerTitle]
                ?: taxonomyPathOverride
                ?: categories.firstOrNull()

            KnowledgeCard(
                id = "${source.name.lowercase()}:${page.pageid}",
                title = page.title,
                introDescription = shortenToParagraphSentences(cleanProse, maxSentences = 14, maxChars = 2000),
                imageUrls = listOf(thumb),
                source = source,
                categories = categories,
                reasonTag = reasonTag,
                originalUrl = url,
                contentType = resolvedType,
                taxonomyPath = resolvedPath,
                wikiPageId = page.pageid,
                wikiHost = host
            )
        }
    }

    private fun inferContentType(
        title: String,
        prose: String,
        categories: List<String>,
        source: KnowledgeSource
    ): String {
        if (source == KnowledgeSource.WIKIVOYAGE) return "Place & Landmark"
        if (source == KnowledgeSource.WIKTIONARY) return "Word & Definition"
        val combined = "$title ${prose.take(260)} ${categories.joinToString(" ")}".lowercase()
        return when {
            combined.contains("algorithm") || combined.contains("sorting") || combined.contains("cryptosystem") -> "Algorithm"
            combined.contains("paradox") || combined.contains("dilemma") || combined.contains("thought experiment") -> "Paradox"
            combined.contains("experiment") || combined.contains("pendulum") -> "Experiment"
            combined.contains("theorem") || combined.contains("principle") || combined.contains("'s law") -> "Law & Principle"
            combined.contains("process") || combined.contains("cycle") || combined.contains("reaction") || combined.contains("eutrophication") || combined.contains("metabolism") -> "Process"
            combined.contains("theory") || combined.contains("hypothesis") -> "Theory"
            combined.contains("artifact") || combined.contains("mechanism") || combined.contains("manuscript") || combined.contains("stone") -> "Artifact"
            combined.contains("species") || combined.contains("genus") || combined.contains("mammal") || combined.contains("bird") || combined.contains("fungus") -> "Species"
            combined.contains("treaty") || combined.contains("revolution") || combined.contains("civilization") || combined.contains("dynasty") || combined.contains("battle") -> "Historical Event"
            combined.contains("galaxy") || combined.contains("nebula") || combined.contains("exoplanet") || combined.contains("spacecraft") -> "Space & Mission"
            combined.contains("painting") || combined.contains("architecture") || combined.contains("temple") || combined.contains("sculpture") -> "Artwork & Style"
            combined.contains("phenomenon") || combined.contains("effect") -> "Phenomenon"
            else -> "Concept"
        }
    }

    private fun stripHtml(raw: String): String {
        return raw
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun extractEtymologySnippet(rawExtract: String): String? {
        if (rawExtract.isBlank()) return null
        val lines = rawExtract.lines().map { it.trim() }
        val etymIdx = lines.indexOfFirst { it.contains("Etymology", ignoreCase = true) }
        if (etymIdx < 0) return null
        val collected = mutableListOf<String>()
        for (i in (etymIdx + 1) until lines.size) {
            val line = lines[i]
            if (line.startsWith("=") || line.equals("Pronunciation", true) || line.equals("Noun", true) || line.equals("Verb", true) || line.equals("Adjective", true)) {
                if (collected.isNotEmpty()) break
                else continue
            }
            if (line.length > 20) collected += line
            if (collected.joinToString(" ").length > 360) break
        }
        return collected.joinToString(" ").takeIf { it.length >= 25 }
    }

    /**
     * Strips MediaWiki `== Heading ==` markup, directory/numbered list lines,
     * and non-prose fragments while preserving clean paragraph breaks.
     */
    private fun cleanWikiProse(raw: String): String {
        val cleanedInline = raw.replace(Regex("={2,}\\s*[^=\\n]+?\\s*={2,}"), "\n")
        val paragraphs = cleanedInline
            .split(Regex("\\n+"))
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { line ->
                line.length >= 45 &&
                    !line.startsWith("=") &&
                    !line.startsWith("*") &&
                    !line.startsWith("•") &&
                    !Regex("^\\d+\\s+[A-Z]").containsMatchIn(line) &&
                    line.contains('.') &&
                    line.split(' ').size >= 7
            }
        return paragraphs.joinToString("\n\n")
    }

    /**
     * Formats full article text for Read More by turning `== Heading ==` into clean uppercase/title lines
     * without raw `=` characters.
     */
    private fun formatReadMoreArticle(raw: String): String {
        return raw.lines()
            .map { line ->
                val trimmed = line.trim()
                val headingMatch = Regex("^={2,}\\s*(.+?)\\s*={2,}$").matchEntire(trimmed)
                if (headingMatch != null) {
                    "\n${headingMatch.groupValues[1].trim()}"
                } else {
                    trimmed
                }
            }
            .filterIndexed { idx, line -> idx == 0 || line.isNotBlank() }
            .joinToString("\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun isDisambiguation(extract: String): Boolean {
        val firstLine = extract.lineSequence().firstOrNull().orEmpty()
        return firstLine.contains("may refer to:", ignoreCase = true) ||
            firstLine.contains("can refer to:", ignoreCase = true)
    }

    private fun reconstructAbstract(inverted: Map<String, List<Int>>?): String? {
        if (inverted.isNullOrEmpty()) return null
        val maxPos = inverted.values.flatten().maxOrNull() ?: return null
        val words = Array(maxPos + 1) { "" }
        inverted.forEach { (word, positions) ->
            positions.forEach { pos ->
                if (pos in words.indices) words[pos] = word
            }
        }
        return words.joinToString(" ").replace(Regex("\\s+"), " ").trim()
    }

    private fun shortenToParagraphSentences(text: String, maxSentences: Int, maxChars: Int): String {
        val paragraphs = text.split(Regex("\\n{2,}"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotBlank() }

        val sentenceRegex = Regex("(?<=[.!?])\\s+")
        val resultParagraphs = mutableListOf<String>()
        var sentenceCount = 0
        var charCount = 0

        for (para in paragraphs) {
            if (sentenceCount >= maxSentences || charCount >= maxChars) break
            val sentences = para.split(sentenceRegex)
            val kept = mutableListOf<String>()
            for (s in sentences) {
                if (sentenceCount >= maxSentences) break
                if (charCount + s.length > maxChars && sentenceCount >= 3) break
                kept += s
                sentenceCount++
                charCount += s.length + 1
            }
            if (kept.isNotEmpty()) {
                resultParagraphs += kept.joinToString(" ")
            }
        }

        val joined = resultParagraphs.joinToString("\n\n").trim()
        return if (joined.length <= maxChars) {
            joined
        } else {
            joined.take(maxChars).substringBeforeLast(' ') + "…"
        }
    }
}
