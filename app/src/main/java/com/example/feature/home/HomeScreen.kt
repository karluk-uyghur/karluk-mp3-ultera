package com.example.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.FormatUtils
import com.example.core.designsystem.CyclistProgressBar
import com.example.core.designsystem.DeleteConfirmDialog
import com.example.core.designsystem.FormatBadge
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlowingPlayButton
import com.example.core.designsystem.IdKahMosqueEmblem
import com.example.core.designsystem.KarlukLogoImage
import com.example.core.designsystem.LocalKarlukTokens
import com.example.core.designsystem.SpectrumVisualizerCanvas
import com.example.core.designsystem.SpinningVinylArtwork
import com.example.core.designsystem.UyghurArchDivider
import com.example.core.designsystem.UyghurSkyBlue
import com.example.core.designsystem.localizedArtist
import com.example.data.books.QutadghuWisdomAgent
import com.example.data.books.WisdomCategory
import com.example.domain.model.PlaybackState
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.Song
import com.example.feature.common.RenameSongDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    playbackState: PlaybackState,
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
    isNightMode: Boolean,
    onToggleDayNight: () -> Unit,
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
    onClearRecentHistory: () -> Unit = {},
    onMoveRecentSong: (Long, Int) -> Unit = { _, _ -> },
    isHomeActive: Boolean = true
) {
    val tokens = LocalKarlukTokens.current
    val currentSong = playbackState.currentSong
    var renameTarget by remember { mutableStateOf<Song?>(null) }
    var deleteHeroTarget by remember { mutableStateOf<Song?>(null) }
    var heroPencilMenuOpen by remember { mutableStateOf(false) }
    var speedMenuOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            // Fixed Top Brand Header with safe statusBarsPadding so it never clips when scrolled
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KarlukLogoImage(size = 44.dp, animated = false)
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
                        tint = if (tokens.isLightTheme) Color(0xFFD98200) else Color(0xFFFFB347)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_lazy_column"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            // Centerpiece Hero Player Card (Vinyl + Spectrum + Controls)
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(28.dp),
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
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = currentSong != null, onClick = onOpenNowPlaying),
                            contentAlignment = Alignment.Center
                        ) {
                            SpinningVinylArtwork(
                                artworkUri = currentSong?.artworkUri,
                                isPlaying = playbackState.isPlaying,
                                size = 164.dp,
                                customBackgroundUri = currentSong?.customBackgroundUri
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Full-width reactive spectrum columns with animated flying bird overhead
                        SpectrumVisualizerCanvas(
                            spectrumFlow = spectrumFlow,
                            isPlaying = playbackState.isPlaying,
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
                                    DropdownMenu(
                                        expanded = heroPencilMenuOpen,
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
                                Box {
                                    Surface(
                                        onClick = { speedMenuOpen = true },
                                        shape = RoundedCornerShape(10.dp),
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
                                    DropdownMenu(
                                        expanded = speedMenuOpen,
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

                        // Seek bar (1:00 ●━━━━━━─────── 3:05) & Transport Controls (⇆ ♡ ◁ ❚❚ ▷ ↻) strictly LTR
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            val duration = playbackState.durationMs.coerceAtLeast(1L)
                            var isSeeking by remember { mutableStateOf(false) }
                            var seekFraction by remember { mutableFloatStateOf(0f) }
                            val liveFraction = (playbackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                            val shownPos = if (isSeeking) (seekFraction * duration).toLong() else playbackState.positionMs

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = FormatUtils.formatDuration(shownPos),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textSecondary
                                )

                                CyclistProgressBar(
                                    value = if (isSeeking) seekFraction else liveFraction,
                                    isPlaying = playbackState.isPlaying,
                                    enabled = currentSong != null,
                                    onValueChange = {
                                        isSeeking = true
                                        seekFraction = it
                                    },
                                    onValueChangeFinished = {
                                        isSeeking = false
                                        onSeekTo((seekFraction * duration).toLong())
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_seek_slider")
                                )

                                Text(
                                    text = FormatUtils.formatDuration(playbackState.durationMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Transport controls: Shuffle, Favorite Heart, Prev, Play/Pause, Next, Repeat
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

            // Id Kah Curated 50 Qutadghu Bilik Wisdoms (10-second rotating showcase, zero full-book weight)
            item {
                val allWisdoms = remember { QutadghuWisdomAgent.getWisdoms() }
                var selectedCategoryId by rememberSaveable { mutableStateOf(WisdomCategory.ALL.id) }
                val selectedCategory = remember(selectedCategoryId) {
                    WisdomCategory.entries.firstOrNull { it.id == selectedCategoryId } ?: WisdomCategory.ALL
                }
                val filteredWisdoms = remember(allWisdoms, selectedCategory) {
                    if (selectedCategory == WisdomCategory.ALL) allWisdoms
                    else allWisdoms.filter { it.category == selectedCategory }
                }
                val initialIndex = remember(allWisdoms.size) {
                    if (allWisdoms.isEmpty()) 0 else {
                        val cal = Calendar.getInstance()
                        val daySeed = (cal.get(Calendar.YEAR) * 366L) + cal.get(Calendar.DAY_OF_YEAR).toLong()
                        (daySeed % allWisdoms.size).toInt().coerceAtLeast(0)
                    }
                }
                var activeIndex by rememberSaveable { mutableIntStateOf(initialIndex) }
                var carouselPaused by rememberSaveable { mutableStateOf(false) }
                var cycleGeneration by remember { mutableIntStateOf(0) }

                LaunchedEffect(carouselPaused, isHomeActive, activeIndex, cycleGeneration, filteredWisdoms.size) {
                    if (filteredWisdoms.size > 1 && !carouselPaused && isHomeActive) {
                        delay(10_000L)
                        activeIndex = (activeIndex + 1) % filteredWisdoms.size
                    }
                }

                val safeIndex = if (filteredWisdoms.isEmpty()) 0 else activeIndex.coerceIn(0, filteredWisdoms.lastIndex)
                val activeWisdom = filteredWisdoms.getOrNull(safeIndex) ?: allWisdoms.first()

                val gold = if (tokens.isLightTheme) Color(0xFFB37400) else Color(0xFFF6B93B)
                val sky = if (tokens.isLightTheme) Color(0xFF0077C8) else UyghurSkyBlue
                val emerald = if (tokens.isLightTheme) Color(0xFF0A8F6B) else Color(0xFF2EE6A6)
                val violet = if (tokens.isLightTheme) Color(0xFF6B3FD6) else Color(0xFFA78BFA)
                val labelAccentGold = if (tokens.hasCustomTextColor) tokens.textPrimary else gold
                val labelAccentSky = if (tokens.hasCustomTextColor) tokens.textSecondary else sky
                val hasCustomBg = !tokens.customBackgroundUri.isNullOrBlank()

                fun categoryColor(cat: WisdomCategory): Color = when (cat) {
                    WisdomCategory.ALL -> gold
                    WisdomCategory.ETHICS -> emerald
                    WisdomCategory.STATECRAFT -> sky
                    WisdomCategory.SOCIAL -> violet
                }

                @Composable
                fun categoryLabel(cat: WisdomCategory): String = when (cat) {
                    WisdomCategory.ALL -> stringResource(R.string.wisdom_cat_all)
                    WisdomCategory.ETHICS -> stringResource(R.string.wisdom_cat_ethics)
                    WisdomCategory.STATECRAFT -> stringResource(R.string.wisdom_cat_statecraft)
                    WisdomCategory.SOCIAL -> stringResource(R.string.wisdom_cat_social)
                }

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_qutadghu_card"),
                    shape = RoundedCornerShape(22.dp),
                    highlighted = true
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        gold.copy(alpha = if (hasCustomBg) 0.08f else if (tokens.isLightTheme) 0.14f else 0.18f),
                                        sky.copy(alpha = if (hasCustomBg) 0.05f else if (tokens.isLightTheme) 0.08f else 0.12f)
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IdKahMosqueEmblem(
                                size = 40.dp,
                                glowActive = true,
                                isLightTheme = tokens.isLightTheme
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.idkah_50_wisdoms_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = labelAccentGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.idkah_50_wisdoms_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = labelAccentSky,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = gold.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, gold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.qb_carousel_counter,
                                        safeIndex + 1,
                                        filteredWisdoms.size.coerceAtLeast(1)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = labelAccentGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("qb_carousel_counter_label")
                                )
                            }
                        }

                        // Lightweight crisp Id Kah banner (zero MediaPlayer / TextureView overhead)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, gold.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.qutadghu_intro_poster),
                                contentDescription = stringResource(R.string.idkah_50_wisdoms_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 3-category filter pills + All
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(WisdomCategory.entries, key = { it.id }) { cat ->
                                val isSelected = selectedCategory == cat
                                val accent = categoryColor(cat)
                                Surface(
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        activeIndex = 0
                                        cycleGeneration++
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) accent.copy(alpha = 0.24f) else tokens.glassSurface.copy(alpha = 0.42f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.1.dp else 0.7.dp,
                                        color = if (isSelected) accent else tokens.glassBorder.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("wisdom_cat_${cat.id}")
                                ) {
                                    Text(
                                        text = categoryLabel(cat),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) accent else tokens.textSecondary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        UyghurArchDivider(
                            accentColor = sky,
                            secondaryColor = gold
                        )

                        // Lightweight progress position bar across curated wisdoms
                        val chapterFraction = if (filteredWisdoms.isEmpty()) 1f else {
                            ((safeIndex + 1).toFloat() / filteredWisdoms.size.toFloat()).coerceIn(0.05f, 1f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(tokens.glassBorder.copy(alpha = 0.32f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(chapterFraction)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = if (carouselPaused) {
                                                listOf(tokens.textSecondary.copy(alpha = 0.55f), tokens.textSecondary.copy(alpha = 0.35f))
                                            } else {
                                                listOf(sky, gold)
                                            }
                                        )
                                    )
                            )
                        }

                        AnimatedContent(
                            targetState = activeWisdom,
                            transitionSpec = {
                                val fadeSpec = if (tokens.reducedMotion) tween<Float>(0) else tween<Float>(240)
                                fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                            },
                            label = "wisdom_carousel"
                        ) { wisdom ->
                            val badgeAccent = categoryColor(wisdom.category)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = badgeAccent.copy(alpha = 0.18f),
                                        border = BorderStroke(0.7.dp, badgeAccent.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = categoryLabel(wisdom.category),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeAccent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = wisdom.source,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = wisdom.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("qb_carousel_active_title")
                                )
                                Text(
                                    text = wisdom.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Centered Prev / Play-Pause / Next controls (AutoMirrored arrows point outward in both RTL & LTR)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    if (filteredWisdoms.isNotEmpty()) {
                                        activeIndex = if (safeIndex == 0) filteredWisdoms.lastIndex else safeIndex - 1
                                        cycleGeneration++
                                    }
                                },
                                shape = CircleShape,
                                color = sky.copy(alpha = 0.14f),
                                border = BorderStroke(0.9.dp, sky.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("qb_carousel_prev_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.qb_carousel_prev_cd),
                                        tint = sky
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    carouselPaused = !carouselPaused
                                    if (!carouselPaused) {
                                        cycleGeneration++
                                    }
                                },
                                shape = CircleShape,
                                color = if (!carouselPaused) gold.copy(alpha = 0.26f) else tokens.glassSurfaceElevated,
                                border = BorderStroke(
                                    width = 1.1.dp,
                                    color = if (!carouselPaused) gold else gold.copy(alpha = 0.58f)
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("qb_carousel_pause_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (carouselPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = stringResource(
                                            if (carouselPaused) R.string.qb_carousel_play_cd else R.string.qb_carousel_pause_cd
                                        ),
                                        tint = gold
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    if (filteredWisdoms.isNotEmpty()) {
                                        activeIndex = (safeIndex + 1) % filteredWisdoms.size
                                        cycleGeneration++
                                    }
                                },
                                shape = CircleShape,
                                color = sky.copy(alpha = 0.14f),
                                border = BorderStroke(0.9.dp, sky.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("qb_carousel_next_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.qb_carousel_next_cd),
                                        tint = sky
                                    )
                                }
                            }
                        }
                    }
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
