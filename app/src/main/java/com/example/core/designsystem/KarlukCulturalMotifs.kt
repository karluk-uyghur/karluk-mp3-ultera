package com.example.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

val UyghurSkyBlue = Color(0xFF38B6FF)
val IdKahGoldLight = Color(0xFFFFD54F)
val IdKahGoldWarm = Color(0xFFF6B93B)

/**
 * Karluk architectural emblem rendering the user's custom golden twin-minaret sanctuary photo
 * framed by a crisp gold-and-sky-blue border for nav icons, headers, and badges.
 */
@Composable
fun IdKahMosqueEmblem(
    size: Dp = 28.dp,
    glowActive: Boolean = true,
    isLightTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    val goldColor = if (isLightTheme) Color(0xFFC58400) else IdKahGoldLight
    val skyColor = if (isLightTheme) Color(0xFF0077C8) else UyghurSkyBlue
    val shape = RoundedCornerShape((size * 0.28f).coerceAtLeast(6.dp))
    val borderWidth = if (size >= 36.dp) 1.6.dp else 1.2.dp

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        skyColor.copy(alpha = if (glowActive) 0.35f else 0.18f),
                        goldColor.copy(alpha = if (glowActive) 0.40f else 0.22f)
                    )
                )
            )
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(
                    colors = if (glowActive) listOf(goldColor, skyColor) else listOf(goldColor.copy(alpha = 0.72f), skyColor.copy(alpha = 0.65f))
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.karluk_emblem_photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Prominent showcase logo displaying the full Karluk architectural emblem photo
 * (twin minarets, golden sanctuary facade, and waving sky-blue flag) on the Karluk Wisdom hero card.
 */
@Composable
fun KarlukHeroEmblemPhoto(
    isLightTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    val goldColor = if (isLightTheme) Color(0xFFB37400) else IdKahGoldLight
    val skyColor = if (isLightTheme) Color(0xFF0077C8) else UyghurSkyBlue
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth(0.86f)
            .aspectRatio(1.42f)
            .clip(shape)
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(colors = listOf(goldColor, skyColor, goldColor)),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.karluk_emblem_photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Subtle Uyghur Atlas & Islamic girih geometric horizontal divider with a central diamond motif.
 */
@Composable
fun UyghurArchDivider(
    accentColor: Color = LocalKarlukTokens.current.accentPrimary,
    secondaryColor: Color = IdKahGoldWarm,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val stroke = 1.2.dp.toPx()

        // Hairline flanking rays fading to transparent
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.55f), secondaryColor.copy(alpha = 0.75f))
            ),
            start = Offset(w * 0.06f, cy),
            end = Offset(w * 0.44f, cy),
            strokeWidth = stroke
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(secondaryColor.copy(alpha = 0.75f), accentColor.copy(alpha = 0.55f), Color.Transparent)
            ),
            start = Offset(w * 0.56f, cy),
            end = Offset(w * 0.94f, cy),
            strokeWidth = stroke
        )

        // Central 8-point Uyghur girih diamond ornament
        val r = 4.6.dp.toPx()
        val inner = 2.1.dp.toPx()
        val diamond = Path().apply {
            moveTo(w * 0.5f, cy - r)
            lineTo(w * 0.5f + r, cy)
            lineTo(w * 0.5f, cy + r)
            lineTo(w * 0.5f - r, cy)
            close()
        }
        drawPath(diamond, color = secondaryColor, style = Stroke(width = stroke))
        drawCircle(color = accentColor, radius = inner, center = Offset(w * 0.5f, cy))

        // Flanking tiny geometric Atlas chevrons
        listOf(w * 0.34f, w * 0.66f).forEach { ax ->
            drawCircle(color = accentColor.copy(alpha = 0.65f), radius = 1.6.dp.toPx(), center = Offset(ax, cy))
        }
    }
}

enum class UyghurNavIconType {
    HOME,
    NASHEEDS,
    FAVORITES,
    ADD,
    SETTINGS
}

fun uyghurNavIconAccent(type: UyghurNavIconType, isLightTheme: Boolean): Color = when (type) {
    UyghurNavIconType.HOME -> if (isLightTheme) Color(0xFF0077C8) else Color(0xFF28D8FF)
    UyghurNavIconType.NASHEEDS -> if (isLightTheme) Color(0xFF7C3AED) else Color(0xFFA78BFA)
    UyghurNavIconType.FAVORITES -> if (isLightTheme) Color(0xFFE11D48) else Color(0xFFFF5C8D)
    UyghurNavIconType.ADD -> if (isLightTheme) Color(0xFF059669) else Color(0xFF22E3A0)
    UyghurNavIconType.SETTINGS -> if (isLightTheme) Color(0xFFD97706) else Color(0xFFFFB347)
}

/**
 * Five distinct, vibrantly colorful Uyghur cultural & architectural navigation icons drawn cleanly on Compose Canvas:
 * - HOME: Sky-cyan Uyghur pointed-arch sanctuary portal with golden doorway & pearl finial
 * - NASHEEDS: Violet Uyghur arch enclosing colorful cyan/gold/mint vocal resonance waves (zero instruments)
 * - FAVORITES: Rose-coral Uyghur tulip heart medallion with golden inner Atlas diamond
 * - ADD: Emerald-mint audio folder tray with golden incoming import arrow (zero cross/plus geometry)
 * - SETTINGS: Warm amber-gold eight-petal Uyghur girih rosette wheel with sky-cyan central jewel ring
 */
@Composable
fun UyghurCulturalNavIcon(
    type: UyghurNavIconType,
    @Suppress("UNUSED_PARAMETER") tint: Color,
    selected: Boolean,
    isLightTheme: Boolean = false,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val primaryColor = uyghurNavIconAccent(type, isLightTheme)
    val accentGold = if (isLightTheme) Color(0xFFC58400) else IdKahGoldLight
    val accentSky = if (isLightTheme) Color(0xFF0077C8) else UyghurSkyBlue
    val accentMint = if (isLightTheme) Color(0xFF059669) else Color(0xFF22E3A0)

    val mainAlpha = if (selected) 1f else 0.84f
    val fillAlpha = if (selected) 0.28f else 0.14f
    val mainStrokeColor = primaryColor.copy(alpha = mainAlpha)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.088f).coerceAtLeast(1.7f)
        val thinStroke = (w * 0.064f).coerceAtLeast(1.3f)
        val strokeStyle = Stroke(
            width = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )

        if (selected) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent)
                ),
                radius = w * 0.56f,
                center = Offset(w * 0.50f, h * 0.50f)
            )
        }

        when (type) {
            UyghurNavIconType.HOME -> {
                val roof = Path().apply {
                    moveTo(w * 0.14f, h * 0.46f)
                    quadraticTo(w * 0.32f, h * 0.24f, w * 0.50f, h * 0.14f)
                    quadraticTo(w * 0.68f, h * 0.24f, w * 0.86f, h * 0.46f)
                    lineTo(w * 0.80f, h * 0.46f)
                    lineTo(w * 0.80f, h * 0.86f)
                    lineTo(w * 0.20f, h * 0.86f)
                    lineTo(w * 0.20f, h * 0.46f)
                    close()
                }
                drawPath(roof, color = primaryColor.copy(alpha = fillAlpha))
                drawPath(roof, color = mainStrokeColor, style = strokeStyle)

                val doorway = Path().apply {
                    moveTo(w * 0.37f, h * 0.86f)
                    lineTo(w * 0.37f, h * 0.60f)
                    quadraticTo(w * 0.50f, h * 0.44f, w * 0.63f, h * 0.60f)
                    lineTo(w * 0.63f, h * 0.86f)
                }
                drawPath(doorway, color = accentGold.copy(alpha = fillAlpha * 1.1f))
                drawPath(
                    doorway,
                    color = accentGold.copy(alpha = mainAlpha),
                    style = Stroke(width = thinStroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )

                drawCircle(
                    color = accentGold.copy(alpha = mainAlpha),
                    radius = (w * 0.062f).coerceAtLeast(1.5f),
                    center = Offset(w * 0.50f, h * 0.10f)
                )
            }

            UyghurNavIconType.NASHEEDS -> {
                val frame = Path().apply {
                    moveTo(w * 0.16f, h * 0.84f)
                    lineTo(w * 0.16f, h * 0.46f)
                    quadraticTo(w * 0.18f, h * 0.22f, w * 0.50f, h * 0.12f)
                    quadraticTo(w * 0.82f, h * 0.22f, w * 0.84f, h * 0.46f)
                    lineTo(w * 0.84f, h * 0.84f)
                    close()
                }
                drawPath(frame, color = primaryColor.copy(alpha = fillAlpha))
                drawPath(frame, color = mainStrokeColor, style = strokeStyle)

                drawLine(
                    color = accentGold.copy(alpha = mainAlpha),
                    start = Offset(w * 0.50f, h * 0.34f),
                    end = Offset(w * 0.50f, h * 0.72f),
                    strokeWidth = stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawLine(
                    color = accentSky.copy(alpha = mainAlpha),
                    start = Offset(w * 0.34f, h * 0.46f),
                    end = Offset(w * 0.34f, h * 0.68f),
                    strokeWidth = stroke * 0.9f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawLine(
                    color = accentMint.copy(alpha = mainAlpha),
                    start = Offset(w * 0.66f, h * 0.46f),
                    end = Offset(w * 0.66f, h * 0.68f),
                    strokeWidth = stroke * 0.9f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawCircle(
                    color = accentSky.copy(alpha = mainAlpha),
                    radius = (w * 0.055f).coerceAtLeast(1.4f),
                    center = Offset(w * 0.50f, h * 0.24f)
                )
            }

            UyghurNavIconType.FAVORITES -> {
                val heart = Path().apply {
                    moveTo(w * 0.50f, h * 0.86f)
                    cubicTo(w * 0.14f, h * 0.64f, w * 0.10f, h * 0.32f, w * 0.32f, h * 0.22f)
                    quadraticTo(w * 0.44f, h * 0.18f, w * 0.50f, h * 0.32f)
                    quadraticTo(w * 0.56f, h * 0.18f, w * 0.68f, h * 0.22f)
                    cubicTo(w * 0.90f, h * 0.32f, w * 0.86f, h * 0.64f, w * 0.50f, h * 0.86f)
                    close()
                }
                drawPath(heart, color = primaryColor.copy(alpha = fillAlpha + 0.06f))
                drawPath(heart, color = mainStrokeColor, style = strokeStyle)

                val r = w * 0.13f
                val cy = h * 0.52f
                val diamond = Path().apply {
                    moveTo(w * 0.50f, cy - r)
                    lineTo(w * 0.50f + r, cy)
                    lineTo(w * 0.50f, cy + r)
                    lineTo(w * 0.50f - r, cy)
                    close()
                }
                drawPath(
                    path = diamond,
                    color = accentGold.copy(alpha = mainAlpha)
                )
            }

            UyghurNavIconType.ADD -> {
                // Stylish emerald audio folder tray with golden downward import arrow (zero cross/plus lines)
                val folderBody = Path().apply {
                    moveTo(w * 0.14f, h * 0.34f)
                    quadraticTo(w * 0.14f, h * 0.26f, w * 0.22f, h * 0.26f)
                    lineTo(w * 0.42f, h * 0.26f)
                    lineTo(w * 0.49f, h * 0.34f)
                    lineTo(w * 0.78f, h * 0.34f)
                    quadraticTo(w * 0.86f, h * 0.34f, w * 0.86f, h * 0.42f)
                    lineTo(w * 0.86f, h * 0.78f)
                    quadraticTo(w * 0.86f, h * 0.86f, w * 0.78f, h * 0.86f)
                    lineTo(w * 0.22f, h * 0.86f)
                    quadraticTo(w * 0.14f, h * 0.86f, w * 0.14f, h * 0.78f)
                    close()
                }
                drawPath(folderBody, color = primaryColor.copy(alpha = fillAlpha + 0.04f))
                drawPath(folderBody, color = mainStrokeColor, style = strokeStyle)

                // Golden incoming curved import arrow pointing cleanly into the folder tray
                val arrowShaft = Path().apply {
                    moveTo(w * 0.50f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.72f)
                }
                drawPath(
                    arrowShaft,
                    color = accentGold.copy(alpha = mainAlpha),
                    style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                val arrowHead = Path().apply {
                    moveTo(w * 0.38f, h * 0.61f)
                    lineTo(w * 0.50f, h * 0.74f)
                    lineTo(w * 0.62f, h * 0.61f)
                }
                drawPath(
                    arrowHead,
                    color = accentGold.copy(alpha = mainAlpha),
                    style = strokeStyle
                )

                // Bright sky-blue sparkle pearl above folder tab
                drawCircle(
                    color = accentSky.copy(alpha = mainAlpha),
                    radius = (w * 0.058f).coerceAtLeast(1.4f),
                    center = Offset(w * 0.75f, h * 0.20f)
                )
            }

            UyghurNavIconType.SETTINGS -> {
                val cx = w * 0.50f
                val cy = h * 0.50f
                val outerR = w * 0.39f
                val midR = w * 0.27f
                val innerR = w * 0.13f

                val rosette = Path().apply {
                    val points = 16
                    for (i in 0 until points) {
                        val angleRad = Math.toRadians(i * (360.0 / points) - 90.0)
                        val r = if (i % 2 == 0) outerR else midR
                        val px = cx + (r * kotlin.math.cos(angleRad)).toFloat()
                        val py = cy + (r * kotlin.math.sin(angleRad)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(rosette, color = primaryColor.copy(alpha = fillAlpha))
                drawPath(rosette, color = mainStrokeColor, style = strokeStyle)

                drawCircle(
                    color = accentSky.copy(alpha = fillAlpha * 1.2f),
                    radius = innerR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = accentSky.copy(alpha = mainAlpha),
                    radius = innerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = thinStroke)
                )
                drawCircle(
                    color = accentGold.copy(alpha = mainAlpha),
                    radius = (w * 0.048f).coerceAtLeast(1.4f),
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

enum class IslamicBadgeStyle {
    RUB_EL_HIZB,   // 8-pointed Islamic geometric star medallion
    UYGHUR_ARCH    // Uyghur pointed-arch sanctuary frame with golden finial dot
}

/**
 * Lightweight, richly colored Islamic & Uyghur national geometric medallion wrapping any Material vector icon.
 * Used across Settings rows and Library 3-dot menus for cohesive cultural beauty with zero bitmap overhead.
 */
@Composable
fun IslamicMotifIconBadge(
    icon: ImageVector,
    accentColor: Color,
    secondaryColor: Color = IdKahGoldLight,
    size: Dp = 38.dp,
    style: IslamicBadgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
    isLightTheme: Boolean = LocalKarlukTokens.current.isLightTheme,
    modifier: Modifier = Modifier
) {
    val goldTone = if (isLightTheme) Color(0xFFB37400) else secondaryColor
    val bgAlphaTop = if (isLightTheme) 0.22f else 0.26f
    val bgAlphaBottom = if (isLightTheme) 0.12f else 0.14f
    val strokeAlpha = if (isLightTheme) 0.85f else 0.90f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val strokeW = (w * 0.048f).coerceIn(1.1f, 2.0f)

            when (style) {
                IslamicBadgeStyle.RUB_EL_HIZB -> {
                    // Two overlapping 45°-rotated squares forming the iconic 8-pointed Islamic Rub el Hizb star
                    val halfSq = w * 0.36f
                    val sq1 = Path().apply {
                        moveTo(cx - halfSq, cy - halfSq)
                        lineTo(cx + halfSq, cy - halfSq)
                        lineTo(cx + halfSq, cy + halfSq)
                        lineTo(cx - halfSq, cy + halfSq)
                        close()
                    }
                    val diagR = halfSq * 1.414f
                    val sq2 = Path().apply {
                        moveTo(cx, cy - diagR)
                        lineTo(cx + diagR, cy)
                        lineTo(cx, cy + diagR)
                        lineTo(cx - diagR, cy)
                        close()
                    }
                    val fillBrush = Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = bgAlphaTop),
                            goldTone.copy(alpha = bgAlphaBottom)
                        )
                    )
                    drawPath(sq1, brush = fillBrush)
                    drawPath(sq2, brush = fillBrush)
                    drawPath(sq2, color = goldTone.copy(alpha = strokeAlpha * 0.72f), style = Stroke(width = strokeW))
                    drawPath(sq1, color = accentColor.copy(alpha = strokeAlpha), style = Stroke(width = strokeW))

                    // Subtle golden cardinal pearl dots at outer star vertices
                    val dotR = (w * 0.036f).coerceAtLeast(1.1f)
                    drawCircle(color = goldTone, radius = dotR, center = Offset(cx, cy - diagR))
                    drawCircle(color = goldTone, radius = dotR, center = Offset(cx, cy + diagR))
                }

                IslamicBadgeStyle.UYGHUR_ARCH -> {
                    // Uyghur pointed-arch sanctuary niche with jewel gradient & golden crown dot
                    val arch = Path().apply {
                        moveTo(w * 0.14f, h * 0.88f)
                        lineTo(w * 0.14f, h * 0.44f)
                        quadraticTo(w * 0.16f, h * 0.22f, cx, h * 0.12f)
                        quadraticTo(w * 0.84f, h * 0.22f, w * 0.86f, h * 0.44f)
                        lineTo(w * 0.86f, h * 0.88f)
                        close()
                    }
                    drawPath(
                        arch,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = bgAlphaTop),
                                goldTone.copy(alpha = bgAlphaBottom)
                            )
                        )
                    )
                    drawPath(
                        arch,
                        brush = Brush.verticalGradient(
                            colors = listOf(goldTone.copy(alpha = strokeAlpha), accentColor.copy(alpha = strokeAlpha))
                        ),
                        style = Stroke(width = strokeW)
                    )
                    drawCircle(
                        color = goldTone,
                        radius = (w * 0.048f).coerceAtLeast(1.3f),
                        center = Offset(cx, h * 0.07f)
                    )
                }
            }
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

