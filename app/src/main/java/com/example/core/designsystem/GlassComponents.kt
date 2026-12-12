package com.example.core.designsystem

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.common.FormatUtils
import com.example.domain.model.AppLanguage
import com.example.domain.model.Song
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun localizedArtistName(raw: String): String {
    return if (raw.isBlank() || raw == "Unknown Artist" || raw == "<unknown>") {
        stringResource(R.string.unknown_artist)
    } else {
        raw
    }
}

@Composable
fun localizedAlbumName(raw: String): String {
    return if (raw.isBlank() || raw == "Unknown Album" || raw == "<unknown>") {
        stringResource(R.string.unknown_album)
    } else {
        raw
    }
}

@Composable
fun Song.localizedArtist(): String = localizedArtistName(artist)

@Composable
fun Song.localizedAlbum(): String = localizedAlbumName(album)

@Composable
fun DeleteConfirmDialog(
    itemTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalKarlukTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isLightTheme) Color.White else Color(0xFF0E2150),
        title = {
            Text(
                text = stringResource(R.string.action_delete_confirm_title),
                color = tokens.textPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.action_delete_confirm_msg, itemTitle),
                color = tokens.textSecondary
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_delete_btn")
            ) {
                Text(
                    text = stringResource(R.string.action_delete),
                    color = Color(0xFFFF5E7E),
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
fun KarlukBackground(
    modifier: Modifier = Modifier,
    overrideBackgroundUri: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalKarlukTokens.current
    val context = LocalContext.current
    val activeBgUri = overrideBackgroundUri?.takeIf { it.isNotBlank() } ?: tokens.customBackgroundUri
    val hasCustomBg = !activeBgUri.isNullOrBlank()
    val customBgRequest = remember(activeBgUri, context) {
        if (activeBgUri.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(activeBgUri)
            .size(1080, 1920)
            .crossfade(false)
            .build()
    }
    val scrimBrush = remember(tokens.isLightTheme, tokens.glassOpacity) {
        val scrimSpec = resolveGlassAlphaSpec(tokens.glassOpacity, tokens.isLightTheme)
        Brush.verticalGradient(
            colors = if (tokens.isLightTheme) {
                listOf(
                    Color(0xFFEEF4FF).copy(alpha = scrimSpec.scrimTopAlpha),
                    Color(0xFFDCE8FC).copy(alpha = scrimSpec.scrimMidAlpha),
                    Color(0xFFCADBFA).copy(alpha = scrimSpec.scrimBottomAlpha)
                )
            } else {
                listOf(
                    Color(0xFF040B1F).copy(alpha = scrimSpec.scrimTopAlpha),
                    Color(0xFF081840).copy(alpha = scrimSpec.scrimMidAlpha),
                    Color(0xFF040B1F).copy(alpha = scrimSpec.scrimBottomAlpha)
                )
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(tokens.bgTop, tokens.bgMiddle, tokens.bgBottom)
                )
                val showGlows = !tokens.lowPowerMode && !hasCustomBg
                val topCenter = Offset(size.width * 0.85f, size.height * 0.14f)
                val topRadius = (size.width * 0.65f).coerceAtLeast(1f)
                val topGlow = if (showGlows) {
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.accentPrimary.copy(alpha = if (tokens.isLightTheme) 0.14f else 0.18f),
                            Color.Transparent
                        ),
                        center = topCenter,
                        radius = topRadius
                    )
                } else null
                val bottomCenter = Offset(size.width * 0.15f, size.height * 0.72f)
                val bottomRadius = (size.width * 0.70f).coerceAtLeast(1f)
                val bottomGlow = if (showGlows) {
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.accentViolet.copy(alpha = if (tokens.isLightTheme) 0.10f else 0.18f),
                            Color.Transparent
                        ),
                        center = bottomCenter,
                        radius = bottomRadius
                    )
                } else null
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    if (topGlow != null) {
                        drawCircle(brush = topGlow, center = topCenter, radius = topRadius)
                    }
                    if (bottomGlow != null) {
                        drawCircle(brush = bottomGlow, center = bottomCenter, radius = bottomRadius)
                    }
                }
            }
    ) {
        if (customBgRequest != null) {
            AsyncImage(
                model = customBgRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimBrush)
            )
        }
        content()
    }
}

private val CardShape16 = RoundedCornerShape(16.dp)
private val CardShape18 = RoundedCornerShape(18.dp)
private val CardShape20 = RoundedCornerShape(20.dp)
private val ThumbShape14 = RoundedCornerShape(14.dp)
private val BadgeShape6 = RoundedCornerShape(6.dp)

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardShape20,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalKarlukTokens.current
    val borderStroke = remember(
        highlighted,
        tokens.accentPrimary,
        tokens.accentViolet,
        tokens.glassBorder
    ) {
        if (highlighted) {
            BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        tokens.accentPrimary.copy(alpha = 0.85f),
                        tokens.accentViolet.copy(alpha = 0.55f)
                    )
                )
            )
        } else {
            BorderStroke(width = 0.9.dp, color = tokens.glassBorder.copy(alpha = tokens.glassBorder.alpha * 0.72f))
        }
    }

    Surface(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = shape,
        color = if (highlighted) tokens.glassSurfaceElevated else tokens.glassSurface,
        border = borderStroke,
        tonalElevation = 0.dp
    ) {
        Box(content = content)
    }
}

@Composable
fun KarlukTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val tokens = LocalKarlukTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_bar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_cancel),
                    tint = tokens.textPrimary
                )
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = actions
        )
    }
}

@Composable
fun GlowingPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    size: Dp = 68.dp,
    enabled: Boolean = true,
    testTag: String = "play_pause_button"
) {
    val tokens = LocalKarlukTokens.current
    val buttonBrush = remember(tokens.accentSecondary, tokens.accentPrimary) {
        Brush.linearGradient(colors = listOf(tokens.accentSecondary, tokens.accentPrimary))
    }
    Box(
        modifier = Modifier
            .size(size + 14.dp)
            .drawWithCache {
                val glowRadius = (this.size.minDimension / 2f).coerceAtLeast(1f)
                val glowBrush = if (enabled && !tokens.lowPowerMode) {
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.accentPrimary.copy(alpha = if (isPlaying) 0.45f else 0.25f),
                            Color.Transparent
                        ),
                        radius = glowRadius
                    )
                } else null
                onDrawBehind {
                    if (glowBrush != null) {
                        drawCircle(brush = glowBrush, radius = glowRadius)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(brush = buttonBrush, alpha = if (enabled) 1f else 0.42f)
                .border(1.5.dp, Color.White.copy(alpha = if (enabled) 0.55f else 0.28f), CircleShape)
                .clickable(enabled = enabled, onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White.copy(alpha = if (enabled) 1f else 0.6f),
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun SpinningVinylArtwork(
    artworkUri: String?,
    isPlaying: Boolean,
    size: Dp = 200.dp,
    modifier: Modifier = Modifier,
    customBackgroundUri: String? = null
) {
    val tokens = LocalKarlukTokens.current
    val context = LocalContext.current
    var spinAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, tokens.lowPowerMode) {
        if (!isPlaying) return@LaunchedEffect
        val frameDelayMs = if (tokens.lowPowerMode) 48L else 33L
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { nanos ->
                val dtSec = if (lastNanos == 0L) (frameDelayMs / 1000f)
                else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.01f, 0.10f)
                lastNanos = nanos
                spinAngle = (spinAngle + dtSec * (360f / 8.5f)) % 360f
            }
            delay(frameDelayMs)
        }
    }

    val hasCustomDiscBg = !customBackgroundUri.isNullOrBlank()
    var artworkFailed by remember(artworkUri) { mutableStateOf(false) }

    val customDiscRequest = remember(customBackgroundUri, context) {
        if (customBackgroundUri.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(customBackgroundUri)
            .size(480)
            .crossfade(false)
            .build()
    }
    val artworkRequest = remember(artworkUri, context) {
        if (artworkUri.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(artworkUri)
            .size(384)
            .crossfade(false)
            .build()
    }
    val discAccentBrush = remember(tokens.accentSecondary, tokens.accentViolet) {
        Brush.linearGradient(colors = listOf(tokens.accentSecondary, tokens.accentViolet))
    }
    val vinylSweepBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFF0A142D),
                Color(0xFF284F9E),
                Color(0xFF070F26),
                Color(0xFF3364BA),
                Color(0xFF0A142D)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size + 26.dp)
            .drawWithCache {
                val glowRadius = (this.size.minDimension / 2f).coerceAtLeast(1f)
                val glowBrush = if (!tokens.lowPowerMode) {
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.accentPrimary.copy(alpha = 0.34f),
                            tokens.accentViolet.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        radius = glowRadius
                    )
                } else null
                onDrawBehind {
                    if (glowBrush != null) {
                        drawCircle(brush = glowBrush, radius = glowRadius)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (hasCustomDiscBg && customDiscRequest != null) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        rotationZ = spinAngle
                        clip = true
                        shape = CircleShape
                    }
                    .background(discAccentBrush)
                    .border(2.5.dp, tokens.accentPrimary.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = customDiscRequest,
                    contentDescription = stringResource(R.string.now_playing_custom_bg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .size(size * 0.88f)
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(size * 0.16f)
                        .clip(CircleShape)
                        .background(Color(0xFF071128).copy(alpha = 0.82f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        rotationZ = spinAngle
                        clip = true
                        shape = CircleShape
                    }
                    .background(vinylSweepBrush)
                    .border(2.5.dp, tokens.accentPrimary.copy(alpha = 0.78f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(size * 0.86f)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(size * 0.72f)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(tokens.accentPrimary.copy(alpha = 0.88f))
                )

                Box(
                    modifier = Modifier
                        .size(size * 0.56f)
                        .clip(CircleShape)
                        .background(discAccentBrush)
                        .border(2.dp, Color.White.copy(alpha = 0.50f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (artworkRequest != null && !artworkFailed) {
                        AsyncImage(
                            model = artworkRequest,
                            contentDescription = "Album artwork",
                            contentScale = ContentScale.Crop,
                            onError = { artworkFailed = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(size * 0.28f)
                        )
                    }
                }
            }
        }
    }
}

val LocalSpectrumFlow = staticCompositionLocalOf<StateFlow<FloatArray>?> { null }

@Composable
fun SpectrumVisualizerCanvas(
    spectrumFlow: StateFlow<FloatArray>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val barCount = 23
    val half = (barCount - 1) / 2f
    val centerBarIdx = barCount / 2

    // Graceful resting contour with an unmistakable tallest central bar for the sparrow to perch on when paused
    val restLevels = remember {
        FloatArray(barCount) { i ->
            val d = kotlin.math.abs(i - half) / half
            val crestBoost = if (i == centerBarIdx) 0.08f else if (kotlin.math.abs(i - centerBarIdx) == 1) 0.03f else 0f
            (0.09f + 0.25f * cos(d * PI.toFloat() * 0.5f) + crestBoost).coerceIn(0.08f, 0.44f)
        }
    }
    val domeWeights = remember {
        FloatArray(barCount) { i ->
            val d = kotlin.math.abs(i - half) / half
            0.52f + 0.48f * cos(d * PI.toFloat() * 0.44f)
        }
    }
    val bandMapPos = remember {
        FloatArray(barCount) { i ->
            val d = kotlin.math.abs(i - half) / half
            kotlin.math.sqrt(d) * 0.35f + d * 0.65f
        }
    }

    val displayLevels = remember { FloatArray(barCount) { restLevels[it] } }
    val peakLevels = remember { FloatArray(barCount) { restLevels[it] } }
    val rawTargets = remember { FloatArray(barCount) }
    // Reusable sparrow kinematics state:
    // [0]=flightPhase, [1]=xNorm, [2]=yLevelNorm, [3]=wingPhase, [4]=facingDir, [5]=perchBlend (0=flying, 1=perched), [6]=pitchTilt
    val birdState = remember { floatArrayOf(0f, (centerBarIdx + 0.5f) / barCount, restLevels[centerBarIdx], 0f, 1f, 1f, 0f) }
    val birdBodyPath = remember { Path() }
    val birdBellyPath = remember { Path() }
    val birdCrownPath = remember { Path() }
    val birdNearWingPath = remember { Path() }
    val birdFarWingPath = remember { Path() }
    val birdTailPath = remember { Path() }
    val birdBeakPath = remember { Path() }
    var animTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, spectrumFlow, tokens.lowPowerMode) {
        val frameDelayMs = if (tokens.lowPowerMode) 56L else 38L
        var lastTickNanos = 0L
        while (isActive) {
            var settled = false
            withFrameNanos { nanos ->
                val dtSec = if (lastTickNanos == 0L) (frameDelayMs / 1000f)
                else ((nanos - lastTickNanos) / 1_000_000_000f).coerceIn(0.01f, 0.09f)
                lastTickNanos = nanos

                val src = spectrumFlow.value
                val maxSrcIdx = (src.size - 1).coerceAtLeast(0)

                if (isPlaying && maxSrcIdx > 0) {
                    val effectiveMaxBand = (maxSrcIdx - 1).coerceAtLeast(1).toFloat()
                    for (i in 0 until barCount) {
                        val pos = bandMapPos[i] * effectiveMaxBand
                        val lo = pos.toInt().coerceIn(0, maxSrcIdx)
                        val hi = (lo + 1).coerceIn(0, maxSrcIdx)
                        val frac = pos - lo
                        val sampled = src[lo] * (1f - frac) + src[hi] * frac
                        val shaped = kotlin.math.sqrt(sampled.coerceIn(0f, 1f)) * 0.38f + sampled * 0.62f
                        rawTargets[i] = (shaped * domeWeights[i]).coerceIn(0.08f, 1f)
                    }
                } else {
                    for (i in 0 until barCount) {
                        rawTargets[i] = restLevels[i]
                    }
                }

                var anyMoving = false
                var tallestIdx = centerBarIdx
                var tallestLevel = -1f
                for (i in 0 until barCount) {
                    val target = if (isPlaying) {
                        val left = rawTargets[(i - 1).coerceAtLeast(0)]
                        val right = rawTargets[(i + 1).coerceAtMost(barCount - 1)]
                        (rawTargets[i] * 0.78f + (left + right) * 0.11f).coerceIn(0.08f, 1f)
                    } else {
                        restLevels[i]
                    }

                    val current = displayLevels[i]
                    val smoothFactor = if (target > current) 0.56f else 0.24f
                    val next = (current + (target - current) * smoothFactor).coerceIn(0.06f, 1f)
                    displayLevels[i] = next

                    if (next > tallestLevel) {
                        tallestLevel = next
                        tallestIdx = i
                    }

                    if (isPlaying) {
                        if (next >= peakLevels[i]) {
                            peakLevels[i] = next
                        } else {
                            peakLevels[i] = (peakLevels[i] - 0.018f).coerceAtLeast(next)
                        }
                    } else {
                        peakLevels[i] = (peakLevels[i] + (restLevels[i] - peakLevels[i]) * 0.24f)
                            .coerceAtLeast(next)
                        if (kotlin.math.abs(next - restLevels[i]) > 0.005f ||
                            kotlin.math.abs(peakLevels[i] - restLevels[i]) > 0.005f
                        ) {
                            anyMoving = true
                        }
                    }
                }

                // Sparrow (قۇشقاچ) kinematics:
                // - Playing: immediately flaps wings & takes flight gracefully over the reactive bars
                // - Paused: flies straight down and perches firmly on top of the tallest audio bar
                if (isPlaying) {
                    birdState[5] = (birdState[5] - dtSec * 6.0f).coerceAtLeast(0f)
                    birdState[0] = (birdState[0] + dtSec * 0.68f) % (2f * PI.toFloat())
                    val prevX = birdState[1]
                    val prevY = birdState[2]
                    val nextX = 0.50f + 0.37f * sin(birdState[0])
                    birdState[1] = nextX
                    val dx = nextX - prevX
                    if (kotlin.math.abs(dx) > 0.0005f) {
                        birdState[4] = if (dx >= 0f) 1f else -1f
                    }
                    val underIdx = (nextX * (barCount - 1)).toInt().coerceIn(0, barCount - 1)
                    val localColEnergy = maxOf(
                        displayLevels[underIdx],
                        displayLevels[(underIdx - 1).coerceAtLeast(0)],
                        displayLevels[(underIdx + 1).coerceAtMost(barCount - 1)]
                    )
                    val soarWave = 0.06f * sin(birdState[0] * 2.1f)
                    val targetBirdY = (localColEnergy + 0.24f + soarWave).coerceIn(0.38f, 1.04f)
                    birdState[2] = birdState[2] + (targetBirdY - birdState[2]) * 0.24f
                    val dy = birdState[2] - prevY
                    birdState[6] = (dy * 18f).coerceIn(-0.35f, 0.35f)
                    // Energetic sparrow wing-flapping rhythm boosted by live audio energy
                    val flapSpeed = 15.5f + localColEnergy * 10.5f
                    birdState[3] = (birdState[3] + dtSec * flapSpeed) % (2f * PI.toFloat())
                } else {
                    val perchTargetX = (tallestIdx + 0.5f) / barCount.toFloat()
                    val perchTargetY = tallestLevel.coerceAtLeast(restLevels[tallestIdx])
                    val xDiff = perchTargetX - birdState[1]
                    val yDiff = perchTargetY - birdState[2]
                    if (kotlin.math.abs(xDiff) > 0.015f) {
                        birdState[4] = if (xDiff >= 0f) 1f else -1f
                    }
                    birdState[1] += xDiff * 0.24f
                    birdState[2] += yDiff * 0.24f

                    val distToPerch = kotlin.math.abs(xDiff) + kotlin.math.abs(yDiff)
                    if (distToPerch < 0.06f) {
                        birdState[5] = (birdState[5] + dtSec * 5.2f).coerceAtMost(1f)
                        birdState[3] *= 0.65f
                    } else {
                        // Gentle landing wingbeat as it swoops onto the tallest bar
                        birdState[5] = (birdState[5] + dtSec * 1.4f).coerceAtMost(0.45f)
                        birdState[3] = (birdState[3] + dtSec * 12f) % (2f * PI.toFloat())
                    }
                    birdState[6] *= 0.72f

                    if (distToPerch > 0.004f || birdState[5] < 0.99f) {
                        anyMoving = true
                    }
                }

                animTick = nanos
                if (!isPlaying && !anyMoving) {
                    for (i in 0 until barCount) {
                        displayLevels[i] = restLevels[i]
                        peakLevels[i] = restLevels[i]
                    }
                    birdState[1] = (centerBarIdx + 0.5f) / barCount.toFloat()
                    birdState[2] = restLevels[centerBarIdx]
                    birdState[3] = 0f
                    birdState[5] = 1f
                    birdState[6] = 0f
                    settled = true
                }
            }
            if (settled) break
            delay(frameDelayMs)
        }
    }

    val cyan = tokens.accentPrimary
    val emerald = Color(0xFF26E6B8)
    val gold = Color(0xFFFFD45A)
    val isDark = !tokens.isLightTheme

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) {
                return@drawWithCache onDrawBehind {}
            }

            // Precompute layout metrics & Brushes ONCE per size/theme/playing state (0 allocations per frame!)
            val baselineY = h * 0.80f
            val topPadding = 18.dp.toPx().coerceAtMost(h * 0.34f)
            val maxUpperH = (baselineY - topPadding).coerceAtLeast(6f)
            val maxReflectH = (h - baselineY - 2.dp.toPx()).coerceAtLeast(2f)

            val maxSlotW = 11.dp.toPx()
            val slotW = (w / barCount).coerceAtMost(maxSlotW)
            val totalSpanW = slotW * barCount
            val startX = (w - totalSpanW) * 0.5f
            val barW = (slotW * 0.50f).coerceIn(2.2.dp.toPx(), 5.5.dp.toPx())
            val barOffsetInSlot = (slotW - barW) * 0.5f
            val cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            val minBarH = (barW * 0.75f).coerceAtMost(maxUpperH * 0.14f)

            val activeAlpha = if (isPlaying) 1f else if (isDark) 0.54f else 0.62f

            val barBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to gold.copy(alpha = 0.98f * activeAlpha),
                    0.38f to emerald.copy(alpha = 0.95f * activeAlpha),
                    0.78f to cyan.copy(alpha = 0.92f * activeAlpha),
                    1.00f to cyan.copy(alpha = 0.65f * activeAlpha)
                ),
                startY = baselineY - maxUpperH,
                endY = baselineY
            )
            val reflectBrush = Brush.verticalGradient(
                colors = listOf(
                    cyan.copy(alpha = if (isPlaying) (if (isDark) 0.24f else 0.18f) else 0.12f),
                    Color.Transparent
                ),
                startY = baselineY + 1.dp.toPx(),
                endY = baselineY + maxReflectH
            )
            val horizonBrush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.15f to cyan.copy(alpha = if (isPlaying) 0.30f else 0.18f),
                    0.50f to gold.copy(alpha = if (isPlaying) 0.42f else 0.24f),
                    0.85f to cyan.copy(alpha = if (isPlaying) 0.30f else 0.18f),
                    1.00f to Color.Transparent
                ),
                startX = startX,
                endX = startX + totalSpanW
            )

            val horizonStrokePx = 1.dp.toPx()
            val capHeight = 2.4.dp.toPx()
            val capGap = 2.8.dp.toPx()
            val capRadius = CornerRadius(capHeight * 0.5f, capHeight * 0.5f)
            val reflectGap = 1.5.dp.toPx()
            val birdScale = (h / 56.dp.toPx()).coerceIn(0.84f, 1.28f) * 1.dp.toPx()
            val birdMinY = 11.dp.toPx()
            val birdMaxY = (baselineY - 6.dp.toPx()).coerceAtLeast(birdMinY)

            // Realistic Eurasian Sparrow (قۇشقاچ) natural plumage palette
            val crownChestnut = Color(0xFF9E5128)
            val backBrown = Color(0xFFB57644)
            val wingCovertBrown = Color(0xFF8C5229)
            val primaryFeatherDark = Color(0xFF3E2212)
            val wingBarCream = Color(0xFFFFF3DA)
            val cheekCream = Color(0xFFFCEFD6)
            val bellyWarm = Color(0xFFF3E2C5)
            val earSpotDark = Color(0xFF2B170C)
            val tailBrown = Color(0xFF6B3C1E)
            val beakUpper = Color(0xFF3C291B)
            val beakLower = Color(0xFFD9A35B)
            val legColor = Color(0xFFD99A60)
            val eyeDark = Color(0xFF100B08)
            val featherStroke = Stroke(width = 0.75f * birdScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val legStroke = 0.95f * birdScale

            onDrawBehind {
                @Suppress("UNUSED_VARIABLE")
                val tick = animTick

                drawLine(
                    brush = horizonBrush,
                    start = Offset(startX, baselineY),
                    end = Offset(startX + totalSpanW, baselineY),
                    strokeWidth = horizonStrokePx
                )

                for (i in 0 until barCount) {
                    val level = displayLevels[i]
                    val x = startX + i * slotW + barOffsetInSlot
                    val barH = (level * maxUpperH).coerceAtLeast(minBarH)
                    val topY = baselineY - barH

                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = cornerRadius
                    )

                    val refH = (barH * 0.28f).coerceAtMost(maxReflectH - reflectGap)
                    if (refH > 1.5f) {
                        drawRect(
                            brush = reflectBrush,
                            topLeft = Offset(x, baselineY + reflectGap),
                            size = Size(barW, refH)
                        )
                    }

                    if (isPlaying && !tokens.lowPowerMode) {
                        val peakH = (peakLevels[i] * maxUpperH).coerceAtLeast(minBarH)
                        val peakTop = (baselineY - peakH - capGap - capHeight).coerceAtLeast(topPadding * 0.45f)
                        val capColor = when {
                            peakLevels[i] > 0.62f -> gold
                            peakLevels[i] > 0.34f -> emerald
                            else -> cyan
                        }
                        drawRoundRect(
                            color = capColor.copy(alpha = 0.92f),
                            topLeft = Offset(x, peakTop),
                            size = Size(barW, capHeight),
                            cornerRadius = capRadius
                        )
                    }
                }

                // --- Realistic Sparrow (قۇشقاچ) ---
                val dir = birdState[4]
                val perch = birdState[5].coerceIn(0f, 1f)
                val flight = 1f - perch
                val birdX = startX + birdState[1] * totalSpanW
                val barTopAtBirdY = baselineY - (birdState[2] * maxUpperH).coerceAtLeast(minBarH)

                val flap = sin(birdState[3]) * flight
                val bobY = -flap * 2.0f * birdScale * flight
                // When perched, sparrow's feet rest directly on barTopAtBirdY (center sits 5.6u above top of bar)
                val perchedCenterY = barTopAtBirdY - 5.6f * birdScale
                val flyingCenterY = (barTopAtBirdY - 9.0f * birdScale + bobY).coerceIn(birdMinY, birdMaxY)
                val birdY = flyingCenterY * flight + perchedCenterY * perch

                // Subtle golden wind motes trailing only during active flight
                if (flight > 0.35f) {
                    for (t in 1..2) {
                        val trailX = birdX - dir * (11.5f + t * 5.2f) * birdScale
                        val trailY = birdY + (t * 0.9f + sin(birdState[3] - t * 0.7f) * 1.1f) * birdScale
                        drawCircle(
                            color = gold.copy(alpha = (0.36f - t * 0.11f).coerceAtLeast(0.06f) * flight),
                            radius = (1.6f - t * 0.35f) * birdScale,
                            center = Offset(trailX, trailY)
                        )
                    }
                }

                // Far flapping wing (only extended during flight / landing descent)
                if (flight > 0.10f) {
                    val farFlap = sin(birdState[3] + 0.45f) * flight
                    val farTipY = birdY - farFlap * 11.2f * birdScale - 2.6f * birdScale * flight
                    val farMidY = birdY - farFlap * 6.5f * birdScale - 1.8f * birdScale * flight
                    birdFarWingPath.reset()
                    birdFarWingPath.moveTo(birdX - dir * 0.6f * birdScale, birdY - 1.4f * birdScale)
                    birdFarWingPath.quadraticTo(
                        birdX - dir * 5.5f * birdScale,
                        farMidY,
                        birdX - dir * 11.4f * birdScale,
                        farTipY
                    )
                    birdFarWingPath.quadraticTo(
                        birdX - dir * 4.8f * birdScale,
                        birdY - farFlap * 2.6f * birdScale,
                        birdX + dir * 2.0f * birdScale,
                        birdY - 0.5f * birdScale
                    )
                    birdFarWingPath.close()
                    drawPath(path = birdFarWingPath, color = primaryFeatherDark.copy(alpha = 0.92f))
                }

                // Delicate sparrow legs & perched claws gripping the top of the tallest bar when paused
                if (perch > 0.18f) {
                    val legAlpha = ((perch - 0.18f) / 0.82f).coerceIn(0f, 1f)
                    val footY = barTopAtBirdY + 0.3f * birdScale
                    val leg1Hip = Offset(birdX - dir * 1.1f * birdScale, birdY + 2.6f * birdScale)
                    val leg1Knee = Offset(birdX - dir * 1.7f * birdScale, birdY + 4.1f * birdScale)
                    val leg1Foot = Offset(birdX - dir * 0.6f * birdScale, footY)
                    val leg2Hip = Offset(birdX + dir * 0.8f * birdScale, birdY + 2.7f * birdScale)
                    val leg2Knee = Offset(birdX + dir * 0.2f * birdScale, birdY + 4.2f * birdScale)
                    val leg2Foot = Offset(birdX + dir * 1.3f * birdScale, footY)

                    // Far leg
                    drawLine(legColor.copy(alpha = 0.82f * legAlpha), leg1Hip, leg1Knee, strokeWidth = legStroke, cap = StrokeCap.Round)
                    drawLine(legColor.copy(alpha = 0.82f * legAlpha), leg1Knee, leg1Foot, strokeWidth = legStroke, cap = StrokeCap.Round)
                    // Near leg + tiny gripping toes
                    drawLine(legColor.copy(alpha = legAlpha), leg2Hip, leg2Knee, strokeWidth = legStroke, cap = StrokeCap.Round)
                    drawLine(legColor.copy(alpha = legAlpha), leg2Knee, leg2Foot, strokeWidth = legStroke, cap = StrokeCap.Round)
                    drawLine(
                        legColor.copy(alpha = legAlpha),
                        Offset(leg2Foot.x - dir * 1.4f * birdScale, footY),
                        Offset(leg2Foot.x + dir * 1.9f * birdScale, footY),
                        strokeWidth = 0.85f * birdScale,
                        cap = StrokeCap.Round
                    )
                }

                // Notched realistic sparrow tail feathers (angles down naturally when perched, streams back when flying)
                val tailDrop = perch * 3.8f * birdScale
                val tailStartX = birdX - dir * (4.4f - perch * 0.4f) * birdScale
                val tailStartY = birdY + (0.6f + perch * 1.2f) * birdScale
                birdTailPath.reset()
                birdTailPath.moveTo(tailStartX, tailStartY - 0.8f * birdScale)
                birdTailPath.lineTo(birdX - dir * (11.2f - perch * 1.4f) * birdScale, tailStartY - 1.6f * birdScale + tailDrop)
                birdTailPath.lineTo(birdX - dir * (9.2f - perch * 1.0f) * birdScale, tailStartY + 0.5f * birdScale + tailDrop)
                birdTailPath.lineTo(birdX - dir * (10.6f - perch * 1.2f) * birdScale, tailStartY + 2.1f * birdScale + tailDrop)
                birdTailPath.lineTo(tailStartX + dir * 0.6f * birdScale, tailStartY + 1.5f * birdScale)
                birdTailPath.close()
                drawPath(path = birdTailPath, color = tailBrown)
                drawLine(
                    color = primaryFeatherDark.copy(alpha = 0.72f),
                    start = Offset(tailStartX, tailStartY + 0.2f * birdScale),
                    end = Offset(birdX - dir * (10.0f - perch * 1.2f) * birdScale, tailStartY + 0.4f * birdScale + tailDrop),
                    strokeWidth = 0.65f * birdScale,
                    cap = StrokeCap.Round
                )

                // Upright alert offset when perched vs streamlined horizontal posture when flying
                val headRise = perch * 2.2f * birdScale
                val headX = birdX + dir * (4.4f - perch * 1.1f) * birdScale
                val headY = birdY - (1.8f * birdScale + headRise)

                // Plump realistic sparrow torso (warm brown back + soft cream breast/belly)
                birdBodyPath.reset()
                birdBodyPath.moveTo(headX + dir * 1.6f * birdScale, headY + 1.2f * birdScale)
                birdBodyPath.quadraticTo(
                    birdX + dir * 0.6f * birdScale,
                    birdY - (3.8f + perch * 0.6f) * birdScale,
                    tailStartX,
                    tailStartY + 0.2f * birdScale
                )
                birdBodyPath.quadraticTo(
                    birdX - dir * 0.6f * birdScale,
                    birdY + (4.2f + perch * 0.5f) * birdScale,
                    birdX + dir * (4.6f - perch * 0.6f) * birdScale,
                    birdY + (2.0f - perch * 0.6f) * birdScale
                )
                birdBodyPath.quadraticTo(
                    headX + dir * 2.4f * birdScale,
                    headY + 2.8f * birdScale,
                    headX + dir * 1.6f * birdScale,
                    headY + 1.2f * birdScale
                )
                birdBodyPath.close()
                drawPath(path = birdBodyPath, color = backBrown)

                // Cream-buff sparrow breast & belly shading
                birdBellyPath.reset()
                birdBellyPath.moveTo(headX + dir * 1.4f * birdScale, headY + 2.0f * birdScale)
                birdBellyPath.quadraticTo(
                    birdX + dir * (4.4f - perch * 0.5f) * birdScale,
                    birdY + (2.6f - perch * 0.4f) * birdScale,
                    birdX - dir * 1.8f * birdScale,
                    birdY + (3.4f + perch * 0.3f) * birdScale
                )
                birdBellyPath.quadraticTo(
                    birdX + dir * 0.8f * birdScale,
                    birdY + 0.6f * birdScale,
                    headX + dir * 1.4f * birdScale,
                    headY + 2.0f * birdScale
                )
                birdBellyPath.close()
                drawPath(path = birdBellyPath, color = bellyWarm)

                // Rounded sparrow head, chestnut crown, cream cheek & signature dark sparrow ear spot
                drawCircle(
                    color = cheekCream,
                    radius = 2.75f * birdScale,
                    center = Offset(headX, headY)
                )
                birdCrownPath.reset()
                birdCrownPath.moveTo(headX + dir * 2.5f * birdScale, headY - 0.6f * birdScale)
                birdCrownPath.quadraticTo(
                    headX + dir * 0.2f * birdScale,
                    headY - 3.6f * birdScale,
                    headX - dir * 2.8f * birdScale,
                    headY + 0.2f * birdScale
                )
                birdCrownPath.quadraticTo(
                    headX - dir * 0.2f * birdScale,
                    headY - 0.8f * birdScale,
                    headX + dir * 2.5f * birdScale,
                    headY - 0.6f * birdScale
                )
                birdCrownPath.close()
                drawPath(path = birdCrownPath, color = crownChestnut)

                // Signature Eurasian sparrow dark cheek/ear spot & small chin bib
                drawCircle(
                    color = earSpotDark.copy(alpha = 0.85f),
                    radius = 0.72f * birdScale,
                    center = Offset(headX - dir * 0.5f * birdScale, headY + 0.75f * birdScale)
                )
                drawCircle(
                    color = earSpotDark.copy(alpha = 0.72f),
                    radius = 0.82f * birdScale,
                    center = Offset(headX + dir * 1.55f * birdScale, headY + 1.65f * birdScale)
                )

                // Conical finch/sparrow beak (two-tone upper & lower mandible)
                birdBeakPath.reset()
                birdBeakPath.moveTo(headX + dir * 2.3f * birdScale, headY - 0.9f * birdScale)
                birdBeakPath.lineTo(headX + dir * 5.2f * birdScale, headY + 0.1f * birdScale)
                birdBeakPath.lineTo(headX + dir * 2.2f * birdScale, headY + 0.35f * birdScale)
                birdBeakPath.close()
                drawPath(path = birdBeakPath, color = beakUpper)

                birdBeakPath.reset()
                birdBeakPath.moveTo(headX + dir * 2.2f * birdScale, headY + 0.25f * birdScale)
                birdBeakPath.lineTo(headX + dir * 4.8f * birdScale, headY + 0.2f * birdScale)
                birdBeakPath.lineTo(headX + dir * 2.1f * birdScale, headY + 1.15f * birdScale)
                birdBeakPath.close()
                drawPath(path = birdBeakPath, color = beakLower)

                // Glossy dark sparrow eye + bright pinpoint catchlight
                val eyeCenter = Offset(headX + dir * 1.05f * birdScale, headY - 0.55f * birdScale)
                drawCircle(color = eyeDark, radius = 0.88f * birdScale, center = eyeCenter)
                drawCircle(
                    color = Color.White,
                    radius = 0.30f * birdScale,
                    center = Offset(eyeCenter.x + dir * 0.25f * birdScale, eyeCenter.y - 0.28f * birdScale)
                )

                // Near wing: neatly folded layered sparrow wing when perched, sweeping feathered flapping wing when flying
                if (perch > 0.78f) {
                    // Folded sparrow wing hugging the side of the body
                    birdNearWingPath.reset()
                    birdNearWingPath.moveTo(birdX + dir * 1.2f * birdScale, birdY - 1.2f * birdScale)
                    birdNearWingPath.quadraticTo(
                        birdX - dir * 1.8f * birdScale,
                        birdY - 2.2f * birdScale,
                        birdX - dir * 5.4f * birdScale,
                        birdY + 1.9f * birdScale
                    )
                    birdNearWingPath.quadraticTo(
                        birdX - dir * 2.0f * birdScale,
                        birdY + 2.8f * birdScale,
                        birdX + dir * 1.2f * birdScale,
                        birdY + 0.8f * birdScale
                    )
                    birdNearWingPath.close()
                    drawPath(path = birdNearWingPath, color = wingCovertBrown)
                    drawPath(path = birdNearWingPath, color = primaryFeatherDark.copy(alpha = 0.75f), style = featherStroke)
                    // Signature cream-white sparrow wingbar
                    drawLine(
                        color = wingBarCream,
                        start = Offset(birdX + dir * 0.4f * birdScale, birdY - 0.6f * birdScale),
                        end = Offset(birdX - dir * 2.8f * birdScale, birdY + 0.8f * birdScale),
                        strokeWidth = 0.95f * birdScale,
                        cap = StrokeCap.Round
                    )
                } else {
                    // Dynamic flapping feathered wing (smoothly transitions into folded wing during landing)
                    val nearTipX = birdX - dir * (10.8f * flight + 5.4f * perch) * birdScale
                    val nearTipY = birdY - flap * 12.6f * birdScale + perch * 1.9f * birdScale - 0.8f * flight * birdScale
                    val nearElbowX = birdX - dir * (3.2f * flight + 1.8f * perch) * birdScale
                    val nearElbowY = birdY - flap * 7.8f * birdScale - (1.8f * flight + 2.2f * perch) * birdScale
                    birdNearWingPath.reset()
                    birdNearWingPath.moveTo(birdX + dir * 1.6f * birdScale, birdY - 0.3f * birdScale)
                    birdNearWingPath.quadraticTo(nearElbowX, nearElbowY, nearTipX, nearTipY)
                    birdNearWingPath.quadraticTo(
                        birdX - dir * 5.6f * birdScale,
                        birdY - flap * 2.8f * birdScale + 1.9f * birdScale,
                        birdX - dir * 2.2f * birdScale,
                        birdY + 1.6f * birdScale
                    )
                    birdNearWingPath.close()
                    drawPath(path = birdNearWingPath, color = wingCovertBrown)
                    drawPath(path = birdNearWingPath, color = primaryFeatherDark.copy(alpha = 0.85f), style = featherStroke)
                    // Crisp cream sparrow wingbar across the flapping wing
                    drawLine(
                        color = wingBarCream.copy(alpha = 0.92f),
                        start = Offset(birdX + dir * 0.2f * birdScale, birdY - flap * 2.5f * birdScale),
                        end = Offset(birdX - dir * 5.8f * birdScale, birdY - flap * 6.2f * birdScale),
                        strokeWidth = 0.95f * birdScale,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    )
}

/**
 * Interactive 2D audio progress bar featuring a realistic bay horse and warrior horseman (چەۋەنداز).
 * - Playing: realistic 4-beat gallop with billowing cape and raised curved shamshir (قىلىچ).
 * - Paused: immediately halts in a grounded 4-hoof standing stance and lowers the sword calmly downward.
 * Zero allocations per frame and 0% idle CPU when paused.
 */
@Composable
fun HorsemanProgressBar(
    value: Float = 0f,
    isPlaying: Boolean,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
    valueProvider: (() -> Float)? = null
) {
    val tokens = LocalKarlukTokens.current
    val latestValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val latestValueProvider by rememberUpdatedState(valueProvider)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    var gallopPhase by remember { mutableFloatStateOf(0f) }

    // Smooth 220ms sword arm transition: 1f = heroically raised (playing), 0f = calmly lowered downward (paused)
    val swordRaise by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "horsemanSwordRaise"
    )

    // Reusable paths so drawing never allocates on the UI thread
    val horseBodyPath = remember { Path() }
    val horseShadePath = remember { Path() }
    val horseNeckHeadPath = remember { Path() }
    val manePath = remember { Path() }
    val tailPath = remember { Path() }
    val saddlePath = remember { Path() }
    val riderRobePath = remember { Path() }
    val capePath = remember { Path() }
    val hatPath = remember { Path() }
    val swordBladePath = remember { Path() }
    val swordEdgePath = remember { Path() }
    val swordFullerPath = remember { Path() }
    val swordGuardPath = remember { Path() }

    // Smooth galloping stride while Nasheed plays; sleeps between frames (no busy 120Hz Choreographer wakeups) and halts immediately on pause (0% idle CPU)
    LaunchedEffect(isPlaying, tokens.lowPowerMode) {
        if (!isPlaying) return@LaunchedEffect
        val frameDelayMs = if (tokens.lowPowerMode) 56L else 38L
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) (frameDelayMs / 1000f)
                else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.01f, 0.09f)
                lastNanos = nanos
                gallopPhase = (gallopPhase + dt * 9.8f) % (2f * PI.toFloat())
            }
            delay(frameDelayMs)
        }
    }

    val cyan = tokens.accentPrimary
    val emerald = Color(0xFF26E6B8)
    val gold = Color(0xFFFFD45A)
    val isDark = !tokens.isLightTheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Spacer(
            modifier = modifier
                .fillMaxWidth()
                .height(64.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val insetPx = 24.dp.toPx()
                        val trackSpan = (size.width - insetPx * 2f).coerceAtLeast(1f)
                        fun xToFraction(px: Float): Float =
                            ((px - insetPx) / trackSpan).coerceIn(0f, 1f)

                        var prevFrac = xToFraction(down.position.x)
                        latestOnValueChange(prevFrac)
                        drag(down.id) { change ->
                            change.consume()
                            val nextFrac = xToFraction(change.position.x)
                            if (latestIsPlaying) {
                                val delta = nextFrac - prevFrac
                                if (kotlin.math.abs(delta) > 0.0005f) {
                                    gallopPhase = (gallopPhase + delta * 44f) % (2f * PI.toFloat())
                                }
                            }
                            prevFrac = nextFrac
                            latestOnValueChange(nextFrac)
                        }
                        latestOnValueChangeFinished()
                    }
                }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) {
                        return@drawWithCache onDrawBehind {}
                    }
                    val u = 1.dp.toPx()
                    val inset = (24f * u).coerceAtMost(w * 0.14f)
                    val trackStart = inset
                    val trackEnd = (w - inset).coerceAtLeast(trackStart + 1f)
                    val trackSpan = trackEnd - trackStart
                    val roadY = h - 6.5f * u
                    val trackHeight = 4.0f * u
                    val trackCorner = CornerRadius(trackHeight * 0.5f, trackHeight * 0.5f)
                    val trackInactiveColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF102A63).copy(alpha = 0.16f)
                    val dashColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF102A63).copy(alpha = 0.18f)
                    val activeTrackBrush = Brush.horizontalGradient(
                        colors = listOf(cyan, emerald, gold),
                        startX = trackStart,
                        endX = trackEnd
                    )

                    // Lifelike Central Asian chestnut-bay stallion & noble warrior palette
                    val horseCoat = if (isDark) Color(0xFFD6893E) else Color(0xFF8B4B1F)
                    val horseDeep = if (isDark) Color(0xFF8C4C1A) else Color(0xFF562B0E)
                    val horseBellyShade = if (isDark) Color(0xFFA95F24) else Color(0xFF6B3714)
                    val horseSheen = if (isDark) Color(0xFFF7C97E) else Color(0xFFB5723D)
                    val maneTailColor = Color(0xFF21120B)
                    val hoofColor = Color(0xFF170D08)
                    val saddleBlanketColor = if (isDark) Color(0xFF0FA3B1) else Color(0xFF0A7D8C)
                    val saddleLeather = Color(0xFF4A2512)
                    val robeColor = if (isDark) Color(0xFFEDF5FF) else Color(0xFF162C5B)
                    val robeShade = if (isDark) Color(0xFFC2D5EE) else Color(0xFF0D1D40)
                    val sashGold = if (isDark) gold else Color(0xFFC87D00)
                    val capeColor = if (isDark) Color(0xFF18B8CF) else Color(0xFF0C7FA8)
                    val skinTone = if (isDark) Color(0xFFEFC49C) else Color(0xFFD9A377)
                    val beardColor = Color(0xFF29170D)
                    val hatFurColor = Color(0xFF3A2112)
                    val hatCrownColor = if (isDark) gold else Color(0xFFC47A00)
                    val bootColor = Color(0xFF2E180D)
                    val swordSpineColor = if (isDark) Color(0xFFB4C8E4) else Color(0xFF364F7F)
                    val swordBladeColor = if (isDark) Color(0xFFF6FAFF) else Color(0xFF6786BD)
                    val swordEdgeHighlight = if (isDark) Color(0xFFFFFFFF) else Color(0xFFEEF6FF)
                    val swordFullerColor = if (isDark) Color(0xFF476391) else Color(0xFF1B2E54)
                    val swordGleamColor = if (isDark) Color(0xFF7CEEFF) else Color(0xFFFFCF4D)
                    val hiltColor = if (isDark) Color(0xFFFFCF48) else Color(0xFFC98200)
                    val hiltDeepGold = if (isDark) Color(0xFFB87914) else Color(0xFF8C5600)
                    val gripLeatherColor = Color(0xFF472515)
                    val guardJewelColor = if (isDark) emerald else Color(0xFF009988)
                    val reinColor = if (isDark) gold.copy(alpha = 0.85f) else Color(0xFF4B371C)

                    onDrawBehind {
                        val phase = gallopPhase
                        val raise = swordRaise.coerceIn(0f, 1f)
                        val progressFraction = (latestValueProvider?.invoke() ?: latestValue).coerceIn(0f, 1f)
                        val hx = trackStart + trackSpan * progressFraction

                        // Inactive track
                        drawRoundRect(
                            color = trackInactiveColor,
                            topLeft = Offset(trackStart, roadY - trackHeight * 0.5f),
                            size = Size(trackSpan, trackHeight),
                            cornerRadius = trackCorner
                        )

                        // Subtle steppe trail dashes ahead
                        val dashStep = 12f * u
                        var dashX = hx + 20f * u
                        while (dashX < trackEnd - 4f * u) {
                            drawLine(
                                color = dashColor,
                                start = Offset(dashX, roadY),
                                end = Offset((dashX + 4f * u).coerceAtMost(trackEnd), roadY),
                                strokeWidth = 1.15f * u,
                                cap = StrokeCap.Round
                            )
                            dashX += dashStep
                        }

                        // Glowing progress trail behind the horse
                        val activeW = (hx - trackStart).coerceAtLeast(0f)
                        if (activeW > 0.5f) {
                            drawRoundRect(
                                brush = activeTrackBrush,
                                topLeft = Offset(trackStart, roadY - trackHeight * 0.5f),
                                size = Size(activeW, trackHeight),
                                cornerRadius = trackCorner
                            )
                        }

                        // Immediate stop when paused: 0 bob, 0 head nod, 4 hooves firmly planted on groundY
                        val sinP = if (isPlaying) sin(phase) else 0f
                        val cosP = if (isPlaying) cos(phase) else 0f
                        val bodyBob = if (isPlaying) -sinP * 2.1f * u else 0f
                        val groundY = roadY - trackHeight * 0.5f
                        val hy = groundY - 13.8f * u + bodyBob

                        // Subtle ground contact shadow beneath horse
                        drawOval(
                            color = Color.Black.copy(alpha = if (isDark) 0.28f else 0.14f),
                            topLeft = Offset(hx - 13.5f * u, groundY - 1.2f * u),
                            size = Size(26.5f * u, 2.4f * u)
                        )

                        // Trailing hoof dust puffs ONLY while actively galloping
                        if (isPlaying) {
                            for (d in 1..3) {
                                val dustX = hx - (13.0f + d * 4.8f) * u
                                val dustY = groundY - (1.2f + d * 0.9f + kotlin.math.abs(sin(phase - d * 0.9f)) * 2.2f) * u
                                drawCircle(
                                    color = gold.copy(alpha = (0.44f - d * 0.11f).coerceAtLeast(0.07f)),
                                    radius = (2.1f - d * 0.42f) * u,
                                    center = Offset(dustX, dustY)
                                )
                            }
                        }

                        // Realistic 3-segment articulated horse leg (upper limb -> knee/hock -> cannon/fetlock -> angled hoof)
                        fun drawRealisticHorseLeg(
                            hip: Offset,
                            swingPhase: Float,
                            isFront: Boolean,
                            isFar: Boolean,
                            upperColor: Color,
                            lowerColor: Color,
                            strokeScale: Float
                        ) {
                            val kneeX: Float
                            val kneeY: Float
                            val fetlockX: Float
                            val fetlockY: Float
                            val hoofX: Float
                            val hoofY: Float

                            if (isPlaying) {
                                val swing = sin(swingPhase)
                                val lift = cos(swingPhase).coerceAtLeast(0f)
                                kneeX = hip.x + (if (isFront) 1.6f + swing * 5.6f else -2.6f + swing * 5.2f) * u
                                kneeY = hip.y + (6.2f - lift * 2.5f) * u
                                fetlockX = kneeX + (if (isFront) swing * 4.8f + 0.4f else swing * 4.2f - 0.6f) * u
                                fetlockY = (groundY - 1.4f * u - lift * 3.4f * u).coerceAtMost(groundY - 1.2f * u)
                                hoofX = fetlockX + (if (isFront) 0.9f else 0.7f) * u
                                hoofY = (fetlockY + 1.3f * u).coerceAtMost(groundY)
                            } else {
                                // Dignified standing stance: all 4 hooves planted squarely on groundY
                                val stanceOffset = when {
                                    isFront && !isFar -> 1.1f
                                    isFront && isFar -> -0.6f
                                    !isFront && !isFar -> -1.4f
                                    else -> 0.5f
                                }
                                kneeX = hip.x + (if (isFront) stanceOffset * 0.5f + 0.3f else -1.8f + stanceOffset * 0.4f) * u
                                kneeY = hip.y + (if (isFront) 6.6f else 6.4f) * u
                                fetlockX = hip.x + stanceOffset * u
                                fetlockY = groundY - 1.5f * u
                                hoofX = fetlockX + 0.9f * u
                                hoofY = groundY
                            }

                            drawLine(upperColor, hip, Offset(kneeX, kneeY), strokeWidth = 2.65f * u * strokeScale, cap = StrokeCap.Round)
                            drawLine(lowerColor, Offset(kneeX, kneeY), Offset(fetlockX, fetlockY), strokeWidth = 1.65f * u * strokeScale, cap = StrokeCap.Round)
                            drawLine(hoofColor, Offset(fetlockX, fetlockY), Offset(hoofX, hoofY), strokeWidth = 1.85f * u * strokeScale, cap = StrokeCap.Round)
                        }

                        val hindHip = Offset(hx - 8.8f * u, hy + 0.4f * u)
                        val frontShoulder = Offset(hx + 7.6f * u, hy + 0.2f * u)

                        // Far legs (darker bay shading for 2.5D depth)
                        drawRealisticHorseLeg(
                            hip = Offset(hindHip.x + 1.6f * u, hindHip.y),
                            swingPhase = phase + PI.toFloat() + 0.72f,
                            isFront = false,
                            isFar = true,
                            upperColor = horseDeep,
                            lowerColor = maneTailColor,
                            strokeScale = 0.88f
                        )
                        drawRealisticHorseLeg(
                            hip = Offset(frontShoulder.x - 1.3f * u, frontShoulder.y),
                            swingPhase = phase + 0.72f,
                            isFront = true,
                            isFar = true,
                            upperColor = horseDeep,
                            lowerColor = maneTailColor,
                            strokeScale = 0.88f
                        )

                        // Horsehair tail: billowing back dynamically while galloping, hanging calmly down when paused
                        tailPath.reset()
                        if (isPlaying) {
                            val tailWave = sin(phase + 1.1f) * 2.5f * u
                            tailPath.moveTo(hx - 11.4f * u, hy - 2.6f * u)
                            tailPath.quadraticTo(
                                hx - 16.8f * u,
                                hy - 4.0f * u + tailWave * 0.5f,
                                hx - 22.0f * u,
                                hy + 1.4f * u + tailWave
                            )
                            tailPath.quadraticTo(
                                hx - 16.2f * u,
                                hy + 1.2f * u + tailWave * 0.4f,
                                hx - 11.2f * u,
                                hy + 0.2f * u
                            )
                        } else {
                            tailPath.moveTo(hx - 11.4f * u, hy - 2.4f * u)
                            tailPath.quadraticTo(
                                hx - 14.8f * u,
                                hy + 0.2f * u,
                                hx - 14.0f * u,
                                hy + 8.6f * u
                            )
                            tailPath.quadraticTo(
                                hx - 11.8f * u,
                                hy + 5.2f * u,
                                hx - 11.0f * u,
                                hy + 0.4f * u
                            )
                        }
                        tailPath.close()
                        drawPath(tailPath, color = maneTailColor)

                        // Sculpted anatomical horse barrel, muscular croup, withers & chest
                        horseBodyPath.reset()
                        horseBodyPath.moveTo(hx - 11.8f * u, hy - 1.2f * u)
                        horseBodyPath.quadraticTo(hx - 9.4f * u, hy - 5.6f * u, hx - 3.6f * u, hy - 4.4f * u)
                        horseBodyPath.quadraticTo(hx + 1.8f * u, hy - 3.5f * u, hx + 6.4f * u, hy - 5.0f * u)
                        horseBodyPath.quadraticTo(hx + 11.8f * u, hy - 4.0f * u, hx + 10.8f * u, hy + 1.4f * u)
                        horseBodyPath.quadraticTo(hx + 5.8f * u, hy + 4.0f * u, hx - 1.6f * u, hy + 3.2f * u)
                        horseBodyPath.quadraticTo(hx - 8.6f * u, hy + 4.0f * u, hx - 11.8f * u, hy - 1.2f * u)
                        horseBodyPath.close()
                        drawPath(horseBodyPath, color = horseCoat)

                        // Under-belly & hind-thigh muscle shading for lifelike form
                        horseShadePath.reset()
                        horseShadePath.moveTo(hx - 10.6f * u, hy + 0.6f * u)
                        horseShadePath.quadraticTo(hx - 4.8f * u, hy + 3.6f * u, hx + 4.2f * u, hy + 3.2f * u)
                        horseShadePath.quadraticTo(hx + 9.4f * u, hy + 2.4f * u, hx + 10.4f * u, hy + 0.6f * u)
                        horseShadePath.quadraticTo(hx + 4.2f * u, hy + 1.8f * u, hx - 3.2f * u, hy + 1.4f * u)
                        horseShadePath.close()
                        drawPath(horseShadePath, color = horseBellyShade.copy(alpha = 0.70f))

                        // Subtle coat sheen along hindquarters and shoulder
                        drawLine(
                            color = horseSheen.copy(alpha = 0.65f),
                            start = Offset(hx - 9.2f * u, hy - 3.8f * u),
                            end = Offset(hx - 4.8f * u, hy - 3.6f * u),
                            strokeWidth = 1.25f * u,
                            cap = StrokeCap.Round
                        )

                        // Arched Akhal-Teke stallion neck + sculpted head + jowl + muzzle + twin pointed ears
                        val headNod = if (isPlaying) cosP * 0.9f * u else 0f
                        val headForward = if (isPlaying) 0.9f * u else 0f
                        horseNeckHeadPath.reset()
                        horseNeckHeadPath.moveTo(hx + 5.4f * u, hy - 4.4f * u)
                        horseNeckHeadPath.quadraticTo(
                            hx + 9.0f * u,
                            hy - 10.6f * u,
                            hx + 12.6f * u + headForward,
                            hy - 12.4f * u + headNod
                        )
                        // Twin alert ears
                        horseNeckHeadPath.lineTo(hx + 13.4f * u + headForward, hy - 15.0f * u + headNod)
                        horseNeckHeadPath.lineTo(hx + 14.5f * u + headForward, hy - 12.5f * u + headNod)
                        horseNeckHeadPath.lineTo(hx + 15.3f * u + headForward, hy - 14.3f * u + headNod)
                        horseNeckHeadPath.lineTo(hx + 15.6f * u + headForward, hy - 11.8f * u + headNod)
                        // Forehead, nasal bridge & slender muzzle
                        horseNeckHeadPath.lineTo(hx + 19.6f * u + headForward, hy - 8.2f * u + headNod)
                        horseNeckHeadPath.quadraticTo(
                            hx + 19.8f * u + headForward,
                            hy - 6.6f * u + headNod,
                            hx + 18.2f * u + headForward,
                            hy - 6.2f * u + headNod
                        )
                        // Cheek/jowl & throatlatch down to muscular chest
                        horseNeckHeadPath.lineTo(hx + 14.5f * u + headForward, hy - 7.1f * u + headNod)
                        horseNeckHeadPath.quadraticTo(
                            hx + 12.8f * u,
                            hy - 2.6f * u,
                            hx + 10.2f * u,
                            hy + 0.8f * u
                        )
                        horseNeckHeadPath.close()
                        drawPath(horseNeckHeadPath, color = horseCoat)

                        // Coat sheen on neck crest & chest
                        drawLine(
                            color = horseSheen.copy(alpha = 0.68f),
                            start = Offset(hx + 10.4f * u, hy - 1.2f * u),
                            end = Offset(hx + 14.6f * u + headForward, hy - 8.6f * u + headNod),
                            strokeWidth = 1.1f * u,
                            cap = StrokeCap.Round
                        )

                        // Flowing dark mane along arched neck crest
                        val maneWave = if (isPlaying) sin(phase + 0.5f) * 1.1f * u else 0f
                        manePath.reset()
                        manePath.moveTo(hx + 12.5f * u + headForward, hy - 12.2f * u + headNod)
                        manePath.quadraticTo(
                            hx + 8.4f * u,
                            hy - 11.4f * u + maneWave,
                            hx + 4.8f * u,
                            hy - 5.4f * u
                        )
                        manePath.lineTo(hx + 6.8f * u, hy - 4.0f * u)
                        manePath.quadraticTo(
                            hx + 9.8f * u,
                            hy - 8.4f * u,
                            hx + 12.8f * u + headForward,
                            hy - 10.6f * u + headNod
                        )
                        manePath.close()
                        drawPath(manePath, color = maneTailColor)

                        // Expressive horse eye, white catchlight, nostril & leather bridle + gold bit
                        val horseEye = Offset(hx + 15.6f * u + headForward, hy - 9.8f * u + headNod)
                        drawCircle(color = Color(0xFF120A06), radius = 0.82f * u, center = horseEye)
                        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 0.28f * u, center = Offset(horseEye.x + 0.25f * u, horseEye.y - 0.25f * u))
                        drawCircle(color = Color(0xFF2B160C), radius = 0.45f * u, center = Offset(hx + 18.7f * u + headForward, hy - 7.7f * u + headNod))
                        // Leather noseband & cheekpiece
                        val bitRing = Offset(hx + 17.6f * u + headForward, hy - 6.9f * u + headNod)
                        drawLine(
                            color = saddleLeather,
                            start = Offset(hx + 14.2f * u + headForward, hy - 11.8f * u + headNod),
                            end = bitRing,
                            strokeWidth = 0.72f * u,
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = hiltColor, radius = 0.65f * u, center = bitRing)

                        // Near foreground legs (bay upper + dark lower points/hooves)
                        drawRealisticHorseLeg(
                            hip = hindHip,
                            swingPhase = phase + PI.toFloat(),
                            isFront = false,
                            isFar = false,
                            upperColor = horseCoat,
                            lowerColor = horseDeep,
                            strokeScale = 1.0f
                        )
                        drawRealisticHorseLeg(
                            hip = frontShoulder,
                            swingPhase = phase,
                            isFront = true,
                            isFar = false,
                            upperColor = horseCoat,
                            lowerColor = horseDeep,
                            strokeScale = 1.0f
                        )

                        // Embroidered Uyghur saddle blanket (توقۇم) & sculpted leather saddle
                        saddlePath.reset()
                        saddlePath.moveTo(hx - 5.4f * u, hy - 4.4f * u)
                        saddlePath.lineTo(hx + 3.2f * u, hy - 4.0f * u)
                        saddlePath.lineTo(hx + 2.4f * u, hy + 0.5f * u)
                        saddlePath.lineTo(hx - 6.0f * u, hy + 0.1f * u)
                        saddlePath.close()
                        drawPath(saddlePath, color = saddleBlanketColor)
                        drawPath(
                            saddlePath,
                            color = sashGold.copy(alpha = 0.88f),
                            style = Stroke(width = 0.85f * u, join = StrokeJoin.Round)
                        )
                        // Sculpted leather saddle seat
                        drawLine(
                            color = saddleLeather,
                            start = Offset(hx - 3.6f * u, hy - 4.6f * u),
                            end = Offset(hx + 1.8f * u, hy - 4.2f * u),
                            strokeWidth = 2.0f * u,
                            cap = StrokeCap.Round
                        )

                        // --- Realistic Warrior Rider (چەۋەنداز) ---
                        val riderLean = if (isPlaying) 1.0f * u else 0f
                        val riderHip = Offset(hx - 1.2f * u, hy - 5.2f * u)
                        val riderShoulder = Offset(hx + 0.8f * u + riderLean, hy - 14.4f * u)
                        val riderHead = Offset(hx + 1.4f * u + riderLean, hy - 18.8f * u)

                        // Flowing warrior cloak/cape: billowing dynamically when galloping, draped calmly down when paused
                        capePath.reset()
                        if (isPlaying) {
                            val capeWave = sin(phase + 0.7f) * 2.4f * u
                            capePath.moveTo(riderShoulder.x - 1.0f * u, riderShoulder.y + 0.6f * u)
                            capePath.quadraticTo(
                                hx - 7.4f * u,
                                hy - 15.2f * u + capeWave * 0.5f,
                                hx - 15.8f * u,
                                hy - 9.6f * u + capeWave
                            )
                            capePath.quadraticTo(
                                hx - 8.4f * u,
                                hy - 8.4f * u + capeWave * 0.4f,
                                riderHip.x - 1.4f * u,
                                riderHip.y - 0.8f * u
                            )
                        } else {
                            capePath.moveTo(riderShoulder.x - 1.2f * u, riderShoulder.y + 0.6f * u)
                            capePath.quadraticTo(
                                hx - 4.8f * u,
                                hy - 10.6f * u,
                                hx - 5.8f * u,
                                hy - 3.8f * u
                            )
                            capePath.lineTo(riderHip.x - 0.8f * u, riderHip.y - 0.5f * u)
                        }
                        capePath.close()
                        drawPath(capePath, color = capeColor.copy(alpha = 0.92f))

                        // Left hand holding taut leather reins connected to the horse's bit ring
                        val reinHand = Offset(hx + 5.6f * u + riderLean * 0.5f, hy - 10.8f * u)
                        drawLine(reinColor, reinHand, bitRing, strokeWidth = 0.85f * u, cap = StrokeCap.Round)
                        drawLine(
                            robeShade,
                            riderShoulder,
                            reinHand,
                            strokeWidth = 1.85f * u,
                            cap = StrokeCap.Round
                        )
                        drawCircle(skinTone, radius = 0.85f * u, center = reinHand)

                        // Sculpted traditional chapan/tunic torso + golden waist belt
                        riderRobePath.reset()
                        riderRobePath.moveTo(riderShoulder.x - 1.8f * u, riderShoulder.y)
                        riderRobePath.lineTo(riderShoulder.x + 2.0f * u, riderShoulder.y + 0.4f * u)
                        riderRobePath.lineTo(riderHip.x + 2.2f * u, riderHip.y + 0.8f * u)
                        riderRobePath.lineTo(riderHip.x - 2.2f * u, riderHip.y + 0.6f * u)
                        riderRobePath.close()
                        drawPath(riderRobePath, color = robeColor)
                        drawLine(
                            color = sashGold,
                            start = Offset(riderHip.x - 2.0f * u, riderHip.y - 1.4f * u),
                            end = Offset(riderHip.x + 2.1f * u, riderHip.y - 1.1f * u),
                            strokeWidth = 1.45f * u,
                            cap = StrokeCap.Round
                        )

                        // Rider booted leg + stirrup strap & metallic stirrup
                        val riderKnee = Offset(hx + 2.2f * u, hy - 1.4f * u)
                        val riderBoot = Offset(hx - 0.2f * u, hy + 2.8f * u)
                        drawLine(robeShade, riderHip, riderKnee, strokeWidth = 2.4f * u, cap = StrokeCap.Round)
                        drawLine(bootColor, riderKnee, riderBoot, strokeWidth = 2.05f * u, cap = StrokeCap.Round)
                        drawLine(bootColor, riderBoot, Offset(riderBoot.x + 1.7f * u, riderBoot.y + 0.2f * u), strokeWidth = 1.55f * u, cap = StrokeCap.Round)
                        drawLine(hiltColor.copy(alpha = 0.80f), Offset(riderBoot.x - 0.5f * u, riderBoot.y + 0.7f * u), Offset(riderBoot.x + 1.5f * u, riderBoot.y + 0.7f * u), strokeWidth = 0.75f * u, cap = StrokeCap.Round)

                        // Noble warrior head, beard profile & Uyghur fur-trimmed warrior cap (بۆك)
                        drawCircle(skinTone, radius = 2.45f * u, center = riderHead)
                        // Subtle dark beard & eye profile
                        drawLine(
                            color = beardColor,
                            start = Offset(riderHead.x + 1.2f * u, riderHead.y + 0.8f * u),
                            end = Offset(riderHead.x + 2.3f * u, riderHead.y + 1.8f * u),
                            strokeWidth = 1.15f * u,
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = beardColor, radius = 0.42f * u, center = Offset(riderHead.x + 1.15f * u, riderHead.y - 0.35f * u))
                        // Pointed Turkic/Uyghur golden warrior cap with dark fur trim
                        hatPath.reset()
                        hatPath.moveTo(riderHead.x - 3.0f * u, riderHead.y - 0.9f * u)
                        hatPath.quadraticTo(riderHead.x - 0.4f * u, riderHead.y - 5.6f * u, riderHead.x + 0.3f * u, riderHead.y - 5.8f * u)
                        hatPath.quadraticTo(riderHead.x + 1.6f * u, riderHead.y - 3.6f * u, riderHead.x + 3.0f * u, riderHead.y - 0.9f * u)
                        hatPath.close()
                        drawPath(hatPath, color = hatCrownColor)
                        drawLine(
                            color = hatFurColor,
                            start = Offset(riderHead.x - 3.1f * u, riderHead.y - 0.9f * u),
                            end = Offset(riderHead.x + 3.1f * u, riderHead.y - 0.9f * u),
                            strokeWidth = 1.6f * u,
                            cap = StrokeCap.Round
                        )

                        // --- Sword Arm & Realistic Curved Shamshir (قىلىچ) ---
                        // Playing (raise=1f): arm & shamshir raised heroically aloft
                        // Paused (raise=0f): arm relaxed at side, shamshir lowered cleanly downward
                        val swordBob = if (isPlaying) sin(phase - 0.4f) * 1.0f * u else 0f
                        val raisedElbow = Offset(hx + 4.8f * u, hy - 16.8f * u + swordBob * 0.4f)
                        val raisedHand = Offset(hx + 8.2f * u, hy - 19.8f * u + swordBob)
                        val loweredElbow = Offset(hx + 2.4f * u, hy - 10.6f * u)
                        val loweredHand = Offset(hx + 4.2f * u, hy - 7.6f * u)

                        val swordElbow = Offset(
                            loweredElbow.x + (raisedElbow.x - loweredElbow.x) * raise,
                            loweredElbow.y + (raisedElbow.y - loweredElbow.y) * raise
                        )
                        val swordHand = Offset(
                            loweredHand.x + (raisedHand.x - loweredHand.x) * raise,
                            loweredHand.y + (raisedHand.y - loweredHand.y) * raise
                        )
                        drawLine(robeColor, riderShoulder, swordElbow, strokeWidth = 2.05f * u, cap = StrokeCap.Round)
                        drawLine(robeColor, swordElbow, swordHand, strokeWidth = 1.85f * u, cap = StrokeCap.Round)
                        drawCircle(skinTone, radius = 0.95f * u, center = swordHand)

                        // Rigidly transformed curved shamshir using local basis (ux, uy) along blade & (nx, ny) normal
                        // Raised angle: -34 deg (pointing up-right); Lowered angle: +66 deg (pointing down beside horse)
                        val angleRad = ((66f + (-34f - 66f) * raise) * (PI / 180.0)).toFloat()
                        val ux = cos(angleRad)
                        val uy = sin(angleRad)
                        val nx = -uy
                        val ny = ux
                        fun swordPt(along: Float, perp: Float): Offset = Offset(
                            swordHand.x + (ux * along + nx * perp) * u,
                            swordHand.y + (uy * along + ny * perp) * u
                        )

                        val pommelPos = swordPt(-3.3f, 0f)
                        val guardCenter = swordPt(1.7f, 0f)

                        // Leather-wrapped grip + golden grip rings + teardrop pommel
                        drawLine(gripLeatherColor, pommelPos, guardCenter, strokeWidth = 1.95f * u, cap = StrokeCap.Round)
                        drawCircle(hiltColor, radius = 0.68f * u, center = swordPt(-1.5f, 0f))
                        drawCircle(hiltColor, radius = 0.68f * u, center = swordPt(0.1f, 0f))
                        drawCircle(hiltDeepGold, radius = 1.38f * u, center = pommelPos)
                        drawCircle(hiltColor, radius = 0.98f * u, center = pommelPos)

                        // Sculpted S-curved golden crossguard (بالداق)
                        val quillonTop = swordPt(1.1f, -3.2f)
                        val quillonBottom = swordPt(2.3f, 3.2f)
                        swordGuardPath.reset()
                        swordGuardPath.moveTo(quillonTop.x, quillonTop.y)
                        swordGuardPath.quadraticTo(swordPt(1.9f, -1.5f).x, swordPt(1.9f, -1.5f).y, guardCenter.x, guardCenter.y)
                        swordGuardPath.quadraticTo(swordPt(1.5f, 1.5f).x, swordPt(1.5f, 1.5f).y, quillonBottom.x, quillonBottom.y)
                        drawPath(swordGuardPath, color = hiltDeepGold, style = Stroke(width = 2.1f * u, cap = StrokeCap.Round))
                        drawPath(swordGuardPath, color = hiltColor, style = Stroke(width = 1.3f * u, cap = StrokeCap.Round))
                        drawCircle(hiltColor, radius = 0.88f * u, center = quillonTop)
                        drawCircle(hiltColor, radius = 0.88f * u, center = quillonBottom)

                        // Sweeping two-tone curved shamshir blade (keeps graceful sabre curve at every angle!)
                        val bladeLen = 15.8f + raise * 2.0f
                        val bladeRootTop = swordPt(2.1f, -1.05f)
                        val bladeRootBottom = swordPt(2.1f, 0.95f)
                        val spineMid = swordPt(bladeLen * 0.52f, -1.65f)
                        val yelmenPt = swordPt(bladeLen * 0.78f, -1.35f)
                        val bladeTip = swordPt(bladeLen, 0.65f)
                        val edgeMid = swordPt(bladeLen * 0.58f, 1.25f)

                        swordBladePath.reset()
                        swordBladePath.moveTo(bladeRootTop.x, bladeRootTop.y)
                        swordBladePath.quadraticTo(spineMid.x, spineMid.y, yelmenPt.x, yelmenPt.y)
                        swordBladePath.quadraticTo(swordPt(bladeLen * 0.92f, -0.5f).x, swordPt(bladeLen * 0.92f, -0.5f).y, bladeTip.x, bladeTip.y)
                        swordBladePath.quadraticTo(edgeMid.x, edgeMid.y, bladeRootBottom.x, bladeRootBottom.y)
                        swordBladePath.close()
                        drawPath(swordBladePath, color = swordSpineColor)

                        // Luminous cutting-edge bevel half
                        val bevelRoot = swordPt(2.1f, 0.05f)
                        val bevelMid = swordPt(bladeLen * 0.56f, -0.15f)
                        swordEdgePath.reset()
                        swordEdgePath.moveTo(bevelRoot.x, bevelRoot.y)
                        swordEdgePath.quadraticTo(bevelMid.x, bevelMid.y, bladeTip.x, bladeTip.y)
                        swordEdgePath.quadraticTo(edgeMid.x, edgeMid.y, bladeRootBottom.x, bladeRootBottom.y)
                        swordEdgePath.close()
                        drawPath(swordEdgePath, color = swordBladeColor)

                        // Fuller groove (قان يولى)
                        swordFullerPath.reset()
                        swordFullerPath.moveTo(swordPt(3.3f, -0.55f).x, swordPt(3.3f, -0.55f).y)
                        swordFullerPath.quadraticTo(
                            swordPt(bladeLen * 0.50f, -1.0f).x,
                            swordPt(bladeLen * 0.50f, -1.0f).y,
                            swordPt(bladeLen * 0.76f, -0.8f).x,
                            swordPt(bladeLen * 0.76f, -0.8f).y
                        )
                        drawPath(swordFullerPath, color = swordFullerColor.copy(alpha = 0.62f), style = Stroke(width = 0.68f * u, cap = StrokeCap.Round))

                        // Gleaming razor cutting edge highlight
                        swordEdgePath.reset()
                        swordEdgePath.moveTo(bladeRootBottom.x, bladeRootBottom.y)
                        swordEdgePath.quadraticTo(edgeMid.x, edgeMid.y, bladeTip.x, bladeTip.y)
                        drawPath(swordEdgePath, color = swordEdgeHighlight.copy(alpha = 0.92f), style = Stroke(width = 0.9f * u, cap = StrokeCap.Round))

                        // Gold locket & turquoise jewel on crossguard
                        drawCircle(hiltDeepGold, radius = 1.28f * u, center = guardCenter)
                        drawCircle(guardJewelColor, radius = 0.78f * u, center = guardCenter)

                        // Animated blade sheen & tip star sparkle ONLY while playing
                        if (isPlaying && raise > 0.6f) {
                            val glintT = (phase / (2f * PI.toFloat())).coerceIn(0f, 1f)
                            val inv = 1f - glintT
                            val glintX = inv * inv * bladeRootBottom.x + 2f * inv * glintT * edgeMid.x + glintT * glintT * bladeTip.x
                            val glintY = inv * inv * bladeRootBottom.y + 2f * inv * glintT * edgeMid.y + glintT * glintT * bladeTip.y
                            drawCircle(color = swordGleamColor.copy(alpha = 0.75f * raise), radius = 1.35f * u, center = Offset(glintX, glintY))

                            val pulse = (0.65f + 0.35f * kotlin.math.abs(sin(phase * 1.4f))) * raise
                            val rayLen = (2.4f + 1.1f * pulse) * u
                            val diagLen = rayLen * 0.48f
                            drawCircle(color = gold.copy(alpha = 0.30f * pulse), radius = 2.5f * u, center = bladeTip)
                            drawLine(Color.White.copy(alpha = 0.90f * pulse), Offset(bladeTip.x - rayLen, bladeTip.y), Offset(bladeTip.x + rayLen, bladeTip.y), strokeWidth = 0.8f * u, cap = StrokeCap.Round)
                            drawLine(Color.White.copy(alpha = 0.90f * pulse), Offset(bladeTip.x, bladeTip.y - rayLen), Offset(bladeTip.x, bladeTip.y + rayLen), strokeWidth = 0.8f * u, cap = StrokeCap.Round)
                            drawLine(gold.copy(alpha = 0.80f * pulse), Offset(bladeTip.x - diagLen, bladeTip.y - diagLen), Offset(bladeTip.x + diagLen, bladeTip.y + diagLen), strokeWidth = 0.6f * u, cap = StrokeCap.Round)
                            drawLine(gold.copy(alpha = 0.80f * pulse), Offset(bladeTip.x - diagLen, bladeTip.y + diagLen), Offset(bladeTip.x + diagLen, bladeTip.y - diagLen), strokeWidth = 0.6f * u, cap = StrokeCap.Round)
                            drawCircle(Color.White.copy(alpha = pulse), radius = 0.88f * u, center = bladeTip)
                        }
                    }
                }
        )
    }
}

@Composable
fun FormatBadge(
    formatLabel: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val upperLabel = remember(formatLabel) { formatLabel.uppercase() }
    val badgeColor = when (upperLabel) {
        "FLAC", "WAV" -> tokens.emerald
        "OPUS", "OGG" -> tokens.accentViolet
        else -> tokens.accentPrimary
    }
    Box(
        modifier = modifier
            .clip(BadgeShape6)
            .background(badgeColor.copy(alpha = 0.16f))
            .border(0.8.dp, badgeColor.copy(alpha = 0.55f), BadgeShape6)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = upperLabel,
            style = MaterialTheme.typography.labelMedium,
            color = badgeColor,
            maxLines = 1
        )
    }
}

@Composable
fun MiniSpectrumBarsOverlay(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val spectrumFlow = LocalSpectrumFlow.current
    val barCount = 5
    val sampleBands = remember { intArrayOf(1, 4, 7, 10, 13) }
    val restHeights = remember { floatArrayOf(0.24f, 0.44f, 0.66f, 0.40f, 0.24f) }
    val barLevels = remember { FloatArray(barCount) { restHeights[it] } }
    var animTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, spectrumFlow, tokens.lowPowerMode) {
        val frameDelayMs = if (tokens.lowPowerMode) 64L else 44L
        while (isActive) {
            var settled = false
            withFrameNanos { nanos ->
                val src = spectrumFlow?.value
                var moving = false
                for (i in 0 until barCount) {
                    val target = if (isPlaying && src != null && src.isNotEmpty()) {
                        val bandIdx = sampleBands[i].coerceIn(0, src.lastIndex)
                        val raw = src[bandIdx].coerceIn(0f, 1f)
                        (kotlin.math.sqrt(raw) * 0.45f + raw * 0.55f).coerceIn(0.14f, 1f)
                    } else {
                        restHeights[i]
                    }
                    val cur = barLevels[i]
                    val alpha = if (target > cur) 0.60f else 0.26f
                    val next = (cur + (target - cur) * alpha).coerceIn(0.12f, 1f)
                    barLevels[i] = next
                    if (!isPlaying && kotlin.math.abs(next - restHeights[i]) > 0.008f) {
                        moving = true
                    }
                }
                animTick = nanos
                if (!isPlaying && !moving) {
                    for (i in 0 until barCount) barLevels[i] = restHeights[i]
                    settled = true
                }
            }
            if (settled) break
            delay(frameDelayMs)
        }
    }

    val cyan = tokens.accentPrimary
    val emerald = Color(0xFF26E6B8)
    val gold = Color(0xFFFFD45A)

    Spacer(
        modifier = modifier
            .testTag("mini_spectrum_overlay")
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawWithCache onDrawBehind {}

                val padX = w * 0.16f
                val usableW = (w - padX * 2f).coerceAtLeast(4f)
                val slotW = usableW / barCount
                val barW = (slotW * 0.56f).coerceIn(2.dp.toPx(), 4.2.dp.toPx())
                val offsetInSlot = (slotW - barW) * 0.5f
                val corner = CornerRadius(barW * 0.5f, barW * 0.5f)
                val bottomY = h * 0.82f
                val maxBarH = (h * 0.62f).coerceAtLeast(4f)
                val minBarH = (barW * 0.85f).coerceAtMost(maxBarH * 0.22f)

                val scrimColor = Color(0xFF040D26).copy(alpha = if (isPlaying) 0.58f else 0.44f)
                val barBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to gold,
                        0.45f to emerald,
                        1.00f to cyan
                    ),
                    startY = bottomY - maxBarH,
                    endY = bottomY
                )

                onDrawBehind {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = animTick
                    drawRect(color = scrimColor)
                    for (i in 0 until barCount) {
                        val barH = (barLevels[i] * maxBarH).coerceAtLeast(minBarH)
                        val x = padX + i * slotW + offsetInSlot
                        val topY = bottomY - barH
                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(x, topY),
                            size = Size(barW, barH),
                            cornerRadius = corner
                        )
                    }
                }
            }
    )
}

@Composable
fun SongArtworkThumb(
    artworkUri: String?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
    showSpectrumOverlay: Boolean = false,
    isPlaying: Boolean = false
) {
    val tokens = LocalKarlukTokens.current
    val context = LocalContext.current
    var imageFailed by remember(artworkUri) { mutableStateOf(false) }
    val thumbBg = remember(tokens.accentSecondary, tokens.accentViolet) {
        Brush.linearGradient(
            colors = listOf(tokens.accentSecondary.copy(alpha = 0.55f), tokens.accentViolet.copy(alpha = 0.55f))
        )
    }
    val imageRequest = remember(artworkUri, context) {
        if (artworkUri.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(artworkUri)
            .size(144)
            .crossfade(false)
            .build()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(ThumbShape14)
            .background(thumbBg)
            .border(
                width = if (showSpectrumOverlay) 1.3.dp else 1.dp,
                color = if (showSpectrumOverlay) tokens.accentPrimary.copy(alpha = 0.88f) else tokens.glassBorder,
                shape = ThumbShape14
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageRequest != null && !imageFailed) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.48f)
            )
        }

        if (showSpectrumOverlay) {
            MiniSpectrumBarsOverlay(
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SongRowItem(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val formattedDuration = remember(song.duration) { FormatUtils.formatDuration(song.duration) }
    val resolvedArtwork = remember(song.customBackgroundUri, song.artworkUri) {
        song.customBackgroundUri?.takeIf { it.isNotBlank() } ?: song.artworkUri
    }
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("song_item_${song.id}"),
        shape = CardShape16,
        highlighted = isCurrent || isSelected,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    colors = CheckboxDefaults.colors(checkedColor = tokens.accentPrimary)
                )
                Spacer(modifier = Modifier.width(2.dp))
            }

            SongArtworkThumb(
                artworkUri = resolvedArtwork,
                size = 48.dp,
                showSpectrumOverlay = isCurrent,
                isPlaying = isPlaying
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) tokens.accentPrimary else tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FormatBadge(formatLabel = song.formatLabel)
                    Text(
                        text = formattedDuration,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrent && isPlaying) tokens.accentPrimary else tokens.textSecondary
                    )
                    Text(
                        text = song.localizedArtist(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.home_quick_favorites),
                    tint = if (song.isFavorite) Color(0xFFFF4B7A) else tokens.textSecondary
                )
            }

            IconButton(
                onClick = onMoreClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("song_more_${song.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.files_details),
                    tint = tokens.textSecondary
                )
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long = 0L,
    durationMs: Long = song.duration,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    playbackPositionFlow: StateFlow<Pair<Long, Long>>? = null
) {
    val tokens = LocalKarlukTokens.current
    val resolvedMiniArtwork = remember(song.customBackgroundUri, song.artworkUri) {
        song.customBackgroundUri?.takeIf { it.isNotBlank() } ?: song.artworkUri
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("mini_player_bar"),
        shape = CardShape18,
        highlighted = true,
        onClick = onOpenNowPlaying
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SongArtworkThumb(
                    artworkUri = resolvedMiniArtwork,
                    size = 44.dp,
                    showSpectrumOverlay = true,
                    isPlaying = isPlaying
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mini_player_track_info")
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MiniPlayerSubtitleTime(
                        artistText = song.localizedArtist(),
                        fallbackPositionMs = positionMs,
                        fallbackDurationMs = durationMs,
                        playbackPositionFlow = playbackPositionFlow
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = tokens.accentPrimary
                    )
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = tokens.textPrimary
                    )
                }

                IconButton(
                    onClick = onOpenQueue,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_queue")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.queue_title),
                        tint = tokens.textSecondary
                    )
                }
            }
            MiniPlayerProgressLine(
                fallbackPositionMs = positionMs,
                fallbackDurationMs = durationMs,
                playbackPositionFlow = playbackPositionFlow
            )
        }
    }
}

@Composable
private fun MiniPlayerSubtitleTime(
    artistText: String,
    fallbackPositionMs: Long,
    fallbackDurationMs: Long,
    playbackPositionFlow: StateFlow<Pair<Long, Long>>?
) {
    val tokens = LocalKarlukTokens.current
    val posPair = if (playbackPositionFlow != null) {
        playbackPositionFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackPositionMs to fallbackDurationMs
    }
    val posSec = posPair.first / 1000L
    val durSec = posPair.second / 1000L
    val formatted = remember(artistText, posSec, durSec) {
        "$artistText • ${FormatUtils.formatDuration(posSec * 1000L)} / ${FormatUtils.formatDuration(durSec * 1000L)}"
    }
    Text(
        text = formatted,
        style = MaterialTheme.typography.labelSmall,
        color = tokens.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MiniPlayerProgressLine(
    fallbackPositionMs: Long,
    fallbackDurationMs: Long,
    playbackPositionFlow: StateFlow<Pair<Long, Long>>?
) {
    val tokens = LocalKarlukTokens.current
    val posState = if (playbackPositionFlow != null) {
        playbackPositionFlow.collectAsStateWithLifecycle()
    } else {
        rememberUpdatedState(fallbackPositionMs to fallbackDurationMs)
    }
    val accentColor = tokens.accentPrimary
    val trackColor = tokens.glassBorder.copy(alpha = 0.25f)
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .drawBehind {
                val (pos, dur) = posState.value
                val frac = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                drawRect(color = trackColor)
                if (frac > 0f) {
                    drawRect(
                        color = accentColor,
                        size = Size(size.width * frac, size.height)
                    )
                }
            }
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(tokens.accentPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            UyghurArchDivider(
                accentColor = tokens.accentPrimary,
                secondaryColor = IdKahGoldWarm
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentPrimary,
                        contentColor = Color(0xFF031126)
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun KarlukLogoImage(
    size: Dp = 80.dp,
    modifier: Modifier = Modifier,
    animated: Boolean = false
) {
    val tokens = LocalKarlukTokens.current
    val context = LocalContext.current
    val logoShape = RoundedCornerShape(size * 0.24f)
    val frameModifier = modifier
        .size(size)
        .clip(logoShape)
        .border(1.5.dp, tokens.accentPrimary.copy(alpha = 0.55f), logoShape)

    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }

    // Render static fallback when animation is disabled, reduced motion is on, or under Robolectric
    if (!animated || tokens.reducedMotion || isRobolectric) {
        Image(
            painter = painterResource(id = R.drawable.karluk_logo),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Crop,
            modifier = frameModifier
        )
        return
    }

    val targetMaxDim = if (size <= 64.dp) 72 else 144
    var animatedLogoFailed by remember(context) { mutableStateOf(false) }
    val animatedDrawable by produceState<Drawable?>(initialValue = null, context, targetMaxDim) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val source = ImageDecoder.createSource(context.resources, R.raw.karluk_logo_anim)
                    ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                        val w = info.size.width
                        val h = info.size.height
                        if (w > targetMaxDim || h > targetMaxDim) {
                            val scale = minOf(
                                targetMaxDim.toFloat() / w.coerceAtLeast(1),
                                targetMaxDim.toFloat() / h.coerceAtLeast(1)
                            )
                            decoder.setTargetSize(
                                (w * scale).toInt().coerceAtLeast(1),
                                (h * scale).toInt().coerceAtLeast(1)
                            )
                        }
                    }.also { decoded ->
                        if (decoded is AnimatedImageDrawable) {
                            decoded.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                        }
                    }
                }.getOrNull()
            }
        }
    }

    val resolvedDrawable = animatedDrawable
    if (resolvedDrawable != null && !animatedLogoFailed) {
        DisposableEffect(resolvedDrawable) {
            onDispose {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && resolvedDrawable is AnimatedImageDrawable) {
                    runCatching { resolvedDrawable.stop() }
                }
            }
        }
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    contentDescription = ctx.getString(R.string.app_name)
                    isClickable = false
                    isFocusable = false
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                    runCatching {
                        setImageDrawable(resolvedDrawable)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && resolvedDrawable is AnimatedImageDrawable) {
                            post { runCatching { resolvedDrawable.start() } }
                        }
                    }.onFailure {
                        animatedLogoFailed = true
                    }
                }
            },
            update = { imageView ->
                runCatching {
                    if (imageView.drawable !== resolvedDrawable) {
                        imageView.setImageDrawable(resolvedDrawable)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && resolvedDrawable is AnimatedImageDrawable && !resolvedDrawable.isRunning) {
                        imageView.post { runCatching { resolvedDrawable.start() } }
                    }
                }.onFailure {
                    animatedLogoFailed = true
                }
            },
            modifier = frameModifier
        )
        return
    }

    var legacyMovieFailed by remember(context) { mutableStateOf(false) }
    @Suppress("DEPRECATION")
    val legacyMovie by produceState<android.graphics.Movie?>(initialValue = null, context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    context.resources.openRawResource(R.raw.karluk_logo_anim).use { stream ->
                        android.graphics.Movie.decodeStream(stream)
                    }
                }.getOrNull()
            }
        }
    }

    val activeLegacyMovie = legacyMovie
    if (activeLegacyMovie != null && !legacyMovieFailed && activeLegacyMovie.duration() > 0) {
        var movieTimeMs by remember { mutableLongStateOf(0L) }
        LaunchedEffect(activeLegacyMovie) {
            val startNanos = System.nanoTime()
            val durationMs = activeLegacyMovie.duration().coerceAtLeast(1)
            while (isActive) {
                withFrameNanos { frameNanos ->
                    movieTimeMs = ((frameNanos - startNanos) / 1_000_000L) % durationMs
                }
                delay(42L)
            }
        }
        Canvas(modifier = frameModifier) {
            runCatching {
                val mw = activeLegacyMovie.width().toFloat().coerceAtLeast(1f)
                val mh = activeLegacyMovie.height().toFloat().coerceAtLeast(1f)
                val scale = maxOf(this.size.width / mw, this.size.height / mh)
                val dx = (this.size.width - mw * scale) / 2f
                val dy = (this.size.height - mh * scale) / 2f
                @Suppress("DEPRECATION")
                activeLegacyMovie.setTime(movieTimeMs.toInt())
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    native.save()
                    native.translate(dx, dy)
                    native.scale(scale, scale)
                    @Suppress("DEPRECATION")
                    activeLegacyMovie.draw(native, 0f, 0f)
                    native.restore()
                }
            }.onFailure {
                legacyMovieFailed = true
            }
        }
        return
    }

    Image(
        painter = painterResource(id = R.drawable.karluk_logo),
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Crop,
        modifier = frameModifier
    )
}

@Composable
fun LanguageFlagBadge(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val shape = RoundedCornerShape(5.dp)
    if (language == AppLanguage.ARABIC) {
        Image(
            painter = painterResource(id = R.drawable.flag_saudi),
            contentDescription = AppLanguage.ARABIC.nativeName,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(width = 32.dp, height = 22.dp)
                .clip(shape)
                .border(0.8.dp, tokens.glassBorderBright, shape)
        )
        return
    }

    Canvas(
        modifier = modifier
            .size(width = 32.dp, height = 22.dp)
            .clip(shape)
            .border(0.8.dp, tokens.glassBorderBright, shape)
    ) {
        val w = size.width
        val h = size.height
        when (language) {
            AppLanguage.UYGHUR -> {
                val skyBlue = Color(0xFF0888F3)
                drawRect(color = skyBlue)
                drawCrescentAndStar(
                    w = w,
                    h = h,
                    bgColor = skyBlue,
                    fgColor = Color.White
                )
            }

            AppLanguage.TURKISH -> {
                val red = Color(0xFFE30A17)
                drawRect(color = red)
                drawCrescentAndStar(
                    w = w,
                    h = h,
                    bgColor = red,
                    fgColor = Color.White
                )
            }

            AppLanguage.ARABIC -> Unit

            AppLanguage.ENGLISH -> {
                // Crisp Union Jack
                drawRect(color = Color(0xFF012169))
                val diagWhite = h * 0.22f
                val diagRed = h * 0.11f
                drawLine(Color.White, Offset(0f, 0f), Offset(w, h), strokeWidth = diagWhite)
                drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = diagWhite)
                drawLine(Color(0xFFC8102E), Offset(0f, 0f), Offset(w, h), strokeWidth = diagRed)
                drawLine(Color(0xFFC8102E), Offset(w, 0f), Offset(0f, h), strokeWidth = diagRed)
                // Central white cross
                drawRect(
                    color = Color.White,
                    topLeft = Offset(0f, h * 0.34f),
                    size = Size(w, h * 0.32f)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.39f, 0f),
                    size = Size(w * 0.22f, h)
                )
                // Central red cross
                drawRect(
                    color = Color(0xFFC8102E),
                    topLeft = Offset(0f, h * 0.41f),
                    size = Size(w, h * 0.18f)
                )
                drawRect(
                    color = Color(0xFFC8102E),
                    topLeft = Offset(w * 0.435f, 0f),
                    size = Size(w * 0.13f, h)
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCrescentAndStar(
    w: Float,
    h: Float,
    bgColor: Color,
    fgColor: Color
) {
    val outerCx = w * 0.39f
    val cy = h * 0.50f
    val outerR = h * 0.29f
    drawCircle(
        color = fgColor,
        radius = outerR,
        center = Offset(outerCx, cy)
    )
    drawCircle(
        color = bgColor,
        radius = h * 0.232f,
        center = Offset(outerCx + h * 0.08f, cy)
    )

    val starCx = w * 0.67f
    val starOuterR = h * 0.145f
    val starInnerR = starOuterR * 0.39f
    val starPath = androidx.compose.ui.graphics.Path()
    for (i in 0 until 10) {
        val angleRad = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) starOuterR else starInnerR
        val x = starCx + (r * cos(angleRad)).toFloat()
        val y = cy + (r * sin(angleRad)).toFloat()
        if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
    }
    starPath.close()
    drawPath(path = starPath, color = fgColor)
}

@Composable
fun KarlukSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = LocalKarlukTokens.current
    val pillShape = RoundedCornerShape(50)

    val trackBg by animateColorAsState(
        targetValue = when {
            !enabled -> tokens.glassSurface.copy(alpha = 0.25f)
            checked -> tokens.accentPrimary.copy(alpha = 0.20f)
            tokens.isLightTheme -> Color(0xFFD5E2FA)
            else -> Color(0xFF081430)
        },
        animationSpec = tween(durationMillis = 220),
        label = "switch_track"
    )
    val frameBorderColor by animateColorAsState(
        targetValue = when {
            !enabled -> tokens.glassBorder.copy(alpha = 0.35f)
            checked -> tokens.accentPrimary
            else -> tokens.textSecondary.copy(alpha = 0.65f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "switch_border"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            !enabled -> tokens.textSecondary.copy(alpha = 0.45f)
            checked -> tokens.accentPrimary
            else -> tokens.textSecondary
        },
        animationSpec = tween(durationMillis = 220),
        label = "switch_thumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_offset"
    )

    // Keep visual slide orientation predictable (LTR inside frame: Off = left, On = right)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clip(pillShape)
                .clickable(
                    enabled = enabled,
                    role = Role.Switch,
                    onClick = { onCheckedChange(!checked) }
                )
                .padding(horizontal = 2.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 54.dp, height = 30.dp)
                    .clip(pillShape)
                    .background(trackBg)
                    .border(width = 1.6.dp, color = frameBorderColor, shape = pillShape)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(thumbColor)
                        .border(
                            width = 1.4.dp,
                            color = if (checked && enabled) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.30f),
                            shape = CircleShape
                        )
                )
            }
        }
    }
}
