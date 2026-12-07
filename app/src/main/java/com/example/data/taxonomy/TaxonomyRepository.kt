package com.example.data.taxonomy

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class TaxonomyDocument(
    @SerialName("content_types") val contentTypes: List<ContentTypeSpec> = emptyList(),
    @SerialName("word_bank") val wordBank: List<WordBankEntry> = emptyList(),
    @SerialName("seed_topics") val seedTopics: List<SeedTopic> = emptyList(),
    val categories: List<TaxonomyCategory> = emptyList()
)

@Serializable
data class ContentTypeSpec(
    val id: String,
    val label: String,
    val modifiers: List<String> = emptyList()
)

@Serializable
data class WordBankEntry(
    val word: String,
    val categoryId: String,
    val field: String,
    val imageHint: String
)

@Serializable
data class SeedTopic(
    val title: String,
    val categoryIds: List<String> = emptyList(),
    val field: String,
    val contentType: String
)

@Serializable
data class TaxonomyCategory(
    val id: String,
    val name: String,
    val isPrimary: Boolean = true,
    val preferredSources: List<String> = emptyList(),
    val fields: List<String> = emptyList()
)

data class ResolvedDiscoveryPlan(
    val exactTitleSeed: String? = null,
    val subtopicSearchQuery: String,
    val categoryId: String,
    val categoryName: String,
    val fieldName: String,
    val contentTypeLabel: String,
    val forbiddenOverviewTitles: Set<String>
)

class TaxonomyRepository(context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val document: TaxonomyDocument by lazy {
        val raw = context.assets.open("taxonomy.json").bufferedReader().use { it.readText() }
        json.decodeFromString(TaxonomyDocument.serializer(), raw)
    }

    val allCategories: List<TaxonomyCategory>
        get() = document.categories

    val primaryCategories: List<TaxonomyCategory>
        get() = document.categories.filter { it.isPrimary }

    val specializedCategories: List<TaxonomyCategory>
        get() = document.categories.filter { !it.isPrimary }

    fun getCategoryById(id: String): TaxonomyCategory? =
        document.categories.firstOrNull { it.id == id }

    fun contentTypeLabelFor(idOrText: String): String {
        val normalized = idOrText.trim().lowercase()
        return document.contentTypes.firstOrNull { it.id == normalized }?.label
            ?: when {
                normalized.contains("algorithm") -> "Algorithm"
                normalized.contains("process") -> "Process"
                normalized.contains("paradox") -> "Paradox"
                normalized.contains("experiment") -> "Experiment"
                normalized.contains("definition") || normalized.contains("etymology") -> "Word & Definition"
                normalized.contains("theorem") || normalized.contains("law") || normalized.contains("principle") -> "Law & Principle"
                normalized.contains("artifact") -> "Artifact"
                normalized.contains("species") -> "Species"
                else -> idOrText.replace('_', ' ').replaceFirstChar { it.uppercase() }
            }
    }

    /**
     * Resolves an engaging, specific discovery target INSIDE the user's selected categories/fields
     * rather than searching bare field/category overview titles.
     */
    fun pickDiscoveryPlan(
        enabledCategoryIds: Set<String>,
        enabledFields: Set<String>,
        userInterests: List<String>,
        excludeTitles: Set<String> = emptySet(),
        preferredContentTypeId: String? = null
    ): ResolvedDiscoveryPlan {
        val activeCats = document.categories.filter { it.id in enabledCategoryIds }
            .ifEmpty { primaryCategories.take(10) }

        val activeCatIds = activeCats.map { it.id }.toSet()

        // 1. Check matching seed topics (high-signal processes, algorithms, paradoxes, experiments, artifacts)
        val matchingSeeds = document.seedTopics.filter { seed ->
            val matchesCat = seed.categoryIds.any { it in activeCatIds }
            val matchesField = enabledFields.isEmpty() || seed.field in enabledFields
            val matchesType = preferredContentTypeId == null || seed.contentType == preferredContentTypeId
            matchesCat && matchesField && matchesType && seed.title.lowercase() !in excludeTitles
        }.ifEmpty {
            document.seedTopics.filter { seed ->
                seed.categoryIds.any { it in activeCatIds } && seed.title.lowercase() !in excludeTitles
            }
        }

        // Mix curated seed topics (~45%) with dynamic field sub-topic queries (~55%) so feed stays infinite & varied
        if (matchingSeeds.isNotEmpty() && (0..99).random() < 45) {
            val chosen = matchingSeeds.random()
            val cat = getCategoryById(chosen.categoryIds.firstOrNull { it in activeCatIds } ?: chosen.categoryIds.first())
            return ResolvedDiscoveryPlan(
                exactTitleSeed = chosen.title,
                subtopicSearchQuery = chosen.title,
                categoryId = cat?.id ?: "science",
                categoryName = cat?.name ?: "Discovery",
                fieldName = chosen.field,
                contentTypeLabel = contentTypeLabelFor(chosen.contentType),
                forbiddenOverviewTitles = buildForbiddenOverviewSet(cat?.name, chosen.field)
            )
        }

        // 2. Dynamic sub-topic discovery inside a specific field with a content-type modifier
        val chosenCat = activeCats.random()
        val candidateFields = if (enabledFields.isNotEmpty()) {
            chosenCat.fields.filter { it in enabledFields }.ifEmpty { chosenCat.fields }
        } else {
            chosenCat.fields
        }
        val chosenField = candidateFields.randomOrNull() ?: chosenCat.name

        val diversifiableTypes = document.contentTypes.filter {
            it.id in setOf(
                "process", "algorithm", "theory", "law", "experiment",
                "paradox", "discovery", "invention", "phenomenon",
                "historical_event", "artifact", "research_paper"
            )
        }
        val pickedType = if (preferredContentTypeId != null) {
            document.contentTypes.firstOrNull { it.id == preferredContentTypeId }
        } else {
            diversifiableTypes.randomOrNull()
        }

        val modifier = pickedType?.modifiers?.randomOrNull() ?: "phenomenon"

        // If user also has custom interests, occasionally blend them with a specific modifier
        val baseTerm = if (userInterests.isNotEmpty() && (0..99).random() < 30) {
            userInterests.random()
        } else {
            chosenField
        }

        // Never search just the bare term; require engaging sub-topic / process / example / mechanism hits
        val expandedQuery = "\"$baseTerm\" ($modifier OR mechanism OR example OR discovery)"

        return ResolvedDiscoveryPlan(
            exactTitleSeed = null,
            subtopicSearchQuery = expandedQuery,
            categoryId = chosenCat.id,
            categoryName = chosenCat.name,
            fieldName = chosenField,
            contentTypeLabel = pickedType?.label ?: "Concept",
            forbiddenOverviewTitles = buildForbiddenOverviewSet(chosenCat.name, chosenField, baseTerm)
        )
    }

    fun pickWordBankEntry(
        enabledCategoryIds: Set<String>,
        excludeWords: Set<String> = emptySet()
    ): WordBankEntry {
        val matching = document.wordBank.filter {
            (enabledCategoryIds.isEmpty() || it.categoryId in enabledCategoryIds) &&
                it.word.lowercase() !in excludeWords
        }.ifEmpty {
            document.wordBank.filter { it.word.lowercase() !in excludeWords }
        }.ifEmpty {
            document.wordBank
        }
        return matching.random()
    }

    private fun buildForbiddenOverviewSet(vararg rawNames: String?): Set<String> {
        val out = mutableSetOf<String>()
        rawNames.filterNotNull().forEach { name ->
            val trimmed = name.trim().lowercase()
            if (trimmed.isNotBlank()) {
                out += trimmed
                out += "outline of $trimmed"
                out += "index of $trimmed articles"
                out += "list of $trimmed topics"
            }
        }
        return out
    }
}
