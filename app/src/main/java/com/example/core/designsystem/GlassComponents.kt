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
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Dispatchers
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
                val glowBrush = if (!tokens.lowPowerMode) {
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
                .background(brush = buttonBrush)
                .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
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
    val spinAnim = remember { Animatable(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isActive) {
                val startAngle = spinAnim.value % 360f
                spinAnim.snapTo(startAngle)
                spinAnim.animateTo(
                    targetValue = startAngle + 360f,
                    animationSpec = tween(durationMillis = 8500, easing = LinearEasing)
                )
            }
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
                    .graphicsLayer { rotationZ = spinAnim.value }
                    .clip(CircleShape)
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
                    .graphicsLayer { rotationZ = spinAnim.value }
                    .clip(CircleShape)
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

@Composable
fun SpectrumVisualizerCanvas(
    spectrumFlow: StateFlow<FloatArray>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val barCount = 27
    val half = (barCount - 1) / 2f

    // Precomputed graceful resting contour + perceptual dome envelope (allocated once)
    val restLevels = remember {
        FloatArray(barCount) { i ->
            val d = kotlin.math.abs(i - half) / half
            0.10f + 0.16f * cos(d * PI.toFloat() * 0.5f)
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
            // Slight perceptual curve so outer columns stay lively on vocals & upper harmonics
            kotlin.math.sqrt(d) * 0.35f + d * 0.65f
        }
    }

    val displayLevels = remember { FloatArray(barCount) { restLevels[it] } }
    val peakLevels = remember { FloatArray(barCount) { restLevels[it] } }
    val rawTargets = remember { FloatArray(barCount) }
    // Reusable bird flight kinematics state: [0]=flightPhase, [1]=xNorm, [2]=yEnergy, [3]=wingPhase, [4]=facingDir
    val birdState = remember { floatArrayOf(0f, 0.50f, 0.28f, 0f, 1f) }
    val birdBodyPath = remember { Path() }
    val birdNearWingPath = remember { Path() }
    val birdFarWingPath = remember { Path() }
    val birdTailPath = remember { Path() }
    val birdBeakPath = remember { Path() }
    var animTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, spectrumFlow, tokens.lowPowerMode) {
        var lastTickNanos = 0L
        while (isActive) {
            var settled = false
            withFrameNanos { nanos ->
                // Lightweight ~26fps normal / ~18fps low-power cap — smooth motion, minimal CPU/GPU load
                val minFrameGapNs = if (tokens.lowPowerMode) 55_000_000L else 38_000_000L
                val dtSec = if (lastTickNanos == 0L) 0.032f else ((nanos - lastTickNanos) / 1_000_000_000f).coerceIn(0.01f, 0.08f)
                if (lastTickNanos != 0L && (nanos - lastTickNanos) < minFrameGapNs) {
                    return@withFrameNanos
                }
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
                        // Crisp dynamic curve: gentle quiet floor, strong mid/peak punch
                        val shaped = kotlin.math.sqrt(sampled.coerceIn(0f, 1f)) * 0.38f + sampled * 0.62f
                        rawTargets[i] = (shaped * domeWeights[i]).coerceIn(0.08f, 1f)
                    }
                } else {
                    for (i in 0 until barCount) {
                        rawTargets[i] = restLevels[i]
                    }
                }

                var anyMoving = false
                for (i in 0 until barCount) {
                    // Subtle 3-tap spatial blend when playing so adjacent columns feel cohesive without losing punch
                    val target = if (isPlaying) {
                        val left = rawTargets[(i - 1).coerceAtLeast(0)]
                        val right = rawTargets[(i + 1).coerceAtMost(barCount - 1)]
                        (rawTargets[i] * 0.78f + (left + right) * 0.11f).coerceIn(0.08f, 1f)
                    } else {
                        restLevels[i]
                    }

                    val current = displayLevels[i]
                    val smoothFactor = if (target > current) 0.56f else 0.22f
                    val next = (current + (target - current) * smoothFactor).coerceIn(0.06f, 1f)
                    displayLevels[i] = next

                    if (isPlaying) {
                        if (next >= peakLevels[i]) {
                            peakLevels[i] = next
                        } else {
                            peakLevels[i] = (peakLevels[i] - 0.018f).coerceAtLeast(next)
                        }
                    } else {
                        peakLevels[i] = (peakLevels[i] + (restLevels[i] - peakLevels[i]) * 0.20f)
                            .coerceAtLeast(next)
                        if (kotlin.math.abs(next - restLevels[i]) > 0.005f ||
                            kotlin.math.abs(peakLevels[i] - restLevels[i]) > 0.005f
                        ) {
                            anyMoving = true
                        }
                    }
                }

                // Update audio-reactive flying bird kinematics gliding above the columns
                if (isPlaying) {
                    birdState[0] = (birdState[0] + dtSec * 0.62f) % (2f * PI.toFloat())
                    val prevX = birdState[1]
                    val nextX = 0.50f + 0.38f * sin(birdState[0])
                    birdState[1] = nextX
                    val dx = nextX - prevX
                    if (kotlin.math.abs(dx) > 0.0005f) {
                        birdState[4] = if (dx >= 0f) 1f else -1f
                    }
                    // Sample the frequency columns directly underneath the bird so it rides the sound waves
                    val underIdx = (nextX * (barCount - 1)).toInt().coerceIn(0, barCount - 1)
                    val localColEnergy = maxOf(
                        displayLevels[underIdx],
                        displayLevels[(underIdx - 1).coerceAtLeast(0)],
                        displayLevels[(underIdx + 1).coerceAtMost(barCount - 1)]
                    )
                    val targetBirdEnergy = (localColEnergy + 0.16f).coerceIn(0.24f, 1.0f)
                    birdState[2] = birdState[2] + (targetBirdEnergy - birdState[2]) * 0.24f
                    // Lively, unmistakable wing-flapping cadence boosted by live audio energy
                    val flapSpeed = 12.5f + localColEnergy * 9.5f
                    birdState[3] = (birdState[3] + dtSec * flapSpeed) % (2f * PI.toFloat())
                } else {
                    // Glide peacefully back to center crest and fold wings gently
                    val xDiff = 0.50f - birdState[1]
                    val yDiff = 0.28f - birdState[2]
                    birdState[1] += xDiff * 0.18f
                    birdState[2] += yDiff * 0.18f
                    birdState[3] *= 0.80f
                    birdState[4] = 1f
                    if (kotlin.math.abs(xDiff) > 0.004f || kotlin.math.abs(yDiff) > 0.004f) {
                        anyMoving = true
                    }
                }

                animTick = nanos
                if (!isPlaying && !anyMoving) {
                    // Snap cleanly to exact resting contour and stop frame loop (0% idle CPU)
                    for (i in 0 until barCount) {
                        displayLevels[i] = restLevels[i]
                        peakLevels[i] = restLevels[i]
                    }
                    birdState[1] = 0.50f
                    birdState[2] = 0.28f
                    birdState[3] = 0f
                    settled = true
                }
            }
            if (settled) break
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
            val baselineY = h * 0.78f
            val topPadding = 16.dp.toPx().coerceAtMost(h * 0.30f)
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

            val activeAlpha = if (isPlaying) 1f else if (isDark) 0.40f else 0.48f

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
                    cyan.copy(alpha = if (isPlaying) (if (isDark) 0.24f else 0.18f) else 0.10f),
                    Color.Transparent
                ),
                startY = baselineY + 1.dp.toPx(),
                endY = baselineY + maxReflectH
            )
            val horizonBrush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.15f to cyan.copy(alpha = if (isPlaying) 0.30f else 0.16f),
                    0.50f to gold.copy(alpha = if (isPlaying) 0.42f else 0.20f),
                    0.85f to cyan.copy(alpha = if (isPlaying) 0.30f else 0.16f),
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
            val birdScale = (h / 54.dp.toPx()).coerceIn(0.78f, 1.25f) * 1.dp.toPx()
            val birdMinY = 9.dp.toPx()
            val birdMaxY = (baselineY - 12.dp.toPx()).coerceAtLeast(birdMinY)
            val birdOffsetY = 10.dp.toPx()

            val birdAlpha = if (isPlaying) 1f else if (isDark) 0.78f else 0.85f
            val wingFarColor = Color(0xFFE6A82E).copy(alpha = 0.92f * birdAlpha)
            val wingNearColor = (if (isDark) Color(0xFFFFF6D6) else Color(0xFFFFE082)).copy(alpha = 0.98f * birdAlpha)
            val bodyColor = (if (isDark) Color(0xFFFFD86B) else Color(0xFFF59E0B)).copy(alpha = birdAlpha)
            val bellyColor = (if (isDark) Color(0xFFFFFFFF) else Color(0xFFFFF8E1)).copy(alpha = 0.92f * birdAlpha)
            val beakColor = Color(0xFFFF7A2F).copy(alpha = birdAlpha)
            val eyeColor = Color(0xFF0A1633).copy(alpha = birdAlpha)
            val wingOutlineStroke = Stroke(width = 0.8f * birdScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val wingOutlineColor = gold.copy(alpha = 0.75f * birdAlpha)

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
                        drawRoundRect(
                            brush = reflectBrush,
                            topLeft = Offset(x, baselineY + reflectGap),
                            size = Size(barW, refH),
                            cornerRadius = cornerRadius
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

                val dir = birdState[4]
                val birdX = startX + birdState[1] * totalSpanW
                val flap = if (isPlaying) sin(birdState[3]) else -0.25f
                val bobY = if (isPlaying) -flap * 2.2f * birdScale else 0f
                val birdY = (baselineY - (birdState[2] * maxUpperH) - birdOffsetY + bobY)
                    .coerceIn(birdMinY, birdMaxY)

                if (isPlaying) {
                    for (t in 1..3) {
                        val trailX = birdX - dir * (11f + t * 5.2f) * birdScale
                        val trailY = birdY + (t * 1.1f + sin(birdState[3] - t * 0.7f) * 1.4f) * birdScale
                        drawCircle(
                            color = gold.copy(alpha = (0.48f - t * 0.12f).coerceAtLeast(0.08f)),
                            radius = (2.1f - t * 0.45f) * birdScale,
                            center = Offset(trailX, trailY)
                        )
                    }
                }

                val farFlap = if (isPlaying) sin(birdState[3] + 0.42f) else -0.35f
                val farTipY = birdY - farFlap * 10.5f * birdScale - 2.2f * birdScale
                val farMidY = birdY - farFlap * 6.0f * birdScale - 1.5f * birdScale
                birdFarWingPath.reset()
                birdFarWingPath.moveTo(birdX - dir * 1.0f * birdScale, birdY - 1.2f * birdScale)
                birdFarWingPath.quadraticTo(
                    birdX - dir * 5.8f * birdScale,
                    farMidY,
                    birdX - dir * 11.2f * birdScale,
                    farTipY
                )
                birdFarWingPath.quadraticTo(
                    birdX - dir * 4.2f * birdScale,
                    birdY - farFlap * 2.4f * birdScale,
                    birdX + dir * 2.2f * birdScale,
                    birdY - 0.6f * birdScale
                )
                birdFarWingPath.close()
                drawPath(path = birdFarWingPath, color = wingFarColor)

                birdTailPath.reset()
                birdTailPath.moveTo(birdX - dir * 5.2f * birdScale, birdY + 0.2f * birdScale)
                birdTailPath.lineTo(birdX - dir * 10.6f * birdScale, birdY - 2.4f * birdScale)
                birdTailPath.lineTo(birdX - dir * 8.4f * birdScale, birdY + 0.6f * birdScale)
                birdTailPath.lineTo(birdX - dir * 10.2f * birdScale, birdY + 2.8f * birdScale)
                birdTailPath.lineTo(birdX - dir * 4.8f * birdScale, birdY + 1.8f * birdScale)
                birdTailPath.close()
                drawPath(path = birdTailPath, color = wingFarColor)

                birdBodyPath.reset()
                birdBodyPath.moveTo(birdX + dir * 6.4f * birdScale, birdY - 0.6f * birdScale)
                birdBodyPath.quadraticTo(
                    birdX + dir * 1.5f * birdScale,
                    birdY - 3.6f * birdScale,
                    birdX - dir * 6.0f * birdScale,
                    birdY + 0.6f * birdScale
                )
                birdBodyPath.quadraticTo(
                    birdX + dir * 0.5f * birdScale,
                    birdY + 4.0f * birdScale,
                    birdX + dir * 6.4f * birdScale,
                    birdY - 0.6f * birdScale
                )
                birdBodyPath.close()
                drawPath(path = birdBodyPath, color = bodyColor)

                drawCircle(
                    color = bellyColor,
                    radius = 2.6f * birdScale,
                    center = Offset(birdX + dir * 4.8f * birdScale, birdY - 1.2f * birdScale)
                )

                birdBeakPath.reset()
                birdBeakPath.moveTo(birdX + dir * 7.0f * birdScale, birdY - 1.8f * birdScale)
                birdBeakPath.lineTo(birdX + dir * 10.4f * birdScale, birdY - 0.7f * birdScale)
                birdBeakPath.lineTo(birdX + dir * 6.8f * birdScale, birdY + 0.2f * birdScale)
                birdBeakPath.close()
                drawPath(path = birdBeakPath, color = beakColor)

                drawCircle(
                    color = eyeColor,
                    radius = 0.85f * birdScale,
                    center = Offset(birdX + dir * 5.6f * birdScale, birdY - 1.5f * birdScale)
                )

                val nearTipY = birdY - flap * 12.2f * birdScale - 0.6f * birdScale
                val nearElbowY = birdY - flap * 7.4f * birdScale - 1.2f * birdScale
                birdNearWingPath.reset()
                birdNearWingPath.moveTo(birdX + dir * 1.4f * birdScale, birdY + 0.2f * birdScale)
                birdNearWingPath.quadraticTo(
                    birdX - dir * 2.8f * birdScale,
                    nearElbowY,
                    birdX - dir * 9.6f * birdScale,
                    nearTipY
                )
                birdNearWingPath.quadraticTo(
                    birdX - dir * 5.2f * birdScale,
                    birdY - flap * 2.8f * birdScale + 1.5f * birdScale,
                    birdX - dir * 2.4f * birdScale,
                    birdY + 1.6f * birdScale
                )
                birdNearWingPath.close()
                drawPath(path = birdNearWingPath, color = wingNearColor)
                drawPath(path = birdNearWingPath, color = wingOutlineColor, style = wingOutlineStroke)
            }
        }
    )
}

/**
 * Interactive 2D audio progress bar featuring a galloping horseman wielding a raised curved sword (قىلىچ).
 * Zero allocations per frame and 0% idle CPU when paused.
 */
@Composable
fun HorsemanProgressBar(
    value: Float,
    isPlaying: Boolean,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val clampedValue = value.coerceIn(0f, 1f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    var gallopPhase by remember { mutableFloatStateOf(0f) }
    var lastProgress by remember { mutableFloatStateOf(clampedValue) }

    // Reusable paths so drawing never allocates on the UI thread
    val horseBodyPath = remember { Path() }
    val horseNeckHeadPath = remember { Path() }
    val manePath = remember { Path() }
    val tailPath = remember { Path() }
    val saddlePath = remember { Path() }
    val capePath = remember { Path() }
    val hatPath = remember { Path() }
    val swordBladePath = remember { Path() }
    val swordEdgePath = remember { Path() }
    val swordFullerPath = remember { Path() }
    val swordGuardPath = remember { Path() }

    // Advance gallop stride proportionally when user scrubs
    LaunchedEffect(clampedValue) {
        val delta = clampedValue - lastProgress
        if (kotlin.math.abs(delta) > 0.0005f && kotlin.math.abs(delta) < 0.5f) {
            gallopPhase = (gallopPhase + delta * 44f) % (2f * PI.toFloat())
        }
        lastProgress = clampedValue
    }

    // Smooth galloping stride while Nasheed plays (0% idle CPU when paused)
    LaunchedEffect(isPlaying, tokens.lowPowerMode) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { nanos ->
                val minGap = if (tokens.lowPowerMode) 55_000_000L else 38_000_000L
                if (lastNanos != 0L && (nanos - lastNanos) < minGap) return@withFrameNanos
                val dt = if (lastNanos == 0L) 0.032f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.01f, 0.08f)
                lastNanos = nanos
                gallopPhase = (gallopPhase + dt * 9.4f) % (2f * PI.toFloat())
            }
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
                .height(58.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val insetPx = 24.dp.toPx()
                        val trackSpan = (size.width - insetPx * 2f).coerceAtLeast(1f)
                        fun xToFraction(px: Float): Float =
                            ((px - insetPx) / trackSpan).coerceIn(0f, 1f)

                        latestOnValueChange(xToFraction(down.position.x))
                        drag(down.id) { change ->
                            change.consume()
                            latestOnValueChange(xToFraction(change.position.x))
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

                    // Rich high-contrast horseman palette for both Dark & Light themes
                    val horseMain = if (isDark) Color(0xFFE7A94B) else Color(0xFF2B3E6B)
                    val horseDeep = if (isDark) Color(0xFF9F6722) else Color(0xFF162547)
                    val horseHighlight = if (isDark) Color(0xFFFFDF8A) else Color(0xFF47639E)
                    val maneTailColor = if (isDark) Color(0xFF3E2212) else Color(0xFF0E172E)
                    val saddleColor = if (isDark) cyan else Color(0xFFD98200)
                    val riderBodyColor = if (isDark) Color(0xFFF6FAFF) else Color(0xFF0F2557)
                    val capeColor = if (isDark) Color(0xFF1CC5DC) else Color(0xFF0A85B5)
                    val hatColor = if (isDark) gold else Color(0xFFC47A00)
                    val swordSpineColor = if (isDark) Color(0xFFB8CCE6) else Color(0xFF2B4478)
                    val swordBladeColor = if (isDark) Color(0xFFF6FAFF) else Color(0xFF4C6CA8)
                    val swordEdgeHighlight = if (isDark) Color(0xFFFFFFFF) else Color(0xFFEAF3FF)
                    val swordFullerColor = if (isDark) Color(0xFF4A6694) else Color(0xFF17294E)
                    val swordGleamColor = if (isDark) Color(0xFF7CEEFF) else Color(0xFFFFCF4D)
                    val hiltColor = if (isDark) Color(0xFFFFCF48) else Color(0xFFC98200)
                    val hiltDeepGold = if (isDark) Color(0xFFB87914) else Color(0xFF8C5600)
                    val gripLeatherColor = if (isDark) Color(0xFF472515) else Color(0xFF2D170C)
                    val guardJewelColor = if (isDark) emerald else Color(0xFF009988)
                    val reinColor = if (isDark) gold.copy(alpha = 0.80f) else Color(0xFF4B371C)

                    onDrawBehind {
                        val phase = gallopPhase
                        val hx = trackStart + trackSpan * clampedValue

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

                        // Glowing progress trail behind the galloping horse
                        val activeW = (hx - trackStart).coerceAtLeast(0f)
                        if (activeW > 0.5f) {
                            drawRoundRect(
                                brush = activeTrackBrush,
                                topLeft = Offset(trackStart, roadY - trackHeight * 0.5f),
                                size = Size(activeW, trackHeight),
                                cornerRadius = trackCorner
                            )
                        }

                        // --- 2D Galloping Horseman Wielding a Curved Sword ---
                        val sinP = if (isPlaying) sin(phase) else 0.25f
                        val cosP = if (isPlaying) cos(phase) else 0.85f
                        val bodyBob = if (isPlaying) -sinP * 2.0f * u else 0f
                        val groundY = roadY - trackHeight * 0.5f
                        val hy = groundY - 12.6f * u + bodyBob

                        // Trailing hoof dust / golden sparks while galloping
                        if (isPlaying) {
                            for (d in 1..3) {
                                val dustX = hx - (12.5f + d * 4.8f) * u
                                val dustY = groundY - (1.2f + d * 0.9f + kotlin.math.abs(sin(phase - d * 0.9f)) * 2.2f) * u
                                drawCircle(
                                    color = gold.copy(alpha = (0.48f - d * 0.12f).coerceAtLeast(0.08f)),
                                    radius = (2.0f - d * 0.42f) * u,
                                    center = Offset(dustX, dustY)
                                )
                            }
                        }

                        // Helper for articulated galloping horse legs
                        fun drawHorseLeg(
                            hip: Offset,
                            swingPhase: Float,
                            isFront: Boolean,
                            legColor: Color,
                            strokeScale: Float
                        ) {
                            val swing = if (isPlaying) sin(swingPhase) else if (isFront) 0.42f else -0.42f
                            val lift = if (isPlaying) cos(swingPhase).coerceAtLeast(0f) else 0.12f
                            val kneeX = hip.x + (if (isFront) 1.8f + swing * 5.2f else -1.8f + swing * 5.0f) * u
                            val kneeY = hip.y + (5.8f - lift * 2.1f) * u
                            val hoofX = kneeX + (if (isFront) swing * 4.6f + 0.8f else swing * 4.2f - 1.0f) * u
                            val hoofY = (groundY - lift * 2.8f * u).coerceAtMost(groundY)

                            drawLine(legColor, hip, Offset(kneeX, kneeY), strokeWidth = 2.35f * u * strokeScale, cap = StrokeCap.Round)
                            drawLine(legColor, Offset(kneeX, kneeY), Offset(hoofX, hoofY), strokeWidth = 1.75f * u * strokeScale, cap = StrokeCap.Round)
                            drawCircle(maneTailColor, radius = 1.15f * u * strokeScale, center = Offset(hoofX, hoofY))
                        }

                        val hindHip = Offset(hx - 8.2f * u, hy + 0.6f * u)
                        val frontShoulder = Offset(hx + 7.2f * u, hy + 0.2f * u)

                        // Far legs (behind body for 2.5D depth)
                        drawHorseLeg(
                            hip = Offset(hindHip.x + 1.2f * u, hindHip.y),
                            swingPhase = phase + PI.toFloat() + 0.65f,
                            isFront = false,
                            legColor = horseDeep,
                            strokeScale = 0.88f
                        )
                        drawHorseLeg(
                            hip = Offset(frontShoulder.x - 1.0f * u, frontShoulder.y),
                            swingPhase = phase + 0.65f,
                            isFront = true,
                            legColor = horseDeep,
                            strokeScale = 0.88f
                        )

                        // Streaming wind-swept horse tail
                        val tailWave = if (isPlaying) sin(phase + 1.1f) * 2.4f * u else 0f
                        tailPath.reset()
                        tailPath.moveTo(hx - 10.8f * u, hy - 2.2f * u)
                        tailPath.quadraticTo(
                            hx - 15.8f * u,
                            hy - 3.6f * u + tailWave * 0.5f,
                            hx - 20.5f * u,
                            hy + 1.6f * u + tailWave
                        )
                        tailPath.quadraticTo(
                            hx - 15.6f * u,
                            hy + 0.8f * u + tailWave * 0.4f,
                            hx - 10.6f * u,
                            hy + 0.4f * u
                        )
                        tailPath.close()
                        drawPath(tailPath, color = maneTailColor)

                        // Sculpted muscular horse torso (hindquarters, back, chest, belly)
                        horseBodyPath.reset()
                        horseBodyPath.moveTo(hx - 11.2f * u, hy - 1.2f * u)
                        horseBodyPath.quadraticTo(hx - 8.5f * u, hy - 5.0f * u, hx - 3.2f * u, hy - 4.0f * u)
                        horseBodyPath.quadraticTo(hx + 2.2f * u, hy - 3.2f * u, hx + 6.8f * u, hy - 4.4f * u)
                        horseBodyPath.quadraticTo(hx + 11.2f * u, hy - 3.4f * u, hx + 10.2f * u, hy + 1.2f * u)
                        horseBodyPath.quadraticTo(hx + 5.2f * u, hy + 3.8f * u, hx - 1.5f * u, hy + 3.2f * u)
                        horseBodyPath.quadraticTo(hx - 8.4f * u, hy + 3.6f * u, hx - 11.2f * u, hy - 1.2f * u)
                        horseBodyPath.close()
                        drawPath(horseBodyPath, color = horseMain)

                        // Arched noble neck + head + muzzle + pointed ears
                        val headNod = if (isPlaying) cosP * 0.9f * u else 0f
                        horseNeckHeadPath.reset()
                        horseNeckHeadPath.moveTo(hx + 5.6f * u, hy - 3.8f * u)
                        horseNeckHeadPath.quadraticTo(hx + 9.2f * u, hy - 9.4f * u, hx + 12.6f * u, hy - 11.4f * u + headNod)
                        // Pointed ears
                        horseNeckHeadPath.lineTo(hx + 13.4f * u, hy - 13.8f * u + headNod)
                        horseNeckHeadPath.lineTo(hx + 14.4f * u, hy - 11.4f * u + headNod)
                        // Forehead & muzzle
                        horseNeckHeadPath.lineTo(hx + 18.8f * u, hy - 8.0f * u + headNod)
                        horseNeckHeadPath.lineTo(hx + 17.8f * u, hy - 6.0f * u + headNod)
                        horseNeckHeadPath.lineTo(hx + 14.0f * u, hy - 6.8f * u + headNod)
                        // Throat curve down to chest
                        horseNeckHeadPath.quadraticTo(hx + 12.0f * u, hy - 2.6f * u, hx + 9.8f * u, hy + 0.4f * u)
                        horseNeckHeadPath.close()
                        drawPath(horseNeckHeadPath, color = horseMain)

                        // Subtle golden neck/chest highlight line
                        drawLine(
                            color = horseHighlight.copy(alpha = 0.72f),
                            start = Offset(hx + 10.2f * u, hy - 1.2f * u),
                            end = Offset(hx + 14.2f * u, hy - 7.8f * u + headNod),
                            strokeWidth = 1.1f * u,
                            cap = StrokeCap.Round
                        )

                        // Wind-swept flowing mane along neck crest
                        manePath.reset()
                        manePath.moveTo(hx + 12.2f * u, hy - 11.2f * u + headNod)
                        manePath.quadraticTo(
                            hx + 8.6f * u,
                            hy - 10.2f * u + tailWave * 0.3f,
                            hx + 5.2f * u,
                            hy - 5.2f * u
                        )
                        manePath.lineTo(hx + 6.8f * u, hy - 3.8f * u)
                        manePath.quadraticTo(hx + 9.8f * u, hy - 7.6f * u, hx + 12.4f * u, hy - 9.8f * u + headNod)
                        manePath.close()
                        drawPath(manePath, color = maneTailColor)

                        // Bright horse eye
                        drawCircle(
                            color = if (isDark) Color(0xFF130B05) else Color(0xFFFFE599),
                            radius = 0.75f * u,
                            center = Offset(hx + 15.0f * u, hy - 9.2f * u + headNod)
                        )

                        // Near legs (foreground galloping pair)
                        drawHorseLeg(
                            hip = hindHip,
                            swingPhase = phase + PI.toFloat(),
                            isFront = false,
                            legColor = horseMain,
                            strokeScale = 1.0f
                        )
                        drawHorseLeg(
                            hip = frontShoulder,
                            swingPhase = phase,
                            isFront = true,
                            legColor = horseMain,
                            strokeScale = 1.0f
                        )

                        // Colorful Uyghur saddle blanket (توقۇم)
                        saddlePath.reset()
                        saddlePath.moveTo(hx - 4.8f * u, hy - 4.2f * u)
                        saddlePath.lineTo(hx + 3.0f * u, hy - 3.8f * u)
                        saddlePath.lineTo(hx + 2.2f * u, hy + 0.2f * u)
                        saddlePath.lineTo(hx - 5.4f * u, hy - 0.2f * u)
                        saddlePath.close()
                        drawPath(saddlePath, color = saddleColor)
                        drawPath(
                            saddlePath,
                            color = gold.copy(alpha = 0.85f),
                            style = Stroke(width = 0.85f * u, join = StrokeJoin.Round)
                        )

                        // --- Heroic Rider & Billowing Cape ---
                        val riderHip = Offset(hx - 1.2f * u, hy - 5.0f * u)
                        val riderShoulder = Offset(hx + 1.4f * u, hy - 13.8f * u)
                        val riderHead = Offset(hx + 2.2f * u, hy - 18.0f * u)
                        val capeWave = if (isPlaying) sin(phase + 0.7f) * 2.5f * u else 0f

                        // Flowing warrior cape billowing dynamically behind the rider
                        capePath.reset()
                        capePath.moveTo(riderShoulder.x - 0.8f * u, riderShoulder.y + 0.5f * u)
                        capePath.quadraticTo(
                            hx - 6.8f * u,
                            hy - 14.8f * u + capeWave * 0.5f,
                            hx - 14.6f * u,
                            hy - 9.4f * u + capeWave
                        )
                        capePath.quadraticTo(
                            hx - 8.0f * u,
                            hy - 8.2f * u + capeWave * 0.4f,
                            riderHip.x - 1.2f * u,
                            riderHip.y - 1.2f * u
                        )
                        capePath.close()
                        drawPath(capePath, color = capeColor.copy(alpha = 0.90f))

                        // Rein from rider's off-hand to horse's bridle
                        val bridlePoint = Offset(hx + 16.0f * u, hy - 7.0f * u + headNod)
                        val reinHand = Offset(hx + 5.8f * u, hy - 10.6f * u)
                        drawLine(reinColor, reinHand, bridlePoint, strokeWidth = 0.9f * u, cap = StrokeCap.Round)
                        drawLine(
                            riderBodyColor.copy(alpha = 0.72f),
                            riderShoulder,
                            reinHand,
                            strokeWidth = 1.65f * u,
                            cap = StrokeCap.Round
                        )

                        // Rider torso
                        drawLine(riderBodyColor, riderHip, riderShoulder, strokeWidth = 3.2f * u, cap = StrokeCap.Round)

                        // Rider booted leg in stirrup
                        val riderKnee = Offset(hx + 2.0f * u, hy - 1.4f * u)
                        val riderBoot = Offset(hx - 0.6f * u, hy + 2.5f * u)
                        drawLine(riderBodyColor, riderHip, riderKnee, strokeWidth = 2.15f * u, cap = StrokeCap.Round)
                        drawLine(maneTailColor, riderKnee, riderBoot, strokeWidth = 1.95f * u, cap = StrokeCap.Round)

                        // Rider head + Uyghur/Turkic pointed warrior cap/helmet
                        drawCircle(riderBodyColor, radius = 2.55f * u, center = riderHead)
                        hatPath.reset()
                        hatPath.moveTo(riderHead.x - 3.1f * u, riderHead.y - 0.8f * u)
                        hatPath.lineTo(riderHead.x + 0.2f * u, riderHead.y - 5.2f * u)
                        hatPath.lineTo(riderHead.x + 3.2f * u, riderHead.y - 0.8f * u)
                        hatPath.close()
                        drawPath(hatPath, color = hatColor)

                        // Raised Sword Arm holding ornate curved Shamshir (قىلىچ)
                        val swordLift = if (isPlaying) sin(phase - 0.4f) * 1.1f * u else 0f
                        val swordElbow = Offset(hx + 5.0f * u, hy - 16.4f * u + swordLift * 0.4f)
                        val swordHand = Offset(hx + 8.6f * u, hy - 19.6f * u + swordLift)
                        drawLine(riderBodyColor, riderShoulder, swordElbow, strokeWidth = 1.95f * u, cap = StrokeCap.Round)
                        drawLine(riderBodyColor, swordElbow, swordHand, strokeWidth = 1.85f * u, cap = StrokeCap.Round)

                        // Ornate Pommel Finial & Leather-Wrapped Grip with Gold Bands
                        val pommelPos = Offset(swordHand.x - 2.9f * u, swordHand.y + 1.8f * u)
                        val guardCenter = Offset(swordHand.x + 1.35f * u, swordHand.y - 1.15f * u)
                        drawLine(
                            color = gripLeatherColor,
                            start = pommelPos,
                            end = guardCenter,
                            strokeWidth = 2.0f * u,
                            cap = StrokeCap.Round
                        )
                        // Two golden grip rings
                        drawCircle(
                            color = hiltColor,
                            radius = 0.72f * u,
                            center = Offset(
                                pommelPos.x + (guardCenter.x - pommelPos.x) * 0.36f,
                                pommelPos.y + (guardCenter.y - pommelPos.y) * 0.36f
                            )
                        )
                        drawCircle(
                            color = hiltColor,
                            radius = 0.72f * u,
                            center = Offset(
                                pommelPos.x + (guardCenter.x - pommelPos.x) * 0.68f,
                                pommelPos.y + (guardCenter.y - pommelPos.y) * 0.68f
                            )
                        )
                        // Golden teardrop pommel with dark rim
                        drawCircle(color = hiltDeepGold, radius = 1.45f * u, center = pommelPos)
                        drawCircle(color = hiltColor, radius = 1.05f * u, center = pommelPos)

                        // Sculpted S-Curved Golden Crossguard (بالداق) with Jewel
                        val quillonTop = Offset(guardCenter.x - 2.2f * u, guardCenter.y - 2.9f * u)
                        val quillonBottom = Offset(guardCenter.x + 2.5f * u, guardCenter.y + 2.6f * u)
                        swordGuardPath.reset()
                        swordGuardPath.moveTo(quillonTop.x, quillonTop.y)
                        swordGuardPath.quadraticTo(
                            guardCenter.x - 0.5f * u,
                            guardCenter.y - 1.6f * u,
                            guardCenter.x,
                            guardCenter.y
                        )
                        swordGuardPath.quadraticTo(
                            guardCenter.x + 0.8f * u,
                            guardCenter.y + 1.5f * u,
                            quillonBottom.x,
                            quillonBottom.y
                        )
                        drawPath(
                            swordGuardPath,
                            color = hiltDeepGold,
                            style = Stroke(width = 2.2f * u, cap = StrokeCap.Round)
                        )
                        drawPath(
                            swordGuardPath,
                            color = hiltColor,
                            style = Stroke(width = 1.35f * u, cap = StrokeCap.Round)
                        )
                        // Quillon golden ball finials
                        drawCircle(color = hiltColor, radius = 0.95f * u, center = quillonTop)
                        drawCircle(color = hiltColor, radius = 0.95f * u, center = quillonBottom)

                        // Sweeping Two-Tone Curved Shamshir Blade (قىلىچ) with Yelmen & Fuller
                        val bladeRootTop = Offset(guardCenter.x + 0.25f * u, guardCenter.y - 1.15f * u)
                        val bladeRootBottom = Offset(guardCenter.x + 1.35f * u, guardCenter.y + 0.65f * u)
                        val bladeTip = Offset(hx + 24.4f * u, hy - 29.6f * u + swordLift)
                        val spineMid = Offset(hx + 16.4f * u, hy - 24.2f * u + swordLift)
                        val yelmenPoint = Offset(hx + 20.6f * u, hy - 26.8f * u + swordLift)
                        val edgeMid = Offset(hx + 18.8f * u, hy - 21.6f * u + swordLift)

                        // Full forged steel body (upper spine shadow tone)
                        swordBladePath.reset()
                        swordBladePath.moveTo(bladeRootTop.x, bladeRootTop.y)
                        swordBladePath.quadraticTo(spineMid.x, spineMid.y, yelmenPoint.x, yelmenPoint.y)
                        swordBladePath.quadraticTo(
                            hx + 22.8f * u,
                            hy - 28.4f * u + swordLift,
                            bladeTip.x,
                            bladeTip.y
                        )
                        swordBladePath.quadraticTo(edgeMid.x, edgeMid.y, bladeRootBottom.x, bladeRootBottom.y)
                        swordBladePath.close()
                        drawPath(swordBladePath, color = swordSpineColor)

                        // Luminous polished cutting edge half (creates sharp metallic bevel)
                        swordEdgePath.reset()
                        swordEdgePath.moveTo(guardCenter.x + 0.85f * u, guardCenter.y - 0.15f * u)
                        swordEdgePath.quadraticTo(
                            hx + 17.6f * u,
                            hy - 22.8f * u + swordLift,
                            bladeTip.x,
                            bladeTip.y
                        )
                        swordEdgePath.quadraticTo(edgeMid.x, edgeMid.y, bladeRootBottom.x, bladeRootBottom.y)
                        swordEdgePath.close()
                        drawPath(swordEdgePath, color = swordBladeColor)

                        // Curved fuller groove (blood groove / قان يولى) along blade spine
                        swordFullerPath.reset()
                        swordFullerPath.moveTo(guardCenter.x + 1.8f * u, guardCenter.y - 0.85f * u)
                        swordFullerPath.quadraticTo(
                            hx + 15.8f * u,
                            hy - 23.3f * u + swordLift,
                            hx + 20.2f * u,
                            hy - 26.2f * u + swordLift
                        )
                        drawPath(
                            swordFullerPath,
                            color = swordFullerColor.copy(alpha = 0.62f),
                            style = Stroke(width = 0.72f * u, cap = StrokeCap.Round)
                        )

                        // Crisp gleaming razor cutting edge highlight
                        swordEdgePath.reset()
                        swordEdgePath.moveTo(bladeRootBottom.x, bladeRootBottom.y)
                        swordEdgePath.quadraticTo(edgeMid.x, edgeMid.y, bladeTip.x, bladeTip.y)
                        drawPath(
                            swordEdgePath,
                            color = swordEdgeHighlight.copy(alpha = 0.94f),
                            style = Stroke(width = 0.95f * u, cap = StrokeCap.Round)
                        )

                        // Gold collar / locket & turquoise jewel centered over the crossguard
                        drawCircle(color = hiltDeepGold, radius = 1.35f * u, center = guardCenter)
                        drawCircle(color = guardJewelColor, radius = 0.82f * u, center = guardCenter)

                        // Animated blade sheen & 4-point star sparkle at sword tip while playing
                        if (isPlaying) {
                            val glintT = (phase / (2f * PI.toFloat())).coerceIn(0f, 1f)
                            val inv = 1f - glintT
                            val glintX = inv * inv * bladeRootBottom.x + 2f * inv * glintT * edgeMid.x + glintT * glintT * bladeTip.x
                            val glintY = inv * inv * bladeRootBottom.y + 2f * inv * glintT * edgeMid.y + glintT * glintT * bladeTip.y
                            drawCircle(
                                color = swordGleamColor.copy(alpha = 0.78f),
                                radius = 1.45f * u,
                                center = Offset(glintX, glintY)
                            )

                            val pulse = 0.65f + 0.35f * kotlin.math.abs(sin(phase * 1.4f))
                            val rayLen = (2.6f + 1.2f * pulse) * u
                            val diagLen = rayLen * 0.48f
                            drawCircle(
                                color = gold.copy(alpha = 0.34f * pulse),
                                radius = 2.8f * u,
                                center = bladeTip
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.92f * pulse),
                                start = Offset(bladeTip.x - rayLen, bladeTip.y),
                                end = Offset(bladeTip.x + rayLen, bladeTip.y),
                                strokeWidth = 0.85f * u,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.92f * pulse),
                                start = Offset(bladeTip.x, bladeTip.y - rayLen),
                                end = Offset(bladeTip.x, bladeTip.y + rayLen),
                                strokeWidth = 0.85f * u,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = gold.copy(alpha = 0.82f * pulse),
                                start = Offset(bladeTip.x - diagLen, bladeTip.y - diagLen),
                                end = Offset(bladeTip.x + diagLen, bladeTip.y + diagLen),
                                strokeWidth = 0.65f * u,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = gold.copy(alpha = 0.82f * pulse),
                                start = Offset(bladeTip.x - diagLen, bladeTip.y + diagLen),
                                end = Offset(bladeTip.x + diagLen, bladeTip.y - diagLen),
                                strokeWidth = 0.65f * u,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 0.95f * u,
                                center = bladeTip
                            )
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
fun SongArtworkThumb(
    artworkUri: String?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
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
            .border(1.dp, tokens.glassBorder, ThumbShape14),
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
                size = 48.dp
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
    positionMs: Long,
    durationMs: Long,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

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
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${song.localizedArtist()} • ${FormatUtils.formatDuration(positionMs)} / ${FormatUtils.formatDuration(durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = tokens.accentPrimary,
                    trackColor = tokens.glassBorder.copy(alpha = 0.25f)
                )
            }
        }
    }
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

    val targetMaxDim = if (size <= 64.dp) 96 else 160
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
