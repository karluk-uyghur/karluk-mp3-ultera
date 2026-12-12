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
    val activeBgUri = overrideBackgroundUri?.takeIf { it.isNotBlank() } ?: tokens.customBackgroundUri
    val hasCustomBg = !activeBgUri.isNullOrBlank()
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(tokens.bgTop, tokens.bgMiddle, tokens.bgBottom)
                    )
                )
                if (!tokens.lowPowerMode && !hasCustomBg) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.accentPrimary.copy(alpha = if (tokens.isLightTheme) 0.14f else 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.14f),
                            radius = size.width * 0.65f
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.14f),
                        radius = size.width * 0.65f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.accentViolet.copy(alpha = if (tokens.isLightTheme) 0.10f else 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.15f, size.height * 0.72f),
                            radius = size.width * 0.7f
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.72f),
                        radius = size.width * 0.7f
                    )
                }
            }
    ) {
        if (hasCustomBg) {
            AsyncImage(
                model = activeBgUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val scrimSpec = resolveGlassAlphaSpec(tokens.glassOpacity, tokens.isLightTheme)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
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
                    )
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalKarlukTokens.current
    val borderBrush = remember(
        highlighted,
        tokens.accentPrimary,
        tokens.accentViolet,
        tokens.glassBorder,
        tokens.glassOpacity
    ) {
        Brush.linearGradient(
            colors = if (highlighted) {
                listOf(tokens.accentPrimary.copy(alpha = 0.85f), tokens.accentViolet.copy(alpha = 0.55f))
            } else {
                val tailFactor = if (tokens.glassOpacity < 0.12f) 0.42f else 0.16f
                listOf(tokens.glassBorder, tokens.glassBorder.copy(alpha = tokens.glassBorder.alpha * tailFactor))
            }
        )
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = if (highlighted) tokens.glassSurfaceElevated else tokens.glassSurface,
        border = BorderStroke(1.dp, borderBrush),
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
    Box(
        modifier = Modifier
            .size(size + 14.dp)
            .drawBehind {
                if (!tokens.lowPowerMode) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.accentPrimary.copy(alpha = if (isPlaying) 0.45f else 0.25f),
                                Color.Transparent
                            )
                        ),
                        radius = this.size.minDimension / 2f
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(10.dp, CircleShape, ambientColor = tokens.accentPrimary, spotColor = tokens.accentPrimary)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(tokens.accentSecondary, tokens.accentPrimary)
                    )
                )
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

    Box(
        modifier = modifier
            .size(size + 26.dp)
            .drawBehind {
                if (!tokens.lowPowerMode) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.accentPrimary.copy(alpha = 0.34f),
                                tokens.accentViolet.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        ),
                        radius = this.size.minDimension / 2f
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (hasCustomDiscBg) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer { rotationZ = spinAnim.value }
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(tokens.accentSecondary, tokens.accentViolet)
                        )
                    )
                    .border(2.5.dp, tokens.accentPrimary.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = customBackgroundUri,
                    contentDescription = stringResource(R.string.now_playing_custom_bg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Spinning highlight ring & center spindle so motion is clear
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
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFF0A142D),
                                Color(0xFF284F9E),
                                Color(0xFF070F26),
                                Color(0xFF3364BA),
                                Color(0xFF0A142D)
                            )
                        )
                    )
                    .border(2.5.dp, tokens.accentPrimary.copy(alpha = 0.78f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Concentric vinyl grooves with subtle shiny spot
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
                // Visible marker notch on outer vinyl ring so rotation is clearly visible even without album art
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(tokens.accentPrimary.copy(alpha = 0.88f))
                )

                // Center album art or music emblem
                Box(
                    modifier = Modifier
                        .size(size * 0.56f)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(tokens.accentSecondary, tokens.accentViolet)
                            )
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.50f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artworkUri.isNullOrBlank() && !artworkFailed) {
                        AsyncImage(
                            model = artworkUri,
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
                // Lightweight ~33fps normal / ~20fps low-power cap — smooth motion, minimal CPU/GPU load
                val minFrameGapNs = if (tokens.lowPowerMode) 50_000_000L else 30_000_000L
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

    Canvas(modifier = modifier) {
        @Suppress("UNUSED_VARIABLE")
        val tick = animTick
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Clean architectural layout: sky strip for flying bird, luminous bars, horizon, subtle floor reflection
        val baselineY = h * 0.78f
        val topPadding = 16.dp.toPx().coerceAtMost(h * 0.30f)
        val maxUpperH = (baselineY - topPadding).coerceAtLeast(6f)
        val maxReflectH = (h - baselineY - 2.dp.toPx()).coerceAtLeast(2f)

        // Cap column width on wide screens/tablets and center horizontally for crisp proportions
        val maxSlotW = 11.dp.toPx()
        val slotW = (w / barCount).coerceAtMost(maxSlotW)
        val totalSpanW = slotW * barCount
        val startX = (w - totalSpanW) * 0.5f
        val barW = (slotW * 0.50f).coerceIn(2.2.dp.toPx(), 5.5.dp.toPx())
        val barOffsetInSlot = (slotW - barW) * 0.5f
        val cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
        val minBarH = (barW * 0.75f).coerceAtMost(maxUpperH * 0.14f)

        val activeAlpha = if (isPlaying) 1f else if (isDark) 0.40f else 0.48f

        // Single shared vertical gradient: quiet bars glow calm cyan, mids shimmer turquoise, peaks ignite gold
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

        // Single shared subtle glass floor reflection gradient
        val reflectBrush = Brush.verticalGradient(
            colors = listOf(
                cyan.copy(alpha = if (isPlaying) (if (isDark) 0.24f else 0.18f) else 0.10f),
                Color.Transparent
            ),
            startY = baselineY + 1.dp.toPx(),
            endY = baselineY + maxReflectH
        )

        // Subtle luminous horizon hairline tapering smoothly at both edges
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
        drawLine(
            brush = horizonBrush,
            start = Offset(startX, baselineY),
            end = Offset(startX + totalSpanW, baselineY),
            strokeWidth = 1.dp.toPx()
        )

        val capHeight = 2.4.dp.toPx()
        val capGap = 2.8.dp.toPx()
        val capRadius = CornerRadius(capHeight * 0.5f, capHeight * 0.5f)
        val reflectGap = 1.5.dp.toPx()

        for (i in 0 until barCount) {
            val level = displayLevels[i]
            val x = startX + i * slotW + barOffsetInSlot
            val barH = (level * maxUpperH).coerceAtLeast(minBarH)
            val topY = baselineY - barH

            // Main crisp rounded-capsule column
            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(x, topY),
                size = Size(barW, barH),
                cornerRadius = cornerRadius
            )

            // Subtle mirrored reflection below the horizon
            val refH = (barH * 0.28f).coerceAtMost(maxReflectH - reflectGap)
            if (refH > 1.5f) {
                drawRoundRect(
                    brush = reflectBrush,
                    topLeft = Offset(x, baselineY + reflectGap),
                    size = Size(barW, refH),
                    cornerRadius = cornerRadius
                )
            }

            // Floating crisp peak-hold micro-cap when audio is actively playing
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

        // Draw tiny luminous bird gliding above the frequency columns with unmistakable wing-flapping
        val birdScale = (h / 54.dp.toPx()).coerceIn(0.78f, 1.25f) * 1.dp.toPx()
        val dir = birdState[4] // +1 flying right, -1 flying left
        val birdX = startX + birdState[1] * totalSpanW
        val flap = if (isPlaying) sin(birdState[3]) else -0.25f
        val bobY = if (isPlaying) -flap * 2.2f * birdScale else 0f
        val rawBirdY = baselineY - (birdState[2] * maxUpperH) - 10.dp.toPx() + bobY
        val birdY = rawBirdY.coerceIn(9.dp.toPx(), (baselineY - 12.dp.toPx()).coerceAtLeast(9.dp.toPx()))

        // Subtle golden flight trail sparkles behind the tail when actively flying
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

        val birdAlpha = if (isPlaying) 1f else if (isDark) 0.78f else 0.85f
        val wingFarColor = Color(0xFFE6A82E).copy(alpha = 0.92f * birdAlpha)
        val wingNearColor = (if (isDark) Color(0xFFFFF6D6) else Color(0xFFFFE082)).copy(alpha = 0.98f * birdAlpha)
        val bodyColor = (if (isDark) Color(0xFFFFD86B) else Color(0xFFF59E0B)).copy(alpha = birdAlpha)
        val bellyColor = (if (isDark) Color(0xFFFFFFFF) else Color(0xFFFFF8E1)).copy(alpha = 0.92f * birdAlpha)
        val beakColor = Color(0xFFFF7A2F).copy(alpha = birdAlpha)
        val eyeColor = Color(0xFF0A1633).copy(alpha = birdAlpha)

        // Far wing (drawn behind body, slight phase lead for natural 3D depth)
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

        // Forked tail feathers
        birdTailPath.reset()
        birdTailPath.moveTo(birdX - dir * 5.2f * birdScale, birdY + 0.2f * birdScale)
        birdTailPath.lineTo(birdX - dir * 10.6f * birdScale, birdY - 2.4f * birdScale)
        birdTailPath.lineTo(birdX - dir * 8.4f * birdScale, birdY + 0.6f * birdScale)
        birdTailPath.lineTo(birdX - dir * 10.2f * birdScale, birdY + 2.8f * birdScale)
        birdTailPath.lineTo(birdX - dir * 4.8f * birdScale, birdY + 1.8f * birdScale)
        birdTailPath.close()
        drawPath(path = birdTailPath, color = wingFarColor)

        // Streamlined bird body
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

        // Bright chest/head accent
        drawCircle(
            color = bellyColor,
            radius = 2.6f * birdScale,
            center = Offset(birdX + dir * 4.8f * birdScale, birdY - 1.2f * birdScale)
        )

        // Crisp beak pointing in flight direction
        birdBeakPath.reset()
        birdBeakPath.moveTo(birdX + dir * 7.0f * birdScale, birdY - 1.8f * birdScale)
        birdBeakPath.lineTo(birdX + dir * 10.4f * birdScale, birdY - 0.7f * birdScale)
        birdBeakPath.lineTo(birdX + dir * 6.8f * birdScale, birdY + 0.2f * birdScale)
        birdBeakPath.close()
        drawPath(path = birdBeakPath, color = beakColor)

        // Tiny eye
        drawCircle(
            color = eyeColor,
            radius = 0.85f * birdScale,
            center = Offset(birdX + dir * 5.6f * birdScale, birdY - 1.5f * birdScale)
        )

        // Primary near wing (bold, unmistakable sweeping upstroke/downstroke wing flap)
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
        drawPath(
            path = birdNearWingPath,
            color = gold.copy(alpha = 0.75f * birdAlpha),
            style = Stroke(width = 0.8f * birdScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Interactive audio progress bar with a custom-drawn cyclist riding across the track
 * whose front & rear bicycle wheels visibly spin as the Nasheed plays or seeks.
 */
@Composable
fun CyclistProgressBar(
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

    var wheelAngleRad by remember { mutableFloatStateOf(0f) }
    var lastProgress by remember { mutableFloatStateOf(clampedValue) }

    // Rotate bicycle wheels proportionally when user seeks/scrubs
    LaunchedEffect(clampedValue) {
        val delta = clampedValue - lastProgress
        if (kotlin.math.abs(delta) > 0.0005f && kotlin.math.abs(delta) < 0.5f) {
            wheelAngleRad = (wheelAngleRad + delta * 34f) % (2f * PI.toFloat())
        }
        lastProgress = clampedValue
    }

    // Continuous visible wheel spinning while Nasheed is actively playing (0% idle CPU when paused)
    LaunchedEffect(isPlaying, tokens.lowPowerMode) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { nanos ->
                val minGap = if (tokens.lowPowerMode) 50_000_000L else 30_000_000L
                if (lastNanos != 0L && (nanos - lastNanos) < minGap) return@withFrameNanos
                val dt = if (lastNanos == 0L) 0.032f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.01f, 0.08f)
                lastNanos = nanos
                wheelAngleRad = (wheelAngleRad + dt * 5.2f) % (2f * PI.toFloat())
            }
        }
    }

    val cyan = tokens.accentPrimary
    val emerald = Color(0xFF26E6B8)
    val gold = Color(0xFFFFD45A)
    val isDark = !tokens.isLightTheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val insetPx = 20.dp.toPx()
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
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val inset = 20.dp.toPx().coerceAtMost(w * 0.12f)
            val trackStart = inset
            val trackEnd = (w - inset).coerceAtLeast(trackStart + 1f)
            val trackSpan = trackEnd - trackStart
            val roadY = h - 8.5.dp.toPx()
            val trackHeight = 4.2.dp.toPx()
            val bikeX = trackStart + trackSpan * clampedValue

            // Base inactive glass road track
            drawRoundRect(
                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF102A63).copy(alpha = 0.16f),
                topLeft = Offset(trackStart, roadY - trackHeight * 0.5f),
                size = Size(trackSpan, trackHeight),
                cornerRadius = CornerRadius(trackHeight * 0.5f, trackHeight * 0.5f)
            )

            // Subtle road dash ticks ahead of the cyclist
            val dashStep = 12.dp.toPx()
            var dashX = bikeX + 14.dp.toPx()
            val dashColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF102A63).copy(alpha = 0.18f)
            while (dashX < trackEnd - 4.dp.toPx()) {
                drawLine(
                    color = dashColor,
                    start = Offset(dashX, roadY),
                    end = Offset((dashX + 4.dp.toPx()).coerceAtMost(trackEnd), roadY),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                dashX += dashStep
            }

            // Luminous active progress trail behind the cyclist
            val activeW = (bikeX - trackStart).coerceAtLeast(0f)
            if (activeW > 0.5f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(cyan, emerald, gold),
                        startX = trackStart,
                        endX = trackEnd
                    ),
                    topLeft = Offset(trackStart, roadY - trackHeight * 0.5f),
                    size = Size(activeW, trackHeight),
                    cornerRadius = CornerRadius(trackHeight * 0.5f, trackHeight * 0.5f)
                )
            }

            // --- Draw Cyclist + Bicycle riding right on top of the road at bikeX ---
            val wheelR = 6.2.dp.toPx()
            val wheelCenterY = roadY - trackHeight * 0.5f - wheelR - 0.5.dp.toPx()
            val wheelHalfBase = 10.0.dp.toPx()
            val rearHub = Offset(bikeX - wheelHalfBase, wheelCenterY)
            val frontHub = Offset(bikeX + wheelHalfBase, wheelCenterY)

            val rimColor = if (isDark) Color(0xFFE6F4FF) else Color(0xFF0E295E)
            val spokeColor = if (isDark) cyan.copy(alpha = 0.92f) else Color(0xFF0D7BB5)
            val frameColor = gold
            val riderColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF102A63)
            val riderAccent = emerald
            val strokeThin = 1.15.dp.toPx()
            val strokeFrame = 1.85.dp.toPx()
            val strokeLimb = 2.05.dp.toPx()

            // Helper to draw a visibly spinning bicycle wheel (4 spokes + bright rotating rim bead)
            fun drawSpinningWheel(center: Offset) {
                // Soft aura when actively playing
                if (isPlaying) {
                    drawCircle(
                        color = cyan.copy(alpha = 0.16f),
                        radius = wheelR + 2.dp.toPx(),
                        center = center
                    )
                }
                // Rotating spokes (4 cross diameters = 8 spokes)
                for (s in 0 until 4) {
                    val angle = wheelAngleRad + s * (PI.toFloat() / 4f)
                    val dx = cos(angle) * (wheelR - 0.8.dp.toPx())
                    val dy = sin(angle) * (wheelR - 0.8.dp.toPx())
                    drawLine(
                        color = spokeColor,
                        start = Offset(center.x - dx, center.y - dy),
                        end = Offset(center.x + dx, center.y + dy),
                        strokeWidth = strokeThin,
                        cap = StrokeCap.Round
                    )
                }
                // Outer tire rim
                drawCircle(
                    color = rimColor,
                    radius = wheelR,
                    center = center,
                    style = Stroke(width = 1.8.dp.toPx())
                )
                // Bright rotating valve/reflector bead on the tire so wheel spin is immediately obvious
                val beadX = center.x + cos(wheelAngleRad) * (wheelR - 0.3.dp.toPx())
                val beadY = center.y + sin(wheelAngleRad) * (wheelR - 0.3.dp.toPx())
                drawCircle(
                    color = gold,
                    radius = 1.65.dp.toPx(),
                    center = Offset(beadX, beadY)
                )
                // Hub
                drawCircle(
                    color = frameColor,
                    radius = 1.5.dp.toPx(),
                    center = center
                )
            }

            drawSpinningWheel(rearHub)
            drawSpinningWheel(frontHub)

            // Bicycle geometry points
            val bottomBracket = Offset(bikeX - 1.2.dp.toPx(), wheelCenterY + 0.5.dp.toPx())
            val seatCluster = Offset(bikeX - 5.2.dp.toPx(), wheelCenterY - 8.2.dp.toPx())
            val headTop = Offset(bikeX + 5.8.dp.toPx(), wheelCenterY - 9.2.dp.toPx())
            val handlebarGrip = Offset(bikeX + 8.8.dp.toPx(), wheelCenterY - 10.6.dp.toPx())

            // Diamond bicycle frame
            drawLine(frameColor, rearHub, bottomBracket, strokeWidth = strokeFrame, cap = StrokeCap.Round)
            drawLine(frameColor, rearHub, seatCluster, strokeWidth = strokeFrame, cap = StrokeCap.Round)
            drawLine(frameColor, bottomBracket, seatCluster, strokeWidth = strokeFrame, cap = StrokeCap.Round)
            drawLine(frameColor, bottomBracket, headTop, strokeWidth = strokeFrame, cap = StrokeCap.Round)
            drawLine(frameColor, seatCluster, headTop, strokeWidth = strokeFrame, cap = StrokeCap.Round)
            // Front fork & handlebar stem
            drawLine(frameColor, frontHub, headTop, strokeWidth = strokeFrame, cap = StrokeCap.Round)
            drawLine(rimColor, headTop, handlebarGrip, strokeWidth = strokeFrame, cap = StrokeCap.Round)
            // Saddle
            drawLine(
                color = rimColor,
                start = Offset(seatCluster.x - 2.6.dp.toPx(), seatCluster.y - 1.4.dp.toPx()),
                end = Offset(seatCluster.x + 2.2.dp.toPx(), seatCluster.y - 1.4.dp.toPx()),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Rotating pedal crank + animated pedaling leg
            val crankR = 3.1.dp.toPx()
            val pedalAngle = wheelAngleRad * 0.9f
            val pedalNear = Offset(
                bottomBracket.x + cos(pedalAngle) * crankR,
                bottomBracket.y + sin(pedalAngle) * crankR
            )
            val pedalFar = Offset(
                bottomBracket.x - cos(pedalAngle) * crankR,
                bottomBracket.y - sin(pedalAngle) * crankR
            )

            val hip = Offset(seatCluster.x - 0.5.dp.toPx(), seatCluster.y - 2.8.dp.toPx())
            val shoulder = Offset(bikeX + 2.2.dp.toPx(), wheelCenterY - 17.6.dp.toPx())
            val headCenter = Offset(bikeX + 4.4.dp.toPx(), wheelCenterY - 22.0.dp.toPx())

            // Far leg (slightly dimmer for depth)
            val farKnee = Offset(
                (hip.x + pedalFar.x) * 0.5f + 2.6.dp.toPx(),
                (hip.y + pedalFar.y) * 0.5f - 1.4.dp.toPx()
            )
            drawLine(riderColor.copy(alpha = 0.50f), hip, farKnee, strokeWidth = strokeLimb * 0.85f, cap = StrokeCap.Round)
            drawLine(riderColor.copy(alpha = 0.50f), farKnee, pedalFar, strokeWidth = strokeLimb * 0.85f, cap = StrokeCap.Round)

            // Rider torso (leaning forward dynamically)
            drawLine(riderAccent, hip, shoulder, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)

            // Near leg actively pedaling
            val nearKnee = Offset(
                (hip.x + pedalNear.x) * 0.5f + 3.0.dp.toPx(),
                (hip.y + pedalNear.y) * 0.5f - 1.6.dp.toPx()
            )
            drawLine(riderColor, hip, nearKnee, strokeWidth = strokeLimb, cap = StrokeCap.Round)
            drawLine(riderColor, nearKnee, pedalNear, strokeWidth = strokeLimb, cap = StrokeCap.Round)
            // Pedal crank dot
            drawCircle(color = gold, radius = 1.25.dp.toPx(), center = pedalNear)

            // Arm gripping handlebar
            val elbow = Offset((shoulder.x + handlebarGrip.x) * 0.5f - 0.4.dp.toPx(), (shoulder.y + handlebarGrip.y) * 0.5f + 1.2.dp.toPx())
            drawLine(riderColor, shoulder, elbow, strokeWidth = strokeLimb * 0.9f, cap = StrokeCap.Round)
            drawLine(riderColor, elbow, handlebarGrip, strokeWidth = strokeLimb * 0.9f, cap = StrokeCap.Round)

            // Rider head + bright cap/helmet crown
            drawCircle(
                color = riderColor,
                radius = 2.75.dp.toPx(),
                center = headCenter
            )
            drawArc(
                color = cyan,
                startAngle = 195f,
                sweepAngle = 155f,
                useCenter = false,
                topLeft = Offset(headCenter.x - 2.9.dp.toPx(), headCenter.y - 3.1.dp.toPx()),
                size = Size(5.8.dp.toPx(), 4.6.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun FormatBadge(
    formatLabel: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalKarlukTokens.current
    val badgeColor = when (formatLabel.uppercase()) {
        "FLAC", "WAV" -> tokens.emerald
        "OPUS", "OGG" -> tokens.accentViolet
        else -> tokens.accentPrimary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(badgeColor.copy(alpha = 0.16f))
            .border(0.8.dp, badgeColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = formatLabel.uppercase(),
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
            .clip(RoundedCornerShape(14.dp))
            .background(thumbBg)
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(14.dp)),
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
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("song_item_${song.id}"),
        shape = RoundedCornerShape(16.dp),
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
                artworkUri = song.customBackgroundUri?.takeIf { it.isNotBlank() } ?: song.artworkUri,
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
                        text = FormatUtils.formatDuration(song.duration),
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

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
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
                    artworkUri = song.customBackgroundUri?.takeIf { it.isNotBlank() } ?: song.artworkUri,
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

    var animatedLogoFailed by remember(context) { mutableStateOf(false) }
    val animatedDrawable by produceState<Drawable?>(initialValue = null, context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val source = ImageDecoder.createSource(context.resources, R.raw.karluk_logo_anim)
                    ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                        val maxDim = if (size <= 64.dp) 128 else 192
                        val w = info.size.width
                        val h = info.size.height
                        if (w > maxDim || h > maxDim) {
                            val scale = minOf(maxDim.toFloat() / w.coerceAtLeast(1), maxDim.toFloat() / h.coerceAtLeast(1))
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
