package com.example.playback.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time PCM AudioProcessor attached directly to ExoPlayer's audio pipeline.
 * - Supports both PCM 16-bit and PCM Float streams.
 * - Computes a genuine zero-allocation 512-point Radix-2 Cooley-Tukey FFT grouped into
 *   16 logarithmic frequency bands (60 Hz .. 11.5 kHz) with perceptual spectral tilt
 *   and adaptive dB dynamic range so every visualizer bar tracks actual audio frequencies.
 * - Applies software 5-band Biquad Peaking EQ + Low-Shelf Bass Boost + 3D Stereo Widener + Loudness Gain
 *   when hardware AudioEffects are unavailable, plus Left/Right stereo balance on all devices.
 */
@OptIn(UnstableApi::class)
class KarlukAudioProcessor : BaseAudioProcessor() {

    companion object {
        const val BAND_COUNT = 16
        val DEFAULT_EQ_FREQUENCIES_HZ = intArrayOf(60, 230, 910, 3600, 14000)
        private val ZERO_BANDS = FloatArray(BAND_COUNT) { 0f }
        private const val MAX_CHANNELS = 2
        private const val NUM_EQ_BANDS = 5
        private const val FFT_SIZE = 512
        private const val FFT_HALF = FFT_SIZE / 2
        private const val DB_FLOOR = -48f

        // 16 logarithmic band edge frequencies (Hz) spanning bass, vocal formants, presence & brilliance
        private val BAND_EDGE_FREQS_HZ = floatArrayOf(
            55f, 105f, 148f, 210f,
            300f, 420f, 580f, 800f,
            1100f, 1500f, 2050f, 2800f,
            3800f, 5100f, 6700f, 8600f,
            11500f
        )

        val BAND_CENTER_FREQS_HZ = floatArrayOf(
            75f, 125f, 175f, 250f,
            355f, 495f, 680f, 940f,
            1285f, 1750f, 2400f, 3260f,
            4400f, 5850f, 7500f, 9900f
        )
    }

    private val _spectrumFlow = MutableStateFlow(ZERO_BANDS)
    val spectrumFlow: StateFlow<FloatArray> = _spectrumFlow.asStateFlow()

    @Volatile
    var visualizerActive: Boolean = true

    @Volatile
    var balance: Float = 0f // -1.0 (Left only) .. 0.0 (Center) .. +1.0 (Right only)

    @Volatile
    var softwareEqEnabled: Boolean = false

    @Volatile
    var softwareBandLevelsMb: IntArray = IntArray(NUM_EQ_BANDS) { 0 }

    @Volatile
    var softwareBassEnabled: Boolean = false

    @Volatile
    var softwareBassStrength: Int = 0 // 0..1000

    @Volatile
    var softwareVirtualizerEnabled: Boolean = false

    @Volatile
    var softwareVirtualizerStrength: Int = 0 // 0..1000

    @Volatile
    var softwareLoudnessEnabled: Boolean = false

    @Volatile
    var softwareLoudnessGainMb: Int = 0 // 0..1500

    // Pre-allocated zero-GC FFT work buffers & lookup tables
    private val smoothed = FloatArray(BAND_COUNT) { 0f }
    private val monoRing = FloatArray(FFT_SIZE) { 0f }
    private val fftRe = FloatArray(FFT_SIZE)
    private val fftIm = FloatArray(FFT_SIZE)
    private val bandRawMags = FloatArray(BAND_COUNT)
    private var ringWritePos = 0
    private var ringFilledCount = 0
    private var rollingPeak = 0.22f
    private var framesSinceLastFftEmit = 0
    private var hasEmittedFft = false

    private val hannWindow = FloatArray(FFT_SIZE) { n ->
        (0.5 - 0.5 * cos(2.0 * PI * n / (FFT_SIZE - 1))).toFloat()
    }

    private val bitRev = IntArray(FFT_SIZE) { i ->
        var x = i
        var rev = 0
        var bit = FFT_SIZE shr 1
        while (bit > 0) {
            if ((x and 1) != 0) rev = rev or bit
            x = x ushr 1
            bit = bit ushr 1
        }
        rev
    }

    // Precomputed twiddle factors for stages len = 2, 4, 8, ..., 512
    private val twiddleCos = FloatArray(FFT_HALF) { k ->
        cos(-2.0 * PI * k / FFT_SIZE).toFloat()
    }
    private val twiddleSin = FloatArray(FFT_HALF) { k ->
        sin(-2.0 * PI * k / FFT_SIZE).toFloat()
    }

    // Per-band FFT bin ranges (rebuilt only when sampleRate changes)
    private var bandStartBin = IntArray(BAND_COUNT)
    private var bandEndBin = IntArray(BAND_COUNT)
    private val bandTiltGain = FloatArray(BAND_COUNT) { b ->
        // Perceptual pink-noise tilt so mid-high vocal harmonics & brilliance animate cleanly
        val ratio = b / (BAND_COUNT - 1f)
        1.0f + 2.15f * ratio.pow(1.35f)
    }

    private var mappedSampleRate = 0f

    init {
        rebuildBandBinMap(44100f)
    }

    private fun rebuildBandBinMap(sampleRate: Float) {
        val sr = sampleRate.coerceAtLeast(8000f)
        if (sr == mappedSampleRate) return
        mappedSampleRate = sr
        val binHz = sr / FFT_SIZE.toFloat()
        val maxBin = FFT_HALF - 1
        var prevEnd = 0
        for (b in 0 until BAND_COUNT) {
            val fLow = BAND_EDGE_FREQS_HZ[b]
            val fHigh = BAND_EDGE_FREQS_HZ[b + 1]
            var start = kotlin.math.round(fLow / binHz).toInt().coerceIn(1, maxBin)
            var end = kotlin.math.round(fHigh / binHz).toInt().coerceIn(start, maxBin)
            if (b > 0 && start <= prevEnd && prevEnd < maxBin) {
                // Keep bass bins distinct while allowing narrow single-bin resolution at low end
                val targetCenterBin = kotlin.math.round(BAND_CENTER_FREQS_HZ[b] / binHz).toInt().coerceIn(1, maxBin)
                start = targetCenterBin.coerceAtMost(end)
                end = end.coerceAtLeast(start)
            }
            bandStartBin[b] = start
            bandEndBin[b] = end
            prevEnd = end
        }
    }

    // In-place 512-point Radix-2 Cooley-Tukey FFT (zero allocations)
    private fun computeFft512() {
        var len = 2
        while (len <= FFT_SIZE) {
            val halfLen = len ushr 1
            val twiddleStep = FFT_SIZE / len
            var i = 0
            while (i < FFT_SIZE) {
                var twIdx = 0
                for (j in 0 until halfLen) {
                    val uIdx = i + j
                    val vIdx = uIdx + halfLen
                    val wr = twiddleCos[twIdx]
                    val wi = twiddleSin[twIdx]
                    val vr = fftRe[vIdx]
                    val vi = fftIm[vIdx]
                    val tr = vr * wr - vi * wi
                    val ti = vr * wi + vi * wr
                    val ur = fftRe[uIdx]
                    val ui = fftIm[uIdx]
                    fftRe[uIdx] = ur + tr
                    fftIm[uIdx] = ui + ti
                    fftRe[vIdx] = ur - tr
                    fftIm[vIdx] = ui - ti
                    twIdx += twiddleStep
                }
                i += len
            }
            len = len shl 1
        }
    }

    // Per-filter coefficients (b0, b1, b2, a1, a2 normalized by a0) for 5 EQ bands + 1 Bass shelf
    private class BiquadCoeff {
        @Volatile var b0 = 1f
        @Volatile var b1 = 0f
        @Volatile var b2 = 0f
        @Volatile var a1 = 0f
        @Volatile var a2 = 0f

        fun setIdentity() {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
        }

        fun setPeaking(sampleRate: Float, freqHz: Float, q: Float, gainDb: Float) {
            if (abs(gainDb) < 0.05f || freqHz >= sampleRate * 0.48f) {
                setIdentity()
                return
            }
            val a = 10.0.pow(gainDb / 40.0).toFloat()
            val w0 = (2.0 * PI * freqHz / sampleRate).toFloat()
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2f * q)

            val a0 = 1f + alpha / a
            b0 = (1f + alpha * a) / a0
            b1 = (-2f * cosW0) / a0
            b2 = (1f - alpha * a) / a0
            a1 = (-2f * cosW0) / a0
            a2 = (1f - alpha / a) / a0
        }

        fun setLowShelf(sampleRate: Float, freqHz: Float, gainDb: Float) {
            if (gainDb < 0.1f) {
                setIdentity()
                return
            }
            val a = 10.0.pow(gainDb / 40.0).toFloat()
            val w0 = (2.0 * PI * freqHz / sampleRate).toFloat()
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / 2f * sqrt(2f)
            val twoSqrtAAlpha = 2f * sqrt(a) * alpha

            val a0 = (a + 1f) + (a - 1f) * cosW0 + twoSqrtAAlpha
            b0 = (a * ((a + 1f) - (a - 1f) * cosW0 + twoSqrtAAlpha)) / a0
            b1 = (2f * a * ((a - 1f) - (a + 1f) * cosW0)) / a0
            b2 = (a * ((a + 1f) - (a - 1f) * cosW0 - twoSqrtAAlpha)) / a0
            a1 = (-2f * ((a - 1f) + (a + 1f) * cosW0)) / a0
            a2 = ((a + 1f) + (a - 1f) * cosW0 - twoSqrtAAlpha) / a0
        }
    }

    private class BiquadState {
        var x1 = 0f
        var x2 = 0f
        var y1 = 0f
        var y2 = 0f

        fun reset() {
            x1 = 0f; x2 = 0f; y1 = 0f; y2 = 0f
        }

        inline fun process(sample: Float, c: BiquadCoeff): Float {
            val y = c.b0 * sample + c.b1 * x1 + c.b2 * x2 - c.a1 * y1 - c.a2 * y2
            x2 = x1
            x1 = sample
            y2 = y1
            y1 = y
            return y
        }
    }

    private val eqCoeffs = Array(NUM_EQ_BANDS) { BiquadCoeff() }
    private val bassCoeff = BiquadCoeff()
    private val eqStates = Array(MAX_CHANNELS) { Array(NUM_EQ_BANDS) { BiquadState() } }
    private val bassStates = Array(MAX_CHANNELS) { BiquadState() }

    @Volatile
    private var currentSampleRate = 44100f

    @Volatile
    private var coeffsDirty = true

    fun updateSoftwareEq(enabled: Boolean, bandLevelsMb: List<Short>) {
        softwareEqEnabled = enabled
        val copy = IntArray(NUM_EQ_BANDS) { idx ->
            bandLevelsMb.getOrNull(idx)?.toInt() ?: 0
        }
        softwareBandLevelsMb = copy
        coeffsDirty = true
    }

    fun updateSoftwareBass(enabled: Boolean, strength: Int) {
        softwareBassEnabled = enabled
        softwareBassStrength = strength.coerceIn(0, 1000)
        coeffsDirty = true
    }

    fun updateSoftwareVirtualizer(enabled: Boolean, strength: Int) {
        softwareVirtualizerEnabled = enabled
        softwareVirtualizerStrength = strength.coerceIn(0, 1000)
    }

    fun updateSoftwareLoudness(enabled: Boolean, gainMb: Int) {
        softwareLoudnessEnabled = enabled
        softwareLoudnessGainMb = gainMb.coerceIn(0, 1500)
    }

    private fun refreshCoefficientsIfNeeded() {
        if (!coeffsDirty) return
        coeffsDirty = false
        val sr = currentSampleRate.coerceAtLeast(8000f)

        val eqOn = softwareEqEnabled
        val levels = softwareBandLevelsMb
        for (b in 0 until NUM_EQ_BANDS) {
            val db = if (eqOn) (levels.getOrElse(b) { 0 } / 100f) else 0f
            eqCoeffs[b].setPeaking(sr, DEFAULT_EQ_FREQUENCIES_HZ[b].toFloat(), 1.25f, db)
        }

        val bassDb = if (softwareBassEnabled) (softwareBassStrength / 1000f) * 9.5f else 0f
        bassCoeff.setLowShelf(sr, 105f, bassDb)
    }

    fun resetSpectrum() {
        smoothed.fill(0f)
        monoRing.fill(0f)
        ringWritePos = 0
        ringFilledCount = 0
        rollingPeak = 0.22f
        _spectrumFlow.value = ZERO_BANDS
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (
            inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        ) {
            val sr = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
            currentSampleRate = sr
            rebuildBandBinMap(sr)
            coeffsDirty = true
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val isFloatPcm = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val bytesPerSample = if (isFloatPcm) 4 else 2
        val totalSamples = remaining / bytesPerSample
        val frameCount = totalSamples / channels
        if (frameCount <= 0) {
            val outputBuffer = replaceOutputBuffer(remaining)
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        refreshCoefficientsIfNeeded()
        val outputBuffer = replaceOutputBuffer(remaining)

        val currentBalance = balance.coerceIn(-1f, 1f)
        val leftGain = if (currentBalance > 0f) (1f - currentBalance) else 1f
        val rightGain = if (currentBalance < 0f) (1f + currentBalance) else 1f

        val applyEq = softwareEqEnabled
        val applyBass = softwareBassEnabled && softwareBassStrength > 0
        val applyVirt = channels == 2 && softwareVirtualizerEnabled && softwareVirtualizerStrength > 0
        val virtWidth = 1f + (softwareVirtualizerStrength / 1000f) * 0.85f
        val applyLoudness = softwareLoudnessEnabled && softwareLoudnessGainMb > 0
        val loudnessLinear = if (applyLoudness) 10.0.pow(softwareLoudnessGainMb / 2000.0).toFloat() else 1f
        val needsSoftLimiter = applyEq || applyBass || applyVirt || applyLoudness
        val needsDspProcessing = needsSoftLimiter || currentBalance != 0f
        val shouldComputeSpectrum = visualizerActive || _spectrumFlow.subscriptionCount.value > 0

        if (!needsDspProcessing) {
            // Fast zero-overhead bulk copy path when hardware AudioEffects handle DSP (or EQ is flat)
            val startPosBytes = inputBuffer.position()
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()

            if (!shouldComputeSpectrum) {
                return
            }

            // Audio-time cadence throttle BEFORE full PCM copy: ~22 Hz (~44ms).
            // Probe up to 8 samples first so silent buffers still decay bars immediately with ~1-sample overhead on active audio.
            framesSinceLastFftEmit += frameCount
            val minFramesBetweenFft = (currentSampleRate * 0.044f).toInt().coerceAtLeast(FFT_SIZE)
            if (hasEmittedFft && framesSinceLastFftEmit < minFramesBetweenFft) {
                var hasAnyBar = false
                for (b in 0 until BAND_COUNT) {
                    if (smoothed[b] > 0f) {
                        hasAnyBar = true
                        break
                    }
                }
                if (!hasAnyBar) return

                val probeBuf = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
                val probeCount = frameCount.coerceAtMost(8)
                val probeStepFrames = (frameCount / probeCount).coerceAtLeast(1)
                var silentProbe = true
                for (p in 0 until probeCount) {
                    val pos = startPosBytes + p * probeStepFrames * channels * bytesPerSample
                    val sample = if (isFloatPcm) probeBuf.getFloat(pos) else (probeBuf.getShort(pos) / 32768f)
                    if (abs(sample) >= 0.002f) {
                        silentProbe = false
                        break
                    }
                }
                if (!silentProbe) return

                var anyActive = false
                val decayed = FloatArray(BAND_COUNT)
                for (b in 0 until BAND_COUNT) {
                    val v = smoothed[b] * 0.42f
                    smoothed[b] = if (v < 0.005f) 0f else v
                    decayed[b] = smoothed[b]
                    if (decayed[b] > 0f) anyActive = true
                }
                rollingPeak = (rollingPeak * 0.94f).coerceAtLeast(0.18f)
                _spectrumFlow.value = if (anyActive) decayed else ZERO_BANDS
                return
            }
            framesSinceLastFftEmit = 0
            hasEmittedFft = true

            // Sample only up to the last FFT_SIZE frames for spectrum analysis
            val readBuffer = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            val framesToRead = frameCount.coerceAtMost(FFT_SIZE)
            val skipFrames = frameCount - framesToRead
            readBuffer.position(startPosBytes + skipFrames * channels * bytesPerSample)

            var energySumSq = 0f
            val strideBytes = if (channels > 2) (channels - 2) * bytesPerSample else 0
            for (f in 0 until framesToRead) {
                val mono = if (channels >= 2) {
                    val l = if (isFloatPcm) readBuffer.float else (readBuffer.short / 32768f)
                    val r = if (isFloatPcm) readBuffer.float else (readBuffer.short / 32768f)
                    if (strideBytes > 0) readBuffer.position(readBuffer.position() + strideBytes)
                    0.5f * (l + r)
                } else {
                    if (isFloatPcm) readBuffer.float else (readBuffer.short / 32768f)
                }
                energySumSq += mono * mono
                monoRing[ringWritePos] = mono
                ringWritePos = (ringWritePos + 1) and (FFT_SIZE - 1)
                if (ringFilledCount < FFT_SIZE) ringFilledCount++
            }

            val bufferRms = sqrt(energySumSq / framesToRead.coerceAtLeast(1)).coerceIn(0f, 1f)
            if (bufferRms < 0.002f) {
                var anyActive = false
                val decayed = FloatArray(BAND_COUNT)
                for (b in 0 until BAND_COUNT) {
                    val v = smoothed[b] * 0.42f
                    smoothed[b] = if (v < 0.005f) 0f else v
                    decayed[b] = smoothed[b]
                    if (decayed[b] > 0f) anyActive = true
                }
                rollingPeak = (rollingPeak * 0.94f).coerceAtLeast(0.18f)
                _spectrumFlow.value = if (anyActive) decayed else ZERO_BANDS
                return
            }
        } else {
            val readBuffer = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            var energySumSq = 0f

            if (channels == 2) {
                for (frameIdx in 0 until frameCount) {
                    var left = if (isFloatPcm) readBuffer.float else (readBuffer.short / 32768f)
                    var right = if (isFloatPcm) readBuffer.float else (readBuffer.short / 32768f)

                    if (applyEq) {
                        val lStates = eqStates[0]
                        val rStates = eqStates[1]
                        for (b in 0 until NUM_EQ_BANDS) {
                            left = lStates[b].process(left, eqCoeffs[b])
                            right = rStates[b].process(right, eqCoeffs[b])
                        }
                    }

                    if (applyBass) {
                        left = bassStates[0].process(left, bassCoeff)
                        right = bassStates[1].process(right, bassCoeff)
                    }

                    if (applyVirt) {
                        val mid = 0.5f * (left + right)
                        val side = 0.5f * (left - right)
                        left = mid + side * virtWidth
                        right = mid - side * virtWidth
                    }

                    if (applyLoudness) {
                        left *= loudnessLinear
                        right *= loudnessLinear
                    }

                    if (currentBalance != 0f) {
                        left *= leftGain
                        right *= rightGain
                    }

                    if (needsSoftLimiter) {
                        if (abs(left) > 0.92f) left = tanh(left.toDouble()).toFloat()
                        if (abs(right) > 0.92f) right = tanh(right.toDouble()).toFloat()
                    }

                    if (isFloatPcm) {
                        outputBuffer.putFloat(left.coerceIn(-1f, 1f))
                        outputBuffer.putFloat(right.coerceIn(-1f, 1f))
                    } else {
                        val outL = (left * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        val outR = (right * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        outputBuffer.putShort(outL.toShort())
                        outputBuffer.putShort(outR.toShort())
                    }

                    if (shouldComputeSpectrum) {
                        val mono = 0.5f * (left + right)
                        energySumSq += mono * mono
                        monoRing[ringWritePos] = mono
                        ringWritePos = (ringWritePos + 1) and (FFT_SIZE - 1)
                        if (ringFilledCount < FFT_SIZE) ringFilledCount++
                    }
                }
            } else {
                for (i in 0 until totalSamples) {
                    var sample = if (isFloatPcm) readBuffer.float else (readBuffer.short / 32768f)
                    val ch = i % channels
                    if (ch < MAX_CHANNELS) {
                        if (applyEq) {
                            val states = eqStates[ch]
                            for (b in 0 until NUM_EQ_BANDS) {
                                sample = states[b].process(sample, eqCoeffs[b])
                            }
                        }
                        if (applyBass) {
                            sample = bassStates[ch].process(sample, bassCoeff)
                        }
                    }
                    if (applyLoudness) {
                        sample *= loudnessLinear
                    }
                    if (needsSoftLimiter && abs(sample) > 0.92f) {
                        sample = tanh(sample.toDouble()).toFloat()
                    }

                    if (isFloatPcm) {
                        outputBuffer.putFloat(sample.coerceIn(-1f, 1f))
                    } else {
                        val outSample = (sample * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        outputBuffer.putShort(outSample.toShort())
                    }

                    if (shouldComputeSpectrum && ch == 0) {
                        energySumSq += sample * sample
                        monoRing[ringWritePos] = sample
                        ringWritePos = (ringWritePos + 1) and (FFT_SIZE - 1)
                        if (ringFilledCount < FFT_SIZE) ringFilledCount++
                    }
                }
            }

            inputBuffer.position(inputBuffer.limit())
            outputBuffer.flip()

            if (!shouldComputeSpectrum) {
                return
            }

            val bufferRms = sqrt(energySumSq / frameCount).coerceIn(0f, 1f)
            if (bufferRms < 0.002f) {
                framesSinceLastFftEmit = 0
                var anyActive = false
                val decayed = FloatArray(BAND_COUNT)
                for (b in 0 until BAND_COUNT) {
                    val v = smoothed[b] * 0.42f
                    smoothed[b] = if (v < 0.005f) 0f else v
                    decayed[b] = smoothed[b]
                    if (decayed[b] > 0f) anyActive = true
                }
                rollingPeak = (rollingPeak * 0.94f).coerceAtLeast(0.18f)
                _spectrumFlow.value = if (anyActive) decayed else ZERO_BANDS
                return
            }

            framesSinceLastFftEmit += frameCount
            val minFramesBetweenFft = (currentSampleRate * 0.044f).toInt().coerceAtLeast(FFT_SIZE)
            if (hasEmittedFft && framesSinceLastFftEmit < minFramesBetweenFft) {
                return
            }
            framesSinceLastFftEmit = 0
            hasEmittedFft = true
        }

        // Load latest 512 samples in bit-reversed order with Hann window (zero-padded if ring not yet full)
        val activeLen = ringFilledCount.coerceAtMost(FFT_SIZE)
        val startPos = (ringWritePos - activeLen + FFT_SIZE) and (FFT_SIZE - 1)
        val padOffset = FFT_SIZE - activeLen
        for (n in 0 until FFT_SIZE) {
            val dest = bitRev[n]
            val sample = if (n < padOffset) {
                0f
            } else {
                val ringIdx = (startPos + (n - padOffset)) and (FFT_SIZE - 1)
                monoRing[ringIdx] * hannWindow[n]
            }
            fftRe[dest] = sample
            fftIm[dest] = 0f
        }

        computeFft512()

        // Aggregate real FFT bin magnitudes into 16 logarithmic frequency bands with perceptual tilt
        val normFactor = (FFT_SIZE * 0.25f)
        var framePeak = 0f
        for (b in 0 until BAND_COUNT) {
            val sBin = bandStartBin[b]
            val eBin = bandEndBin[b]
            var sumSq = 0f
            var maxBinMag = 0f
            var count = 0
            for (k in sBin..eBin) {
                val re = fftRe[k]
                val im = fftIm[k]
                val mag = sqrt(re * re + im * im) / normFactor
                sumSq += mag * mag
                if (mag > maxBinMag) maxBinMag = mag
                count++
            }
            val rmsMag = if (count > 0) sqrt(sumSq / count) else 0f
            // Blend RMS and peak energy so both narrow vocal harmonics and broad percussion stay crisp
            val tilted = (0.55f * rmsMag + 0.45f * maxBinMag) * bandTiltGain[b]
            bandRawMags[b] = tilted
            if (tilted > framePeak) framePeak = tilted
        }

        // Soft adaptive peak AGC keeps full-height dynamic contrast without flattening bars into a brick wall
        rollingPeak = max(framePeak, rollingPeak * 0.985f).coerceIn(0.16f, 2.5f)
        val agcRef = rollingPeak.coerceAtLeast(0.16f)

        var updated = false
        val next = FloatArray(BAND_COUNT)
        for (b in 0 until BAND_COUNT) {
            val normMag = (bandRawMags[b] / agcRef).coerceAtLeast(0f)
            val target = if (normMag < 0.004f) {
                0f
            } else {
                val db = (20f * log10(normMag + 1e-5f)).coerceIn(DB_FLOOR, 0f)
                val linear = (db - DB_FLOOR) / (-DB_FLOOR)
                // Gentle perceptual curve emphasizes transients & vocal syllables cleanly
                linear.pow(1.30f).coerceIn(0f, 1f)
            }

            val alpha = if (target > smoothed[b]) 0.72f else 0.36f
            smoothed[b] = smoothed[b] * (1f - alpha) + target * alpha
            if (smoothed[b] < 0.006f) smoothed[b] = 0f
            next[b] = smoothed[b]
            if (next[b] > 0f) updated = true
        }
        _spectrumFlow.value = if (updated) next else ZERO_BANDS
    }

    override fun onFlush() {
        for (ch in 0 until MAX_CHANNELS) {
            for (b in 0 until NUM_EQ_BANDS) eqStates[ch][b].reset()
            bassStates[ch].reset()
        }
        monoRing.fill(0f)
        ringWritePos = 0
        ringFilledCount = 0
        rollingPeak = 0.22f
        framesSinceLastFftEmit = 0
        hasEmittedFft = false
    }

    override fun onReset() {
        onFlush()
        resetSpectrum()
    }
}
