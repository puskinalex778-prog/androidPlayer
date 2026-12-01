package com.aura.player.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class TrackAnalysis(
    val uri: String,
    val overallBpm: Int,     // 0 если не удалось определить
    val musicalKey: String,  // например "Am (8A)" или "C maj (8B)"
    val keyShort: String,    // например "Am" или "C"
)

/**
 * Анализатор аудиофайла: вычисляет общий BPM всего трека (автокорреляция огибающей энергии)
 * и музыкальную тональность (12-полутоновая хромаграмма + профили Krumhansl–Schmuckler).
 * Работает в фоновом IO-потоке на системных кодеках Android (MediaExtractor + MediaCodec).
 */
object TrackAnalyzer {

    private fun cacheFile(context: Context) = File(context.filesDir, "track_analysis.json")
    private val memCache = LinkedHashMap<String, TrackAnalysis>()

    private val noteNames = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val camelotMajor = arrayOf("8B", "3B", "10B", "5B", "12B", "7B", "2B", "9B", "4B", "11B", "6B", "1B")
    private val camelotMinor = arrayOf("5A", "12A", "7A", "2A", "9A", "4A", "11A", "6A", "1A", "8A", "3A", "10A")

    // Классические веса тональностей Krumhansl–Schmuckler
    private val majorProfile = doubleArrayOf(6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88)
    private val minorProfile = doubleArrayOf(6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17)

    @Synchronized
    fun getCached(context: Context, uri: String): TrackAnalysis? {
        memCache[uri]?.let { return it }
        try {
            val f = cacheFile(context)
            if (f.exists()) {
                val obj = JSONObject(f.readText())
                if (obj.has(uri)) {
                    val o = obj.getJSONObject(uri)
                    val a = TrackAnalysis(
                        uri = uri,
                        overallBpm = o.optInt("b"),
                        musicalKey = o.optString("k"),
                        keyShort = o.optString("s"),
                    )
                    memCache[uri] = a
                    return a
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    @Synchronized
    private fun putCached(context: Context, a: TrackAnalysis) {
        memCache[a.uri] = a
        runCatching {
            val f = cacheFile(context)
            val obj = if (f.exists()) runCatching { JSONObject(f.readText()) }.getOrDefault(JSONObject()) else JSONObject()
            obj.put(a.uri, JSONObject().apply {
                put("b", a.overallBpm)
                put("k", a.musicalKey)
                put("s", a.keyShort)
            })
            f.writeText(obj.toString())
        }
    }

    fun analyze(context: Context, uriStr: String, force: Boolean = false): TrackAnalysis? {
        if (!force) {
            getCached(context, uriStr)?.let { return it }
        }
        val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return null
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var trackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    trackIdx = i
                    format = f
                    break
                }
            }
            if (trackIdx < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1) else 2
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L

            extractor.selectTrack(trackIdx)
            // Прыгаем ближе к активной части трека (~25% от начала, но не дальше 35 сек), чтобы избежать тихого интро
            if (durationUs > 25_000_000L) {
                val seekUs = min(durationUs / 4L, 35_000_000L)
                extractor.seekTo(seekUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            // Декодируем до ~20 секунд моно-аудио с прореживанием до ~11025 Гц (быстро и точно!)
            val decimate = max(1, sampleRate / 11025)
            val effSr = sampleRate.toFloat() / decimate
            val maxSamples = (effSr * 20f).toInt().coerceAtMost(240_000)
            val mono = FloatArray(maxSamples)
            var count = 0
            var frameCounter = 0

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val startWall = System.currentTimeMillis()

            while (!outputDone && count < maxSamples && System.currentTimeMillis() - startWall < 3500L) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        val read = if (buf != null) extractor.readSampleData(buf, 0) else -1
                        if (read < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 5000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        val shorts = info.size / 2
                        var i = 0
                        while (i + channels <= shorts && count < maxSamples) {
                            var sum = 0f
                            for (c in 0 until channels) {
                                sum += outBuf.short / 32768f
                            }
                            i += channels
                            if (frameCounter % decimate == 0) {
                                mono[count++] = sum / channels
                            }
                            frameCounter++
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    break
                }
            }

            if (count < effSr * 3f) return null

            val bpm = estimateBpm(mono, count, effSr)
            val (keyFull, keyShort) = estimateKey(mono, count, effSr)
            val result = TrackAnalysis(uriStr, bpm, keyFull, keyShort)
            putCached(context, result)
            return result
        } catch (_: Exception) {
            return null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /** Глобальный BPM по автокорреляции огибающей энергии (onset strength). */
    private fun estimateBpm(samples: FloatArray, len: Int, sr: Float): Int {
        val hop = max(64, (sr * 0.02f).toInt()) // 20 мс -> 50 Гц кадров огибающей
        val frames = len / hop
        if (frames < 120) return 0
        val flux = FloatArray(frames)
        var prevE = 0f
        for (f in 0 until frames) {
            val base = f * hop
            var e = 0f
            // Простой НЧ-акцент: усредняем соседние пары для выделения бочки и ритма
            var lp = 0f
            for (k in 0 until hop) {
                lp = lp * 0.72f + samples[base + k] * 0.28f
                e += lp * lp
            }
            val rms = sqrt(e / hop)
            flux[f] = max(0f, rms - prevE)
            prevE = rms
        }

        val fps = sr / hop
        val minLag = max(8, (fps * 60f / 185f).toInt())
        val maxLag = min(frames / 2, (fps * 60f / 68f).toInt())
        if (maxLag <= minLag) return 0

        var bestLag = minLag
        var bestScore = -1.0
        for (lag in minLag..maxLag) {
            var corr = 0.0
            val lim = frames - lag
            for (i in 0 until lim) {
                corr += flux[i] * flux[i + lag]
            }
            // Лёгкое предпочтение классического музыкального диапазона 90..145 BPM
            val candBpm = 60.0 * fps / lag
            val weight = if (candBpm in 88.0..152.0) 1.12 else 1.0
            val score = (corr / lim) * weight
            if (score > bestScore) {
                bestScore = score
                bestLag = lag
            }
        }
        return (60f * fps / bestLag).toInt().coerceIn(65, 190)
    }

    /** Тональность по 12-полутоновой хромаграмме (Goertzel по 3 октавам) + Krumhansl–Schmuckler. */
    private fun estimateKey(samples: FloatArray, len: Int, sr: Float): Pair<String, String> {
        val chroma = DoubleArray(12)
        val winSize = min(4096, len)
        val numWindows = min(14, max(1, len / winSize))
        val step = max(winSize, (len - winSize) / max(1, numWindows))

        // Частоты нот C3..B5 (3 октавы: 130.8 Гц .. 987.8 Гц — основная гармония аккордов и вокала)
        for (pc in 0 until 12) {
            var pcEnergy = 0.0
            for (oct in 3..5) {
                val midi = (oct + 1) * 12 + pc
                val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
                if (freq >= sr * 0.45) continue
                val w = 2.0 * PI * freq / sr
                val coeff = 2.0 * cos(w)
                val cw = cos(w)
                val sw = sin(w)

                var octSum = 0.0
                for (wIdx in 0 until numWindows) {
                    val start = min(len - winSize, wIdx * step)
                    var s0 = 0.0
                    var s1 = 0.0
                    var s2 = 0.0
                    for (i in 0 until winSize) {
                        s0 = samples[start + i] + coeff * s1 - s2
                        s2 = s1
                        s1 = s0
                    }
                    val re = s1 - s2 * cw
                    val im = s2 * sw
                    octSum += sqrt(re * re + im * im)
                }
                pcEnergy += octSum / numWindows
            }
            chroma[pc] = pcEnergy
        }

        val sumChroma = chroma.sum()
        if (sumChroma <= 1e-6) return "—" to ""
        for (i in 0 until 12) chroma[i] /= sumChroma

        var bestName = "C maj (8B)"
        var bestShort = "C"
        var bestCorr = -999.0

        for (root in 0 until 12) {
            val cMaj = pearson(chroma, majorProfile, root)
            if (cMaj > bestCorr) {
                bestCorr = cMaj
                bestName = "${noteNames[root]} maj (${camelotMajor[root]})"
                bestShort = noteNames[root]
            }
            val cMin = pearson(chroma, minorProfile, root)
            if (cMin > bestCorr) {
                bestCorr = cMin
                bestName = "${noteNames[root]}m (${camelotMinor[root]})"
                bestShort = "${noteNames[root]}m"
            }
        }
        return bestName to bestShort
    }

    private fun pearson(chroma: DoubleArray, profile: DoubleArray, shift: Int): Double {
        var meanX = 0.0
        var meanY = 0.0
        for (i in 0 until 12) {
            meanX += chroma[(i + shift) % 12]
            meanY += profile[i]
        }
        meanX /= 12.0
        meanY /= 12.0
        var num = 0.0
        var denX = 0.0
        var denY = 0.0
        for (i in 0 until 12) {
            val dx = chroma[(i + shift) % 12] - meanX
            val dy = profile[i] - meanY
            num += dx * dy
            denX += dx * dx
            denY += dy * dy
        }
        val denom = sqrt(denX * denY)
        return if (denom > 1e-9) num / denom else 0.0
    }
}
