package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.KarlukTheme
import com.example.core.navigation.KarlukNavHost
import com.example.data.datastore.UserPreferencesRepository
import com.example.localization.LocaleHelper
import com.example.playback.service.KarlukPlaybackService
import com.example.ui.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as KarlukMp3ProApp).container)
    }

    private var openNowPlayingSignal by mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        val wrapped = runCatching {
            val savedLanguage = UserPreferencesRepository(newBase).getSavedLanguageSync()
            LocaleHelper.wrapContext(newBase, savedLanguage)
        }.getOrDefault(newBase)
        super.attachBaseContext(wrapped)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching { handleIncomingIntent(intent) }

        setContent {
            val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
            val layoutDirection = LocaleHelper.layoutDirectionFor(userSettings.language)

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                KarlukTheme(settings = userSettings) {
                    KarlukNavHost(
                        viewModel = viewModel,
                        openNowPlayingSignal = openNowPlayingSignal,
                        onLanguageChanged = { language ->
                            viewModel.setLanguage(language) {
                                if (!isFinishing && !isDestroyed) {
                                    runCatching { recreate() }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        runCatching { viewModel.onAppForegrounded() }
    }

    override fun onPause() {
        super.onPause()
        runCatching { viewModel.setVisualizerActive(false) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runCatching { handleIncomingIntent(intent) }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(KarlukPlaybackService.EXTRA_OPEN_NOW_PLAYING, false)) {
            openNowPlayingSignal++
        }
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uris = extractUrisFromIntent(intent)
                if (uris.size == 1) {
                    viewModel.playExternalUri(uris.first())
                    openNowPlayingSignal++
                } else if (uris.size > 1) {
                    viewModel.importAudioFiles(uris, playImmediately = true)
                    openNowPlayingSignal++
                }
            }
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extractUrisFromIntent(intent)
                if (uris.size == 1) {
                    viewModel.playExternalUri(uris.first())
                    openNowPlayingSignal++
                } else if (uris.size > 1) {
                    viewModel.importAudioFiles(uris, playImmediately = true)
                    openNowPlayingSignal++
                }
            }
        }
    }

    private fun extractUrisFromIntent(intent: Intent): List<Uri> {
        val uris = LinkedHashSet<Uri>()
        intent.data?.let { uris.add(it) }

        val singleExtra: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        singleExtra?.let { uris.add(it) }

        val multiExtra: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
        }
        multiExtra?.forEach { uris.add(it) }

        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { uris.add(it) }
            }
        }
        return uris.toList()
    }
}
