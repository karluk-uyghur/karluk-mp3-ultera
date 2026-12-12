package com.example.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val UyghurSkyBlue = Color(0xFF38B6FF)
val IdKahGoldLight = Color(0xFFFFD54F)
val IdKahGoldWarm = Color(0xFFF6B93B)

/**
 * Subtle Uyghur Atlas & Islamic girih geometric horizontal divider with a central diamond motif.
 */
@Composable
fun UyghurArchDivider(
    accentColor: Color = LocalKarlukTokens.current.accentPrimary,
    secondaryColor: Color = IdKahGoldWarm,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cy = h / 2f
                val stroke = 1.2.dp.toPx()
                val leftBrush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.55f), secondaryColor.copy(alpha = 0.75f))
                )
                val rightBrush = Brush.horizontalGradient(
                    colors = listOf(secondaryColor.copy(alpha = 0.75f), accentColor.copy(alpha = 0.55f), Color.Transparent)
                )
                val r = 4.6.dp.toPx()
                val inner = 2.1.dp.toPx()
                val sideR = 1.6.dp.toPx()
                val diamond = Path().apply {
                    moveTo(w * 0.5f, cy - r)
                    lineTo(w * 0.5f + r, cy)
                    lineTo(w * 0.5f, cy + r)
                    lineTo(w * 0.5f - r, cy)
                    close()
                }
                val diamondStroke = Stroke(width = stroke)
                val sideColor = accentColor.copy(alpha = 0.65f)

                onDrawBehind {
                    drawLine(
                        brush = leftBrush,
                        start = Offset(w * 0.06f, cy),
                        end = Offset(w * 0.44f, cy),
                        strokeWidth = stroke
                    )
                    drawLine(
                        brush = rightBrush,
                        start = Offset(w * 0.56f, cy),
                        end = Offset(w * 0.94f, cy),
                        strokeWidth = stroke
                    )
                    drawPath(diamond, color = secondaryColor, style = diamondStroke)
                    drawCircle(color = accentColor, radius = inner, center = Offset(w * 0.5f, cy))
                    drawCircle(color = sideColor, radius = sideR, center = Offset(w * 0.34f, cy))
                    drawCircle(color = sideColor, radius = sideR, center = Offset(w * 0.66f, cy))
                }
            }
    )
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
    RUB_EL_HIZB,   // Luminous circular jewel medallion with refined golden halo & cardinal accents
    UYGHUR_ARCH    // Soft rounded-squircle jewel medallion with luminous rim & crown pearl
}

/**
 * Airy, modern jewel-colored medallion wrapping any Material vector icon across Settings
 * and 3-dot menus. Uses drawWithCache for zero per-frame allocations and clean breathing room.
 */
@Composable
fun IslamicMotifIconBadge(
    icon: ImageVector,
    accentColor: Color,
    secondaryColor: Color = IdKahGoldLight,
    size: Dp = 40.dp,
    style: IslamicBadgeStyle = IslamicBadgeStyle.RUB_EL_HIZB,
    isLightTheme: Boolean = LocalKarlukTokens.current.isLightTheme,
    modifier: Modifier = Modifier
) {
    val goldTone = if (isLightTheme) Color(0xFFC48200) else secondaryColor
    val fillAlphaCore = if (isLightTheme) 0.22f else 0.28f
    val fillAlphaEdge = if (isLightTheme) 0.08f else 0.12f
    val ringAlpha = if (isLightTheme) 0.72f else 0.80f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val strokeW = (w * 0.036f).coerceIn(1.0f, 1.6f)
                    val rimBrush = Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = ringAlpha),
                            goldTone.copy(alpha = ringAlpha * 0.82f),
                            accentColor.copy(alpha = ringAlpha * 0.65f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )

                    when (style) {
                        IslamicBadgeStyle.RUB_EL_HIZB -> {
                            val outerR = (minOf(w, h) * 0.455f).coerceAtLeast(1f)
                            val innerR = (outerR * 0.80f).coerceAtLeast(1f)
                            val radialFill = Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = fillAlphaCore),
                                    goldTone.copy(alpha = fillAlphaEdge),
                                    accentColor.copy(alpha = fillAlphaEdge * 0.75f)
                                ),
                                center = Offset(cx, cy),
                                radius = outerR
                            )
                            val innerRingColor = Color.White.copy(alpha = if (isLightTheme) 0.42f else 0.16f)
                            val dotR = (w * 0.030f).coerceIn(1.0f, 1.5f)
                            val outerStroke = Stroke(width = strokeW)
                            val innerStroke = Stroke(width = (strokeW * 0.65f).coerceAtLeast(0.75f))

                            onDrawBehind {
                                drawCircle(brush = radialFill, radius = outerR, center = Offset(cx, cy))
                                drawCircle(color = innerRingColor, radius = innerR, center = Offset(cx, cy), style = innerStroke)
                                drawCircle(brush = rimBrush, radius = outerR, center = Offset(cx, cy), style = outerStroke)
                                // Delicate golden crown & base pearl dots
                                drawCircle(color = goldTone.copy(alpha = 0.90f), radius = dotR, center = Offset(cx, cy - outerR))
                                drawCircle(color = goldTone.copy(alpha = 0.65f), radius = dotR * 0.85f, center = Offset(cx, cy + outerR))
                            }
                        }

                        IslamicBadgeStyle.UYGHUR_ARCH -> {
                            val pad = w * 0.075f
                            val rectSize = Size((w - pad * 2f).coerceAtLeast(1f), (h - pad * 2f).coerceAtLeast(1f))
                            val corner = CornerRadius(rectSize.minDimension * 0.36f, rectSize.minDimension * 0.36f)
                            val innerPad = pad + w * 0.065f
                            val innerSize = Size((w - innerPad * 2f).coerceAtLeast(1f), (h - innerPad * 2f).coerceAtLeast(1f))
                            val innerCorner = CornerRadius(innerSize.minDimension * 0.34f, innerSize.minDimension * 0.34f)
                            val pillFill = Brush.linearGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = fillAlphaCore),
                                    goldTone.copy(alpha = fillAlphaEdge)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(w, h)
                            )
                            val innerBevel = Color.White.copy(alpha = if (isLightTheme) 0.38f else 0.14f)
                            val outerStroke = Stroke(width = strokeW)
                            val innerStroke = Stroke(width = (strokeW * 0.65f).coerceAtLeast(0.75f))
                            val crownDotR = (w * 0.032f).coerceIn(1.0f, 1.55f)

                            onDrawBehind {
                                drawRoundRect(
                                    brush = pillFill,
                                    topLeft = Offset(pad, pad),
                                    size = rectSize,
                                    cornerRadius = corner
                                )
                                drawRoundRect(
                                    color = innerBevel,
                                    topLeft = Offset(innerPad, innerPad),
                                    size = innerSize,
                                    cornerRadius = innerCorner,
                                    style = innerStroke
                                )
                                drawRoundRect(
                                    brush = rimBrush,
                                    topLeft = Offset(pad, pad),
                                    size = rectSize,
                                    cornerRadius = corner,
                                    style = outerStroke
                                )
                                drawCircle(
                                    color = goldTone.copy(alpha = 0.92f),
                                    radius = crownDotR,
                                    center = Offset(cx, pad)
                                )
                            }
                        }
                    }
                }
        )

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

