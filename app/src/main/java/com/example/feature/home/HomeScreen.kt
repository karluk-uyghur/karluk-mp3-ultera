package com.example.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.common.FormatUtils
import com.example.core.designsystem.DeleteConfirmDialog
import com.example.core.designsystem.FormatBadge
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlowingPlayButton
import com.example.core.designsystem.HorsemanProgressBar
import com.example.core.designsystem.IslamicBadgeStyle
import com.example.core.designsystem.IslamicMotifIconBadge
import com.example.core.designsystem.KarlukLogoImage
import com.example.core.designsystem.LocalKarlukTokens
import com.example.core.designsystem.SpectrumVisualizerCanvas
import com.example.core.designsystem.SpinningVinylArtwork
import com.example.core.designsystem.UyghurSkyBlue
import com.example.core.designsystem.localizedArtist
import com.example.domain.model.PlaybackState
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.Song
import com.example.feature.common.RenameSongDialog
import kotlinx.coroutines.flow.StateFlow

private val HeroCardShape = RoundedCornerShape(28.dp)
private val HeroVinylClickShape = RoundedCornerShape(20.dp)
private val SpeedPillShape = RoundedCornerShape(10.dp)
private val QuickCardShape = RoundedCornerShape(18.dp)
private val RecentSquareCardShape = RoundedCornerShape(18.dp)
private val RecentArtworkShape = RoundedCornerShape(14.dp)
private val EditDonePillShape = RoundedCornerShape(14.dp)

@Composable
fun HomeDashboardScreen(
    playbackState: PlaybackState,
    playbackPositionFlow: StateFlow<Pair<Long, Long>>,
    spectrumFlow: StateFlow<FloatArray>,
    allSongsCount: Int,
    recentSongs: List<Song>,
    onOpenNowPlaying: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAddFiles: () -> Unit,
    onOpenHistory: () -> Unit,
    @Suppress("UNUSED_PARAMETER") isNightMode: Boolean,
    @Suppress("UNUSED_PARAMETER") onToggleDayNight: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit = {},
    onChangeSpeed: (Float) -> Unit = {},
    onPlaySong: (List<Song>, Int) -> Unit,
    onRenameSong: (Long, String) -> Unit = { _, _ -> },
    onDeleteHeroSong: (Long) -> Unit = {},
    onDeleteRecentSong: (Long) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onClearRecentHistory: () -> Unit = {},
    onMoveRecentSong: (Long, Int) -> Unit = { _, _ -> },
    isHomeActive: Boolean = true
) {
    val tokens = LocalKarlukTokens.current
    val currentSong = playbackState.currentSong
    val visibleRecents = remember(recentSongs) { recentSongs.take(5) }
    var renameTarget by remember { mutableStateOf<Song?>(null) }
    var deleteHeroTarget by remember { mutableStateOf<Song?>(null) }
    var heroPencilMenuOpen by remember { mutableStateOf(false) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var selectedRecentSongId by remember { mutableStateOf<Long?>(null) }

    // Exit single-card selection cleanly if user navigates away or removes the selected card
    LaunchedEffect(visibleRecents, isHomeActive) {
        if (visibleRecents.isEmpty() ||
            !isHomeActive ||
            (selectedRecentSongId != null && visibleRecents.none { it.id == selectedRecentSongId })
        ) {
            selectedRecentSongId = null
        }
    }

    BackHandler(enabled = selectedRecentSongId != null) {
        selectedRecentSongId = null
    }

    val isLight = tokens.isLightTheme
    val quickLibraryColor = if (isLight) Color(0xFF6B3FD6) else Color(0xFFA78BFA)
    val quickFavColor = if (isLight) Color(0xFFD92D52) else Color(0xFFFF5C8D)
    val quickEqColor = if (isLight) Color(0xFF0A8F6B) else Color(0xFF2EE6A6)
    val quickAddColor = if (isLight) Color(0xFF0077C8) else UyghurSkyBlue
    val activeHeroMotion = playbackState.isPlaying && isHomeActive

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            // Fixed Top Brand Header with restored animated Karluk logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KarlukLogoImage(size = 44.dp, animated = isHomeActive)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_tracks_count, allSongsCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.search_title),
                        tint = tokens.accentPrimary
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = if (isLight) Color(0xFFD98200) else Color(0xFFFFB347)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_lazy_column"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Centerpiece Hero Player Card (Vinyl + Spectrum + Horseman Progress + Controls)
                item(key = "home_hero_player", contentType = "hero_player") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_hero_player_card"),
                        shape = HeroCardShape,
                        highlighted = playbackState.isPlaying
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(HeroVinylClickShape)
                                    .clickable(enabled = currentSong != null, onClick = onOpenNowPlaying),
                                contentAlignment = Alignment.Center
                            ) {
                                SpinningVinylArtwork(
                                    artworkUri = currentSong?.artworkUri,
                                    isPlaying = activeHeroMotion,
                                    size = 164.dp,
                                    customBackgroundUri = currentSong?.customBackgroundUri
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            SpectrumVisualizerCanvas(
                                spectrumFlow = spectrumFlow,
                                isPlaying = activeHeroMotion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .padding(horizontal = 8.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            if (currentSong != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FormatBadge(formatLabel = currentSong.formatLabel)
                                    Text(
                                        text = currentSong.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Box {
                                        IconButton(
                                            onClick = { heroPencilMenuOpen = true },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(36.dp)
                                                .testTag("home_rename_song_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = stringResource(R.string.rename_nasheed_title),
                                                tint = tokens.accentPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        if (heroPencilMenuOpen) {
                                            DropdownMenu(
                                                expanded = true,
                                                onDismissRequest = { heroPencilMenuOpen = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.rename_nasheed_title)) },
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                    onClick = {
                                                        heroPencilMenuOpen = false
                                                        renameTarget = currentSong
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.action_delete), color = Color(0xFFFF5E7E)) },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = null,
                                                            tint = Color(0xFFFF5E7E)
                                                        )
                                                    },
                                                    onClick = {
                                                        heroPencilMenuOpen = false
                                                        deleteHeroTarget = currentSong
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    Box {
                                        Surface(
                                            onClick = { speedMenuOpen = true },
                                            shape = SpeedPillShape,
                                            color = tokens.glassSurfaceElevated,
                                            border = BorderStroke(0.8.dp, tokens.glassBorderBright.copy(alpha = 0.6f)),
                                            modifier = Modifier.testTag("home_speed_btn")
                                        ) {
                                            Text(
                                                text = "${playbackState.playbackSpeed}x",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.accentPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (speedMenuOpen) {
                                            DropdownMenu(
                                                expanded = true,
                                                onDismissRequest = { speedMenuOpen = false }
                                            ) {
                                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                                    DropdownMenuItem(
                                                        text = { Text("${spd}x") },
                                                        onClick = {
                                                            onChangeSpeed(spd)
                                                            speedMenuOpen = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = currentSong.localizedArtist(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.home_no_track),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tokens.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.home_tap_to_scan),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Seek bar & Transport Controls strictly LTR; position updates isolated inside HomeSeekBarRow
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                HomeSeekBarRow(
                                    playbackPositionFlow = playbackPositionFlow,
                                    isPlaying = activeHeroMotion,
                                    enabled = currentSong != null,
                                    onSeekTo = onSeekTo
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = onToggleShuffle,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_shuffle_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = "Shuffle",
                                            tint = if (playbackState.shuffleEnabled) tokens.accentPrimary else tokens.textSecondary
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (currentSong != null) onToggleFavorite(currentSong.id)
                                        },
                                        enabled = currentSong != null,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_favorite_button")
                                    ) {
                                        val isFav = currentSong?.isFavorite == true
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = stringResource(R.string.home_quick_favorites),
                                            tint = if (isFav) Color(0xFFFF4D7D) else tokens.textSecondary
                                        )
                                    }

                                    IconButton(
                                        onClick = onSkipPrev,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_prev_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipPrevious,
                                            contentDescription = "Previous",
                                            tint = tokens.textPrimary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    GlowingPlayButton(
                                        isPlaying = playbackState.isPlaying,
                                        onClick = {
                                            if (currentSong != null) onTogglePlayPause() else onOpenLibrary()
                                        },
                                        size = 58.dp,
                                        testTag = "home_play_pause_button"
                                    )

                                    IconButton(
                                        onClick = onSkipNext,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_next_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = "Next",
                                            tint = tokens.textPrimary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = onCycleRepeat,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_repeat_button")
                                    ) {
                                        val icon = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                                            Icons.Rounded.RepeatOne
                                        } else {
                                            Icons.Rounded.Repeat
                                        }
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = "Repeat",
                                            tint = if (playbackState.repeatMode != RepeatModeOption.OFF) tokens.accentPrimary else tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick MP3 Player Shortcuts (2x2 clean grid)
                item(key = "home_quick_shortcuts", contentType = "quick_shortcuts") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeQuickActionTile(
                                icon = Icons.Rounded.LibraryMusic,
                                label = stringResource(R.string.home_quick_library),
                                accentColor = quickLibraryColor,
                                badgeStyle = IslamicBadgeStyle.UYGHUR_ARCH,
                                onClick = onOpenLibrary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_quick_library")
                            )
                            HomeQuickActionTile(
                                icon = Icons.Rounded.Favorite,
                                label = stringResource(R.string.home_quick_favorites),
                                accentColor = quickFavColor,
                                badgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
                                onClick = onOpenFavorites,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_quick_favorites")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeQuickActionTile(
                                icon = Icons.Rounded.Equalizer,
                                label = stringResource(R.string.home_quick_equalizer),
                                accentColor = quickEqColor,
                                badgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
                                onClick = onOpenEqualizer,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_quick_equalizer")
                            )
                            HomeQuickActionTile(
                                icon = Icons.Rounded.CreateNewFolder,
                                label = stringResource(R.string.home_quick_files),
                                accentColor = quickAddColor,
                                badgeStyle = IslamicBadgeStyle.UYGHUR_ARCH,
                                onClick = onOpenAddFiles,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_quick_add_files")
                            )
                        }
                    }
                }

                // Recently Played Nasheeds — Up to 5 Square Cards with Long-Press Wiggle / Swap / History-Only Trash
                if (visibleRecents.isNotEmpty()) {
                    item(key = "home_recent_header", contentType = "section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 12.dp, top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.home_recent_tracks),
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (selectedRecentSongId != null) {
                                Surface(
                                    onClick = { selectedRecentSongId = null },
                                    shape = EditDonePillShape,
                                    color = tokens.accentPrimary.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_recent_edit_done_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = tokens.accentPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.action_done),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = tokens.accentPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                TextButton(
                                    onClick = onOpenHistory,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_view_history_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = tokens.accentPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.home_quick_history),
                                        color = tokens.accentPrimary
                                    )
                                }
                            }
                        }
                    }

                    item(key = "home_recent_square_cards", contentType = "recent_square_row") {
                        HomeRecentSquareCarousel(
                            recentSongs = visibleRecents,
                            currentSongId = currentSong?.id,
                            isPlaying = playbackState.isPlaying,
                            selectedSongId = selectedRecentSongId,
                            onSelectSong = { songId -> selectedRecentSongId = songId },
                            onClearSelection = { selectedRecentSongId = null },
                            onPlayIndex = { idx -> onPlaySong(visibleRecents, idx) },
                            onRemoveFromHistory = { songId ->
                                if (selectedRecentSongId == songId) {
                                    selectedRecentSongId = null
                                }
                                onDeleteRecentSong(songId)
                            },
                            onMoveRecentSong = onMoveRecentSong
                        )
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        RenameSongDialog(
            song = target,
            onDismiss = { renameTarget = null },
            onConfirm = { newTitle -> onRenameSong(target.id, newTitle) }
        )
    }

    deleteHeroTarget?.let { target ->
        DeleteConfirmDialog(
            itemTitle = target.title,
            onConfirm = {
                deleteHeroTarget = null
                onDeleteHeroSong(target.id)
            },
            onDismiss = { deleteHeroTarget = null }
        )
    }
}

/**
 * Horizontal carousel of up to 5 square Recently Played nasheed cards.
 * Long-pressing a card selects ONLY that card with wiggle animation, a history-only trash button
 * (never deletes files from the device), and swap/reorder arrows.
 */
@Composable
private fun HomeRecentSquareCarousel(
    recentSongs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    selectedSongId: Long?,
    onSelectSong: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onRemoveFromHistory: (Long) -> Unit,
    onMoveRecentSong: (Long, Int) -> Unit
) {
    val tokens = LocalKarlukTokens.current
    val haptic = LocalHapticFeedback.current

    // Single shared GPU wiggle animation that runs ONLY while one card is selected (0% idle CPU)
    val wiggleAngle: Float = if (selectedSongId != null && !tokens.reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "recent_wiggle")
        val anim by infinite.animateFloat(
            initialValue = -2.35f,
            targetValue = 2.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 145, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "recent_wiggle_deg"
        )
        anim
    } else {
        0f
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_recent_cards_row"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(
            items = recentSongs,
            key = { _, song -> "home_recent_sq_${song.id}" },
            contentType = { _, _ -> "recent_square_card" }
        ) { idx, song ->
            val isActive = currentSongId == song.id
            val isCardSelected = selectedSongId == song.id
            val cardWiggle = if (isCardSelected) wiggleAngle else 0f
            RecentSquareSongCard(
                song = song,
                isActive = isActive,
                isPlaying = isActive && isPlaying,
                isSelected = isCardSelected,
                wiggleDeg = cardWiggle,
                canMovePrev = idx > 0,
                canMoveNext = idx < recentSongs.lastIndex,
                onTap = {
                    if (selectedSongId != null) {
                        onClearSelection()
                    } else {
                        onPlayIndex(idx)
                    }
                },
                onLongPress = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectSong(song.id)
                },
                onTrashFromHistory = { onRemoveFromHistory(song.id) },
                onMovePrev = { onMoveRecentSong(song.id, -1) },
                onMoveNext = { onMoveRecentSong(song.id, +1) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentSquareSongCard(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean,
    isSelected: Boolean,
    wiggleDeg: Float,
    canMovePrev: Boolean,
    canMoveNext: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onTrashFromHistory: () -> Unit,
    onMovePrev: () -> Unit,
    onMoveNext: () -> Unit
) {
    val tokens = LocalKarlukTokens.current
    val context = LocalContext.current
    val resolvedArtwork = remember(song.customBackgroundUri, song.artworkUri) {
        song.customBackgroundUri?.takeIf { it.isNotBlank() } ?: song.artworkUri
    }
    val artworkRequest = remember(resolvedArtwork, context) {
        if (resolvedArtwork.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(resolvedArtwork)
            .size(220)
            .crossfade(false)
            .build()
    }
    val formattedDuration = remember(song.duration) { FormatUtils.formatDuration(song.duration) }
    val tileGradient = remember(tokens.accentSecondary, tokens.accentViolet, tokens.accentPrimary) {
        Brush.linearGradient(
            colors = listOf(
                tokens.accentSecondary.copy(alpha = 0.85f),
                tokens.accentViolet.copy(alpha = 0.85f),
                tokens.accentPrimary.copy(alpha = 0.72f)
            )
        )
    }

    Box(
        modifier = Modifier
            .width(136.dp)
            .graphicsLayer {
                rotationZ = wiggleDeg
            }
            .testTag("home_recent_card_${song.id}")
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RecentSquareCardShape)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = onLongPress
                ),
            shape = RecentSquareCardShape,
            color = if (isActive || isSelected) tokens.glassSurfaceElevated else tokens.glassSurface,
            border = BorderStroke(
                width = if (isActive || isSelected) 1.25.dp else 0.9.dp,
                color = when {
                    isSelected -> Color(0xFFFF6E8A).copy(alpha = 0.78f)
                    isActive -> tokens.accentPrimary.copy(alpha = 0.88f)
                    else -> tokens.glassBorder.copy(alpha = 0.72f)
                }
            ),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Crisp 1:1 Square Artwork Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RecentArtworkShape)
                        .background(tileGradient),
                    contentAlignment = Alignment.Center
                ) {
                    if (artworkRequest != null) {
                        AsyncImage(
                            model = artworkRequest,
                            contentDescription = song.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    // Bottom gradient scrim for crisp badge/control readability
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0x88040B1F)
                                    )
                                )
                            )
                    )

                    // Format pill in top-start corner (hidden while edit buttons are shown to keep tile clean)
                    if (!isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                        ) {
                            FormatBadge(formatLabel = song.formatLabel)
                        }
                    }

                    // Live playing indicator pill
                    if (isPlaying && !isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(tokens.accentPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = Color(0xFF031126),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Selection controls: History-only Trash badge + Swap/Move arrows
                    if (isSelected) {
                        // Top-end Red Trash button (deletes ONLY from play history, never from phone storage)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53955))
                                .border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .clickable(onClick = onTrashFromHistory)
                                .testTag("recent_card_trash_${song.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Bottom Swap / Reorder control pill
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 4.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xCC071535))
                                .border(0.8.dp, tokens.accentPrimary.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canMovePrev, onClick = onMovePrev)
                                    .testTag("recent_card_move_prev_${song.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Move previous",
                                    tint = if (canMovePrev) tokens.accentPrimary else Color.White.copy(alpha = 0.28f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = Color(0xFFFFD45A),
                                modifier = Modifier.size(16.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canMoveNext, onClick = onMoveNext)
                                    .testTag("recent_card_move_next_${song.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Move next",
                                    tint = if (canMoveNext) tokens.accentPrimary else Color.White.copy(alpha = 0.28f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Title & duration beneath the square artwork
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isActive) tokens.accentPrimary else tokens.textPrimary,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDuration,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Isolated seek bar row so 500ms positionMs updates only recompose this small row,
 * leaving the Hero vinyl, spectrum visualizer, quick actions, and LazyColumn untouched.
 */
@Composable
private fun HomeSeekBarRow(
    playbackPositionFlow: StateFlow<Pair<Long, Long>>,
    isPlaying: Boolean,
    enabled: Boolean,
    onSeekTo: (Long) -> Unit
) {
    val posState = playbackPositionFlow.collectAsStateWithLifecycle()
    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HomeSeekTimeLabel(
            posState = posState,
            isSeeking = isSeeking,
            seekFraction = seekFraction,
            showTotal = false
        )

        HorsemanProgressBar(
            valueProvider = {
                if (isSeeking) {
                    seekFraction
                } else {
                    val (pos, dur) = posState.value
                    val safeDur = dur.coerceAtLeast(1L)
                    (pos.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                }
            },
            isPlaying = isPlaying,
            enabled = enabled,
            onValueChange = {
                isSeeking = true
                seekFraction = it
            },
            onValueChangeFinished = {
                isSeeking = false
                val dur = posState.value.second.coerceAtLeast(1L)
                onSeekTo((seekFraction * dur).toLong())
            },
            modifier = Modifier
                .weight(1f)
                .testTag("home_seek_slider")
        )

        HomeSeekTimeLabel(
            posState = posState,
            isSeeking = false,
            seekFraction = 0f,
            showTotal = true
        )
    }
}

@Composable
private fun HomeSeekTimeLabel(
    posState: androidx.compose.runtime.State<Pair<Long, Long>>,
    isSeeking: Boolean,
    seekFraction: Float,
    showTotal: Boolean
) {
    val tokens = LocalKarlukTokens.current
    val (posMs, durMs) = posState.value
    val shownSec = if (showTotal) {
        durMs / 1000L
    } else if (isSeeking) {
        ((seekFraction * durMs.coerceAtLeast(1L)).toLong()) / 1000L
    } else {
        posMs / 1000L
    }
    val text = remember(shownSec) { FormatUtils.formatDuration(shownSec * 1000L) }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = tokens.textSecondary
    )
}

@Composable
private fun HomeQuickActionTile(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    badgeStyle: IslamicBadgeStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    GlassCard(
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = QuickCardShape,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IslamicMotifIconBadge(
                icon = icon,
                accentColor = accentColor,
                size = 38.dp,
                style = badgeStyle,
                isLightTheme = tokens.isLightTheme
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = tokens.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
