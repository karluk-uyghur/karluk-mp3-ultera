package com.example.feature.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.FormatUtils
import com.example.core.designsystem.FormatBadge
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.IdKahGoldLight
import com.example.core.designsystem.IslamicBadgeStyle
import com.example.core.designsystem.IslamicMotifIconBadge
import com.example.core.designsystem.LocalKarlukTokens
import com.example.core.designsystem.SongArtworkThumb
import com.example.core.designsystem.UyghurSkyBlue
import com.example.core.designsystem.localizedAlbum
import com.example.core.designsystem.localizedArtist
import com.example.domain.model.Playlist
import com.example.domain.model.Song

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Send
import androidx.compose.ui.platform.LocalContext
import com.example.core.common.ShareUtils
import com.example.data.update.AppUpdateChecker

@Composable
fun SongOptionsDialog(
    song: Song,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRename: () -> Unit = {},
    onShare: () -> Unit = {},
    onShowDetails: () -> Unit,
    onRemoveFromLibrary: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalKarlukTokens.current
    var pickingShareTarget by remember(song.id) { mutableStateOf(false) }
    var telegramClients by remember(song.id) {
        mutableStateOf<List<AppUpdateChecker.TelegramClientOption>>(emptyList())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        title = {
            if (pickingShareTarget) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.share_choose_target_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SongArtworkThumb(
                        artworkUri = song.customBackgroundUri?.takeIf { it.isNotBlank() } ?: song.artworkUri,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FormatBadge(formatLabel = song.formatLabel)
                            Text(
                                text = song.localizedArtist(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        text = {
            val isLight = tokens.isLightTheme
            val motifEmerald = if (isLight) Color(0xFF0A8F6B) else Color(0xFF2EE6A6)
            val motifSky = if (isLight) Color(0xFF0077C8) else UyghurSkyBlue
            val motifViolet = if (isLight) Color(0xFF6B3FD6) else Color(0xFFA78BFA)
            val motifRose = if (isLight) Color(0xFFD61F55) else Color(0xFFFF4D7D)
            val motifGold = if (isLight) Color(0xFFB87400) else Color(0xFFF6B93B)
            val motifTeal = if (isLight) Color(0xFF0D9488) else Color(0xFF2DD4BF)
            val motifSapphire = if (isLight) Color(0xFF2563EB) else Color(0xFF60A5FA)
            val motifIndigo = if (isLight) Color(0xFF4F46E5) else Color(0xFF818CF8)
            val motifCoral = if (isLight) Color(0xFFD92D52) else Color(0xFFFF6E8A)

            if (pickingShareTarget) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    telegramClients.forEach { client ->
                        OptionActionRow(
                            icon = Icons.Rounded.Send,
                            label = stringResource(R.string.share_with_app, client.label),
                            tint = motifSky,
                            badgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
                            modifier = Modifier.testTag("share_target_${client.packageName}")
                        ) {
                            ShareUtils.shareSong(context, song, targetPackage = client.packageName)
                            onDismiss()
                        }
                    }
                    OptionActionRow(
                        icon = Icons.Rounded.Share,
                        label = stringResource(R.string.share_other_apps),
                        tint = motifTeal,
                        badgeStyle = IslamicBadgeStyle.UYGHUR_ARCH,
                        modifier = Modifier.testTag("share_target_other")
                    ) {
                        ShareUtils.shareSong(context, song, targetPackage = null)
                        onDismiss()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OptionActionRow(
                        icon = Icons.Rounded.PlayArrow,
                        label = stringResource(R.string.action_play),
                        tint = motifEmerald,
                        badgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
                        modifier = Modifier.testTag("song_option_play")
                    ) {
                        onPlayNow(); onDismiss()
                    }
                    OptionActionRow(
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        label = stringResource(R.string.action_play_next),
                        tint = motifSky,
                        badgeStyle = IslamicBadgeStyle.UYGHUR_ARCH,
                        modifier = Modifier.testTag("song_option_play_next")
                    ) {
                        onPlayNext(); onDismiss()
                    }
                    OptionActionRow(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = stringResource(R.string.action_add_to_queue),
                        tint = motifViolet,
                        badgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
                        modifier = Modifier.testTag("song_option_queue")
                    ) {
                        onAddToQueue(); onDismiss()
                    }
                    OptionActionRow(
                        icon = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = stringResource(R.string.home_quick_favorites),
                        tint = motifRose,
                        badgeStyle = IslamicBadgeStyle.UYGHUR_ARCH,
                        modifier = Modifier.testTag("song_option_favorite")
                    ) {
                        onToggleFavorite(); onDismiss()
                    }
                    OptionActionRow(
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        label = stringResource(R.string.action_add_to_playlist),
                        tint = motifGold,
                        badgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
                        modifier = Modifier.testTag("song_option_playlist")
                    ) {
                        onDismiss(); onAddToPlaylist()
                    }
                    OptionActionRow(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.rename_nasheed_title),
                        tint = motifTeal,
                        badgeStyle = IslamicBadgeStyle.UYGHUR_ARCH,
                        modifier = Modifier.testTag("song_option_rename")
                    ) {
                        onDismiss(); onRename()
                    }
                    OptionActionRow(
                        icon = Icons.Rounded.Share,
                        label = stringResource(R.string.action_share),
                        tint = motifSapphire,
                        badgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
                        modifier = Modifier.testTag("song_option_share")
                    ) {
                        val freshClients = AppUpdateChecker.getInstalledTelegramClients(context)
                        telegramClients = freshClients
                        if (freshClients.isNotEmpty()) {
                            pickingShareTarget = true
                        } else {
                            onDismiss()
                            onShare()
                        }
                    }
                    OptionActionRow(
                        icon = Icons.Rounded.Info,
                        label = stringResource(R.string.files_details),
                        tint = motifIndigo,
                        badgeStyle = IslamicBadgeStyle.UYGHUR_ARCH,
                        modifier = Modifier.testTag("song_option_details")
                    ) {
                        onDismiss(); onShowDetails()
                    }
                    OptionActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.action_delete),
                        tint = motifCoral,
                        isDestructive = true,
                        badgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
                        modifier = Modifier.testTag("song_option_delete")
                    ) {
                        onDismiss(); onRemoveFromLibrary()
                    }
                }
            }
        },
        confirmButton = {
            if (pickingShareTarget) {
                TextButton(onClick = { pickingShareTarget = false }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_cancel), color = tokens.accentPrimary)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = tokens.accentPrimary)
                }
            }
        }
    )
}

@Composable
fun ShareTargetDialog(
    clients: List<AppUpdateChecker.TelegramClientOption>,
    onSelectTarget: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalKarlukTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.example.core.designsystem.KarlukLogoImage(size = 44.dp, animated = true)
                Text(
                    text = stringResource(R.string.share_choose_target_title),
                    color = tokens.textPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                clients.forEach { client ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("share_dialog_client_${client.packageName}"),
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            onDismiss()
                            onSelectTarget(client.packageName)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, tint = tokens.accentPrimary)
                            Text(
                                text = stringResource(R.string.share_with_app, client.label),
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("share_dialog_other_apps"),
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        onDismiss()
                        onSelectTarget(null)
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = tokens.accentPrimary)
                        Text(
                            text = stringResource(R.string.share_other_apps),
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("share_dialog_cancel_btn")
            ) {
                Text(stringResource(R.string.action_cancel), color = tokens.textSecondary)
            }
        }
    )
}

@Composable
fun TelegramClientChooserDialog(
    clients: List<AppUpdateChecker.TelegramClientOption>,
    onSelectClient: (String) -> Unit,
    onOpenSystemChooser: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalKarlukTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
        title = {
            Text(
                text = stringResource(R.string.update_choose_client),
                color = tokens.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                clients.forEach { client ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("update_client_${client.packageName}"),
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            onDismiss()
                            onSelectClient(client.packageName)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, tint = tokens.accentPrimary)
                            Text(
                                text = stringResource(R.string.update_open_with, client.label),
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("update_client_system_chooser"),
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        onDismiss()
                        onOpenSystemChooser()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = tokens.accentPrimary)
                        Text(
                            text = stringResource(R.string.update_open_channel),
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_client_cancel_btn")
            ) {
                Text(stringResource(R.string.action_cancel), color = tokens.textSecondary)
            }
        }
    )
}

@Composable
fun RenameSongDialog(
    song: Song,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val tokens = LocalKarlukTokens.current
    var newTitle by remember(song.id) { mutableStateOf(song.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
        title = {
            Text(
                text = stringResource(R.string.rename_nasheed_title),
                color = tokens.textPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                placeholder = { Text(stringResource(R.string.rename_nasheed_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_nasheed_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = newTitle.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed)
                    }
                    onDismiss()
                },
                enabled = newTitle.isNotBlank(),
                modifier = Modifier.testTag("rename_nasheed_save")
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = tokens.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = tokens.textSecondary
                )
            }
        }
    )
}

@Composable
private fun OptionActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = LocalKarlukTokens.current.accentPrimary,
    isDestructive: Boolean = false,
    badgeStyle: IslamicBadgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalKarlukTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IslamicMotifIconBadge(
            icon = icon,
            accentColor = tint,
            secondaryColor = IdKahGoldLight,
            size = 34.dp,
            style = badgeStyle,
            isLightTheme = tokens.isLightTheme
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isDestructive) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isDestructive) tint else tokens.textPrimary
        )
    }
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit
) {
    val tokens = LocalKarlukTokens.current
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
        title = {
            Text(stringResource(R.string.action_add_to_playlist), color = tokens.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text(stringResource(R.string.playlists_name_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_playlist_inline_input")
                    )
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onCreatePlaylist(newName.trim())
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentPrimary,
                            contentColor = Color(0xFF041126)
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_create))
                    }
                }

                if (playlists.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(playlists, key = { it.id }, contentType = { "playlist_picker_row" }) { pl ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                onClick = {
                                    onSelectPlaylist(pl.id)
                                    onDismiss()
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = stringResource(R.string.playlists_songs_count, pl.songs.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = tokens.accentPrimary)
            }
        }
    )
}

@Composable
fun SongDetailsDialog(
    song: Song,
    onDismiss: () -> Unit
) {
    val tokens = LocalKarlukTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
        title = {
            Text(stringResource(R.string.files_details), color = tokens.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailLine(stringResource(R.string.sort_title), song.title)
                DetailLine(stringResource(R.string.sort_artist), song.localizedArtist())
                DetailLine(stringResource(R.string.tab_albums), song.localizedAlbum())
                DetailLine(stringResource(R.string.action_filter_format), "${song.formatLabel} (${song.mimeType})")
                DetailLine(stringResource(R.string.sort_duration), FormatUtils.formatDuration(song.duration))
                DetailLine(stringResource(R.string.storage_total_size), FormatUtils.formatFileSize(song.fileSize))
                DetailLine(stringResource(R.string.tab_folders), song.folderName)
                DetailLine("URI", song.uri)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done), color = tokens.accentPrimary, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    val tokens = LocalKarlukTokens.current
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tokens.accentPrimary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
