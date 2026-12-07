package com.example

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.example.data.local.AppDatabase
import com.example.data.remote.KnowledgeApiClient
import com.example.data.repository.FeedRepository
import com.example.data.taxonomy.TaxonomyRepository
import okio.Path.Companion.toOkioPath

/**
 * Application entry point configuring shared singletons for networking,
 * Coil 3 image caching, Room persistence, and the knowledge taxonomy engine.
 */
class LearnstagramApp : Application(), SingletonImageLoader.Factory {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val apiClient: KnowledgeApiClient by lazy { KnowledgeApiClient() }
    val taxonomyRepository: TaxonomyRepository by lazy { TaxonomyRepository(this) }
    val imageLoader: ImageLoader by lazy { newImageLoader(this) }

    val feedRepository: FeedRepository by lazy {
        FeedRepository(
            dao = database.learnstagramDao(),
            api = apiClient,
            taxonomy = taxonomyRepository,
            imageLoader = imageLoader
        )
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(KtorNetworkFetcherFactory(apiClient.httpClient))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.14)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("learnstagram_image_cache").toOkioPath())
                    .maxSizeBytes(24L * 1024L * 1024L)
                    .build()
            }
            .build()
    }
}
