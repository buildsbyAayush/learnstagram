package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.SubcomposeAsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.example.R
import com.example.domain.KnowledgeCard
import com.example.domain.UserPreferences
import com.example.ui.FeedUiState
import com.example.ui.components.LearnstagramContainedLoadingIndicator
import com.example.ui.components.ReadMoreSheet
import com.example.ui.components.WelcomeGuideDialog
import com.example.ui.components.WordTappableText
import com.example.ui.theme.DislikeRed
import com.example.ui.theme.DislikeRedContainerDark
import com.example.ui.theme.DislikeRedContainerLight
import com.example.ui.theme.LikeGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Primary vertical-scrolling discovery reel modeled on short-form feeds.
 * Preloads upcoming Coil images, triggers infinite scroll lookahead, supports
 * double-tap Like, long-press word exploration, and lazy Read More expansion.
 */
@Composable
fun LearnstagramFeedScreen(
    uiState: FeedUiState,
    preferences: UserPreferences,
    onPageChanged: (Int) -> Unit,
    onLike: (KnowledgeCard, Boolean) -> Unit,
    onDislike: (KnowledgeCard) -> Unit,
    onReadMore: (KnowledgeCard) -> Unit,
    onDismissReadMore: () -> Unit,
    onWordLongPressed: (String) -> Unit,
    onConsumePendingScroll: () -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleSerendipity: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    onEnsureMore: (Int) -> Unit,
    onDismissWelcome: () -> Unit
) {
    val isDark = preferences.darkModeOverride ?: isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val pagerState = rememberPagerState(
        initialPage = uiState.activeIndex.coerceAtMost((uiState.cards.size - 1).coerceAtLeast(0)),
        pageCount = { uiState.cards.size }
    )

    // Notify ViewModel when current vertical page settles/changes
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                if (uiState.cards.isNotEmpty()) {
                    onPageChanged(page)
                }
            }
    }

    // Handle jumping to newly inserted word-lookup card
    LaunchedEffect(uiState.pendingScrollToPage, uiState.cards.size) {
        val target = uiState.pendingScrollToPage
        if (target != null && target in uiState.cards.indices) {
            pagerState.animateScrollToPage(
                page = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            onConsumePendingScroll()
        }
    }

    // Ensure infinite scroll buffer stays topped up even if user scrolls rapidly
    LaunchedEffect(pagerState.currentPage, uiState.cards.size) {
        if (uiState.cards.isNotEmpty() && uiState.cards.size - pagerState.currentPage <= 6) {
            onEnsureMore(pagerState.currentPage)
        }
    }

    // Preload downsampled images for the next 2 upcoming cards with Coil 3
    LaunchedEffect(pagerState.currentPage, uiState.cards) {
        listOf(pagerState.currentPage + 1, pagerState.currentPage + 2).forEach { idx ->
            uiState.cards.getOrNull(idx)?.imageUrls?.forEach { url ->
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .size(800, 800)
                    .precision(Precision.INEXACT)
                    .build()
                context.imageLoader.enqueue(req)
            }
        }
    }

    var heartBurstTimestamp by remember { mutableLongStateOf(0L) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (uiState.cards.isNotEmpty()) {
                val activeCard = uiState.cards.getOrNull(pagerState.currentPage)
                FeedBottomActionBar(
                    isDark = isDark,
                    isLiked = activeCard?.isLiked == true,
                    onDislike = {
                        val current = uiState.cards.getOrNull(pagerState.currentPage) ?: return@FeedBottomActionBar
                        onDislike(current)
                        if (pagerState.currentPage + 1 < uiState.cards.size) {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = pagerState.currentPage + 1,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    },
                    onLike = {
                        val current = uiState.cards.getOrNull(pagerState.currentPage) ?: return@FeedBottomActionBar
                        onLike(current, false)
                        if (pagerState.currentPage + 1 < uiState.cards.size) {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = pagerState.currentPage + 1,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    },
                    onReadMore = {
                        val current = uiState.cards.getOrNull(pagerState.currentPage) ?: return@FeedBottomActionBar
                        onReadMore(current)
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when {
                uiState.isLoadingInitial -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LearnstagramContainedLoadingIndicator()
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.loading_knowledge),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                uiState.cards.isEmpty() && uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.error_feed),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.testTag("retry_feed_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                }

                else -> {
                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val card = uiState.cards[pageIndex]
                        val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction

                        LearnstagramTopicCard(
                            card = card,
                            pageOffset = pageOffset,
                            onDoubleTapLike = {
                                onLike(card, true)
                                heartBurstTimestamp = System.currentTimeMillis()
                            },
                            onWordLongPressed = onWordLongPressed
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.isLoadingMore && pagerState.currentPage >= uiState.cards.lastIndex - 1,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(100.dp),
                            tonalElevation = 4.dp
                        ) {
                            Text(
                                text = "Loading more discoveries…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Top Overlay Bar: Left = Dark/Light Toggle | Right = Serendipity + Settings
            TopOverlayControls(
                isDark = isDark,
                serendipityMode = preferences.serendipityMode,
                onToggleTheme = { onToggleTheme(isDark) },
                onToggleSerendipity = onToggleSerendipity,
                onOpenSettings = onOpenSettings,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            // Word Lookup Floating Banner
            AnimatedVisibility(
                visible = uiState.wordLookupBanner != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(100.dp),
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = uiState.wordLookupBanner.orEmpty(),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Double-Tap Heart Burst Overlay
            DoubleTapHeartOverlay(
                triggerTimestamp = heartBurstTimestamp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }

    // Lazy "Read More" Modal Sheet
    val readMoreCard = uiState.readMoreCard
    if (readMoreCard != null) {
        ReadMoreSheet(
            card = readMoreCard,
            onWordLongPressed = { word ->
                onDismissReadMore()
                onWordLongPressed(word)
            },
            onDismiss = onDismissReadMore
        )
    }

    // First-time Welcome Guide for gestures & personalized recommendations
    if (!preferences.hasSeenWelcome) {
        WelcomeGuideDialog(onDismiss = onDismissWelcome)
    }
}

@Composable
private fun TopOverlayControls(
    isDark: Boolean,
    serendipityMode: Boolean,
    onToggleTheme: () -> Unit,
    onToggleSerendipity: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
            tonalElevation = 4.dp
        ) {
            FilledTonalIconButton(
                onClick = onToggleTheme,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.toggle_theme_desc)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onToggleSerendipity,
                shape = RoundedCornerShape(100.dp),
                color = if (serendipityMode) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
                },
                contentColor = if (serendipityMode) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                tonalElevation = 4.dp,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("serendipity_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.toggle_serendipity_desc),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (serendipityMode) {
                            stringResource(R.string.serendipity_mode_on)
                        } else {
                            stringResource(R.string.serendipity_mode_off)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                tonalElevation = 4.dp
            ) {
                FilledTonalIconButton(
                    onClick = onOpenSettings,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.open_settings_desc)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearnstagramTopicCard(
    card: KnowledgeCard,
    pageOffset: Float,
    onDoubleTapLike: () -> Unit,
    onWordLongPressed: (String) -> Unit
) {
    val scale = lerp(1f, 0.94f, abs(pageOffset).coerceIn(0f, 1f))
    val alpha = lerp(1f, 0.45f, abs(pageOffset).coerceIn(0f, 1f))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .pointerInput(card.id) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTapLike() }
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 64.dp, start = 16.dp, end = 16.dp, bottom = 10.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color(card.source.badgeColorHex).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = card.source.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(card.source.badgeColorHex),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = card.contentType,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            text = card.taxonomyPath ?: card.reasonTag,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = null,
                    modifier = Modifier.height(26.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            WordTappableText(
                text = card.title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                onWordLongPressed = onWordLongPressed,
                onDoubleTap = { onDoubleTapLike() },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomStart = 34.dp,
                    bottomEnd = 34.dp
                ),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
            ) {
                if (card.imageUrls.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainerLow,
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Media cleared after 20 posts",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    val imagePagerState = rememberPagerState(pageCount = { card.imageUrls.size })
                    Box(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = imagePagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { imgIdx ->
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(card.imageUrls[imgIdx])
                                    .size(800, 800)
                                    .precision(Precision.INEXACT)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = card.title,
                                contentScale = ContentScale.Crop,
                                loading = {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        LearnstagramContainedLoadingIndicator()
                                    }
                                },
                                error = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surfaceContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Explore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(42.dp)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(card.id) {
                                        detectTapGestures(onDoubleTap = { onDoubleTapLike() })
                                    }
                            )
                        }

                        if (card.imageUrls.size > 1) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                repeat(card.imageUrls.size) { dotIdx ->
                                    val selected = imagePagerState.currentPage == dotIdx
                                    Box(
                                        modifier = Modifier
                                            .height(7.dp)
                                            .width(if (selected) 22.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) Color.White else Color.White.copy(alpha = 0.5f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.58f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    WordTappableText(
                        text = card.introDescription.ifBlank {
                            "Summary cleared from ephemeral cache after scrolling past 20 posts. Tap Read more to re-fetch."
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        onWordLongPressed = onWordLongPressed,
                        onDoubleTap = { onDoubleTapLike() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.word_lookup_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedBottomActionBar(
    isDark: Boolean,
    isLiked: Boolean,
    onDislike: () -> Unit,
    onLike: () -> Unit,
    onReadMore: () -> Unit
) {
    var likePressed by remember { mutableStateOf(false) }
    val likeScale by animateFloatAsState(
        targetValue = if (likePressed) 1.18f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "likeScale"
    )

    LaunchedEffect(likePressed) {
        if (likePressed) {
            delay(180)
            likePressed = false
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onDislike,
                shape = RoundedCornerShape(20.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (isDark) DislikeRedContainerDark else DislikeRedContainerLight,
                    contentColor = DislikeRed
                ),
                modifier = Modifier
                    .size(58.dp)
                    .testTag("dislike_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.dislike_desc),
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledIconButton(
                    onClick = {
                        likePressed = true
                        onLike()
                    },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = LikeGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(62.dp)
                        .graphicsLayer {
                            scaleX = likeScale
                            scaleY = likeScale
                        }
                        .testTag("like_button")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.like_desc),
                        modifier = Modifier.size(28.dp)
                    )
                }

                FilledTonalButton(
                    onClick = onReadMore,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("read_more_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = stringResource(R.string.read_more_desc),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.read_more),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun DoubleTapHeartOverlay(
    triggerTimestamp: Long,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    val scale = remember { Animatable(0.4f) }

    LaunchedEffect(triggerTimestamp) {
        if (triggerTimestamp > 0L) {
            visible = true
            scale.snapTo(0.4f)
            scale.animateTo(
                targetValue = 1.25f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            delay(380)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.6f),
        exit = fadeOut() + scaleOut(targetScale = 1.35f),
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = LikeGreen.copy(alpha = 0.92f),
            shadowElevation = 12.dp,
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(56.dp)
                )
            }
        }
    }
}
