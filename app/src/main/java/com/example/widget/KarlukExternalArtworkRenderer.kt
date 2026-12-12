package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import com.example.R
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Native Android Canvas renderer that mirrors Karluk MP3 Pro's signature visual mascots
 * for external OS surfaces (Home Screen Widget and System Notification Media Card):
 * - Eurasian Sparrow (قۇشقاچ) perched/soaring over the 16-band spectrum analyzer
 * - Bay Stallion & Warrior Horseman (چەۋەنداز) riding along the progress road
 */
object KarlukExternalArtworkRenderer {

    private class MascotScratch {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val horizonPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val reflectPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        val rect = RectF()
        val levels = FloatArray(16)
    }

    private val scratchLocal = object : ThreadLocal<MascotScratch>() {
        override fun initialValue(): MascotScratch = MascotScratch()
    }

    private val restingSpectrum = floatArrayOf(
        0.16f, 0.24f, 0.34f, 0.45f, 0.56f, 0.68f, 0.78f, 0.88f,
        0.86f, 0.76f, 0.64f, 0.52f, 0.42f, 0.32f, 0.22f, 0.16f
    )

    private val domeWeights = FloatArray(16) { i ->
        val half = 7.5f
        val d = abs(i - half) / half
        0.52f + 0.48f * cos(d * PI.toFloat() * 0.44f)
    }

    private fun withAlpha(argb: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
        return (argb and 0x00FFFFFF) or (a shl 24)
    }

    /**
     * Renders the unified Mascot Stage bitmap for the external Home Screen Widget:
     * Top section: 16-bar gradient spectrum + Eurasian Sparrow (قۇشقاچ)
     * Bottom section: Glowing steppe trail + Warrior Horseman (چەۋەنداز)
     */
    fun renderMascotStageBitmap(
        widthPx: Int = 680,
        heightPx: Int = 196,
        progressFraction: Float,
        isPlaying: Boolean,
        spectrumLevels: FloatArray? = null,
        accentArgb: Int = 0xFF00D4FF.toInt(),
        isDark: Boolean = true,
        animPhase: Float = 0f
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(64)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val u = w / 340f // base density unit (~340dp logical widget width -> 2px per u at 680w)

        val cyan = accentArgb
        val emerald = 0xFF26E6B8.toInt()
        val gold = 0xFFFFD45A.toInt()

        drawSpectrumWithSparrow(
            canvas = canvas,
            left = 6f * u,
            top = 2f * u,
            width = w - 12f * u,
            height = h * 0.48f,
            u = u,
            isPlaying = isPlaying,
            spectrumLevels = spectrumLevels,
            cyan = cyan,
            emerald = emerald,
            gold = gold,
            isDark = isDark,
            animPhase = animPhase
        )

        drawHorsemanProgressTrack(
            canvas = canvas,
            left = 4f * u,
            top = h * 0.44f,
            width = w - 8f * u,
            height = h * 0.54f,
            u = u,
            progressFraction = progressFraction.coerceIn(0f, 1f),
            isPlaying = isPlaying,
            cyan = cyan,
            emerald = emerald,
            gold = gold,
            isDark = isDark,
            animPhase = animPhase
        )

        return bmp
    }

    private fun drawSpectrumWithSparrow(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        u: Float,
        isPlaying: Boolean,
        spectrumLevels: FloatArray?,
        cyan: Int,
        emerald: Int,
        gold: Int,
        isDark: Boolean,
        animPhase: Float
    ) {
        val barCount = 16
        val baselineY = top + height * 0.82f
        val topPadding = (11f * u).coerceAtMost(height * 0.32f)
        val maxUpperH = (baselineY - topPadding - top).coerceAtLeast(6f)
        val maxReflectH = ((top + height) - baselineY - 1.5f * u).coerceAtLeast(2f)

        val slotW = (width / barCount).coerceAtMost(13f * u)
        val totalSpanW = slotW * barCount
        val startX = left + (width - totalSpanW) * 0.5f
        val barW = (slotW * 0.50f).coerceIn(2.2f * u, 5.2f * u)
        val barOffset = (slotW - barW) * 0.5f
        val minBarH = (barW * 0.72f).coerceAtMost(maxUpperH * 0.16f)

        val scratch = scratchLocal.get()!!
        val hasLiveEnergy = spectrumLevels != null && spectrumLevels.any { it > 0.03f }
        val levels = scratch.levels
        var tallestIdx = 7
        var tallestLevel = -1f
        for (i in 0 until barCount) {
            val lv = if (isPlaying) {
                if (hasLiveEnergy && spectrumLevels != null) {
                    val srcIdx = (i * (spectrumLevels.size - 1) / (barCount - 1)).coerceIn(0, spectrumLevels.lastIndex)
                    val raw = spectrumLevels[srcIdx].coerceIn(0f, 1f)
                    val shaped = sqrt(raw) * 0.42f + raw * 0.58f
                    val animatedWave = 0.08f * abs(sin(animPhase * 1.4f + i * 0.55f))
                    ((shaped * domeWeights[i] + animatedWave).coerceIn(0.14f, 1f))
                } else {
                    val pulse = 0.56f + 0.44f * abs(sin(animPhase * 1.35f + i * 0.58f))
                    val ripple = 0.10f * abs(cos(animPhase * 0.92f - i * 0.42f))
                    (restingSpectrum[i] * pulse + ripple).coerceIn(0.16f, 1f)
                }
            } else {
                restingSpectrum[i]
            }
            levels[i] = lv
            if (lv > tallestLevel) {
                tallestLevel = lv
                tallestIdx = i
            }
        }

        val activeAlpha = if (isPlaying) 1f else if (isDark) 0.58f else 0.66f
        val horizonPaint = scratch.horizonPaint.apply {
            strokeWidth = 1.0f * u
            shader = LinearGradient(
                startX, baselineY, startX + totalSpanW, baselineY,
                intArrayOf(
                    Color.TRANSPARENT,
                    withAlpha(cyan, if (isPlaying) 0.36f else 0.22f),
                    withAlpha(gold, if (isPlaying) 0.48f else 0.28f),
                    withAlpha(cyan, if (isPlaying) 0.36f else 0.22f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.15f, 0.5f, 0.85f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(startX, baselineY, startX + totalSpanW, baselineY, horizonPaint)

        val barPaint = scratch.barPaint.apply {
            shader = LinearGradient(
                0f, baselineY - maxUpperH, 0f, baselineY,
                intArrayOf(
                    withAlpha(gold, 0.98f * activeAlpha),
                    withAlpha(emerald, 0.95f * activeAlpha),
                    withAlpha(cyan, 0.92f * activeAlpha),
                    withAlpha(cyan, 0.66f * activeAlpha)
                ),
                floatArrayOf(0f, 0.38f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val reflectPaint = scratch.reflectPaint.apply {
            shader = LinearGradient(
                0f, baselineY + 1f * u, 0f, baselineY + maxReflectH,
                intArrayOf(
                    withAlpha(cyan, if (isPlaying) (if (isDark) 0.26f else 0.20f) else 0.12f),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val capPaint = scratch.capPaint
        val rect = scratch.rect
        val barCorner = barW * 0.5f

        for (i in 0 until barCount) {
            val lv = levels[i]
            val x = startX + i * slotW + barOffset
            val barH = (lv * maxUpperH).coerceAtLeast(minBarH)
            val topY = baselineY - barH

            rect.set(x, topY, x + barW, baselineY)
            canvas.drawRoundRect(rect, barCorner, barCorner, barPaint)

            val refH = (barH * 0.26f).coerceAtMost(maxReflectH - 1.5f * u)
            if (refH > 1.2f) {
                rect.set(x, baselineY + 1.5f * u, x + barW, baselineY + 1.5f * u + refH)
                canvas.drawRect(rect, reflectPaint)
            }

            if (isPlaying) {
                val capH = 2.0f * u
                val capTop = (topY - 2.4f * u - capH).coerceAtLeast(top + 2f * u)
                capPaint.color = withAlpha(
                    when {
                        lv > 0.62f -> gold
                        lv > 0.34f -> emerald
                        else -> cyan
                    },
                    0.92f
                )
                rect.set(x, capTop, x + barW, capTop + capH)
                canvas.drawRoundRect(rect, capH * 0.5f, capH * 0.5f, capPaint)
            }
        }

        // --- Realistic Eurasian Sparrow (قۇشقاچ) ---
        val birdScale = (height / 52f).coerceIn(0.65f, 1.35f) * 1.0f
        val perch = if (isPlaying) 0f else 1f
        val flight = 1f - perch
        val dir = if (isPlaying) {
            if (cos(animPhase * 0.68f) >= 0f) 1f else -1f
        } else {
            1f
        }
        val xNorm = if (isPlaying) (0.50f + 0.34f * sin(animPhase * 0.68f)) else ((tallestIdx + 0.5f) / barCount.toFloat())
        val birdX = startX + xNorm * totalSpanW

        val underBarIdx = (xNorm * (barCount - 1)).toInt().coerceIn(0, barCount - 1)
        val barTopAtBirdY = baselineY - (levels[if (isPlaying) underBarIdx else tallestIdx] * maxUpperH).coerceAtLeast(minBarH)
        val wingPhase = if (isPlaying) animPhase * 3.8f else 0f
        val flap = sin(wingPhase) * flight
        val bobY = -flap * 2.0f * birdScale * flight

        val perchedCenterY = barTopAtBirdY - 5.6f * birdScale
        val flyingCenterY = (barTopAtBirdY - 9.2f * birdScale + bobY).coerceIn(top + 7f * birdScale, baselineY - 6f * birdScale)
        val birdY = flyingCenterY * flight + perchedCenterY * perch

        drawSparrowVector(
            canvas = canvas,
            birdX = birdX,
            birdY = birdY,
            barTopAtBirdY = barTopAtBirdY,
            birdScale = birdScale,
            dir = dir,
            perch = perch,
            flight = flight,
            flap = flap,
            wingPhase = wingPhase,
            gold = gold
        )
    }

    private fun drawSparrowVector(
        canvas: Canvas,
        birdX: Float,
        birdY: Float,
        barTopAtBirdY: Float,
        birdScale: Float,
        dir: Float,
        perch: Float,
        flight: Float,
        flap: Float,
        wingPhase: Float,
        gold: Int
    ) {
        val crownChestnut = 0xFF9E5128.toInt()
        val backBrown = 0xFFB57644.toInt()
        val wingCovertBrown = 0xFF8C5229.toInt()
        val primaryFeatherDark = 0xFF3E2212.toInt()
        val wingBarCream = 0xFFFFF3DA.toInt()
        val cheekCream = 0xFFFCEFD6.toInt()
        val bellyWarm = 0xFFF3E2C5.toInt()
        val earSpotDark = 0xFF2B170C.toInt()
        val tailBrown = 0xFF6B3C1E.toInt()
        val beakUpper = 0xFF3C291B.toInt()
        val beakLower = 0xFFD9A35B.toInt()
        val legColor = 0xFFD99A60.toInt()
        val eyeDark = 0xFF100B08.toInt()

        val scratch = scratchLocal.get()!!
        val fillPaint = scratch.fillPaint.apply { shader = null }
        val strokePaint = scratch.strokePaint.apply { shader = null }
        val path = scratch.path

        // Golden wind motes when flying
        if (flight > 0.35f) {
            for (t in 1..2) {
                val trailX = birdX - dir * (11.5f + t * 5.2f) * birdScale
                val trailY = birdY + (t * 0.9f + sin(wingPhase - t * 0.7f) * 1.1f) * birdScale
                fillPaint.color = withAlpha(gold, (0.36f - t * 0.11f).coerceAtLeast(0.06f) * flight)
                canvas.drawCircle(trailX, trailY, (1.6f - t * 0.35f) * birdScale, fillPaint)
            }
        }

        // Far flapping wing
        if (flight > 0.10f) {
            val farFlap = sin(wingPhase + 0.45f) * flight
            val farTipY = birdY - farFlap * 11.2f * birdScale - 2.6f * birdScale * flight
            val farMidY = birdY - farFlap * 6.5f * birdScale - 1.8f * birdScale * flight
            path.reset()
            path.moveTo(birdX - dir * 0.6f * birdScale, birdY - 1.4f * birdScale)
            path.quadTo(birdX - dir * 5.5f * birdScale, farMidY, birdX - dir * 11.4f * birdScale, farTipY)
            path.quadTo(birdX - dir * 4.8f * birdScale, birdY - farFlap * 2.6f * birdScale, birdX + dir * 2.0f * birdScale, birdY - 0.5f * birdScale)
            path.close()
            fillPaint.color = withAlpha(primaryFeatherDark, 0.92f)
            canvas.drawPath(path, fillPaint)
        }

        // Perched legs & claws
        if (perch > 0.18f) {
            val footY = barTopAtBirdY + 0.3f * birdScale
            strokePaint.color = withAlpha(legColor, 0.85f)
            strokePaint.strokeWidth = 0.95f * birdScale
            canvas.drawLine(birdX - dir * 1.1f * birdScale, birdY + 2.6f * birdScale, birdX - dir * 1.7f * birdScale, birdY + 4.1f * birdScale, strokePaint)
            canvas.drawLine(birdX - dir * 1.7f * birdScale, birdY + 4.1f * birdScale, birdX - dir * 0.6f * birdScale, footY, strokePaint)
            strokePaint.color = legColor
            canvas.drawLine(birdX + dir * 0.8f * birdScale, birdY + 2.7f * birdScale, birdX + dir * 0.2f * birdScale, birdY + 4.2f * birdScale, strokePaint)
            canvas.drawLine(birdX + dir * 0.2f * birdScale, birdY + 4.2f * birdScale, birdX + dir * 1.3f * birdScale, footY, strokePaint)
            canvas.drawLine(birdX + dir * 1.3f * birdScale - dir * 1.4f * birdScale, footY, birdX + dir * 1.3f * birdScale + dir * 1.9f * birdScale, footY, strokePaint)
        }

        // Forked tail
        val tailDrop = perch * 3.8f * birdScale
        val tailStartX = birdX - dir * (4.4f - perch * 0.4f) * birdScale
        val tailStartY = birdY + (0.6f + perch * 1.2f) * birdScale
        path.reset()
        path.moveTo(tailStartX, tailStartY - 0.8f * birdScale)
        path.lineTo(birdX - dir * (11.2f - perch * 1.4f) * birdScale, tailStartY - 1.6f * birdScale + tailDrop)
        path.lineTo(birdX - dir * (9.2f - perch * 1.0f) * birdScale, tailStartY + 0.5f * birdScale + tailDrop)
        path.lineTo(birdX - dir * (10.6f - perch * 1.2f) * birdScale, tailStartY + 2.1f * birdScale + tailDrop)
        path.lineTo(tailStartX + dir * 0.6f * birdScale, tailStartY + 1.5f * birdScale)
        path.close()
        fillPaint.color = tailBrown
        canvas.drawPath(path, fillPaint)

        // Torso
        val headRise = perch * 2.2f * birdScale
        val headX = birdX + dir * (4.4f - perch * 1.1f) * birdScale
        val headY = birdY - (1.8f * birdScale + headRise)

        path.reset()
        path.moveTo(headX + dir * 1.6f * birdScale, headY + 1.2f * birdScale)
        path.quadTo(birdX + dir * 0.6f * birdScale, birdY - (3.8f + perch * 0.6f) * birdScale, tailStartX, tailStartY + 0.2f * birdScale)
        path.quadTo(birdX - dir * 0.6f * birdScale, birdY + (4.2f + perch * 0.5f) * birdScale, birdX + dir * (4.6f - perch * 0.6f) * birdScale, birdY + (2.0f - perch * 0.6f) * birdScale)
        path.quadTo(headX + dir * 2.4f * birdScale, headY + 2.8f * birdScale, headX + dir * 1.6f * birdScale, headY + 1.2f * birdScale)
        path.close()
        fillPaint.color = backBrown
        canvas.drawPath(path, fillPaint)

        // Cream belly
        path.reset()
        path.moveTo(headX + dir * 1.4f * birdScale, headY + 2.0f * birdScale)
        path.quadTo(birdX + dir * (4.4f - perch * 0.5f) * birdScale, birdY + (2.6f - perch * 0.4f) * birdScale, birdX - dir * 1.8f * birdScale, birdY + (3.4f + perch * 0.3f) * birdScale)
        path.quadTo(birdX + dir * 0.8f * birdScale, birdY + 0.6f * birdScale, headX + dir * 1.4f * birdScale, headY + 2.0f * birdScale)
        path.close()
        fillPaint.color = bellyWarm
        canvas.drawPath(path, fillPaint)

        // Cheek + chestnut crown + ear spot
        fillPaint.color = cheekCream
        canvas.drawCircle(headX, headY, 2.75f * birdScale, fillPaint)

        path.reset()
        path.moveTo(headX + dir * 2.5f * birdScale, headY - 0.6f * birdScale)
        path.quadTo(headX + dir * 0.2f * birdScale, headY - 3.6f * birdScale, headX - dir * 2.8f * birdScale, headY + 0.2f * birdScale)
        path.quadTo(headX - dir * 0.2f * birdScale, headY - 0.8f * birdScale, headX + dir * 2.5f * birdScale, headY - 0.6f * birdScale)
        path.close()
        fillPaint.color = crownChestnut
        canvas.drawPath(path, fillPaint)

        fillPaint.color = withAlpha(earSpotDark, 0.86f)
        canvas.drawCircle(headX - dir * 0.5f * birdScale, headY + 0.75f * birdScale, 0.72f * birdScale, fillPaint)
        fillPaint.color = withAlpha(earSpotDark, 0.72f)
        canvas.drawCircle(headX + dir * 1.55f * birdScale, headY + 1.65f * birdScale, 0.82f * birdScale, fillPaint)

        // Beak
        path.reset()
        path.moveTo(headX + dir * 2.3f * birdScale, headY - 0.9f * birdScale)
        path.lineTo(headX + dir * 5.2f * birdScale, headY + 0.1f * birdScale)
        path.lineTo(headX + dir * 2.2f * birdScale, headY + 0.35f * birdScale)
        path.close()
        fillPaint.color = beakUpper
        canvas.drawPath(path, fillPaint)

        path.reset()
        path.moveTo(headX + dir * 2.2f * birdScale, headY + 0.25f * birdScale)
        path.lineTo(headX + dir * 4.8f * birdScale, headY + 0.2f * birdScale)
        path.lineTo(headX + dir * 2.1f * birdScale, headY + 1.15f * birdScale)
        path.close()
        fillPaint.color = beakLower
        canvas.drawPath(path, fillPaint)

        // Eye + catchlight
        val eyeX = headX + dir * 1.05f * birdScale
        val eyeY = headY - 0.55f * birdScale
        fillPaint.color = eyeDark
        canvas.drawCircle(eyeX, eyeY, 0.88f * birdScale, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(eyeX + dir * 0.25f * birdScale, eyeY - 0.28f * birdScale, 0.30f * birdScale, fillPaint)

        // Near wing (folded when perched, flapping when flying)
        path.reset()
        if (perch > 0.78f) {
            path.moveTo(birdX + dir * 1.2f * birdScale, birdY - 1.2f * birdScale)
            path.quadTo(birdX - dir * 1.8f * birdScale, birdY - 2.2f * birdScale, birdX - dir * 5.4f * birdScale, birdY + 1.9f * birdScale)
            path.quadTo(birdX - dir * 2.0f * birdScale, birdY + 2.8f * birdScale, birdX + dir * 1.2f * birdScale, birdY + 0.8f * birdScale)
            path.close()
            fillPaint.color = wingCovertBrown
            canvas.drawPath(path, fillPaint)
            strokePaint.color = withAlpha(primaryFeatherDark, 0.75f)
            strokePaint.strokeWidth = 0.75f * birdScale
            canvas.drawPath(path, strokePaint)
            strokePaint.color = wingBarCream
            strokePaint.strokeWidth = 0.95f * birdScale
            canvas.drawLine(birdX + dir * 0.4f * birdScale, birdY - 0.6f * birdScale, birdX - dir * 2.8f * birdScale, birdY + 0.8f * birdScale, strokePaint)
        } else {
            val nearTipX = birdX - dir * (10.8f * flight + 5.4f * perch) * birdScale
            val nearTipY = birdY - flap * 12.6f * birdScale + perch * 1.9f * birdScale - 0.8f * flight * birdScale
            val nearElbowX = birdX - dir * (3.2f * flight + 1.8f * perch) * birdScale
            val nearElbowY = birdY - flap * 7.8f * birdScale - (1.8f * flight + 2.2f * perch) * birdScale
            path.moveTo(birdX + dir * 1.6f * birdScale, birdY - 0.3f * birdScale)
            path.quadTo(nearElbowX, nearElbowY, nearTipX, nearTipY)
            path.quadTo(birdX - dir * 5.6f * birdScale, birdY - flap * 2.8f * birdScale + 1.9f * birdScale, birdX - dir * 2.2f * birdScale, birdY + 1.6f * birdScale)
            path.close()
            fillPaint.color = wingCovertBrown
            canvas.drawPath(path, fillPaint)
            strokePaint.color = withAlpha(primaryFeatherDark, 0.85f)
            strokePaint.strokeWidth = 0.75f * birdScale
            canvas.drawPath(path, strokePaint)
            strokePaint.color = withAlpha(wingBarCream, 0.92f)
            strokePaint.strokeWidth = 0.95f * birdScale
            canvas.drawLine(birdX + dir * 0.2f * birdScale, birdY - flap * 2.5f * birdScale, birdX - dir * 5.8f * birdScale, birdY - flap * 6.2f * birdScale, strokePaint)
        }
    }

    private fun drawHorsemanProgressTrack(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        u: Float,
        progressFraction: Float,
        isPlaying: Boolean,
        cyan: Int,
        emerald: Int,
        gold: Int,
        isDark: Boolean,
        animPhase: Float
    ) {
        val inset = (22f * u).coerceAtMost(width * 0.13f)
        val trackStart = left + inset
        val trackEnd = (left + width - inset).coerceAtLeast(trackStart + 1f)
        val trackSpan = trackEnd - trackStart
        val roadY = top + height - 6.0f * u
        val trackHeight = 3.8f * u
        val trackRadius = trackHeight * 0.5f

        val trackInactiveColor = if (isDark) withAlpha(Color.WHITE, 0.18f) else withAlpha(0xFF102A63.toInt(), 0.18f)
        val dashColor = if (isDark) withAlpha(Color.WHITE, 0.24f) else withAlpha(0xFF102A63.toInt(), 0.20f)
        val hx = trackStart + trackSpan * progressFraction.coerceIn(0f, 1f)

        val scratch = scratchLocal.get()!!
        val fillPaint = scratch.fillPaint.apply { shader = null }
        val strokePaint = scratch.strokePaint.apply { shader = null }

        // Inactive track
        fillPaint.shader = null
        fillPaint.color = trackInactiveColor
        val rect = scratch.rect.apply { set(trackStart, roadY - trackHeight * 0.5f, trackEnd, roadY + trackHeight * 0.5f) }
        canvas.drawRoundRect(rect, trackRadius, trackRadius, fillPaint)

        // Steppe trail dashes ahead
        val dashStep = 11f * u
        var dashX = hx + 18f * u
        strokePaint.color = dashColor
        strokePaint.strokeWidth = 1.15f * u
        while (dashX < trackEnd - 4f * u) {
            canvas.drawLine(dashX, roadY, min(dashX + 4f * u, trackEnd), roadY, strokePaint)
            dashX += dashStep
        }

        // Active glowing progress trail behind the stallion
        val activeW = (hx - trackStart).coerceAtLeast(0f)
        if (activeW > 0.5f) {
            fillPaint.shader = LinearGradient(
                trackStart, roadY, trackEnd, roadY,
                intArrayOf(cyan, emerald, gold),
                null,
                Shader.TileMode.CLAMP
            )
            rect.set(trackStart, roadY - trackHeight * 0.5f, hx, roadY + trackHeight * 0.5f)
            canvas.drawRoundRect(rect, trackRadius, trackRadius, fillPaint)
            fillPaint.shader = null
        }

        val scale = (height / 52f).coerceIn(0.66f, 1.38f) * 1.0f
        drawHorsemanCharacter(
            canvas = canvas,
            hx = hx,
            groundY = roadY - trackHeight * 0.5f,
            u = scale,
            isPlaying = isPlaying,
            phase = animPhase,
            emerald = emerald,
            gold = gold,
            isDark = isDark
        )
    }

    private fun drawHorsemanCharacter(
        canvas: Canvas,
        hx: Float,
        groundY: Float,
        u: Float,
        isPlaying: Boolean,
        phase: Float,
        emerald: Int,
        gold: Int,
        isDark: Boolean
    ) {
        val horseCoat = if (isDark) 0xFFD6893E.toInt() else 0xFF8B4B1F.toInt()
        val horseDeep = if (isDark) 0xFF8C4C1A.toInt() else 0xFF562B0E.toInt()
        val horseBellyShade = if (isDark) 0xFFA95F24.toInt() else 0xFF6B3714.toInt()
        val horseSheen = if (isDark) 0xFFF7C97E.toInt() else 0xFFB5723D.toInt()
        val maneTailColor = 0xFF21120B.toInt()
        val hoofColor = 0xFF170D08.toInt()
        val saddleBlanketColor = if (isDark) 0xFF0FA3B1.toInt() else 0xFF0A7D8C.toInt()
        val saddleLeather = 0xFF4A2512.toInt()
        val robeColor = if (isDark) 0xFFEDF5FF.toInt() else 0xFF162C5B.toInt()
        val robeShade = if (isDark) 0xFFC2D5EE.toInt() else 0xFF0D1D40.toInt()
        val sashGold = if (isDark) gold else 0xFFC87D00.toInt()
        val capeColor = if (isDark) 0xFF18B8CF.toInt() else 0xFF0C7FA8.toInt()
        val skinTone = if (isDark) 0xFFEFC49C.toInt() else 0xFFD9A377.toInt()
        val beardColor = 0xFF29170D.toInt()
        val hatFurColor = 0xFF3A2112.toInt()
        val hatCrownColor = if (isDark) gold else 0xFFC47A00.toInt()
        val bootColor = 0xFF2E180D.toInt()
        val swordSpineColor = if (isDark) 0xFFB4C8E4.toInt() else 0xFF364F7F.toInt()
        val swordBladeColor = if (isDark) 0xFFF6FAFF.toInt() else 0xFF6786BD.toInt()
        val swordEdgeHighlight = if (isDark) Color.WHITE else 0xFFEEF6FF.toInt()
        val swordFullerColor = if (isDark) 0xFF476391.toInt() else 0xFF1B2E54.toInt()
        val swordGleamColor = if (isDark) 0xFF7CEEFF.toInt() else 0xFFFFCF4D.toInt()
        val hiltColor = if (isDark) 0xFFFFCF48.toInt() else 0xFFC98200.toInt()
        val hiltDeepGold = if (isDark) 0xFFB87914.toInt() else 0xFF8C5600.toInt()
        val gripLeatherColor = 0xFF472515.toInt()
        val guardJewelColor = if (isDark) emerald else 0xFF009988.toInt()
        val reinColor = if (isDark) withAlpha(gold, 0.85f) else 0xFF4B371C.toInt()

        val scratch = scratchLocal.get()!!
        val fillPaint = scratch.fillPaint.apply { shader = null }
        val strokePaint = scratch.strokePaint.apply { shader = null }
        val path = scratch.path

        val sinP = if (isPlaying) sin(phase) else 0f
        val cosP = if (isPlaying) cos(phase) else 0f
        val bodyBob = if (isPlaying) -sinP * 2.1f * u else 0f
        val hy = groundY - 13.8f * u + bodyBob
        val raise = if (isPlaying) 1f else 0f

        // Ground shadow
        fillPaint.color = withAlpha(Color.BLACK, if (isDark) 0.28f else 0.14f)
        scratch.rect.set(hx - 13.5f * u, groundY - 1.2f * u, hx + 13.0f * u, groundY + 1.2f * u)
        canvas.drawOval(scratch.rect, fillPaint)

        // Dust puffs when galloping
        if (isPlaying) {
            for (d in 1..3) {
                val dustX = hx - (13.0f + d * 4.8f) * u
                val dustY = groundY - (1.2f + d * 0.9f + abs(sin(phase - d * 0.9f)) * 2.2f) * u
                fillPaint.color = withAlpha(gold, (0.44f - d * 0.11f).coerceAtLeast(0.07f))
                canvas.drawCircle(dustX, dustY, (2.1f - d * 0.42f) * u, fillPaint)
            }
        }

        fun drawHorseLeg(
            hipX: Float,
            hipY: Float,
            swingPhase: Float,
            isFront: Boolean,
            isFar: Boolean,
            upperColor: Int,
            lowerColor: Int,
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
                kneeX = hipX + (if (isFront) 1.6f + swing * 5.6f else -2.6f + swing * 5.2f) * u
                kneeY = hipY + (6.2f - lift * 2.5f) * u
                fetlockX = kneeX + (if (isFront) swing * 4.8f + 0.4f else swing * 4.2f - 0.6f) * u
                fetlockY = (groundY - 1.4f * u - lift * 3.4f * u).coerceAtMost(groundY - 1.2f * u)
                hoofX = fetlockX + (if (isFront) 0.9f else 0.7f) * u
                hoofY = (fetlockY + 1.3f * u).coerceAtMost(groundY)
            } else {
                val stanceOffset = when {
                    isFront && !isFar -> 1.1f
                    isFront && isFar -> -0.6f
                    !isFront && !isFar -> -1.4f
                    else -> 0.5f
                }
                kneeX = hipX + (if (isFront) stanceOffset * 0.5f + 0.3f else -1.8f + stanceOffset * 0.4f) * u
                kneeY = hipY + (if (isFront) 6.6f else 6.4f) * u
                fetlockX = hipX + stanceOffset * u
                fetlockY = groundY - 1.5f * u
                hoofX = fetlockX + 0.9f * u
                hoofY = groundY
            }

            strokePaint.color = upperColor
            strokePaint.strokeWidth = 2.65f * u * strokeScale
            canvas.drawLine(hipX, hipY, kneeX, kneeY, strokePaint)

            strokePaint.color = lowerColor
            strokePaint.strokeWidth = 1.65f * u * strokeScale
            canvas.drawLine(kneeX, kneeY, fetlockX, fetlockY, strokePaint)

            strokePaint.color = hoofColor
            strokePaint.strokeWidth = 1.85f * u * strokeScale
            canvas.drawLine(fetlockX, fetlockY, hoofX, hoofY, strokePaint)
        }

        val hindHipX = hx - 8.8f * u
        val hindHipY = hy + 0.4f * u
        val frontShoulderX = hx + 7.6f * u
        val frontShoulderY = hy + 0.2f * u

        // Far legs
        drawHorseLeg(hindHipX + 1.6f * u, hindHipY, phase + PI.toFloat() + 0.72f, isFront = false, isFar = true, horseDeep, maneTailColor, 0.88f)
        drawHorseLeg(frontShoulderX - 1.3f * u, frontShoulderY, phase + 0.72f, isFront = true, isFar = true, horseDeep, maneTailColor, 0.88f)

        // Tail
        path.reset()
        if (isPlaying) {
            val tailWave = sin(phase + 1.1f) * 2.5f * u
            path.moveTo(hx - 11.4f * u, hy - 2.6f * u)
            path.quadTo(hx - 16.8f * u, hy - 4.0f * u + tailWave * 0.5f, hx - 22.0f * u, hy + 1.4f * u + tailWave)
            path.quadTo(hx - 16.2f * u, hy + 1.2f * u + tailWave * 0.4f, hx - 11.2f * u, hy + 0.2f * u)
        } else {
            path.moveTo(hx - 11.4f * u, hy - 2.4f * u)
            path.quadTo(hx - 14.8f * u, hy + 0.2f * u, hx - 14.0f * u, hy + 8.6f * u)
            path.quadTo(hx - 11.8f * u, hy + 5.2f * u, hx - 11.0f * u, hy + 0.4f * u)
        }
        path.close()
        fillPaint.color = maneTailColor
        canvas.drawPath(path, fillPaint)

        // Horse body
        path.reset()
        path.moveTo(hx - 11.8f * u, hy - 1.2f * u)
        path.quadTo(hx - 9.4f * u, hy - 5.6f * u, hx - 3.6f * u, hy - 4.4f * u)
        path.quadTo(hx + 1.8f * u, hy - 3.5f * u, hx + 6.4f * u, hy - 5.0f * u)
        path.quadTo(hx + 11.8f * u, hy - 4.0f * u, hx + 10.8f * u, hy + 1.4f * u)
        path.quadTo(hx + 5.8f * u, hy + 4.0f * u, hx - 1.6f * u, hy + 3.2f * u)
        path.quadTo(hx - 8.6f * u, hy + 4.0f * u, hx - 11.8f * u, hy - 1.2f * u)
        path.close()
        fillPaint.color = horseCoat
        canvas.drawPath(path, fillPaint)

        // Belly shading
        path.reset()
        path.moveTo(hx - 10.6f * u, hy + 0.6f * u)
        path.quadTo(hx - 4.8f * u, hy + 3.6f * u, hx + 4.2f * u, hy + 3.2f * u)
        path.quadTo(hx + 9.4f * u, hy + 2.4f * u, hx + 10.4f * u, hy + 0.6f * u)
        path.quadTo(hx + 4.2f * u, hy + 1.8f * u, hx - 3.2f * u, hy + 1.4f * u)
        path.close()
        fillPaint.color = withAlpha(horseBellyShade, 0.70f)
        canvas.drawPath(path, fillPaint)

        strokePaint.color = withAlpha(horseSheen, 0.65f)
        strokePaint.strokeWidth = 1.25f * u
        canvas.drawLine(hx - 9.2f * u, hy - 3.8f * u, hx - 4.8f * u, hy - 3.6f * u, strokePaint)

        // Neck & head
        val headNod = if (isPlaying) cosP * 0.9f * u else 0f
        val headForward = if (isPlaying) 0.9f * u else 0f
        path.reset()
        path.moveTo(hx + 5.4f * u, hy - 4.4f * u)
        path.quadTo(hx + 9.0f * u, hy - 10.6f * u, hx + 12.6f * u + headForward, hy - 12.4f * u + headNod)
        path.lineTo(hx + 13.4f * u + headForward, hy - 15.0f * u + headNod)
        path.lineTo(hx + 14.5f * u + headForward, hy - 12.5f * u + headNod)
        path.lineTo(hx + 15.3f * u + headForward, hy - 14.3f * u + headNod)
        path.lineTo(hx + 15.6f * u + headForward, hy - 11.8f * u + headNod)
        path.lineTo(hx + 19.6f * u + headForward, hy - 8.2f * u + headNod)
        path.quadTo(hx + 19.8f * u + headForward, hy - 6.6f * u + headNod, hx + 18.2f * u + headForward, hy - 6.2f * u + headNod)
        path.lineTo(hx + 14.5f * u + headForward, hy - 7.1f * u + headNod)
        path.quadTo(hx + 12.8f * u, hy - 2.6f * u, hx + 10.2f * u, hy + 0.8f * u)
        path.close()
        fillPaint.color = horseCoat
        canvas.drawPath(path, fillPaint)

        strokePaint.color = withAlpha(horseSheen, 0.68f)
        strokePaint.strokeWidth = 1.1f * u
        canvas.drawLine(hx + 10.4f * u, hy - 1.2f * u, hx + 14.6f * u + headForward, hy - 8.6f * u + headNod, strokePaint)

        // Flowing mane
        val maneWave = if (isPlaying) sin(phase + 0.5f) * 1.1f * u else 0f
        path.reset()
        path.moveTo(hx + 12.5f * u + headForward, hy - 12.2f * u + headNod)
        path.quadTo(hx + 8.4f * u, hy - 11.4f * u + maneWave, hx + 4.8f * u, hy - 5.4f * u)
        path.lineTo(hx + 6.8f * u, hy - 4.0f * u)
        path.quadTo(hx + 9.8f * u, hy - 8.4f * u, hx + 12.8f * u + headForward, hy - 10.6f * u + headNod)
        path.close()
        fillPaint.color = maneTailColor
        canvas.drawPath(path, fillPaint)

        // Horse eye, nostril, bridle & bit
        val horseEyeX = hx + 15.6f * u + headForward
        val horseEyeY = hy - 9.8f * u + headNod
        fillPaint.color = 0xFF120A06.toInt()
        canvas.drawCircle(horseEyeX, horseEyeY, 0.82f * u, fillPaint)
        fillPaint.color = withAlpha(Color.WHITE, 0.85f)
        canvas.drawCircle(horseEyeX + 0.25f * u, horseEyeY - 0.25f * u, 0.28f * u, fillPaint)
        fillPaint.color = 0xFF2B160C.toInt()
        canvas.drawCircle(hx + 18.7f * u + headForward, hy - 7.7f * u + headNod, 0.45f * u, fillPaint)

        val bitRingX = hx + 17.6f * u + headForward
        val bitRingY = hy - 6.9f * u + headNod
        strokePaint.color = saddleLeather
        strokePaint.strokeWidth = 0.72f * u
        canvas.drawLine(hx + 14.2f * u + headForward, hy - 11.8f * u + headNod, bitRingX, bitRingY, strokePaint)
        fillPaint.color = hiltColor
        canvas.drawCircle(bitRingX, bitRingY, 0.65f * u, fillPaint)

        // Near foreground legs
        drawHorseLeg(hindHipX, hindHipY, phase + PI.toFloat(), isFront = false, isFar = false, horseCoat, horseDeep, 1.0f)
        drawHorseLeg(frontShoulderX, frontShoulderY, phase, isFront = true, isFar = false, horseCoat, horseDeep, 1.0f)

        // Embroidered saddle blanket (توقۇم) & leather saddle
        path.reset()
        path.moveTo(hx - 5.4f * u, hy - 4.4f * u)
        path.lineTo(hx + 3.2f * u, hy - 4.0f * u)
        path.lineTo(hx + 2.4f * u, hy + 0.5f * u)
        path.lineTo(hx - 6.0f * u, hy + 0.1f * u)
        path.close()
        fillPaint.color = saddleBlanketColor
        canvas.drawPath(path, fillPaint)
        strokePaint.color = withAlpha(sashGold, 0.88f)
        strokePaint.strokeWidth = 0.85f * u
        canvas.drawPath(path, strokePaint)

        strokePaint.color = saddleLeather
        strokePaint.strokeWidth = 2.0f * u
        canvas.drawLine(hx - 3.6f * u, hy - 4.6f * u, hx + 1.8f * u, hy - 4.2f * u, strokePaint)

        // --- Warrior Rider (چەۋەنداز) ---
        val riderLean = if (isPlaying) 1.0f * u else 0f
        val riderHipX = hx - 1.2f * u
        val riderHipY = hy - 5.2f * u
        val riderShoulderX = hx + 0.8f * u + riderLean
        val riderShoulderY = hy - 14.4f * u
        val riderHeadX = hx + 1.4f * u + riderLean
        val riderHeadY = hy - 18.8f * u

        // Flowing cape
        path.reset()
        if (isPlaying) {
            val capeWave = sin(phase + 0.7f) * 2.4f * u
            path.moveTo(riderShoulderX - 1.0f * u, riderShoulderY + 0.6f * u)
            path.quadTo(hx - 7.4f * u, hy - 15.2f * u + capeWave * 0.5f, hx - 15.8f * u, hy - 9.6f * u + capeWave)
            path.quadTo(hx - 8.4f * u, hy - 8.4f * u + capeWave * 0.4f, riderHipX - 1.4f * u, riderHipY - 0.8f * u)
        } else {
            path.moveTo(riderShoulderX - 1.2f * u, riderShoulderY + 0.6f * u)
            path.quadTo(hx - 4.8f * u, hy - 10.6f * u, hx - 5.8f * u, hy - 3.8f * u)
            path.lineTo(riderHipX - 0.8f * u, riderHipY - 0.5f * u)
        }
        path.close()
        fillPaint.color = withAlpha(capeColor, 0.92f)
        canvas.drawPath(path, fillPaint)

        // Reins & left arm
        val reinHandX = hx + 5.6f * u + riderLean * 0.5f
        val reinHandY = hy - 10.8f * u
        strokePaint.color = reinColor
        strokePaint.strokeWidth = 0.85f * u
        canvas.drawLine(reinHandX, reinHandY, bitRingX, bitRingY, strokePaint)
        strokePaint.color = robeShade
        strokePaint.strokeWidth = 1.85f * u
        canvas.drawLine(riderShoulderX, riderShoulderY, reinHandX, reinHandY, strokePaint)
        fillPaint.color = skinTone
        canvas.drawCircle(reinHandX, reinHandY, 0.85f * u, fillPaint)

        // Robe & golden sash
        path.reset()
        path.moveTo(riderShoulderX - 1.8f * u, riderShoulderY)
        path.lineTo(riderShoulderX + 2.0f * u, riderShoulderY + 0.4f * u)
        path.lineTo(riderHipX + 2.2f * u, riderHipY + 0.8f * u)
        path.lineTo(riderHipX - 2.2f * u, riderHipY + 0.6f * u)
        path.close()
        fillPaint.color = robeColor
        canvas.drawPath(path, fillPaint)

        strokePaint.color = sashGold
        strokePaint.strokeWidth = 1.45f * u
        canvas.drawLine(riderHipX - 2.0f * u, riderHipY - 1.4f * u, riderHipX + 2.1f * u, riderHipY - 1.1f * u, strokePaint)

        // Booted leg & stirrup
        val riderKneeX = hx + 2.2f * u
        val riderKneeY = hy - 1.4f * u
        val riderBootX = hx - 0.2f * u
        val riderBootY = hy + 2.8f * u
        strokePaint.color = robeShade
        strokePaint.strokeWidth = 2.4f * u
        canvas.drawLine(riderHipX, riderHipY, riderKneeX, riderKneeY, strokePaint)
        strokePaint.color = bootColor
        strokePaint.strokeWidth = 2.05f * u
        canvas.drawLine(riderKneeX, riderKneeY, riderBootX, riderBootY, strokePaint)
        strokePaint.strokeWidth = 1.55f * u
        canvas.drawLine(riderBootX, riderBootY, riderBootX + 1.7f * u, riderBootY + 0.2f * u, strokePaint)
        strokePaint.color = withAlpha(hiltColor, 0.80f)
        strokePaint.strokeWidth = 0.75f * u
        canvas.drawLine(riderBootX - 0.5f * u, riderBootY + 0.7f * u, riderBootX + 1.5f * u, riderBootY + 0.7f * u, strokePaint)

        // Warrior head, beard & Turkic warrior cap (بۆك)
        fillPaint.color = skinTone
        canvas.drawCircle(riderHeadX, riderHeadY, 2.45f * u, fillPaint)
        strokePaint.color = beardColor
        strokePaint.strokeWidth = 1.15f * u
        canvas.drawLine(riderHeadX + 1.2f * u, riderHeadY + 0.8f * u, riderHeadX + 2.3f * u, riderHeadY + 1.8f * u, strokePaint)
        fillPaint.color = beardColor
        canvas.drawCircle(riderHeadX + 1.15f * u, riderHeadY - 0.35f * u, 0.42f * u, fillPaint)

        path.reset()
        path.moveTo(riderHeadX - 3.0f * u, riderHeadY - 0.9f * u)
        path.quadTo(riderHeadX - 0.4f * u, riderHeadY - 5.6f * u, riderHeadX + 0.3f * u, riderHeadY - 5.8f * u)
        path.quadTo(riderHeadX + 1.6f * u, riderHeadY - 3.6f * u, riderHeadX + 3.0f * u, riderHeadY - 0.9f * u)
        path.close()
        fillPaint.color = hatCrownColor
        canvas.drawPath(path, fillPaint)
        strokePaint.color = hatFurColor
        strokePaint.strokeWidth = 1.6f * u
        canvas.drawLine(riderHeadX - 3.1f * u, riderHeadY - 0.9f * u, riderHeadX + 3.1f * u, riderHeadY - 0.9f * u, strokePaint)

        // Sword arm & curved Shamshir (قىلىچ)
        val swordBob = if (isPlaying) sin(phase - 0.4f) * 1.0f * u else 0f
        val raisedElbowX = hx + 4.8f * u
        val raisedElbowY = hy - 16.8f * u + swordBob * 0.4f
        val raisedHandX = hx + 8.2f * u
        val raisedHandY = hy - 19.8f * u + swordBob
        val loweredElbowX = hx + 2.4f * u
        val loweredElbowY = hy - 10.6f * u
        val loweredHandX = hx + 4.2f * u
        val loweredHandY = hy - 7.6f * u

        val swordElbowX = loweredElbowX + (raisedElbowX - loweredElbowX) * raise
        val swordElbowY = loweredElbowY + (raisedElbowY - loweredElbowY) * raise
        val swordHandX = loweredHandX + (raisedHandX - loweredHandX) * raise
        val swordHandY = loweredHandY + (raisedHandY - loweredHandY) * raise

        strokePaint.color = robeColor
        strokePaint.strokeWidth = 2.05f * u
        canvas.drawLine(riderShoulderX, riderShoulderY, swordElbowX, swordElbowY, strokePaint)
        strokePaint.strokeWidth = 1.85f * u
        canvas.drawLine(swordElbowX, swordElbowY, swordHandX, swordHandY, strokePaint)
        fillPaint.color = skinTone
        canvas.drawCircle(swordHandX, swordHandY, 0.95f * u, fillPaint)

        val angleRad = ((66f + (-34f - 66f) * raise) * (PI / 180.0)).toFloat()
        val ux = cos(angleRad)
        val uy = sin(angleRad)
        val nx = -uy
        val ny = ux
        fun ptX(along: Float, perp: Float): Float = swordHandX + (ux * along + nx * perp) * u
        fun ptY(along: Float, perp: Float): Float = swordHandY + (uy * along + ny * perp) * u

        val pommelX = ptX(-3.3f, 0f)
        val pommelY = ptY(-3.3f, 0f)
        val guardX = ptX(1.7f, 0f)
        val guardY = ptY(1.7f, 0f)

        strokePaint.color = gripLeatherColor
        strokePaint.strokeWidth = 1.95f * u
        canvas.drawLine(pommelX, pommelY, guardX, guardY, strokePaint)
        fillPaint.color = hiltColor
        canvas.drawCircle(ptX(-1.5f, 0f), ptY(-1.5f, 0f), 0.68f * u, fillPaint)
        canvas.drawCircle(ptX(0.1f, 0f), ptY(0.1f, 0f), 0.68f * u, fillPaint)
        fillPaint.color = hiltDeepGold
        canvas.drawCircle(pommelX, pommelY, 1.38f * u, fillPaint)
        fillPaint.color = hiltColor
        canvas.drawCircle(pommelX, pommelY, 0.98f * u, fillPaint)

        // S-curved crossguard
        val qTopX = ptX(1.1f, -3.2f)
        val qTopY = ptY(1.1f, -3.2f)
        val qBotX = ptX(2.3f, 3.2f)
        val qBotY = ptY(2.3f, 3.2f)
        path.reset()
        path.moveTo(qTopX, qTopY)
        path.quadTo(ptX(1.9f, -1.5f), ptY(1.9f, -1.5f), guardX, guardY)
        path.quadTo(ptX(1.5f, 1.5f), ptY(1.5f, 1.5f), qBotX, qBotY)
        strokePaint.color = hiltDeepGold
        strokePaint.strokeWidth = 2.1f * u
        canvas.drawPath(path, strokePaint)
        strokePaint.color = hiltColor
        strokePaint.strokeWidth = 1.3f * u
        canvas.drawPath(path, strokePaint)
        fillPaint.color = hiltColor
        canvas.drawCircle(qTopX, qTopY, 0.88f * u, fillPaint)
        canvas.drawCircle(qBotX, qBotY, 0.88f * u, fillPaint)

        // Curved Shamshir blade
        val bladeLen = 15.8f + raise * 2.0f
        val rootTopX = ptX(2.1f, -1.05f)
        val rootTopY = ptY(2.1f, -1.05f)
        val rootBotX = ptX(2.1f, 0.95f)
        val rootBotY = ptY(2.1f, 0.95f)
        val spineMidX = ptX(bladeLen * 0.52f, -1.65f)
        val spineMidY = ptY(bladeLen * 0.52f, -1.65f)
        val yelmenX = ptX(bladeLen * 0.78f, -1.35f)
        val yelmenY = ptY(bladeLen * 0.78f, -1.35f)
        val tipX = ptX(bladeLen, 0.65f)
        val tipY = ptY(bladeLen, 0.65f)
        val edgeMidX = ptX(bladeLen * 0.58f, 1.25f)
        val edgeMidY = ptY(bladeLen * 0.58f, 1.25f)

        path.reset()
        path.moveTo(rootTopX, rootTopY)
        path.quadTo(spineMidX, spineMidY, yelmenX, yelmenY)
        path.quadTo(ptX(bladeLen * 0.92f, -0.5f), ptY(bladeLen * 0.92f, -0.5f), tipX, tipY)
        path.quadTo(edgeMidX, edgeMidY, rootBotX, rootBotY)
        path.close()
        fillPaint.color = swordSpineColor
        canvas.drawPath(path, fillPaint)

        path.reset()
        path.moveTo(ptX(2.1f, 0.05f), ptY(2.1f, 0.05f))
        path.quadTo(ptX(bladeLen * 0.56f, -0.15f), ptY(bladeLen * 0.56f, -0.15f), tipX, tipY)
        path.quadTo(edgeMidX, edgeMidY, rootBotX, rootBotY)
        path.close()
        fillPaint.color = swordBladeColor
        canvas.drawPath(path, fillPaint)

        path.reset()
        path.moveTo(ptX(3.3f, -0.55f), ptY(3.3f, -0.55f))
        path.quadTo(ptX(bladeLen * 0.50f, -1.0f), ptY(bladeLen * 0.50f, -1.0f), ptX(bladeLen * 0.76f, -0.8f), ptY(bladeLen * 0.76f, -0.8f))
        strokePaint.color = withAlpha(swordFullerColor, 0.62f)
        strokePaint.strokeWidth = 0.68f * u
        canvas.drawPath(path, strokePaint)

        path.reset()
        path.moveTo(rootBotX, rootBotY)
        path.quadTo(edgeMidX, edgeMidY, tipX, tipY)
        strokePaint.color = withAlpha(swordEdgeHighlight, 0.92f)
        strokePaint.strokeWidth = 0.9f * u
        canvas.drawPath(path, strokePaint)

        fillPaint.color = hiltDeepGold
        canvas.drawCircle(guardX, guardY, 1.28f * u, fillPaint)
        fillPaint.color = guardJewelColor
        canvas.drawCircle(guardX, guardY, 0.78f * u, fillPaint)

        if (isPlaying) {
            val rayLen = 2.8f * u
            val diagLen = rayLen * 0.48f
            fillPaint.color = withAlpha(gold, 0.34f)
            canvas.drawCircle(tipX, tipY, 2.4f * u, fillPaint)
            strokePaint.color = withAlpha(Color.WHITE, 0.92f)
            strokePaint.strokeWidth = 0.85f * u
            canvas.drawLine(tipX - rayLen, tipY, tipX + rayLen, tipY, strokePaint)
            canvas.drawLine(tipX, tipY - rayLen, tipX, tipY + rayLen, strokePaint)
            strokePaint.color = withAlpha(gold, 0.82f)
            strokePaint.strokeWidth = 0.6f * u
            canvas.drawLine(tipX - diagLen, tipY - diagLen, tipX + diagLen, tipY + diagLen, strokePaint)
            canvas.drawLine(tipX - diagLen, tipY + diagLen, tipX + diagLen, tipY - diagLen, strokePaint)
            fillPaint.color = swordGleamColor
            canvas.drawCircle(tipX, tipY, 0.95f * u, fillPaint)
        }
    }

    /**
     * Renders a crisp, rounded glassmorphic artwork thumbnail for the Home Screen Widget,
     * falling back to the Horseman & Sparrow Karluk emblem if no artwork/custom photo is present.
     */
    fun renderRoundedArtworkBitmap(
        context: Context,
        artworkUri: String?,
        sizePx: Int = 176,
        accentArgb: Int = 0xFF00D4FF.toInt(),
        isDark: Boolean = true
    ): Bitmap {
        val raw = decodeSquareArtwork(context, artworkUri, sizePx)
            ?: renderDefaultCoverBitmap(context, sizePx, accentArgb, isDark)
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val corner = sizePx * 0.16f
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawRoundRect(rect, corner, corner, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(raw, null, Rect(0, 0, sizePx, sizePx), paint)
        paint.xfermode = null

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(2f, sizePx * 0.018f)
            color = withAlpha(accentArgb, 0.65f)
        }
        val inset = borderPaint.strokeWidth * 0.5f
        canvas.drawRoundRect(RectF(inset, inset, sizePx - inset, sizePx - inset), corner, corner, borderPaint)

        if (raw !== output) {
            raw.recycle()
        }
        return output
    }

    /**
     * Renders Karluk MP3 Pro's Moon & Mountain launch emblem (karluk_intro_emblem) as the default
     * square cover when a Nasheed has no embedded art or user-picked custom background.
     */
    fun renderDefaultCoverBitmap(
        context: Context,
        sizePx: Int = 512,
        accentArgb: Int = 0xFF00D4FF.toInt(),
        isDark: Boolean = true
    ): Bitmap {
        val s = sizePx.coerceAtLeast(128)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgTop = if (isDark) 0xFF020714.toInt() else 0xFF091B42.toInt()
        val bgMid = if (isDark) 0xFF061638.toInt() else 0xFF103170.toInt()
        val bgBot = if (isDark) 0xFF020612.toInt() else 0xFF071636.toInt()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, s.toFloat(), s.toFloat(),
                intArrayOf(bgTop, bgMid, bgBot),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, s.toFloat(), s.toFloat(), bgPaint)

        // Subtle cosmic radial halo behind the crescent moon & mountain peak
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                s * 0.50f, s * 0.50f, s * 0.52f,
                intArrayOf(withAlpha(accentArgb, 0.30f), withAlpha(0xFF38B6FF.toInt(), 0.14f), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(s * 0.50f, s * 0.50f, s * 0.52f, glowPaint)

        // Screen-blend karluk_intro_emblem so pure black background melts cleanly into cosmic navy
        runCatching {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val emblemBmp = BitmapFactory.decodeResource(context.resources, R.drawable.karluk_intro_emblem, opts)
            if (emblemBmp != null) {
                val ew = emblemBmp.width
                val eh = emblemBmp.height
                val cropMarginX = (ew * 0.10f).toInt()
                val cropMarginY = (eh * 0.10f).toInt()
                val srcRect = Rect(
                    cropMarginX,
                    cropMarginY,
                    (ew - cropMarginX).coerceAtLeast(cropMarginX + 1),
                    (eh - cropMarginY).coerceAtLeast(cropMarginY + 1)
                )
                val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                canvas.drawBitmap(emblemBmp, srcRect, RectF(0f, 0f, s.toFloat(), s.toFloat()), emblemPaint)
                emblemBmp.recycle()
            }
        }

        return bmp
    }

    /**
     * Renders a sleek rounded widget backdrop featuring the Moon & Mountain launch emblem
     * (karluk_intro_emblem) blended softly into deep cosmic navy for backgroundless Nasheeds.
     */
    fun renderDefaultCardBackgroundBitmap(
        context: Context,
        widthPx: Int = 400,
        heightPx: Int = 220,
        cornerRadiusPx: Float = 30f,
        accentArgb: Int = 0xFF00D4FF.toInt(),
        isDark: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(48)
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val radius = cornerRadiusPx.coerceIn(6f, min(w, h) * 0.48f)
        val fullRect = RectF(0f, 0f, w.toFloat(), h.toFloat())

        val clipPath = Path().apply { addRoundRect(fullRect, radius, radius, Path.Direction.CW) }
        val saveCount = canvas.save()
        canvas.clipPath(clipPath)

        val bgTop = if (isDark) 0xFF030A1C.toInt() else 0xFF0A204C.toInt()
        val bgMid = if (isDark) 0xFF071A40.toInt() else 0xFF123678.toInt()
        val bgBot = if (isDark) 0xFF030816.toInt() else 0xFF081A3E.toInt()
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(bgTop, bgMid, bgBot),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, basePaint)

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.50f, h * 0.48f, max(w, h) * 0.48f,
                intArrayOf(withAlpha(accentArgb, 0.24f), withAlpha(0xFF38B6FF.toInt(), 0.10f), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, haloPaint)

        runCatching {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val emblemBmp = BitmapFactory.decodeResource(context.resources, R.drawable.karluk_intro_emblem, opts)
            if (emblemBmp != null) {
                val emblemSize = h * 0.94f
                val left = (w - emblemSize) * 0.5f
                val top = (h - emblemSize) * 0.44f
                val ew = emblemBmp.width
                val eh = emblemBmp.height
                val marginX = (ew * 0.08f).toInt()
                val marginY = (eh * 0.08f).toInt()
                val srcRect = Rect(
                    marginX,
                    marginY,
                    (ew - marginX).coerceAtLeast(marginX + 1),
                    (eh - marginY).coerceAtLeast(marginY + 1)
                )
                val screenPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 148
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                canvas.drawBitmap(
                    emblemBmp,
                    srcRect,
                    RectF(left, top, left + emblemSize, top + emblemSize),
                    screenPaint
                )
                emblemBmp.recycle()
            }
        }

        // Balanced scrim so title, spectrum, Sparrow, Horseman, and controls read crisply
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0x36040B1F.toInt(), 0x22040B1F.toInt(), 0x7A040B1F.toInt()),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, scrimPaint)
        canvas.restoreToCount(saveCount)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, min(w, h) * 0.008f)
            color = withAlpha(accentArgb, 0.45f)
        }
        val inset = borderPaint.strokeWidth * 0.5f
        canvas.drawRoundRect(
            RectF(inset, inset, w - inset, h - inset),
            (radius - inset).coerceAtLeast(2f),
            (radius - inset).coerceAtLeast(2f),
            borderPaint
        )

        return output
    }

    /**
     * Renders the Nasheed's actual artwork or user-picked custom photo as a full-bleed rounded card
     * background with a balanced protective glass scrim so titles, 16-band spectrum, Sparrow,
     * Horseman, and playback controls remain sharp over any photo.
     * Returns null if no custom/embedded image exists or cannot be decoded.
     */
    fun renderRoundedCardBackgroundBitmap(
        context: Context,
        artworkUri: String?,
        widthPx: Int = 400,
        heightPx: Int = 220,
        cornerRadiusPx: Float = 32f,
        accentArgb: Int = 0xFF00D4FF.toInt()
    ): Bitmap? {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(48)
        val cropped = decodeCenterCroppedBitmap(context, artworkUri, w, h) ?: return null

        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val radius = cornerRadiusPx.coerceIn(6f, min(w, h) * 0.48f)
        val fullRect = RectF(0f, 0f, w.toFloat(), h.toFloat())

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawRoundRect(fullRect, radius, radius, maskPaint)
        maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(cropped, null, Rect(0, 0, w, h), maskPaint)
        maskPaint.xfermode = null

        if (cropped !== output) {
            cropped.recycle()
        }

        // Protective glass scrim clipped to the same rounded rectangle
        val clipPath = Path().apply { addRoundRect(fullRect, radius, radius, Path.Direction.CW) }
        val saveCount = canvas.save()
        canvas.clipPath(clipPath)
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    0x5C040B1F.toInt(),
                    0x7A051028.toInt(),
                    0xAA040B1F.toInt()
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, scrimPaint)
        canvas.restoreToCount(saveCount)

        // Subtle luminous rim matching active accent
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, min(w, h) * 0.008f)
            color = withAlpha(accentArgb, 0.45f)
        }
        val inset = borderPaint.strokeWidth * 0.5f
        canvas.drawRoundRect(
            RectF(inset, inset, w - inset, h - inset),
            (radius - inset).coerceAtLeast(2f),
            (radius - inset).coerceAtLeast(2f),
            borderPaint
        )

        return output
    }

    /**
     * Safely decodes any local `file://` or `content://` image URI into a square center-cropped
     * ARGB_8888 bitmap bounded cleanly to [targetSizePx] so Binder IPC never overflows.
     */
    fun decodeSquareArtwork(
        context: Context,
        rawUri: String?,
        targetSizePx: Int = 512
    ): Bitmap? = decodeCenterCroppedBitmap(context, rawUri, targetSizePx, targetSizePx)

    /**
     * Safely decodes any local `file://` or `content://` image URI into a center-cropped ARGB_8888
     * bitmap at [targetWidthPx] x [targetHeightPx].
     */
    fun decodeCenterCroppedBitmap(
        context: Context,
        rawUri: String?,
        targetWidthPx: Int,
        targetHeightPx: Int
    ): Bitmap? {
        if (rawUri.isNullOrBlank()) return null
        val parsed = runCatching { Uri.parse(rawUri) }.getOrNull() ?: return null
        val reqW = targetWidthPx.coerceAtLeast(32)
        val reqH = targetHeightPx.coerceAtLeast(32)

        val decoded = runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openUriStream(context, parsed)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            while ((srcW / (sampleSize * 2)) >= reqW && (srcH / (sampleSize * 2)) >= reqH) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            openUriStream(context, parsed)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull() ?: return null

        return centerCropBitmap(decoded, reqW, reqH)
    }

    private fun openUriStream(context: Context, uri: Uri) = when (uri.scheme?.lowercase()) {
        "file" -> uri.path?.let { path ->
            val file = File(path)
            if (file.exists() && file.canRead()) file.inputStream() else null
        }
        "content", "android.resource" -> context.contentResolver.openInputStream(uri)
        else -> {
            val file = File(uri.toString())
            if (file.exists() && file.canRead()) file.inputStream() else null
        }
    }

    private fun centerCropBitmap(source: Bitmap, targetWidthPx: Int, targetHeightPx: Int): Bitmap {
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val targetAspect = targetWidthPx.toFloat() / targetHeightPx.toFloat()
        val srcAspect = srcW.toFloat() / srcH.toFloat()

        val cropW: Int
        val cropH: Int
        if (srcAspect > targetAspect) {
            cropH = srcH
            cropW = (srcH * targetAspect).toInt().coerceIn(1, srcW)
        } else {
            cropW = srcW
            cropH = (srcW / targetAspect).toInt().coerceIn(1, srcH)
        }
        val left = (srcW - cropW) / 2
        val top = (srcH - cropH) / 2

        val output = Bitmap.createBitmap(targetWidthPx, targetHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            source,
            Rect(left, top, left + cropW, top + cropH),
            Rect(0, 0, targetWidthPx, targetHeightPx),
            paint
        )
        if (source !== output) {
            source.recycle()
        }
        return output
    }
}
