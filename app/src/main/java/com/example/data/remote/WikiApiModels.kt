package com.example.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WikiApiResponse(
    val query: WikiQueryDto? = null
)

@Serializable
data class WikiQueryDto(
    val pages: Map<String, WikiPageDto> = emptyMap(),
    val search: List<WikiSearchHitDto> = emptyList()
)

@Serializable
data class WikiPageDto(
    val pageid: Int = 0,
    val title: String = "",
    val extract: String? = null,
    val thumbnail: WikiThumbnailDto? = null,
    val original: WikiThumbnailDto? = null,
    val categories: List<WikiCategoryDto> = emptyList(),
    val fullurl: String? = null,
    val images: List<WikiImageRefDto> = emptyList(),
    val imageinfo: List<WikiImageInfoDto> = emptyList()
)

@Serializable
data class WikiThumbnailDto(
    val source: String = "",
    val width: Int = 0,
    val height: Int = 0
)

@Serializable
data class WikiCategoryDto(
    val title: String = ""
)

@Serializable
data class WikiImageRefDto(
    val title: String = ""
)

@Serializable
data class WikiImageInfoDto(
    val url: String? = null,
    val thumburl: String? = null,
    val mime: String? = null
)

@Serializable
data class WikiSearchHitDto(
    val pageid: Int = 0,
    val title: String = "",
    val snippet: String = ""
)

@Serializable
data class WikidataSearchResponse(
    val search: List<WikidataSearchItem> = emptyList()
)

@Serializable
data class WikidataSearchItem(
    val id: String = "",
    val label: String? = null,
    val description: String? = null,
    val concepturi: String? = null
)

@Serializable
data class WikidataEntityResponse(
    val entities: Map<String, WikidataEntityDto> = emptyMap()
)

@Serializable
data class WikidataEntityDto(
    val id: String = "",
    val labels: Map<String, WikidataLangValue> = emptyMap(),
    val descriptions: Map<String, WikidataLangValue> = emptyMap(),
    val claims: Map<String, List<WikidataClaimDto>> = emptyMap(),
    val sitelinks: Map<String, WikidataSitelinkDto> = emptyMap()
)

@Serializable
data class WikidataLangValue(
    val language: String = "",
    val value: String = ""
)

@Serializable
data class WikidataClaimDto(
    val mainsnak: WikidataSnakDto? = null
)

@Serializable
data class WikidataSnakDto(
    val datavalue: WikidataDataValueDto? = null
)

@Serializable
data class WikidataDataValueDto(
    val value: kotlinx.serialization.json.JsonElement? = null,
    val type: String? = null
)

@Serializable
data class WikidataSitelinkDto(
    val site: String = "",
    val title: String = "",
    val url: String? = null
)
