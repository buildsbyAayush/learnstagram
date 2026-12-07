package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DailyUsageEntity
import com.example.data.repository.FeedRepository
import com.example.data.taxonomy.TaxonomyCategory
import com.example.domain.AgeCategory
import com.example.domain.LearnstagramCatalog
import com.example.domain.DailyInsightPoint
import com.example.domain.KnowledgeCard
import com.example.domain.KnowledgeSource
import com.example.domain.UserPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class FeedUiState(
    val cards: List<KnowledgeCard> = emptyList(),
    val activeIndex: Int = 0,
    val isLoadingInitial: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val wordLookupBanner: String? = null,
    val pendingScrollToPage: Int? = null,
    val readMoreCard: KnowledgeCard? = null,
    val purgedPostsCount: Int = 0,
    val activeCachedCount: Int = 0
)

class FeedViewModel(
    private val repository: FeedRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    val primaryCategories: List<TaxonomyCategory> = repository.primaryCategories
    val specializedCategories: List<TaxonomyCategory> = repository.specializedCategories

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(
                interests = listOf("Eutrophication", "Dijkstra's algorithm", "Fermi paradox", "Antikythera mechanism", "Bioluminescence"),
                enabledCategoryIds = LearnstagramCatalog.defaultCategoryIds,
                enabledFields = emptySet(),
                enabledSources = KnowledgeSource.entries.toSet(),
                countryCode = "GLOBAL",
                ageCategory = AgeCategory.ADULTS,
                darkModeOverride = null,
                serendipityMode = false,
                hasSeenWelcome = true // avoids flicker until Room emits actual value
            )
        )

    private val rawUsageFlow: StateFlow<List<DailyUsageEntity>> = repository.dailyUsageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dailyInsights: StateFlow<List<DailyInsightPoint>> = rawUsageFlow
        .map { buildDailyPoints(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), buildDailyPoints(emptyList()))

    val weeklyInsights: StateFlow<List<DailyInsightPoint>> = rawUsageFlow
        .map { buildWeeklyPoints(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), buildWeeklyPoints(emptyList()))

    private val purgedIndices = mutableSetOf<Int>()
    private var loadMoreJob: Job? = null
    private var enrichmentJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultsInitialized()
            loadInitialFeed()
        }
    }

    fun loadInitialFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInitial = true, errorMessage = null) }
            val batch = repository.loadFastBatch(emptySet())
            if (batch.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isLoadingInitial = false,
                        errorMessage = "Could not load knowledge cards right now."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        cards = batch,
                        activeIndex = 0,
                        isLoadingInitial = false,
                        errorMessage = null,
                        activeCachedCount = batch.count { c -> c.imageUrls.isNotEmpty() }
                    )
                }
                enrichCardAt(0)
                enrichCardAt(1)
                repository.markCardSeen(batch.first())
                // Immediately fetch next fast batch + multi-source enrichment in background
                ensureBufferAhead(0)
                spliceBackgroundEnrichment()
            }
        }
    }

    fun ensureBufferAhead(currentIndex: Int) {
        val state = _uiState.value
        if (state.isLoadingInitial) return
        if (state.cards.size - currentIndex > 8) return
        if (loadMoreJob?.isActive == true) return

        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            var attempts = 0
            while (attempts < 3) {
                val current = _uiState.value
                if (current.cards.size - current.activeIndex > 8) break

                val existingIds = current.cards.map { it.id }.toSet()
                val nextBatch = repository.loadFastBatch(existingIds)
                if (nextBatch.isNotEmpty()) {
                    _uiState.update { s ->
                        val merged = (s.cards + nextBatch).distinctBy { it.id }
                        s.copy(
                            cards = merged,
                            activeCachedCount = merged.count { it.imageUrls.isNotEmpty() || it.introDescription.isNotBlank() }
                        )
                    }
                    if (_uiState.value.cards.size - _uiState.value.activeIndex > 8) break
                }
                attempts++
                if (attempts < 3) delay(200)
            }
            _uiState.update { it.copy(isLoadingMore = false) }
            spliceBackgroundEnrichment()
        }
    }

    private fun spliceBackgroundEnrichment() {
        if (enrichmentJob?.isActive == true) return
        enrichmentJob = viewModelScope.launch {
            val existingIds = _uiState.value.cards.map { it.id }.toSet()
            val extra = repository.loadEnrichmentBatch(existingIds)
            if (extra.isNotEmpty()) {
                _uiState.update { state ->
                    // Insert enrichment cards 2 positions ahead of activeIndex so user sees diverse sources promptly
                    val insertPos = (state.activeIndex + 2).coerceAtMost(state.cards.size)
                    val mutable = state.cards.toMutableList()
                    val uniqueExtra = extra.filter { e -> mutable.none { it.id == e.id } }
                    if (uniqueExtra.isNotEmpty()) {
                        mutable.addAll(insertPos, uniqueExtra)
                    }
                    state.copy(
                        cards = mutable,
                        activeCachedCount = mutable.count { it.imageUrls.isNotEmpty() || it.introDescription.isNotBlank() }
                    )
                }
            }
        }
    }

    fun onPageChanged(newIndex: Int) {
        val currentCards = _uiState.value.cards
        val card = currentCards.getOrNull(newIndex) ?: return

        _uiState.update { it.copy(activeIndex = newIndex) }

        viewModelScope.launch {
            repository.markCardSeen(card)
        }

        enrichCardAt(newIndex)
        enrichCardAt(newIndex + 1)
        ensureBufferAhead(newIndex)
        purgePostsOlderThanWindow(newIndex)
    }

    private fun purgePostsOlderThanWindow(currentIndex: Int) {
        val cutoff = currentIndex - 20
        if (cutoff < 0) return

        val urlsToPurge = mutableListOf<String>()
        var newlyPurged = 0

        _uiState.update { state ->
            val updated = state.cards.mapIndexed { idx, card ->
                if (idx <= cutoff && idx !in purgedIndices && (card.imageUrls.isNotEmpty() || card.introDescription.isNotEmpty())) {
                    purgedIndices.add(idx)
                    urlsToPurge += card.imageUrls
                    newlyPurged++
                    card.copy(
                        introDescription = "",
                        imageUrls = emptyList(),
                        extendedText = null
                    )
                } else {
                    card
                }
            }
            state.copy(
                cards = updated,
                purgedPostsCount = state.purgedPostsCount + newlyPurged,
                activeCachedCount = updated.count { it.imageUrls.isNotEmpty() || it.introDescription.isNotBlank() }
            )
        }

        if (urlsToPurge.isNotEmpty()) {
            repository.purgeImageCacheForUrls(urlsToPurge)
        }
    }

    fun manualPurgeCacheNow() {
        val activeIdx = _uiState.value.activeIndex
        var purgedNow = 0
        _uiState.update { state ->
            val updated = state.cards.mapIndexed { idx, card ->
                if (idx != activeIdx && idx != activeIdx + 1 && (card.imageUrls.isNotEmpty() || card.extendedText != null)) {
                    purgedIndices.add(idx)
                    purgedNow++
                    card.copy(
                        introDescription = "",
                        imageUrls = emptyList(),
                        extendedText = null
                    )
                } else {
                    card
                }
            }
            state.copy(
                cards = updated,
                purgedPostsCount = state.purgedPostsCount + purgedNow,
                activeCachedCount = updated.count { it.imageUrls.isNotEmpty() || it.introDescription.isNotBlank() }
            )
        }
        repository.clearAllImageCache()
    }

    private fun enrichCardAt(index: Int) {
        val card = _uiState.value.cards.getOrNull(index) ?: return
        if (card.hasFetchedExtraImages || card.wikiPageId == null || card.imageUrls.isEmpty()) return

        viewModelScope.launch {
            val secondImg = repository.fetchSecondaryImage(card)
            _uiState.update { state ->
                val updated = state.cards.map { item ->
                    if (item.id == card.id) {
                        val mergedImgs = if (secondImg != null && secondImg !in item.imageUrls) {
                            item.imageUrls + secondImg
                        } else {
                            item.imageUrls
                        }
                        item.copy(imageUrls = mergedImgs, hasFetchedExtraImages = true)
                    } else {
                        item
                    }
                }
                state.copy(cards = updated)
            }
        }
    }

    fun likeCard(card: KnowledgeCard, fromDoubleTap: Boolean = false) {
        _uiState.update { state ->
            val updated = state.cards.map {
                if (it.id == card.id) it.copy(isLiked = true, isDisliked = false) else it
            }
            state.copy(cards = updated)
        }
        viewModelScope.launch {
            repository.recordLike(card)
        }
    }

    fun dislikeCard(card: KnowledgeCard) {
        _uiState.update { state ->
            val updated = state.cards.map {
                if (it.id == card.id) it.copy(isDisliked = true, isLiked = false) else it
            }
            state.copy(cards = updated)
        }
        viewModelScope.launch {
            repository.recordDislike(card)
        }
    }

    fun openReadMore(card: KnowledgeCard) {
        val loadingCard = card.copy(isLoadingDetails = card.extendedText.isNullOrBlank())
        _uiState.update { it.copy(readMoreCard = loadingCard) }

        viewModelScope.launch {
            val fullText = repository.fetchFullDetails(card)
            _uiState.update { state ->
                val updatedList = state.cards.map {
                    if (it.id == card.id) it.copy(extendedText = fullText, isLoadingDetails = false) else it
                }
                val updatedModal = if (state.readMoreCard?.id == card.id) {
                    state.readMoreCard.copy(extendedText = fullText, isLoadingDetails = false)
                } else {
                    state.readMoreCard
                }
                state.copy(cards = updatedList, readMoreCard = updatedModal)
            }
        }
    }

    fun dismissReadMore() {
        _uiState.update { it.copy(readMoreCard = null) }
    }

    fun dismissWelcomeGuide() {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(hasSeenWelcome = true) }
        }
    }

    fun jumpToNearestCardForWord(word: String) {
        val clean = word.trim().replace(Regex("[^\\p{L}\\p{N}\\s-]"), "")
        if (clean.length < 2) return

        viewModelScope.launch {
            _uiState.update { it.copy(wordLookupBanner = "Finding card nearest to \"$clean\"…") }
            val result = repository.findNearestCardForWord(clean, preferences.value.ageCategory)
            if (result == null) {
                _uiState.update { it.copy(wordLookupBanner = "No topic card found for \"$clean\"") }
                delay(2000)
                _uiState.update { it.copy(wordLookupBanner = null) }
                return@launch
            }

            val currentIdx = _uiState.value.activeIndex
            val existingIdx = _uiState.value.cards.indexOfFirst { it.id == result.id }

            if (existingIdx >= 0 && existingIdx != currentIdx) {
                _uiState.update { state ->
                    val restored = state.cards.toMutableList()
                    restored[existingIdx] = result
                    state.copy(
                        cards = restored,
                        wordLookupBanner = null,
                        pendingScrollToPage = existingIdx
                    )
                }
            } else {
                val insertAt = (currentIdx + 1).coerceAtMost(_uiState.value.cards.size)
                _uiState.update { state ->
                    val mutable = state.cards.toMutableList()
                    mutable.add(insertAt, result)
                    state.copy(
                        cards = mutable,
                        wordLookupBanner = null,
                        pendingScrollToPage = insertAt,
                        activeCachedCount = mutable.count { it.imageUrls.isNotEmpty() || it.introDescription.isNotBlank() }
                    )
                }
                enrichCardAt(insertAt)
            }
        }
    }

    fun consumePendingScroll() {
        _uiState.update { it.copy(pendingScrollToPage = null) }
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(darkModeOverride = !currentlyDark) }
        }
    }

    fun toggleSerendipityMode() {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(serendipityMode = !it.serendipityMode) }
            refreshUpcomingQueue()
        }
    }

    fun addInterest(interest: String) {
        val clean = interest.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                if (prefs.interests.any { it.equals(clean, ignoreCase = true) }) prefs
                else prefs.copy(interests = prefs.interests + clean)
            }
            refreshUpcomingQueue()
        }
    }

    fun removeInterest(interest: String) {
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                prefs.copy(interests = prefs.interests.filterNot { it.equals(interest, ignoreCase = true) })
            }
            refreshUpcomingQueue()
        }
    }

    fun toggleCategory(categoryId: String) {
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val updatedCats = prefs.enabledCategoryIds.toMutableSet()
                if (categoryId in updatedCats) {
                    if (updatedCats.size > 1) {
                        updatedCats.remove(categoryId)
                    }
                } else {
                    updatedCats.add(categoryId)
                }
                prefs.copy(enabledCategoryIds = updatedCats)
            }
            refreshUpcomingQueue()
        }
    }

    fun toggleField(field: String, parentCategoryId: String? = null) {
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val updatedFields = prefs.enabledFields.toMutableSet()
                val updatedCats = prefs.enabledCategoryIds.toMutableSet()
                if (field in updatedFields) {
                    updatedFields.remove(field)
                } else {
                    updatedFields.add(field)
                    if (parentCategoryId != null) {
                        updatedCats.add(parentCategoryId)
                    }
                }
                prefs.copy(enabledCategoryIds = updatedCats, enabledFields = updatedFields)
            }
            refreshUpcomingQueue()
        }
    }

    fun clearSelectedFields() {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(enabledFields = emptySet()) }
            refreshUpcomingQueue()
        }
    }

    fun toggleSource(source: KnowledgeSource) {
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val updated = prefs.enabledSources.toMutableSet()
                if (source in updated && updated.size > 1) updated.remove(source) else updated.add(source)
                prefs.copy(enabledSources = updated)
            }
            refreshUpcomingQueue()
        }
    }

    fun selectCountry(countryCode: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(countryCode = countryCode) }
            refreshUpcomingQueue()
        }
    }

    fun selectAgeCategory(ageCategory: AgeCategory) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(ageCategory = ageCategory) }
            refreshUpcomingQueue()
        }
    }

    private fun refreshUpcomingQueue() {
        viewModelScope.launch {
            val state = _uiState.value
            val keepUntil = (state.activeIndex + 1).coerceAtMost(state.cards.size)
            val kept = state.cards.take(keepUntil)
            val existingIds = kept.map { it.id }.toSet()
            val fresh = repository.loadFastBatch(existingIds)
            _uiState.update { current ->
                val merged = (kept + fresh).distinctBy { it.id }
                current.copy(
                    cards = merged,
                    activeCachedCount = merged.count { it.imageUrls.isNotEmpty() || it.introDescription.isNotBlank() }
                )
            }
            spliceBackgroundEnrichment()
        }
    }

    fun recordSessionSeconds(seconds: Long) {
        viewModelScope.launch {
            repository.addTimeSpentSeconds(seconds)
        }
    }

    private fun buildDailyPoints(entities: List<DailyUsageEntity>): List<DailyInsightPoint> {
        val map = entities.associateBy { it.dateKey }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("EEE", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)

        return (0..6).map {
            val key = keyFmt.format(cal.time)
            val label = labelFmt.format(cal.time)
            val entry = map[key]
            cal.add(Calendar.DAY_OF_YEAR, 1)
            DailyInsightPoint(
                label = label,
                minutesSpent = ((entry?.secondsSpent ?: 0L) / 60f),
                cardsViewed = entry?.cardsViewed ?: 0
            )
        }
    }

    private fun buildWeeklyPoints(entities: List<DailyUsageEntity>): List<DailyInsightPoint> {
        val map = entities.associateBy { it.dateKey }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        return (3 downTo 0).map { weeksAgo ->
            val endCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -weeksAgo * 7) }
            var totalSeconds = 0L
            var totalCards = 0
            for (d in 0..6) {
                val dayCal = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -d) }
                val entry = map[keyFmt.format(dayCal.time)]
                totalSeconds += entry?.secondsSpent ?: 0L
                totalCards += entry?.cardsViewed ?: 0
            }
            val label = if (weeksAgo == 0) "This Wk" else "${weeksAgo}w ago"
            DailyInsightPoint(
                label = label,
                minutesSpent = totalSeconds / 60f,
                cardsViewed = totalCards
            )
        }
    }

    class Factory(private val repository: FeedRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FeedViewModel(repository) as T
        }
    }
}
