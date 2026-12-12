package com.example.core.navigation

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.core.designsystem.KarlukBackground
import com.example.core.designsystem.LocalKarlukTokens
import com.example.core.designsystem.LocalSpectrumFlow
import com.example.core.designsystem.MiniPlayerBar
import com.example.core.designsystem.UyghurCulturalNavIcon
import com.example.core.designsystem.UyghurNavIconType
import com.example.core.designsystem.uyghurNavIconAccent
import com.example.core.designsystem.localizedAlbumName
import com.example.core.designsystem.localizedArtistName
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeAtmosphere
import com.example.feature.equalizer.EqualizerScreen
import com.example.feature.favorites.FavoritesScreen
import com.example.feature.files.AddFilesScreen
import com.example.feature.files.FilteredMusicScreen
import com.example.feature.home.HomeDashboardScreen
import com.example.feature.library.CollectionDetailScreen
import com.example.feature.library.LibraryScreen
import com.example.feature.lyrics.LyricsScreen
import com.example.feature.nowplaying.NowPlayingScreen
import com.example.feature.queue.HistoryScreen
import com.example.feature.queue.QueueScreen
import com.example.feature.queue.SleepTimerScreen
import com.example.feature.search.SearchScreen
import com.example.feature.settings.AboutScreen
import com.example.feature.settings.AppUpdateScreen
import com.example.feature.settings.DataSovereigntyScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.StorageInfoScreen
import com.example.feature.settings.ThemeStudioScreen
import com.example.feature.settings.TrashScreen
import com.example.feature.splash.OnboardingScreen
import com.example.feature.splash.SplashScreen
import com.example.ui.MainViewModel
import kotlinx.coroutines.launch

private data class BottomTabItem(
    val pageIndex: Int,
    val culturalIcon: UyghurNavIconType,
    val labelRes: Int,
    val testTag: String
)

private object LaunchRecreateState {
    var skipIntroOnce: Boolean = false
    var restoreSettingsTabOnce: Boolean = false
}

@Composable
fun KarlukNavHost(
    viewModel: MainViewModel,
    openNowPlayingSignal: Int,
    onLanguageChanged: (AppLanguage) -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val tokens = LocalKarlukTokens.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val pendingDeleteRequest by viewModel.pendingDeleteRequest.collectAsStateWithLifecycle()

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var onboardingPermissionDenied by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, audioPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = ContextCompat.checkSelfPermission(
                    context,
                    audioPermission
                ) == PackageManager.PERMISSION_GRANTED
                val transitionedToGranted = !hasAudioPermission && grantedNow
                hasAudioPermission = grantedNow
                if (grantedNow) {
                    onboardingPermissionDenied = false
                    viewModel.onAudioPermissionResumed(transitionedToGranted)
                    if (navController.currentDestination?.hasRoute<AppRoute.Onboarding>() == true) {
                        viewModel.setOnboardingCompleted(true)
                        runCatching {
                            navController.navigate(AppRoute.MainPager) {
                                popUpTo(AppRoute.Onboarding) { inclusive = true }
                            }
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionsToRequest = buildList {
        add(audioPermission)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[audioPermission] == true
        hasAudioPermission = granted
        val onOnboarding = navController.currentDestination?.hasRoute<AppRoute.Onboarding>() == true
        if (granted) {
            onboardingPermissionDenied = false
            viewModel.onAudioPermissionGranted()
            if (onOnboarding) {
                viewModel.setOnboardingCompleted(true)
                runCatching {
                    navController.navigate(AppRoute.MainPager) {
                        popUpTo(AppRoute.Onboarding) { inclusive = true }
                    }
                }
            }
        } else if (onOnboarding) {
            onboardingPermissionDenied = true
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.permission_denied_desc))
            }
        }
    }

    val onboardingSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.addSafFolder(uri)
            viewModel.setOnboardingCompleted(true)
            runCatching {
                navController.navigate(AppRoute.MainPager) {
                    popUpTo(AppRoute.Onboarding) { inclusive = true }
                }
            }
        }
    }

    val systemDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onSystemDeleteResult(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(pendingDeleteRequest) {
        val req = pendingDeleteRequest ?: return@LaunchedEffect
        runCatching {
            systemDeleteLauncher.launch(IntentSenderRequest.Builder(req.first).build())
        }.onFailure {
            viewModel.onSystemDeleteResult(false)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(openNowPlayingSignal) {
        if (openNowPlayingSignal > 0 && viewModel.playbackState.value.currentSong != null) {
            runCatching { navController.navigate(AppRoute.NowPlaying) }
        }
    }

    val topLevelTabs = remember {
        listOf(
            BottomTabItem(0, UyghurNavIconType.HOME, R.string.nav_home, "nav_home"),
            BottomTabItem(1, UyghurNavIconType.NASHEEDS, R.string.nav_library, "nav_library"),
            BottomTabItem(2, UyghurNavIconType.FAVORITES, R.string.nav_favorites, "nav_favorites"),
            BottomTabItem(3, UyghurNavIconType.ADD, R.string.nav_add_files, "nav_add_files"),
            BottomTabItem(4, UyghurNavIconType.SETTINGS, R.string.nav_settings, "nav_settings")
        )
    }

    val initialPage = remember {
        if (LaunchRecreateState.restoreSettingsTabOnce) {
            LaunchRecreateState.restoreSettingsTabOnce = false
            4
        } else {
            0
        }
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { topLevelTabs.size })

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevelRoute = currentDestination?.hasRoute<AppRoute.MainPager>() == true
    val isHomeRoute = isTopLevelRoute && pagerState.currentPage == 0
    val isNowPlayingRoute = currentDestination?.hasRoute<AppRoute.NowPlaying>() == true
    val wantsVisualizer = isTopLevelRoute ||
        isNowPlayingRoute ||
        currentDestination?.hasRoute<AppRoute.Search>() == true ||
        currentDestination?.hasRoute<AppRoute.Queue>() == true ||
        currentDestination?.hasRoute<AppRoute.History>() == true ||
        currentDestination?.hasRoute<AppRoute.AlbumDetail>() == true ||
        currentDestination?.hasRoute<AppRoute.ArtistDetail>() == true ||
        currentDestination?.hasRoute<AppRoute.FolderDetail>() == true ||
        currentDestination?.hasRoute<AppRoute.PlaylistDetail>() == true

    val latestWantsVisualizer by rememberUpdatedState(wantsVisualizer)
    LaunchedEffect(wantsVisualizer) {
        viewModel.setVisualizerActive(wantsVisualizer)
    }
    DisposableEffect(lifecycleOwner) {
        val vizObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.setVisualizerActive(latestWantsVisualizer)
                Lifecycle.Event.ON_PAUSE -> viewModel.setVisualizerActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(vizObserver)
        onDispose { lifecycleOwner.lifecycle.removeObserver(vizObserver) }
    }

    fun navigateTopLevelPage(pageIndex: Int) {
        val target = pageIndex.coerceIn(0, topLevelTabs.lastIndex)
        if (isTopLevelRoute) {
            coroutineScope.launch {
                pagerState.animateScrollToPage(target)
            }
        } else {
            coroutineScope.launch {
                pagerState.scrollToPage(target)
                navController.navigate(AppRoute.MainPager) {
                    popUpTo<AppRoute.MainPager> { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
    }

    CompositionLocalProvider(LocalSpectrumFlow provides viewModel.spectrumFlow) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        KarlukBackground {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && isTopLevelRoute) {
                    NavigationRail(
                        containerColor = tokens.navBarSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .border(0.8.dp, tokens.glassBorder)
                    ) {
                        Spacer(Modifier.weight(1f))
                        topLevelTabs.forEach { tab ->
                            val selected = pagerState.currentPage == tab.pageIndex
                            val activeLabelColor = uyghurNavIconAccent(tab.culturalIcon, tokens.isLightTheme)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevelPage(tab.pageIndex) },
                                icon = {
                                    UyghurCulturalNavIcon(
                                        type = tab.culturalIcon,
                                        tint = activeLabelColor,
                                        selected = selected,
                                        isLightTheme = tokens.isLightTheme,
                                        size = 24.dp
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = activeLabelColor,
                                    selectedTextColor = activeLabelColor,
                                    unselectedIconColor = activeLabelColor.copy(alpha = 0.85f),
                                    unselectedTextColor = tokens.textSecondary,
                                    indicatorColor = activeLabelColor.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (isTopLevelRoute) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (!useRail) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                            ) {
                                if (!isHomeRoute) {
                                    MiniPlayerBarHost(
                                        viewModel = viewModel,
                                        onOpenNowPlaying = { navController.navigate(AppRoute.NowPlaying) },
                                        onOpenQueue = { navController.navigate(AppRoute.Queue) }
                                    )
                                }

                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = tokens.navBarSurface,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier.border(0.6.dp, tokens.glassBorder)
                                    ) {
                                        topLevelTabs.forEach { tab ->
                                            val selected = pagerState.currentPage == tab.pageIndex
                                            val activeLabelColor = uyghurNavIconAccent(tab.culturalIcon, tokens.isLightTheme)
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateTopLevelPage(tab.pageIndex) },
                                                icon = {
                                                    UyghurCulturalNavIcon(
                                                        type = tab.culturalIcon,
                                                        tint = activeLabelColor,
                                                        selected = selected,
                                                        isLightTheme = tokens.isLightTheme,
                                                        size = 24.dp
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = stringResource(tab.labelRes),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = activeLabelColor,
                                                    selectedTextColor = activeLabelColor,
                                                    unselectedIconColor = activeLabelColor.copy(alpha = 0.85f),
                                                    unselectedTextColor = tokens.textSecondary,
                                                    indicatorColor = activeLabelColor.copy(alpha = 0.22f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag(tab.testTag)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoute.Splash
                        ) {
                            composable<AppRoute.Splash> {
                                val safFolders by viewModel.safFolders.collectAsStateWithLifecycle()
                                val skipOnce = remember {
                                    LaunchRecreateState.skipIntroOnce.also {
                                        LaunchRecreateState.skipIntroOnce = false
                                    }
                                }
                                val onboardingSatisfied = userSettings.onboardingCompleted &&
                                    (hasAudioPermission || safFolders.isNotEmpty())
                                SplashScreen(
                                    onboardingCompleted = onboardingSatisfied,
                                    skipIntroOnce = skipOnce,
                                    onNavigateToOnboarding = {
                                        if (navController.currentDestination?.hasRoute<AppRoute.Splash>() == true) {
                                            runCatching {
                                                navController.navigate(AppRoute.Onboarding) {
                                                    popUpTo(AppRoute.Splash) { inclusive = true }
                                                }
                                            }
                                        }
                                    },
                                    onNavigateToHome = {
                                        if (navController.currentDestination?.hasRoute<AppRoute.Splash>() == true) {
                                            runCatching {
                                                navController.navigate(AppRoute.MainPager) {
                                                    popUpTo(AppRoute.Splash) { inclusive = true }
                                                }
                                            }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.Onboarding> {
                                OnboardingScreen(
                                    currentLanguage = userSettings.language,
                                    permissionDenied = onboardingPermissionDenied,
                                    onSelectLanguage = { lang ->
                                        LaunchRecreateState.skipIntroOnce = true
                                        onLanguageChanged(lang)
                                    },
                                    onRequestAudioPermission = {
                                        if (hasAudioPermission) {
                                            onboardingPermissionDenied = false
                                            viewModel.setOnboardingCompleted(true)
                                            viewModel.rescanMedia()
                                            runCatching {
                                                navController.navigate(AppRoute.MainPager) {
                                                    popUpTo(AppRoute.Onboarding) { inclusive = true }
                                                }
                                            }
                                        } else {
                                            runCatching { permissionLauncher.launch(permissionsToRequest) }
                                        }
                                    },
                                    onOpenAppSettings = {
                                        runCatching {
                                            val settingsIntent = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            ).apply {
                                                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(settingsIntent)
                                        }
                                    },
                                    onPickSafFolder = {
                                        runCatching { onboardingSafLauncher.launch(null) }
                                    }
                                )
                            }

                            composable<AppRoute.MainPager> {
                                BackHandler(enabled = pagerState.currentPage != 0) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(0)
                                    }
                                }

                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 1,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("main_horizontal_pager")
                                ) { page ->
                                    when (page) {
                                        0 -> {
                                            val playbackState by viewModel.stablePlaybackState.collectAsStateWithLifecycle()
                                            val allSongsCount by viewModel.allSongsCount.collectAsStateWithLifecycle()
                                            val historySongs by viewModel.historySongs.collectAsStateWithLifecycle()
                                            val isNightMode = userSettings.themeAtmosphere != ThemeAtmosphere.SILVER_FROST
                                            HomeDashboardScreen(
                                                playbackState = playbackState,
                                                playbackPositionFlow = viewModel.playbackPositionFlow,
                                                spectrumFlow = viewModel.spectrumFlow,
                                                allSongsCount = allSongsCount,
                                                recentSongs = historySongs,
                                                isHomeActive = isHomeRoute,
                                                onOpenNowPlaying = { navController.navigate(AppRoute.NowPlaying) },
                                                onOpenSearch = { navController.navigate(AppRoute.Search) },
                                                onOpenSettings = { navigateTopLevelPage(4) },
                                                onOpenLibrary = { navigateTopLevelPage(1) },
                                                onOpenFavorites = { navigateTopLevelPage(2) },
                                                onOpenEqualizer = { navController.navigate(AppRoute.Equalizer) },
                                                onOpenAddFiles = { navigateTopLevelPage(3) },
                                                onOpenHistory = { navController.navigate(AppRoute.History(selectToClear = false)) },
                                                isNightMode = isNightMode,
                                                onToggleDayNight = {
                                                    viewModel.setThemeAtmosphere(
                                                        if (isNightMode) ThemeAtmosphere.SILVER_FROST else ThemeAtmosphere.DEEP_NAVY
                                                    )
                                                },
                                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                                onSkipNext = { viewModel.skipToNext() },
                                                onSkipPrev = { viewModel.skipToPrevious() },
                                                onSeekTo = { viewModel.seekTo(it) },
                                                onToggleShuffle = { viewModel.toggleShuffle() },
                                                onCycleRepeat = { viewModel.cycleRepeatMode() },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onChangeSpeed = { viewModel.setPlaybackSpeed(it) },
                                                onPlaySong = { list, idx -> viewModel.playSongs(list, idx) },
                                                onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                                onDeleteHeroSong = { viewModel.removeSongFromLibrary(it) },
                                                onDeleteRecentSong = { viewModel.removeSongFromHistory(it) },
                                                onClearRecentHistory = { viewModel.clearHistory() },
                                                onMoveRecentSong = { id, delta -> viewModel.moveRecentSong(id, delta) }
                                            )
                                        }

                                        1 -> {
                                            val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
                                            val albums by viewModel.albums.collectAsStateWithLifecycle()
                                            val artists by viewModel.artists.collectAsStateWithLifecycle()
                                            val folders by viewModel.folders.collectAsStateWithLifecycle()
                                            val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                            val historySongs by viewModel.historySongs.collectAsStateWithLifecycle()
                                            val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                            val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
                                            val filteredMusicSongs by viewModel.filteredMusicSongs.collectAsStateWithLifecycle()
                                            LibraryScreen(
                                                allSongs = allSongs,
                                                albums = albums,
                                                artists = artists,
                                                folders = folders,
                                                playlists = playlists,
                                                historySongs = historySongs,
                                                activeSongId = activeSongState.first,
                                                isPlaying = activeSongState.second && isTopLevelRoute && pagerState.currentPage == 1,
                                                isScanning = isScanning,
                                                hasAudioPermission = hasAudioPermission,
                                                onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                                                onRescan = { viewModel.rescanMedia() },
                                                onOpenSearch = { navController.navigate(AppRoute.Search) },
                                                onOpenAddFiles = { navigateTopLevelPage(3) },
                                                onOpenAlbum = { name -> navController.navigate(AppRoute.AlbumDetail(name)) },
                                                onOpenArtist = { name -> navController.navigate(AppRoute.ArtistDetail(name)) },
                                                onOpenFolder = { f -> navController.navigate(AppRoute.FolderDetail(f.path, f.name)) },
                                                onOpenPlaylist = { id -> navController.navigate(AppRoute.PlaylistDetail(id)) },
                                                onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                                onShuffleSongs = { list -> viewModel.shuffleAndPlay(list) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onBatchFavorite = { viewModel.addSongsToFavorites(it) },
                                                onPlayNext = { viewModel.playNext(it) },
                                                onAddToQueue = { viewModel.addToQueue(it) },
                                                onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                                onRenamePlaylist = { pid, name -> viewModel.renamePlaylist(pid, name) },
                                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                                onAddToPlaylist = { pid, ids -> viewModel.addSongsToPlaylist(pid, ids) },
                                                onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                                onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) },
                                                onBatchRemoveFromLibrary = { viewModel.removeSongsFromLibrary(it) },
                                                filteredMusicCount = filteredMusicSongs.size,
                                                onOpenFilteredMusic = { navController.navigate(AppRoute.FilteredMusic) },
                                                sortOption = userSettings.librarySortOption,
                                                onSortOptionChange = { viewModel.setLibrarySortOption(it) }
                                            )
                                        }

                                        2 -> {
                                            val favoriteSongs by viewModel.favoriteSongs.collectAsStateWithLifecycle()
                                            val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                            val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                            FavoritesScreen(
                                                favoriteSongs = favoriteSongs,
                                                playlists = playlists,
                                                activeSongId = activeSongState.first,
                                                isPlaying = activeSongState.second && isTopLevelRoute && pagerState.currentPage == 2,
                                                onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                                onShuffleSongs = { list -> viewModel.shuffleAndPlay(list) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onPlayNext = { viewModel.playNext(it) },
                                                onAddToQueue = { viewModel.addToQueue(it) },
                                                onAddToPlaylist = { pid, ids -> viewModel.addSongsToPlaylist(pid, ids) },
                                                onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                                onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                                onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                                            )
                                        }

                                        3 -> {
                                            val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
                                            val safFolders by viewModel.safFolders.collectAsStateWithLifecycle()
                                            val excludedFolders by viewModel.excludedFolders.collectAsStateWithLifecycle()
                                            val folders by viewModel.folders.collectAsStateWithLifecycle()
                                            val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
                                            val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
                                            val filteredMusicSongs by viewModel.filteredMusicSongs.collectAsStateWithLifecycle()
                                            val importedSongs = remember(allSongs) {
                                                allSongs.filter {
                                                    it.folderPath == "saf_imports" ||
                                                        it.folderPath == "imported_audio" ||
                                                        (it.isSafTrack && it.folderPath == "external")
                                                }
                                            }
                                            AddFilesScreen(
                                                safFolders = safFolders,
                                                excludedFolders = excludedFolders,
                                                deviceFolders = folders,
                                                importedSongs = importedSongs,
                                                storageStats = storageStats,
                                                isScanning = isScanning,
                                                hasAudioPermission = hasAudioPermission,
                                                onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                                                onRescanMedia = { viewModel.rescanMedia() },
                                                onImportAudioFiles = { uris -> viewModel.importAudioFiles(uris, playImmediately = true) },
                                                onAddSafFolder = { uri -> viewModel.addSafFolder(uri) },
                                                onRemoveSafFolder = { viewModel.removeSafFolder(it) },
                                                onRemoveAllSafFolders = { viewModel.removeAllSafFolders() },
                                                onExcludeFolder = { path, name -> viewModel.excludeFolder(path, name) },
                                                onRestoreExcludedFolder = { viewModel.restoreFolder(it) },
                                                onPlaySong = { list, idx -> viewModel.playSongs(list, idx) },
                                                onRemoveImportedSong = { viewModel.removeSongFromLibrary(it) },
                                                onRemoveAllImportedSongs = { viewModel.removeSongsFromLibrary(it) },
                                                onOpenFolderDetail = { f -> navController.navigate(AppRoute.FolderDetail(f.path, f.name)) },
                                                onOpenStorageInfo = { navController.navigate(AppRoute.StorageInfo) },
                                                filteredMusicCount = filteredMusicSongs.size,
                                                onOpenFilteredMusic = { navController.navigate(AppRoute.FilteredMusic) }
                                            )
                                        }

                                        else -> {
                                            val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
                                            val trashItems by viewModel.trashItems.collectAsStateWithLifecycle()
                                            val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
                                            SettingsScreen(
                                                settings = userSettings,
                                                sleepTimerRemainingMs = sleepTimerState.first,
                                                sleepAfterCurrentTrack = sleepTimerState.second,
                                                trashCount = trashItems.size,
                                                isCheckingUpdate = isCheckingUpdate,
                                                onSelectLanguage = { lang ->
                                                    LaunchRecreateState.skipIntroOnce = true
                                                    LaunchRecreateState.restoreSettingsTabOnce = true
                                                    onLanguageChanged(lang)
                                                },
                                                onToggleDayNight = { night ->
                                                    viewModel.setThemeAtmosphere(
                                                        if (night) ThemeAtmosphere.DEEP_NAVY else ThemeAtmosphere.SILVER_FROST
                                                    )
                                                },
                                                onOpenThemeStudio = { navController.navigate(AppRoute.ThemeStudio) },
                                                onOpenEqualizer = { navController.navigate(AppRoute.Equalizer) },
                                                onOpenSleepTimer = { navController.navigate(AppRoute.SleepTimer) },
                                                onOpenStorageInfo = { navController.navigate(AppRoute.StorageInfo) },
                                                onOpenTrash = { navController.navigate(AppRoute.Trash) },
                                                onCheckUpdates = { navController.navigate(AppRoute.AppUpdate) },
                                                onOpenAbout = { navController.navigate(AppRoute.About) },
                                                onToggleResumePlayback = { viewModel.setResumePlayback(it) },
                                                onToggleGapless = { viewModel.setGaplessPlayback(it) },
                                                onToggleAutoScan = { viewModel.setAutoScanOnStartup(it) },
                                                onClearHistory = { navController.navigate(AppRoute.History(selectToClear = true)) }
                                            )
                                        }
                                    }
                                }
                            }

                            composable<AppRoute.NowPlaying> {
                                val playbackState by viewModel.stablePlaybackState.collectAsStateWithLifecycle()
                                NowPlayingScreen(
                                    playbackState = playbackState,
                                    playbackPositionFlow = viewModel.playbackPositionFlow,
                                    spectrumFlow = viewModel.spectrumFlow,
                                    onBack = { navController.popBackStack() },
                                    onTogglePlayPause = { viewModel.togglePlayPause() },
                                    onSkipNext = { viewModel.skipToNext() },
                                    onSkipPrev = { viewModel.skipToPrevious() },
                                    onSeekTo = { viewModel.seekTo(it) },
                                    onToggleShuffle = { viewModel.toggleShuffle() },
                                    onCycleRepeat = { viewModel.cycleRepeatMode() },
                                    onChangeSpeed = { viewModel.setPlaybackSpeed(it) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onRetry = { viewModel.retryPlayback() },
                                    onOpenLyrics = { navController.navigate(AppRoute.Lyrics) },
                                    onOpenQueue = { navController.navigate(AppRoute.Queue) },
                                    onOpenEqualizer = { navController.navigate(AppRoute.Equalizer) },
                                    onOpenSleepTimer = { navController.navigate(AppRoute.SleepTimer) },
                                    onPickSongBackground = { songId, uri -> viewModel.setSongCustomBackground(songId, uri) },
                                    onClearSongBackground = { songId -> viewModel.clearSongCustomBackground(songId) },
                                    onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                    onDeleteSong = { viewModel.removeSongFromLibrary(it) }
                                )
                            }

                            composable<AppRoute.Lyrics> {
                                val playbackState by viewModel.stablePlaybackState.collectAsStateWithLifecycle()
                                val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
                                LyricsScreen(
                                    playbackState = playbackState,
                                    playbackPositionFlow = viewModel.playbackPositionFlow,
                                    lyricsData = currentLyrics,
                                    onBack = { navController.popBackStack() },
                                    onSeekTo = { viewModel.seekTo(it) },
                                    onSaveLyrics = { id, content -> viewModel.saveLyrics(id, content) },
                                    onImportLrcFile = { id, uri -> viewModel.importLrcFile(id, uri) }
                                )
                            }

                            composable<AppRoute.Equalizer> {
                                val audioEffectsState by viewModel.audioEffectsState.collectAsStateWithLifecycle()
                                val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                EqualizerScreen(
                                    effectsState = audioEffectsState,
                                    spectrumFlow = viewModel.spectrumFlow,
                                    isPlaying = activeSongState.second,
                                    onBack = { navController.popBackStack() },
                                    onToggleEqualizer = { viewModel.setEqualizerEnabled(it) },
                                    onSetBandLevel = { idx, lvl -> viewModel.setEqualizerBand(idx, lvl) },
                                    onApplyPreset = { viewModel.applyEqualizerPreset(it) },
                                    onSetBassBoost = { en, str -> viewModel.setBassBoost(en, str) },
                                    onSetVirtualizer = { en, str -> viewModel.setVirtualizer(en, str) },
                                    onSetLoudness = { en, gain -> viewModel.setLoudnessEnhancer(en, gain) },
                                    onSetBalance = { viewModel.setBalance(it) }
                                )
                            }

                            composable<AppRoute.Search> {
                                val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
                                val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
                                val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                SearchScreen(
                                    allSongs = allSongs,
                                    playlists = playlists,
                                    searchHistory = searchHistory,
                                    activeSongId = activeSongState.first,
                                    isPlaying = activeSongState.second,
                                    onBack = { navController.popBackStack() },
                                    onSaveSearchQuery = { viewModel.saveSearchQuery(it) },
                                    onClearSearchHistory = { viewModel.clearSearchHistory() },
                                    onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { pid, ids -> viewModel.addSongsToPlaylist(pid, ids) },
                                    onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                    onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                    onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                                )
                            }

                            composable<AppRoute.Queue> {
                                val queueState by viewModel.queueState.collectAsStateWithLifecycle()
                                QueueScreen(
                                    queue = queueState.first,
                                    currentIndex = queueState.second,
                                    onBack = { navController.popBackStack() },
                                    onSkipToIndex = { viewModel.skipToQueueIndex(it) },
                                    onMoveItem = { from, to -> viewModel.moveQueueItem(from, to) },
                                    onRemoveItem = { viewModel.removeQueueItem(it) },
                                    onClearQueue = { viewModel.clearQueue() },
                                    onSaveQueueAsPlaylist = { name, ids -> viewModel.createPlaylist(name, ids) }
                                )
                            }

                            composable<AppRoute.History> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.History>()
                                val historySongs by viewModel.historySongs.collectAsStateWithLifecycle()
                                val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                HistoryScreen(
                                    historySongs = historySongs,
                                    playlists = playlists,
                                    activeSongId = activeSongState.first,
                                    isPlaying = activeSongState.second,
                                    initialSelectionMode = route.selectToClear,
                                    onBack = { navController.popBackStack() },
                                    onClearHistory = { viewModel.clearHistory() },
                                    onRemoveFromHistory = { viewModel.removeSongFromHistory(it) },
                                    onRemoveSongsFromHistory = { viewModel.removeSongsFromHistory(it) },
                                    onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { pid, ids -> viewModel.addSongsToPlaylist(pid, ids) },
                                    onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                    onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                    onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                                )
                            }

                            composable<AppRoute.SleepTimer> {
                                val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
                                SleepTimerScreen(
                                    playbackState = playbackState,
                                    onBack = { navController.popBackStack() },
                                    onSetMinutes = { viewModel.setSleepTimerMinutes(it) },
                                    onSetEndOfTrack = { viewModel.setSleepAfterCurrentTrack() },
                                    onCancelTimer = { viewModel.cancelSleepTimer() }
                                )
                            }

                            composable<AppRoute.ThemeStudio> {
                                ThemeStudioScreen(
                                    settings = userSettings,
                                    onBack = { navController.popBackStack() },
                                    onSelectAtmosphere = { viewModel.setThemeAtmosphere(it) },
                                    onSelectAccent = { viewModel.setAccentOption(it) },
                                    onSelectTextColor = { viewModel.setTextColorOption(it) },
                                    onSelectCustomTextColor = { viewModel.setCustomTextColorArgb(it) },
                                    onChangeFontScale = { viewModel.setFontScale(it) },
                                    onChangeGlassOpacity = { viewModel.setGlassOpacity(it) },
                                    onToggleReducedMotion = { viewModel.setReducedMotion(it) },
                                    onToggleLowPower = { viewModel.setLowPowerMode(it) },
                                    onPickCustomBackground = { uri -> viewModel.setCustomBackground(uri) },
                                    onClearCustomBackground = { viewModel.clearCustomBackground() }
                                )
                            }

                            composable<AppRoute.StorageInfo> {
                                val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
                                val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
                                StorageInfoScreen(
                                    stats = storageStats,
                                    allSongs = allSongs,
                                    onBack = { navController.popBackStack() },
                                    onClearCache = { viewModel.clearArtworkCache() },
                                    onOpenLibrary = { navigateTopLevelPage(1) },
                                    onOpenAddFiles = { navigateTopLevelPage(3) },
                                    onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                    onDeleteSong = { viewModel.removeSongFromLibrary(it) }
                                )
                            }

                            composable<AppRoute.Trash> {
                                val trashItems by viewModel.trashItems.collectAsStateWithLifecycle()
                                TrashScreen(
                                    trashItems = trashItems,
                                    onBack = { navController.popBackStack() },
                                    onRestoreItem = { viewModel.restoreTrashItem(it) },
                                    onDeleteForeverItem = { viewModel.requestDeleteTrashItem(it) },
                                    onEmptyTrash = { viewModel.requestEmptyTrash() }
                                )
                            }

                            composable<AppRoute.FilteredMusic> {
                                val filteredMusicSongs by viewModel.filteredMusicSongs.collectAsStateWithLifecycle()
                                val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                FilteredMusicScreen(
                                    songs = filteredMusicSongs,
                                    activeSongId = activeSongState.first,
                                    isPlaying = activeSongState.second,
                                    onBack = { navController.popBackStack() },
                                    onPreviewSongs = { list, idx -> viewModel.playSongs(list, idx) },
                                    onApproveMoveToNasheeds = { ids -> viewModel.approveFilteredSongsAsNasheed(ids) },
                                    onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                                )
                            }

                            composable<AppRoute.About> {
                                AboutScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.AppUpdate> {
                                val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()
                                val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
                                val updateCheckFailed by viewModel.updateCheckFailed.collectAsStateWithLifecycle()
                                AppUpdateScreen(
                                    updateInfo = updateInfo,
                                    isCheckingUpdate = isCheckingUpdate,
                                    updateCheckFailed = updateCheckFailed,
                                    onBack = { navController.popBackStack() },
                                    onCheckUpdates = { viewModel.checkForUpdates(manual = true, openDialog = false) }
                                )
                            }

                            composable<AppRoute.DataSovereignty> {
                                val isDataTransferring by viewModel.isDataTransferring.collectAsStateWithLifecycle()
                                val vaultEncryptedReady by viewModel.vaultEncryptedReady.collectAsStateWithLifecycle()
                                DataSovereigntyScreen(
                                    isTransferring = isDataTransferring,
                                    vaultEncryptedReady = vaultEncryptedReady,
                                    onBack = { navController.popBackStack() },
                                    onExportJson = { uri -> viewModel.exportDataAsJson(uri) },
                                    onExportMarkdown = { uri -> viewModel.exportDataAsMarkdown(uri) },
                                    onExportSqlite = { uri -> viewModel.exportDataAsSqlite(uri) },
                                    onImportJson = { uri -> viewModel.importDataFromJson(uri) },
                                    onImportSqlite = { uri -> viewModel.importDataFromSqlite(uri) },
                                    onCleanWipe = { viewModel.cleanAllAppDataAndLogs() }
                                )
                            }

                            composable<AppRoute.PlaylistDetail> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.PlaylistDetail>()
                                val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                val playlist = playlists.firstOrNull { it.id == route.playlistId }
                                CollectionDetailScreen(
                                    title = playlist?.name ?: stringResource(R.string.tab_playlists),
                                    songs = playlist?.songs.orEmpty(),
                                    playlists = playlists,
                                    activeSongId = activeSongState.first,
                                    isPlaying = activeSongState.second,
                                    playlistId = route.playlistId,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                    onShuffleSongs = { list -> viewModel.shuffleAndPlay(list) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { pid, ids -> viewModel.addSongsToPlaylist(pid, ids) },
                                    onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                    onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                    onRemoveFromPlaylist = { songId -> viewModel.removeSongFromPlaylist(route.playlistId, songId) },
                                    onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                                )
                            }

                            composable<AppRoute.AlbumDetail> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.AlbumDetail>()
                                val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
                                val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                val albumSongs = remember(allSongs, route.albumName) {
                                    allSongs.filter { it.album == route.albumName }
                                }
                                CollectionDetailScreen(
                                    title = localizedAlbumName(route.albumName),
                                    songs = albumSongs,
                                    playlists = playlists,
                                    activeSongId = activeSongState.first,
                                    isPlaying = activeSongState.second,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                    onShuffleSongs = { list -> viewModel.shuffleAndPlay(list) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { pid, ids -> viewModel.addSongsToPlaylist(pid, ids) },
                                    onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                    onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                    onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                                )
                            }

                            composable<AppRoute.ArtistDetail> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.ArtistDetail>()
                                val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
                                val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                val artistSongs = remember(allSongs, route.artistName) {
                                    allSongs.filter { it.artist == route.artistName }
                                }
                                CollectionDetailScreen(
                                    title = localizedArtistName(route.artistName),
                                    songs = artistSongs,
                                    playlists = playlists,
                                    activeSongId = activeSongState.first,
                                    isPlaying = activeSongState.second,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                    onShuffleSongs = { list -> viewModel.shuffleAndPlay(list) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { pid, ids -> viewModel.addSongsToPlaylist(pid, ids) },
                                    onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                    onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                    onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                                )
                            }

                            composable<AppRoute.FolderDetail> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.FolderDetail>()
                                val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
                                val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                val activeSongState by viewModel.activeSongState.collectAsStateWithLifecycle()
                                val folderSongs = remember(allSongs, route.folderPath) {
                                    allSongs.filter { it.folderPath == route.folderPath }
                                }
                                CollectionDetailScreen(
                                    title = route.folderName,
                                    songs = folderSongs,
                                    playlists = playlists,
                                    activeSongId = activeSongState.first,
                                    isPlaying = activeSongState.second,
                                    canExcludeFolder = true,
                                    onBack = { navController.popBackStack() },
                                    onPlaySongs = { list, idx -> viewModel.playSongs(list, idx) },
                                    onShuffleSongs = { list -> viewModel.shuffleAndPlay(list) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { pid, ids -> viewModel.addSongsToPlaylist(pid, ids) },
                                    onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                    onRenameSong = { id, newTitle -> viewModel.renameSong(id, newTitle) },
                                    onExcludeFolder = { viewModel.excludeFolder(route.folderPath, route.folderName) },
                                    onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                                )
                            }
                        }
                    }
                }
            }

            UpdateDialogHost(viewModel = viewModel)
        }
    }
    }
}

@Composable
private fun MiniPlayerBarHost(
    viewModel: MainViewModel,
    onOpenNowPlaying: () -> Unit,
    onOpenQueue: () -> Unit
) {
    val playbackState by viewModel.stablePlaybackState.collectAsStateWithLifecycle()
    val activeSong = playbackState.currentSong ?: return
    MiniPlayerBar(
        song = activeSong,
        isPlaying = playbackState.isPlaying,
        playbackPositionFlow = viewModel.playbackPositionFlow,
        onOpenNowPlaying = onOpenNowPlaying,
        onTogglePlayPause = { viewModel.togglePlayPause() },
        onNext = { viewModel.skipToNext() },
        onOpenQueue = onOpenQueue
    )
}

@Composable
private fun UpdateDialogHost(
    viewModel: MainViewModel
) {
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    if (!showUpdateDialog) return

    val context = LocalContext.current
    val tokens = LocalKarlukTokens.current
    val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateCheckFailed by viewModel.updateCheckFailed.collectAsStateWithLifecycle()
    run {
                val info = updateInfo
                val targetChannelUrl = info?.downloadUrl ?: com.example.data.update.AppUpdateChecker.TELEGRAM_CHANNEL_URL
                var installedClients by remember {
                    mutableStateOf<List<com.example.data.update.AppUpdateChecker.TelegramClientOption>>(emptyList())
                }
                var showUpdateClientPicker by remember { mutableStateOf(false) }

                fun openUpdateChannelTarget() {
                    val freshClients = com.example.data.update.AppUpdateChecker.getInstalledTelegramClients(context)
                    installedClients = freshClients
                    if (freshClients.isNotEmpty()) {
                        showUpdateClientPicker = true
                    } else {
                        com.example.data.update.AppUpdateChecker.openTelegramChannel(context, targetChannelUrl)
                    }
                }

                AlertDialog(
                    onDismissRequest = { viewModel.dismissUpdateBanner() },
                    containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
                    title = {
                        Text(
                            text = stringResource(R.string.update_dialog_title),
                            color = tokens.textPrimary
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.update_current_version_label, com.example.BuildConfig.VERSION_NAME),
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.accentPrimary
                            )
                            Text(
                                text = com.example.data.update.AppUpdateChecker.TELEGRAM_CHANNEL_URL,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accentPrimary,
                                modifier = Modifier.clickable { openUpdateChannelTarget() }
                            )

                            when {
                                isCheckingUpdate -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        androidx.compose.material3.CircularProgressIndicator(
                                            modifier = Modifier.padding(2.dp),
                                            color = tokens.accentPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.update_checking_msg),
                                            color = tokens.textSecondary
                                        )
                                    }
                                }

                                updateCheckFailed -> {
                                    Text(
                                        text = stringResource(R.string.update_check_failed),
                                        color = Color(0xFFFF6E8A)
                                    )
                                }

                                info != null && info.isUpdateAvailable -> {
                                    Text(
                                        text = stringResource(R.string.update_latest_version_label, info.latestVersion),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.emerald
                                    )
                                    Text(
                                        text = stringResource(R.string.update_available_desc),
                                        color = tokens.textSecondary
                                    )
                                    if (info.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = info.releaseNotes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.textPrimary,
                                            maxLines = 5,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                info != null -> {
                                    Text(
                                        text = stringResource(R.string.update_up_to_date, com.example.BuildConfig.VERSION_NAME),
                                        color = tokens.emerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (info.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = info.releaseNotes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.textPrimary,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                else -> {
                                    Text(
                                        text = stringResource(R.string.update_offline_manual_note),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textSecondary
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { openUpdateChannelTarget() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.accentPrimary,
                                        contentColor = Color(0xFF031126)
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("update_dialog_download_btn")
                                ) {
                                    Text(stringResource(R.string.update_download_latest), fontWeight = FontWeight.Bold)
                                }

                                androidx.compose.material3.OutlinedButton(
                                    onClick = { viewModel.checkForUpdates(manual = true, openDialog = true) },
                                    enabled = !isCheckingUpdate,
                                    modifier = Modifier.fillMaxWidth().testTag("update_dialog_check_btn")
                                ) {
                                    Text(stringResource(R.string.update_check_version), color = tokens.textPrimary)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { viewModel.dismissUpdateBanner() },
                            modifier = Modifier.testTag("update_dialog_cancel_btn")
                        ) {
                            Text(stringResource(R.string.action_cancel), color = tokens.textSecondary)
                        }
                    }
                )

                if (showUpdateClientPicker) {
                    com.example.feature.common.TelegramClientChooserDialog(
                        clients = installedClients,
                        onSelectClient = { pkg ->
                            com.example.data.update.AppUpdateChecker.openTelegramChannel(
                                context = context,
                                url = targetChannelUrl,
                                preferredPackage = pkg
                            )
                        },
                        onOpenSystemChooser = {
                            com.example.data.update.AppUpdateChecker.openTelegramChannel(
                                context = context,
                                url = targetChannelUrl
                            )
                        },
                        onDismiss = { showUpdateClientPicker = false }
                    )
                }
            }
}
