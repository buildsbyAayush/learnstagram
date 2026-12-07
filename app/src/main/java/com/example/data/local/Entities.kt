package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "category_weights")
data class CategoryWeightEntity(
    @PrimaryKey val category: String,
    val score: Int
)

@Entity(tableName = "seen_pages")
data class SeenPageEntity(
    @PrimaryKey val pageId: String,
    val title: String,
    val source: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val interestsCsv: String = "Eutrophication,Dijkstra's algorithm,Fermi paradox,Antikythera mechanism,Bioluminescence",
    val enabledCategoryIdsCsv: String = "science,space,technology,nature,history,philosophy,environment,culture,art,language,mathematical,mysteries",
    val enabledFieldsCsv: String = "",
    val enabledSourcesCsv: String = "WIKIPEDIA,WIKTIONARY,WIKIDATA,WIKIVOYAGE,NASA,THE_MET,GBIF,OPENALEX",
    val countryCode: String = "GLOBAL",
    val ageCategory: String = "ADULTS",
    val darkModeOverride: Boolean? = null,
    val serendipityMode: Boolean = false,
    val hasSeenWelcome: Boolean = false
)

@Entity(tableName = "daily_usage")
data class DailyUsageEntity(
    @PrimaryKey val dateKey: String,
    val secondsSpent: Long = 0L,
    val cardsViewed: Int = 0
)
