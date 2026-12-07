package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO managing personalization category weights, seen topic history,
 * user discovery preferences, and daily learning usage metrics.
 */
@Dao
interface LearnstagramDao {
    // Category affinity weights updated by Like/Dislike interactions
    @Query("SELECT * FROM category_weights WHERE score > 0 ORDER BY score DESC LIMIT :limit")
    suspend fun getTopCategories(limit: Int = 3): List<CategoryWeightEntity>

    @Query("SELECT * FROM category_weights")
    suspend fun getAllCategoryWeights(): List<CategoryWeightEntity>

    @Query("SELECT * FROM category_weights WHERE category = :category LIMIT 1")
    suspend fun getCategoryWeight(category: String): CategoryWeightEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryWeight(entity: CategoryWeightEntity)

    // Seen topic tracking to avoid duplicate cards in the reel
    @Query("SELECT pageId FROM seen_pages")
    suspend fun getAllSeenPageIds(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM seen_pages WHERE pageId = :pageId)")
    suspend fun isPageSeen(pageId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeenPage(entity: SeenPageEntity)

    @Query("SELECT title FROM seen_pages ORDER BY timestamp DESC LIMIT 10")
    suspend fun getRecentSeenTitles(): List<String>

    @Query("SELECT title FROM seen_pages")
    suspend fun getAllSeenTitles(): List<String>

    @Query("DELETE FROM seen_pages")
    suspend fun clearSeenPages()

    // User preferences
    @Query("SELECT * FROM user_preferences WHERE id = 1 LIMIT 1")
    fun observePreferences(): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE id = 1 LIMIT 1")
    suspend fun getPreferencesOnce(): UserPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(prefs: UserPreferencesEntity)

    // Daily usage insights
    @Query("SELECT * FROM daily_usage ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecentDailyUsage(limit: Int = 30): Flow<List<DailyUsageEntity>>

    @Query("SELECT * FROM daily_usage WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyUsage(dateKey: String): DailyUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyUsage(entity: DailyUsageEntity)
}
