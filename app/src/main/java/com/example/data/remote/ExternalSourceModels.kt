package com.example.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// NASA Image and Video Library API
@Serializable
data class NasaSearchResponse(
    val collection: NasaCollectionDto? = null
)

@Serializable
data class NasaCollectionDto(
    val items: List<NasaItemDto> = emptyList()
)

@Serializable
data class NasaItemDto(
    val data: List<NasaDataDto> = emptyList(),
    val links: List<NasaLinkDto> = emptyList()
)

@Serializable
data class NasaDataDto(
    @SerialName("nasa_id") val nasaId: String = "",
    val title: String = "",
    val description: String? = null,
    val keywords: List<String> = emptyList(),
    @SerialName("date_created") val dateCreated: String? = null,
    val center: String? = null
)

@Serializable
data class NasaLinkDto(
    val href: String = "",
    val rel: String? = null,
    val render: String? = null
)

// The Metropolitan Museum of Art Open Access API
@Serializable
data class MetSearchResponse(
    val total: Int = 0,
    val objectIDs: List<Int>? = null
)

@Serializable
data class MetObjectDto(
    val objectID: Int = 0,
    val title: String = "",
    val artistDisplayName: String = "",
    val artistDisplayBio: String = "",
    val objectDate: String = "",
    val medium: String = "",
    val culture: String = "",
    val department: String = "",
    val classification: String = "",
    val primaryImageSmall: String = "",
    val primaryImage: String = "",
    val additionalImages: List<String> = emptyList(),
    val objectURL: String = ""
)

// GBIF Species / Occurrence API
@Serializable
data class GbifOccurrenceResponse(
    val results: List<GbifOccurrenceDto> = emptyList()
)

@Serializable
data class GbifOccurrenceDto(
    val key: Long = 0,
    val species: String? = null,
    val scientificName: String? = null,
    val vernacularName: String? = null,
    val kingdom: String? = null,
    val family: String? = null,
    val country: String? = null,
    val locality: String? = null,
    val media: List<GbifMediaDto> = emptyList()
)

@Serializable
data class GbifMediaDto(
    val type: String? = null,
    val format: String? = null,
    val identifier: String? = null
)

// OpenAlex Works API
@Serializable
data class OpenAlexWorksResponse(
    val results: List<OpenAlexWorkDto> = emptyList()
)

@Serializable
data class OpenAlexWorkDto(
    val id: String = "",
    val title: String? = null,
    @SerialName("publication_year") val publicationYear: Int? = null,
    val doi: String? = null,
    @SerialName("abstract_inverted_index") val abstractInvertedIndex: Map<String, List<Int>>? = null,
    @SerialName("primary_location") val primaryLocation: OpenAlexLocationDto? = null,
    val concepts: List<OpenAlexConceptDto> = emptyList()
)

@Serializable
data class OpenAlexLocationDto(
    @SerialName("landing_page_url") val landingPageUrl: String? = null,
    val source: OpenAlexSourceDto? = null
)

@Serializable
data class OpenAlexSourceDto(
    @SerialName("display_name") val displayName: String? = null
)

@Serializable
data class OpenAlexConceptDto(
    @SerialName("display_name") val displayName: String? = null
)

// Wiktionary REST v1 page/definition/{word} API
@Serializable
data class WiktionaryPartOfSpeechDto(
    val partOfSpeech: String = "",
    val language: String = "",
    val definitions: List<WiktionaryDefinitionDto> = emptyList()
)

@Serializable
data class WiktionaryDefinitionDto(
    val definition: String = "",
    val examples: List<String> = emptyList()
)

