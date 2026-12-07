package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.FeedViewModel
import com.example.ui.screens.LearnstagramFeedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LearnstagramTheme
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object FeedRoute

@Serializable
object SettingsRoute

class MainActivity : ComponentActivity() {

    private val viewModel: FeedViewModel by viewModels {
        FeedViewModel.Factory((application as LearnstagramApp).feedRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val dailyInsights by viewModel.dailyInsights.collectAsStateWithLifecycle()
            val weeklyInsights by viewModel.weeklyInsights.collectAsStateWithLifecycle()

            val isDark = preferences.darkModeOverride ?: isSystemInDarkTheme()
            val lifecycleOwner = LocalLifecycleOwner.current

            // Track foreground time spent on the app for Daily & Weekly insights
            var isResumed = true
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> isResumed = true
                        Lifecycle.Event.ON_PAUSE -> isResumed = false
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(Unit) {
                while (true) {
                    delay(5_000)
                    if (isResumed) {
                        viewModel.recordSessionSeconds(5L)
                    }
                }
            }

            LearnstagramTheme(darkTheme = isDark) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = FeedRoute
                ) {
                    composable<FeedRoute> {
                        LearnstagramFeedScreen(
                            uiState = uiState,
                            preferences = preferences,
                            onPageChanged = viewModel::onPageChanged,
                            onLike = viewModel::likeCard,
                            onDislike = viewModel::dislikeCard,
                            onReadMore = viewModel::openReadMore,
                            onDismissReadMore = viewModel::dismissReadMore,
                            onWordLongPressed = viewModel::jumpToNearestCardForWord,
                            onConsumePendingScroll = viewModel::consumePendingScroll,
                            onToggleTheme = viewModel::toggleDarkMode,
                            onToggleSerendipity = viewModel::toggleSerendipityMode,
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onRetry = viewModel::loadInitialFeed,
                            onEnsureMore = viewModel::ensureBufferAhead,
                            onDismissWelcome = viewModel::dismissWelcomeGuide
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            preferences = preferences,
                            primaryCategories = viewModel.primaryCategories,
                            specializedCategories = viewModel.specializedCategories,
                            dailyInsights = dailyInsights,
                            weeklyInsights = weeklyInsights,
                            activeCachedCount = uiState.activeCachedCount,
                            purgedPostsCount = uiState.purgedPostsCount,
                            onBack = { navController.popBackStack() },
                            onAddInterest = viewModel::addInterest,
                            onRemoveInterest = viewModel::removeInterest,
                            onToggleCategory = viewModel::toggleCategory,
                            onToggleField = viewModel::toggleField,
                            onClearSelectedFields = viewModel::clearSelectedFields,
                            onToggleSource = viewModel::toggleSource,
                            onSelectCountry = viewModel::selectCountry,
                            onSelectAgeCategory = viewModel::selectAgeCategory,
                            onPurgeCacheNow = viewModel::manualPurgeCacheNow
                        )
                    }
                }
            }
        }
    }
}
