package com.example

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.core.common.KarlukLocalLogger
import com.example.core.security.KarlukCryptoVault
import com.example.data.backup.DataSovereigntyManager
import com.example.data.database.KarlukDatabase
import com.example.data.datastore.UserPreferencesRepository
import com.example.data.media.MediaScanner
import com.example.data.repository.MusicRepository
import com.example.playback.audio.KarlukAudioProcessor
import com.example.playback.controller.PlaybackController
import com.example.playback.effects.AudioEffectsManager

/**
 * Dependency container using thread-safe lazy initialization so cold startup stays fast
 * and non-blocking on the UI thread.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val logger: KarlukLocalLogger by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        KarlukLocalLogger(appContext)
    }
    val cryptoVault: KarlukCryptoVault by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        KarlukCryptoVault(appContext)
    }
    val database: KarlukDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        KarlukDatabase.getInstance(appContext)
    }
    val preferencesRepository: UserPreferencesRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        UserPreferencesRepository(appContext)
    }
    val mediaScanner: MediaScanner by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        MediaScanner(appContext)
    }
    val musicRepository: MusicRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        MusicRepository(
            context = appContext,
            dao = database.karlukDao(),
            mediaScanner = mediaScanner
        )
    }
    val audioProcessor: KarlukAudioProcessor by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        KarlukAudioProcessor()
    }
    val audioEffectsManager: AudioEffectsManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AudioEffectsManager(audioProcessor)
    }
    val playbackController: PlaybackController by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PlaybackController(
            context = appContext,
            musicRepository = musicRepository,
            preferencesRepository = preferencesRepository
        )
    }
    val dataSovereigntyManager: DataSovereigntyManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DataSovereigntyManager(
            context = appContext,
            database = database,
            preferencesRepository = preferencesRepository,
            cryptoVault = cryptoVault
        )
    }
}

class KarlukMp3ProApp : Application(), ImageLoaderFactory {
    val container: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Zero eager DB/network/disk work on Application.onCreate() for fast cold startup
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .allowRgb565(true)
        .crossfade(false)
        .respectCacheHeaders(false)
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(0.18)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("karluk_art_cache"))
                .maxSizeBytes(32L * 1024L * 1024L)
                .build()
        }
        .build()
}
