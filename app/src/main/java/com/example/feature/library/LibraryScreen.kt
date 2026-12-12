package com.example.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DriveFolderUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.ShareUtils
import com.example.core.designsystem.DeleteConfirmDialog
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.IdKahGoldLight
import com.example.core.designsystem.IslamicBadgeStyle
import com.example.core.designsystem.IslamicMotifIconBadge
import com.example.core.designsystem.KarlukTopBar
import com.example.core.designsystem.LocalKarlukTokens
import com.example.core.designsystem.SongArtworkThumb
import com.example.core.designsystem.SongRowItem
import com.example.core.designsystem.UyghurSkyBlue
import com.example.core.designsystem.localizedAlbumName
import com.example.core.designsystem.localizedArtistName
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.FolderItem
import com.example.domain.model.PlaybackState
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.domain.model.SortOption
import com.example.feature.common.AddToPlaylistDialog
import com.example.feature.common.RenameSongDialog
import com.example.feature.common.SongDetailsDialog
import com.example.feature.common.SongOptionsDialog
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    allSongs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    folders: List<FolderItem>,
    playlists: List<Playlist>,
    historySongs: List<Song>,
    activeSongId: Long?,
    isPlaying: Boolean,
    isScanning: Boolean,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAddFiles: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenFolder: (FolderItem) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onShuffleSongs: (List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onBatchFavorite: (List<Long>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (List<Song>) -> Unit,
    onCreatePlaylist: (String, List<Long>) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddToPlaylist: (Long, List<Long>) -> Unit,
    onRenameSong: (Long, String) -> Unit = { _, _ -> },
    onRemoveFromLibrary: (Long) -> Unit,
    onBatchRemoveFromLibrary: (List<Long>) -> Unit = { ids -> ids.forEach(onRemoveFromLibrary) },
    filteredMusicCount: Int = 0,
    onOpenFilteredMusic: () -> Unit = {},
    sortOption: SortOption = SortOption.TITLE,
    onSortOptionChange: (SortOption) -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalKarlukTokens.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var formatFilter by rememberSaveable { mutableStateOf("ALL") }

    // Multi-select state
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    // Dialog states
    var showControlsMenu by remember { mutableStateOf(false) }
    var optionSong by remember { mutableStateOf<Song?>(null) }
    var deleteTargetSong by remember { mutableStateOf<Song?>(null) }
    var playlistPickerIds by remember { mutableStateOf<List<Long>?>(null) }
    var detailSong by remember { mutableStateOf<Song?>(null) }
    var renameTargetSong by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamePlaylistTarget by remember { mutableStateOf<Playlist?>(null) }

    val tabTitles = listOf(
        stringResource(R.string.tab_all_songs),
        stringResource(R.string.tab_albums),
        stringResource(R.string.tab_artists),
        stringResource(R.string.tab_folders),
        stringResource(R.string.tab_playlists),
        stringResource(R.string.tab_recent)
    )

    val availableFormats = remember(allSongs) {
        listOf("ALL") + allSongs.map { it.formatLabel }.distinct().sorted()
    }

    val filteredSortedSongs = remember(allSongs, sortOption, formatFilter) {
        val filtered = if (formatFilter == "ALL") allSongs else allSongs.filter { it.formatLabel == formatFilter }
        when (sortOption) {
            SortOption.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SortOption.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SortOption.DATE_ADDED -> filtered.sortedByDescending { it.dateAdded }
            SortOption.DURATION -> filtered.sortedByDescending { it.duration }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            if (selectionMode) {
                KarlukTopBar(
                    title = stringResource(R.string.selected_count, selectedIds.size),
                    onBack = {
                        selectionMode = false
                        selectedIds = emptySet()
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    onBatchFavorite(selectedIds.toList())
                                }
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = "Favorite selected", tint = Color(0xFFFF4D7D))
                        }
                        IconButton(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    playlistPickerIds = selectedIds.toList()
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = tokens.accentPrimary)
                        }
                        IconButton(
                            onClick = {
                                val chosen = filteredSortedSongs.filter { it.id in selectedIds }
                                if (chosen.isNotEmpty()) onAddToQueue(chosen)
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Add to queue", tint = tokens.textPrimary)
                        }
                        IconButton(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    onBatchRemoveFromLibrary(selectedIds.toList())
                                }
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("multiselect_delete_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = Color(0xFFFF6E8A))
                        }
                        IconButton(
                            onClick = {
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = tokens.textPrimary)
                        }
                    }
                )
            } else {
                // Clean header: Search + Three-Dots menu (categories, filters, sort, multi-select, rescan all live inside ⋮)
                KarlukTopBar(
                    title = if (selectedTab == 0) {
                        stringResource(R.string.library_title)
                    } else {
                        tabTitles[selectedTab]
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_search_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.search_title),
                                tint = tokens.textPrimary
                            )
                        }
                        IconButton(
                            onClick = { showControlsMenu = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_more_menu_btn")
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.library_menu_title),
                                tint = tokens.accentPrimary
                            )
                        }
                    }
                )

                if (isScanning) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = tokens.accentPrimary,
                        trackColor = tokens.glassBorder.copy(alpha = 0.25f)
                    )
                }

                // Compact active filter/category badge only when user switched away from defaults
                if (selectedTab != 0 || formatFilter != "ALL") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedTab != 0) {
                            FilterChip(
                                selected = true,
                                onClick = { selectedTab = 0 },
                                label = { Text(tabTitles[selectedTab]) },
                                trailingIcon = {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accentPrimary.copy(alpha = 0.2f),
                                    selectedLabelColor = tokens.accentPrimary
                                )
                            )
                        }
                        if (formatFilter != "ALL") {
                            FilterChip(
                                selected = true,
                                onClick = { formatFilter = "ALL" },
                                label = { Text(formatFilter) },
                                trailingIcon = {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accentViolet.copy(alpha = 0.22f),
                                    selectedLabelColor = tokens.accentViolet
                                )
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    // All Nasheeds with Left Alphabet Fast-Scroller + Right Draggable Scrollbar
                    if (allSongs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(bottom = 100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateCard(
                                icon = Icons.Rounded.LibraryMusic,
                                title = if (!hasAudioPermission) stringResource(R.string.permission_denied_title) else stringResource(R.string.empty_library_title),
                                description = if (!hasAudioPermission) stringResource(R.string.permission_denied_desc) else stringResource(R.string.empty_library_desc),
                                actionLabel = if (!hasAudioPermission) stringResource(R.string.onboarding_grant_button) else stringResource(R.string.nav_add_files),
                                onAction = if (!hasAudioPermission) onRequestPermission else onOpenAddFiles
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPlaySongs(filteredSortedSongs, 0) },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentPrimary,
                                    contentColor = Color(0xFF031126)
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_play_all), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onShuffleSongs(filteredSortedSongs) },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = tokens.accentPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_shuffle_all), color = tokens.textPrimary)
                            }
                        }

                        FastScrollNasheedList(
                            songs = filteredSortedSongs,
                            currentSongId = activeSongId,
                            isPlaying = isPlaying,
                            selectionMode = selectionMode,
                            selectedIds = selectedIds,
                            onSongClick = { idx, song ->
                                val selected = song.id in selectedIds
                                if (selectionMode) {
                                    selectedIds = if (selected) selectedIds - song.id else selectedIds + song.id
                                } else {
                                    onPlaySongs(filteredSortedSongs, idx)
                                }
                            },
                            onToggleFavorite = onToggleFavorite,
                            onMoreClick = { optionSong = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                1 -> {
                    // Albums Grid
                    if (albums.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Album,
                                title = stringResource(R.string.empty_library_title),
                                description = stringResource(R.string.empty_library_desc),
                                actionLabel = stringResource(R.string.nav_add_files),
                                onAction = onOpenAddFiles
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(154.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(albums, key = { it.name }, contentType = { "album_card" }) { album ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenAlbum(album.name) }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        SongArtworkThumb(
                                            artworkUri = album.artworkUri,
                                            size = 124.dp,
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = localizedAlbumName(album.name),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${localizedArtistName(album.artist)} • ${stringResource(R.string.home_tracks_count, album.songCount)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Artists
                    if (artists.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Person,
                                title = stringResource(R.string.empty_library_title),
                                description = stringResource(R.string.empty_library_desc)
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(artists, key = { it.name }, contentType = { "artist_row" }) { artist ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenArtist(artist.name) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SongArtworkThumb(artworkUri = artist.artworkUri, size = 48.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = localizedArtistName(artist.name),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stringResource(R.string.home_tracks_count, artist.songCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Folders
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "folders_pick_action", contentType = "action") {
                            OutlinedButton(
                                onClick = onOpenAddFiles,
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.DriveFolderUpload, contentDescription = null, tint = tokens.emerald)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.files_pick_folder), color = tokens.textPrimary)
                            }
                        }
                        if (filteredMusicCount > 0) {
                            item(key = "folders_filtered_music", contentType = "filtered_banner") {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("library_filtered_music_folder_card"),
                                    highlighted = true,
                                    onClick = onOpenFilteredMusic
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicOff,
                                            contentDescription = null,
                                            tint = tokens.accentViolet,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.filtered_music_folder_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stringResource(R.string.filtered_music_folder_desc, filteredMusicCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                        items(folders, key = { it.path }, contentType = { "folder_row" }) { folder ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onOpenFolder(folder) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.home_tracks_count, folder.songCount),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    // Playlists
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "playlists_create_btn", contentType = "action") {
                            Button(
                                onClick = { showCreatePlaylistDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_playlist_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentPrimary,
                                    contentColor = Color(0xFF031126)
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.playlists_new), fontWeight = FontWeight.Bold)
                            }
                        }

                        if (playlists.isEmpty()) {
                            item(key = "playlists_empty", contentType = "empty") {
                                EmptyStateCard(
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    title = stringResource(R.string.empty_playlists_title),
                                    description = stringResource(R.string.empty_playlists_desc)
                                )
                            }
                        } else {
                            items(playlists, key = { it.id }, contentType = { "playlist_row" }) { pl ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenPlaylist(pl.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SongArtworkThumb(
                                            artworkUri = pl.songs.firstOrNull()?.let { it.customBackgroundUri ?: it.artworkUri },
                                            size = 48.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pl.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stringResource(R.string.playlists_songs_count, pl.songs.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = { renamePlaylistTarget = pl },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_rename), tint = tokens.textSecondary)
                                        }
                                        IconButton(
                                            onClick = { onDeletePlaylist(pl.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete), tint = Color(0xFFFF5E7E))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Recent & Most Played
                    if (historySongs.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
                            EmptyStateCard(
                                icon = Icons.Rounded.LibraryMusic,
                                title = stringResource(R.string.empty_history_title),
                                description = stringResource(R.string.empty_history_desc)
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                items = historySongs,
                                key = { _, s -> s.id },
                                contentType = { _, _ -> "song_row" }
                            ) { idx, song ->
                                SongRowItem(
                                    song = song,
                                    isCurrent = activeSongId == song.id,
                                    isPlaying = isPlaying,
                                    onClick = { onPlaySongs(historySongs, idx) },
                                    onToggleFavorite = { onToggleFavorite(song.id) },
                                    onMoreClick = { optionSong = song }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showControlsMenu) {
        LibraryControlsDialog(
            tabTitles = tabTitles,
            selectedTab = selectedTab,
            onSelectTab = { idx ->
                selectedTab = idx
                showControlsMenu = false
            },
            availableFormats = availableFormats,
            selectedFormat = formatFilter,
            onSelectFormat = { fmt -> formatFilter = fmt },
            selectedSort = sortOption,
            onSelectSort = { opt -> onSortOptionChange(opt) },
            isScanning = isScanning,
            onRescan = {
                showControlsMenu = false
                onRescan()
            },
            onStartMultiSelect = {
                showControlsMenu = false
                selectedTab = 0
                selectionMode = true
            },
            onDismiss = { showControlsMenu = false }
        )
    }

    optionSong?.let { song ->
        SongOptionsDialog(
            song = song,
            onDismiss = { optionSong = null },
            onPlayNow = { onPlaySongs(listOf(song), 0) },
            onPlayNext = { onPlayNext(song) },
            onAddToQueue = { onAddToQueue(listOf(song)) },
            onToggleFavorite = { onToggleFavorite(song.id) },
            onAddToPlaylist = { playlistPickerIds = listOf(song.id) },
            onRename = { renameTargetSong = song },
            onShare = { ShareUtils.shareSong(context, song) },
            onShowDetails = { detailSong = song },
            onRemoveFromLibrary = { deleteTargetSong = song }
        )
    }

    renameTargetSong?.let { song ->
        RenameSongDialog(
            song = song,
            onDismiss = { renameTargetSong = null },
            onConfirm = { newTitle -> onRenameSong(song.id, newTitle) }
        )
    }

    playlistPickerIds?.let { ids ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { playlistPickerIds = null },
            onSelectPlaylist = { pid -> onAddToPlaylist(pid, ids) },
            onCreatePlaylist = { name -> onCreatePlaylist(name, ids) }
        )
    }

    detailSong?.let { song ->
        SongDetailsDialog(song = song, onDismiss = { detailSong = null })
    }

    deleteTargetSong?.let { song ->
        DeleteConfirmDialog(
            itemTitle = song.title,
            onConfirm = { onRemoveFromLibrary(song.id) },
            onDismiss = { deleteTargetSong = null }
        )
    }

    if (showCreatePlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
            title = { Text(stringResource(R.string.playlists_new), color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.playlists_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) onCreatePlaylist(name, emptyList())
                    showCreatePlaylistDialog = false
                }) {
                    Text(stringResource(R.string.action_create), color = tokens.accentPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = tokens.textSecondary)
                }
            }
        )
    }

    renamePlaylistTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamePlaylistTarget = null },
            containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
            title = { Text(stringResource(R.string.action_rename), color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenamePlaylist(target.id, newName)
                    renamePlaylistTarget = null
                }) {
                    Text(stringResource(R.string.action_save), color = tokens.accentPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamePlaylistTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = tokens.textSecondary)
                }
            }
        )
    }
}

private fun extractIndexLetter(title: String): String {
    val cleaned = title.trim().dropWhile { ch -> !ch.isLetterOrDigit() }
    val ch = cleaned.firstOrNull()
    return when {
        ch == null -> "#"
        ch.isDigit() -> "#"
        else -> ch.uppercaseChar().toString()
    }
}

@Composable
private fun FastScrollNasheedList(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    onSongClick: (Int, Song) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onMoreClick: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val originalDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()

    // Map distinct starting characters to their first appearance index in the sorted list
    val letterIndexPairs = remember(songs) {
        val seen = linkedMapOf<String, Int>()
        songs.forEachIndexed { idx, s ->
            val label = extractIndexLetter(s.title)
            if (!seen.containsKey(label)) {
                seen[label] = idx
            }
        }
        seen.entries.map { it.key to it.value }
    }

    // Visual labels shown vertically on the left rail (capped cleanly so letters never crowd)
    val displayLetters = remember(letterIndexPairs) {
        if (letterIndexPairs.size <= 22) {
            letterIndexPairs.map { it.first }
        } else {
            List(22) { slot ->
                val mappedIdx = (slot.toFloat() / 21f * (letterIndexPairs.size - 1)).roundToInt()
                letterIndexPairs[mappedIdx].first
            }
        }
    }

    val isRtlLocale = originalDirection == LayoutDirection.Rtl
    val leftEdgeSpace = if (displayLetters.isNotEmpty()) 34.dp else 16.dp
    val rightEdgeSpace = if (songs.size > 3) 26.dp else 16.dp
    val listContentPadding = remember(isRtlLocale, leftEdgeSpace, rightEdgeSpace) {
        PaddingValues(
            start = if (isRtlLocale) rightEdgeSpace else leftEdgeSpace,
            end = if (isRtlLocale) leftEdgeSpace else rightEdgeSpace,
            top = 6.dp,
            bottom = 120.dp
        )
    }

    // Physical LTR outer Box so Alphabet Scroller is ALWAYS on physical LEFT and Scrollbar ALWAYS on physical RIGHT.
    // Neither FastScrollNasheedList nor LazyColumn reads listState scroll offsets during composition -> zero scroll recompositions!
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalLayoutDirection provides originalDirection) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("library_nasheed_list"),
                    contentPadding = listContentPadding,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = songs,
                        key = { _, s -> s.id },
                        contentType = { _, _ -> "song_row" }
                    ) { idx, song ->
                        val selected = song.id in selectedIds
                        SongRowItem(
                            song = song,
                            isCurrent = currentSongId == song.id,
                            isPlaying = isPlaying,
                            selectionMode = selectionMode,
                            isSelected = selected,
                            onClick = { onSongClick(idx, song) },
                            onToggleFavorite = { onToggleFavorite(song.id) },
                            onMoreClick = { onMoreClick(song) }
                        )
                    }
                }
            }

            if (displayLetters.isNotEmpty()) {
                AlphabetFastScrollerRail(
                    songs = songs,
                    letterIndexPairs = letterIndexPairs,
                    displayLetters = displayLetters,
                    listState = listState,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }

            if (songs.size > 3) {
                RightDraggableScrollbar(
                    totalCount = songs.size,
                    listState = listState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

@Composable
private fun AlphabetFastScrollerRail(
    songs: List<Song>,
    letterIndexPairs: List<Pair<String, Int>>,
    displayLetters: List<String>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val scope = rememberCoroutineScope()
    var draggingLetter by remember { mutableStateOf<String?>(null) }
    var leftRailHeightPx by remember { mutableIntStateOf(1) }

    val visibleLetter by remember(songs, listState) {
        androidx.compose.runtime.derivedStateOf {
            songs.getOrNull(listState.firstVisibleItemIndex)?.let { extractIndexLetter(it.title) }
        }
    }

    fun jumpByLeftY(y: Float) {
        if (letterIndexPairs.isEmpty() || leftRailHeightPx <= 0) return
        val fraction = (y / leftRailHeightPx.toFloat()).coerceIn(0f, 0.9999f)
        val idx = (fraction * letterIndexPairs.size).toInt().coerceIn(0, letterIndexPairs.lastIndex)
        val (letter, songIdx) = letterIndexPairs[idx]
        if (draggingLetter != letter) {
            draggingLetter = letter
            scope.launch { listState.scrollToItem(songIdx) }
        }
    }

    val highlightedLetter = draggingLetter ?: visibleLetter

    Box(modifier = modifier.fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 2.dp, top = 12.dp, bottom = 112.dp)
                .width(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    if (draggingLetter != null) tokens.accentPrimary.copy(alpha = 0.18f)
                    else tokens.glassSurface.copy(alpha = 0.48f)
                )
                .border(
                    width = if (draggingLetter != null) 1.dp else 0.6.dp,
                    color = if (draggingLetter != null) tokens.accentPrimary.copy(alpha = 0.65f) else tokens.glassBorder.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(15.dp)
                )
                .onSizeChanged { leftRailHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(letterIndexPairs) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        jumpByLeftY(down.position.y)
                        drag(down.id) { change ->
                            change.consume()
                            jumpByLeftY(change.position.y)
                        }
                        draggingLetter = null
                    }
                }
                .padding(vertical = 4.dp)
                .testTag("library_left_alphabet_scroller"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            displayLetters.forEach { ch ->
                val isHighlighted = highlightedLetter == ch
                Text(
                    text = ch,
                    fontSize = if (isHighlighted) 12.sp else 10.sp,
                    fontWeight = if (isHighlighted) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isHighlighted) tokens.accentPrimary else tokens.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }

        draggingLetter?.let { ch ->
            Surface(
                modifier = Modifier
                    .padding(start = 42.dp)
                    .size(58.dp),
                shape = CircleShape,
                color = tokens.accentPrimary,
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = ch,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF031126)
                    )
                }
            }
        }
    }
}

@Composable
private fun RightDraggableScrollbar(
    totalCount: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var rightTrackHeightPx by remember { mutableIntStateOf(1) }
    var isDraggingScrollbar by remember { mutableStateOf(false) }
    var dragScrollFraction by remember { mutableFloatStateOf(0f) }

    val thumbHeightDp = 48.dp
    val thumbHeightPx = with(density) { thumbHeightDp.toPx() }

    fun scrollByRightY(y: Float) {
        if (totalCount <= 0 || rightTrackHeightPx <= 0) return
        val fraction = (y / rightTrackHeightPx.toFloat()).coerceIn(0f, 1f)
        dragScrollFraction = fraction
        val visibleCount = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
        val maxFirstIndex = (totalCount - visibleCount).coerceAtLeast(0)
        val targetIdx = (fraction * maxFirstIndex).roundToInt().coerceIn(0, (totalCount - 1).coerceAtLeast(0))
        scope.launch { listState.scrollToItem(targetIdx) }
    }

    Box(modifier = modifier.fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(end = 2.dp, top = 12.dp, bottom = 112.dp)
                .width(22.dp)
                .onSizeChanged { rightTrackHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(totalCount) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isDraggingScrollbar = true
                        scrollByRightY(down.position.y)
                        drag(down.id) { change ->
                            change.consume()
                            scrollByRightY(change.position.y)
                        }
                        isDraggingScrollbar = false
                    }
                }
                .testTag("library_right_scrollbar"),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(tokens.glassBorder.copy(alpha = 0.45f))
            )
            // Compute thumb offset strictly in the layout phase -> 0 recompositions while scrolling!
            Box(
                modifier = Modifier
                    .offset {
                        val travelPx = (rightTrackHeightPx - thumbHeightPx).coerceAtLeast(0f)
                        val fraction = if (isDraggingScrollbar) {
                            dragScrollFraction
                        } else {
                            val visibleCount = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                            if (totalCount <= visibleCount) {
                                0f
                            } else {
                                val maxFirstIndex = (totalCount - visibleCount).coerceAtLeast(1)
                                (listState.firstVisibleItemIndex.toFloat() / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                        IntOffset(0, (fraction * travelPx).roundToInt())
                    }
                    .width(if (isDraggingScrollbar) 10.dp else 7.dp)
                    .height(thumbHeightDp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isDraggingScrollbar) tokens.accentPrimary
                        else tokens.accentPrimary.copy(alpha = 0.88f)
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.48f), RoundedCornerShape(6.dp))
            )
        }

        if (isDraggingScrollbar) {
            val approxIdx = (dragScrollFraction * (totalCount - 1)).roundToInt().coerceIn(0, (totalCount - 1).coerceAtLeast(0)) + 1
            Surface(
                modifier = Modifier.padding(end = 30.dp),
                shape = RoundedCornerShape(14.dp),
                color = tokens.accentPrimary,
                shadowElevation = 6.dp
            ) {
                Text(
                    text = "$approxIdx / $totalCount",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF031126),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryControlsDialog(
    tabTitles: List<String>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    availableFormats: List<String>,
    selectedFormat: String,
    onSelectFormat: (String) -> Unit,
    selectedSort: SortOption,
    onSelectSort: (SortOption) -> Unit,
    isScanning: Boolean,
    onRescan: () -> Unit,
    onStartMultiSelect: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalKarlukTokens.current
    val isLight = tokens.isLightTheme
    val motifGold = if (isLight) Color(0xFFB87400) else Color(0xFFF6B93B)
    val motifSky = if (isLight) Color(0xFF0077C8) else UyghurSkyBlue
    val motifEmerald = if (isLight) Color(0xFF0A8F6B) else Color(0xFF2EE6A6)
    val motifViolet = if (isLight) Color(0xFF6B3FD6) else Color(0xFFA78BFA)
    val motifTeal = if (isLight) Color(0xFF0D9488) else Color(0xFF2DD4BF)
    val motifRose = if (isLight) Color(0xFFDB2777) else Color(0xFFF472B6)

    val tabVisuals = listOf(
        Triple(Icons.Rounded.LibraryMusic, motifSky, IslamicBadgeStyle.RUB_EL_HIZB),
        Triple(Icons.Rounded.Album, motifViolet, IslamicBadgeStyle.UYGHUR_ARCH),
        Triple(Icons.Rounded.Person, motifEmerald, IslamicBadgeStyle.RUB_EL_HIZB),
        Triple(Icons.Rounded.Folder, motifGold, IslamicBadgeStyle.UYGHUR_ARCH),
        Triple(Icons.AutoMirrored.Rounded.QueueMusic, motifTeal, IslamicBadgeStyle.RUB_EL_HIZB),
        Triple(Icons.Rounded.History, motifRose, IslamicBadgeStyle.UYGHUR_ARCH)
    )

    val sortVisuals = listOf(
        Triple(SortOption.TITLE, R.string.sort_title, Icons.Rounded.SortByAlpha to motifSky),
        Triple(SortOption.ARTIST, R.string.sort_artist, Icons.Rounded.Person to motifEmerald),
        Triple(SortOption.DATE_ADDED, R.string.sort_date_added, Icons.Rounded.CalendarMonth to motifGold),
        Triple(SortOption.DURATION, R.string.sort_duration, Icons.Rounded.Timer to motifViolet)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) Color.White else Color(0xFF0E2150),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IslamicMotifIconBadge(
                    icon = Icons.Rounded.LibraryMusic,
                    accentColor = motifGold,
                    secondaryColor = IdKahGoldLight,
                    size = 34.dp,
                    style = IslamicBadgeStyle.RUB_EL_HIZB,
                    isLightTheme = isLight
                )
                Text(
                    text = stringResource(R.string.library_menu_title),
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick actions: Rescan & Multi-Select with Islamic motif badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onRescan,
                        shape = RoundedCornerShape(14.dp),
                        color = motifEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, motifEmerald.copy(alpha = 0.50f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("library_rescan_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = motifEmerald
                                )
                            } else {
                                IslamicMotifIconBadge(
                                    icon = Icons.Rounded.Refresh,
                                    accentColor = motifEmerald,
                                    size = 28.dp,
                                    style = IslamicBadgeStyle.RUB_EL_HIZB,
                                    isLightTheme = isLight
                                )
                            }
                            Text(
                                text = stringResource(R.string.action_rescan),
                                color = tokens.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onStartMultiSelect,
                        shape = RoundedCornerShape(14.dp),
                        color = motifSky.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, motifSky.copy(alpha = 0.50f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("library_multiselect_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicMotifIconBadge(
                                icon = Icons.Rounded.CheckBox,
                                accentColor = motifSky,
                                size = 28.dp,
                                style = IslamicBadgeStyle.UYGHUR_ARCH,
                                isLightTheme = isLight
                            )
                            Text(
                                text = stringResource(R.string.action_select),
                                color = tokens.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                HorizontalDivider(color = tokens.glassBorder.copy(alpha = 0.4f))

                // Categories with distinct colorful Islamic/Uyghur badges
                Text(
                    text = stringResource(R.string.library_category),
                    style = MaterialTheme.typography.titleSmall,
                    color = motifGold,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabTitles.forEachIndexed { idx, title ->
                        val isSelected = selectedTab == idx
                        val (icon, accent, style) = tabVisuals.getOrElse(idx) {
                            Triple(Icons.Rounded.LibraryMusic, motifSky, IslamicBadgeStyle.RUB_EL_HIZB)
                        }
                        Surface(
                            onClick = { onSelectTab(idx) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) accent.copy(alpha = 0.22f) else tokens.glassSurface.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (isSelected) 1.2.dp else 0.7.dp,
                                color = if (isSelected) accent else tokens.glassBorder.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_tab_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                IslamicMotifIconBadge(
                                    icon = icon,
                                    accentColor = accent,
                                    size = 26.dp,
                                    style = style,
                                    isLightTheme = isLight
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) accent else tokens.textPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Format filters
                if (availableFormats.size > 2) {
                    HorizontalDivider(color = tokens.glassBorder.copy(alpha = 0.4f))
                    Text(
                        text = stringResource(R.string.action_filter_format),
                        style = MaterialTheme.typography.titleSmall,
                        color = motifTeal,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableFormats.forEach { fmt ->
                            val isAll = fmt == "ALL"
                            val isSelected = selectedFormat == fmt
                            Surface(
                                onClick = { onSelectFormat(fmt) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) motifTeal.copy(alpha = 0.22f) else tokens.glassSurface.copy(alpha = 0.42f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.1.dp else 0.7.dp,
                                    color = if (isSelected) motifTeal else tokens.glassBorder.copy(alpha = 0.48f)
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IslamicMotifIconBadge(
                                        icon = Icons.Rounded.Audiotrack,
                                        accentColor = if (isSelected) motifTeal else motifGold,
                                        size = 22.dp,
                                        style = IslamicBadgeStyle.UYGHUR_ARCH,
                                        isLightTheme = isLight
                                    )
                                    Text(
                                        text = if (isAll) stringResource(R.string.filter_all_formats) else fmt,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) motifTeal else tokens.textPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = tokens.glassBorder.copy(alpha = 0.4f))

                // Sort options with colorful cultural badges
                Text(
                    text = stringResource(R.string.action_sort),
                    style = MaterialTheme.typography.titleSmall,
                    color = motifViolet,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sortVisuals.forEachIndexed { idx, (opt, labelRes, iconAccent) ->
                        val isSelected = selectedSort == opt
                        val (icon, accent) = iconAccent
                        Surface(
                            onClick = { onSelectSort(opt) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accent.copy(alpha = 0.22f) else tokens.glassSurface.copy(alpha = 0.42f),
                            border = BorderStroke(
                                width = if (isSelected) 1.1.dp else 0.7.dp,
                                color = if (isSelected) accent else tokens.glassBorder.copy(alpha = 0.48f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_sort_${opt.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IslamicMotifIconBadge(
                                    icon = icon,
                                    accentColor = accent,
                                    size = 24.dp,
                                    style = if (idx % 2 == 0) IslamicBadgeStyle.RUB_EL_HIZB else IslamicBadgeStyle.UYGHUR_ARCH,
                                    isLightTheme = isLight
                                )
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) accent else tokens.textPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_done),
                    color = tokens.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun CollectionDetailScreen(
    title: String,
    songs: List<Song>,
    playlists: List<Playlist>,
    activeSongId: Long?,
    isPlaying: Boolean,
    canExcludeFolder: Boolean = false,
    playlistId: Long? = null,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onShuffleSongs: (List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (List<Song>) -> Unit,
    onAddToPlaylist: (Long, List<Long>) -> Unit,
    onCreatePlaylist: (String, List<Long>) -> Unit,
    onRenameSong: (Long, String) -> Unit = { _, _ -> },
    onRemoveFromPlaylist: ((Long) -> Unit)? = null,
    onExcludeFolder: (() -> Unit)? = null,
    onRemoveFromLibrary: (Long) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalKarlukTokens.current
    var optionSong by remember { mutableStateOf<Song?>(null) }
    var deleteTargetSong by remember { mutableStateOf<Song?>(null) }
    var playlistPickerSong by remember { mutableStateOf<Song?>(null) }
    var detailSong by remember { mutableStateOf<Song?>(null) }
    var renameTargetSong by remember { mutableStateOf<Song?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            KarlukTopBar(
                title = title,
                onBack = onBack,
                actions = {
                    if (canExcludeFolder && onExcludeFolder != null) {
                        Surface(
                            onClick = { onExcludeFolder(); onBack() },
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFF6E8A).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFF6E8A).copy(alpha = 0.45f)),
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("hide_folder_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = stringResource(R.string.files_exclude_folder),
                                    tint = Color(0xFFFF6E8A),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.files_exclude_folder),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFF6E8A),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            )

            if (songs.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlaySongs(songs, 0) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = Color(0xFF031126)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_play_all), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onShuffleSongs(songs) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = tokens.accentPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_shuffle_all), color = tokens.textPrimary)
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = songs,
                    key = { _, s -> s.id },
                    contentType = { _, _ -> "song_row" }
                ) { idx, song ->
                    SongRowItem(
                        song = song,
                        isCurrent = activeSongId == song.id,
                        isPlaying = isPlaying,
                        onClick = { onPlaySongs(songs, idx) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onMoreClick = { optionSong = song }
                    )
                }
            }
        }
    }

    optionSong?.let { song ->
        SongOptionsDialog(
            song = song,
            onDismiss = { optionSong = null },
            onPlayNow = { onPlaySongs(listOf(song), 0) },
            onPlayNext = { onPlayNext(song) },
            onAddToQueue = { onAddToQueue(listOf(song)) },
            onToggleFavorite = { onToggleFavorite(song.id) },
            onAddToPlaylist = { playlistPickerSong = song },
            onRename = { renameTargetSong = song },
            onShare = { ShareUtils.shareSong(context, song) },
            onShowDetails = { detailSong = song },
            onRemoveFromLibrary = { deleteTargetSong = song }
        )
    }

    renameTargetSong?.let { song ->
        RenameSongDialog(
            song = song,
            onDismiss = { renameTargetSong = null },
            onConfirm = { newTitle -> onRenameSong(song.id, newTitle) }
        )
    }

    playlistPickerSong?.let { song ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { playlistPickerSong = null },
            onSelectPlaylist = { pid -> onAddToPlaylist(pid, listOf(song.id)) },
            onCreatePlaylist = { name -> onCreatePlaylist(name, listOf(song.id)) }
        )
    }

    detailSong?.let { song ->
        SongDetailsDialog(song = song, onDismiss = { detailSong = null })
    }

    deleteTargetSong?.let { song ->
        DeleteConfirmDialog(
            itemTitle = song.title,
            onConfirm = {
                if (playlistId != null && onRemoveFromPlaylist != null) {
                    onRemoveFromPlaylist(song.id)
                } else {
                    onRemoveFromLibrary(song.id)
                }
            },
            onDismiss = { deleteTargetSong = null }
        )
    }
}
