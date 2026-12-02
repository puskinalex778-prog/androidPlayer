package com.aura.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import com.aura.player.playback.AudioEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class VisualizerType(val title: String) {
    BARS("Спектр"),
    PARTY("Party"),
    LEDS_62("62 LED"),
    PIXELS("Пиксели"),
    WAVE("Волна"),
    RADIAL("Кольцо"),
    LED_VU("LED-дека"),
    PARTICLES("Энергия"),
    MIRROR("Горизонт"),
    BAND("Рок-банда"),
    RHYTHM("Ритм-круги");

    fun next(): VisualizerType = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromName(name: String): VisualizerType = entries.firstOrNull { it.name == name } ?: BARS
    }
}

/**
 * Единая сдержанная цветовая иерархия для всех визуализаций:
 * глубокий базовый цвет -> основной тон -> бирюзовый/светлый акцент -> редкий почти белый пик.
 */
internal class VizPalette(accent: Color, accent2: Color) {
    val bgDeep = Color(0xFF060911)
    val deep: Color
    val mid: Color
    val bright: Color
    val peak: Color

    init {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(accent.toArgb(), hsv)
        if (hsv[1] < 0.08f) {
            // Монохромная тема
            deep = Color(0xFF334155)
            mid = Color(0xFF94A3B8)
            bright = Color(0xFFCBD5E1)
            peak = Color(0xFFF8FAFC)
        } else {
            val baseHue = hsv[0]
            val deepHue = if (baseHue in 190f..265f) (baseHue + 8f) % 360f else baseHue
            val brightHue = (baseHue - 24f + 360f) % 360f
            deep = Color.hsv(deepHue, hsv[1].coerceAtLeast(0.84f), 0.66f)
            mid = lerp(accent, accent2, 0.35f)
            bright = Color.hsv(brightHue, (hsv[1] * 0.92f).coerceIn(0.68f, 0.92f), 0.96f)
            peak = lerp(bright, Color.White, 0.85f)
        }
    }

    /** Цвет по частотной оси: 0 = бас (глубокий), 0.5 = середина, 1 = верх (светлый/бирюзовый). */
    fun freq(pos01: Float): Color {
        val t = pos01.coerceIn(0f, 1f)
        return if (t < 0.48f) lerp(deep, mid, t / 0.48f) else lerp(mid, bright, (t - 0.48f) / 0.52f)
    }

    /** Цвет по амплитуде с редким почти белым акцентом на самых пиках. */
    fun amp(level01: Float): Color {
        val t = level01.coerceIn(0f, 1f)
        return when {
            t < 0.48f -> lerp(deep, mid, t / 0.48f)
            t < 0.86f -> lerp(mid, bright, (t - 0.48f) / 0.38f)
            else -> lerp(bright, peak, (t - 0.86f) / 0.14f)
        }
    }
}

internal class EnergyParticle(
    val layer: Int, // 0 = крупные (бас), 1 = средние (середина), 2 = пыль/искры (высокие)
    val baseRadiusFrac: Float,
    var angle: Float,
    val orbitSpeed: Float,
    val phaseOffset: Float,
    val sizeSeed: Float,
) {
    var radOffset = 0f
    var radVel = 0f
    var glow = 0f
    val trailX = FloatArray(4)
    val trailY = FloatArray(4)
    var trailCount = 0
}

internal class FrequencyAnalyzer(val bands: Int) {
    private val n = 1024
    private val buf = FloatArray(n)
    private val re = FloatArray(n)
    private val im = FloatArray(n)
    private val window = FloatArray(n) { (0.5f - 0.5f * cos(2 * PI * it / (n - 1))).toFloat() }
    private val rawLevels = FloatArray(bands)

    val levels = FloatArray(bands)
    val peaks = FloatArray(bands)
    private val peakHold = FloatArray(bands)
    private val peakVel = FloatArray(bands)

    // Точная 24-полосная матрица для LED-деки (24x12)
    val bands24 = 24
    private val raw24 = FloatArray(bands24)
    val levels24 = FloatArray(bands24)
    val peaks24 = FloatArray(bands24)
    private val peakHold24 = FloatArray(bands24)
    private val peakVel24 = FloatArray(bands24)
    val sparkMatrix = FloatArray(bands24 * 12)

    // Физика пиксельных искр
    val sparkY = FloatArray(bands)
    val sparkTrailY = FloatArray(bands)
    val sparkV = FloatArray(bands)

    // 62 светодиода с аналоговым послесвечением
    val leds62 = FloatArray(62)
    val ledAfterglow62 = FloatArray(62)
    val ledPeaks62 = FloatArray(62)

    // Горизонтально текущая история звуковой волны (для «Волны»)
    val streamLen = 132
    val streamMain = FloatArray(streamLen)
    private var streamScrollAcc = 0f
    var streamFrac = 0f
        private set
    private var waveSampleFilter = 0f
    private var waveSubPhase = 0f

    // Переиспользуемые Path для отрисовки без лишних аллокаций
    val pathMain = Path()
    val pathFill = Path()
    val pathBack1 = Path()
    val pathBack2 = Path()

    // Три слоя частиц для «Энергии»
    val particles: List<EnergyParticle> = buildList {
        val rnd = Random(42)
        // 7 крупных частиц (управляются басом)
        for (i in 0 until 7) {
            add(
                EnergyParticle(
                    layer = 0,
                    baseRadiusFrac = 0.20f + rnd.nextFloat() * 0.36f,
                    angle = (i.toFloat() / 7f) * 2f * PI.toFloat() + rnd.nextFloat() * 0.45f,
                    orbitSpeed = (if (i % 2 == 0) 1f else -1f) * (0.08f + rnd.nextFloat() * 0.06f),
                    phaseOffset = rnd.nextFloat() * 6.28f,
                    sizeSeed = 0.85f + rnd.nextFloat() * 0.30f,
                )
            )
        }
        // 16 средних частиц (закручиваются серединой)
        for (i in 0 until 16) {
            add(
                EnergyParticle(
                    layer = 1,
                    baseRadiusFrac = 0.26f + rnd.nextFloat() * 0.56f,
                    angle = (i.toFloat() / 16f) * 2f * PI.toFloat() + rnd.nextFloat() * 0.35f,
                    orbitSpeed = 0.16f + rnd.nextFloat() * 0.16f,
                    phaseOffset = rnd.nextFloat() * 6.28f,
                    sizeSeed = 0.8f + rnd.nextFloat() * 0.4f,
                )
            )
        }
        // 28 мелких светящихся искр-пылинок (подпитываются высокими частотами)
        for (i in 0 until 28) {
            add(
                EnergyParticle(
                    layer = 2,
                    baseRadiusFrac = 0.18f + rnd.nextFloat() * 0.72f,
                    angle = rnd.nextFloat() * 6.28f,
                    orbitSpeed = (if (i % 3 == 0) -1f else 1f) * (0.28f + rnd.nextFloat() * 0.36f),
                    phaseOffset = rnd.nextFloat() * 6.28f,
                    sizeSeed = 0.7f + rnd.nextFloat() * 0.6f,
                )
            )
        }
    }

    var bass = 0f
    var mid = 0f
    var high = 0f
    var energy = 0f
    var peakEnergy = 0f
    var phase = 0f
    var bassHit = 0f
    var bassPulse = 0f
    var strobeFlash = 0f
    var partyHue = 205f

    // 3 частотных канала для сцены «Рок-банда»: барабаны (Таракан), вокал (Кот), гитара (Белый крыс)
    var drumsLevel = 0f
    var drumKick = 0f
    var drumSnare = 0f
    var drumLeftStick = 0f
    var drumRightStick = 0f
    private var drumSideToggle = false
    var vocalLevel = 0f
    var vocalMouth = 0f
    var vocalNotePhase = 0f
    var guitarLevel = 0f
    var guitarStrum = 0f
    var guitarPhase = 0f
    private var prevSnareRaw = 0f
    private var prevGuitarRaw = 0f

    // Живой медианный детектор темпа (BPM) по ударам баса
    private val bpmIntervals = FloatArray(8)
    private var bpmCount = 0
    private var bpmIdx = 0
    private var lastBeatNs = 0L
    private var smoothBpm = 0f

    private var agcPeak = 0.55f
    private var agc24 = 0.55f
    private var bassAvg = 0f
    private var prevHigh = 0f
    private var prevTimeNs = 0L
    private var trailTickAcc = 0f
    private val sparkRnd = Random(1337)

    private val edges = buildEdges(bands)
    private val edges24 = buildEdges(bands24)

    private fun buildEdges(count: Int) = IntArray(count + 1) { i ->
        val fMin = 38.0
        val fMax = 15500.0
        val f = fMin * (fMax / fMin).pow(i / count.toDouble())
        (f / 44100.0 * n).toInt().coerceIn(1, n / 2 - 1)
    }

    fun update(active: Boolean, frameNs: Long) {
        val dt = if (prevTimeNs == 0L) 0.016f else ((frameNs - prevTimeNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
        prevTimeNs = frameNs

        var rms = 0f
        if (active) {
            AudioEngine.fx.snapshot(buf, AudioEngine.effectiveVizDelayMs())
            var sumSq = 0f
            for (i in 0 until n) {
                val s = buf[i]
                sumSq += s * s
                re[i] = s * window[i]
                im[i] = 0f
            }
            rms = kotlin.math.sqrt(sumSq / n)
            fft(re, im)
        }

        // Шумовой порог + реальная динамика громкости: в тишине колонки опускаются в 0, на пиках сохраняется запас
        val rmsGate = ((rms - 0.004f) * 8.5f).coerceIn(0f, 1f)
        val loudnessScale = if (active && rms > 0.004f) rmsGate.pow(0.52f) else 0f

        var rawMax = 0f
        for (b in 0 until bands) {
            var raw = 0f
            if (active && loudnessScale > 0.01f) {
                val a = edges[b]
                val e = max(edges[b + 1], a + 1)
                var peak = 0f
                for (k in a until e) peak = max(peak, hypot(re[k], im[k]))
                val db = 20f * ln(peak + 1e-6f) / ln(10f)
                val tilt = (b.toFloat() / bands) * 6.0f
                raw = ((db + 12f + tilt) / 42f).coerceIn(0f, 1f)
            }
            rawLevels[b] = raw
            if (raw > rawMax) rawMax = raw
        }
        agcPeak = max(rawMax, agcPeak * exp(-dt * 0.45f)).coerceAtLeast(0.42f)

        var rawMax24 = 0f
        for (b in 0 until bands24) {
            var raw = 0f
            if (active && loudnessScale > 0.01f) {
                val a = edges24[b]
                val e = max(edges24[b + 1], a + 1)
                var peak = 0f
                for (k in a until e) peak = max(peak, hypot(re[k], im[k]))
                val db = 20f * ln(peak + 1e-6f) / ln(10f)
                val tilt = (b.toFloat() / bands24) * 6.0f
                raw = ((db + 12f + tilt) / 42f).coerceIn(0f, 1f)
            }
            raw24[b] = raw
            if (raw > rawMax24) rawMax24 = raw
        }
        agc24 = max(rawMax24, agc24 * exp(-dt * 0.45f)).coerceAtLeast(0.42f)

        val atkFactor = 1f - exp(-dt * 36f)
        val decFactor = 1f - exp(-dt * 14.5f)

        var bSum = 0f
        var mSum = 0f
        var hSum = 0f
        val bEnd = (bands * 0.22f).toInt().coerceAtLeast(1)
        val mEnd = (bands * 0.65f).toInt().coerceAtLeast(bEnd + 1)

        for (b in 0 until bands) {
            val norm = if (active) {
                val x = ((rawLevels[b] / agcPeak).coerceIn(0f, 1f)).pow(1.32f) * loudnessScale
                softCap(x * 1.12f)
            } else 0f

            val cur = if (norm > levels[b]) {
                levels[b] + (norm - levels[b]) * atkFactor
            } else {
                levels[b] + (norm - levels[b]) * decFactor
            }
            levels[b] = cur

            // Баллистика пиков с коротким зависанием и быстрым плавным падением
            if (cur >= peaks[b]) {
                peaks[b] = cur
                peakHold[b] = 0.08f
                peakVel[b] = 0f
            } else if (peakHold[b] > 0f) {
                peakHold[b] = (peakHold[b] - dt).coerceAtLeast(0f)
            } else {
                peakVel[b] += dt * 3.4f
                peaks[b] = (peaks[b] - peakVel[b] * dt).coerceAtLeast(cur)
            }

            // Физика пиксельных искр
            sparkTrailY[b] = sparkTrailY[b] * exp(-dt * 12f) + sparkY[b] * (1f - exp(-dt * 12f))
            if (cur > sparkY[b] + 0.035f) {
                sparkY[b] = cur
                sparkV[b] = 0.45f + (cur - sparkY[b]).coerceAtLeast(0f) * 1.1f
            } else {
                sparkY[b] += sparkV[b] * dt
                sparkV[b] -= 2.2f * dt
                if (sparkY[b] < cur) {
                    sparkY[b] = cur
                    sparkV[b] = 0f
                }
                if (sparkY[b] > 0.98f) {
                    sparkY[b] = 0.98f
                    sparkV[b] = -0.25f
                }
            }

            when {
                b < bEnd -> bSum += cur
                b < mEnd -> mSum += cur
                else -> hSum += cur
            }
        }

        // Обновление 24 полос и матрицы искр для LED-деки
        for (b in 0 until bands24) {
            val norm = if (active) {
                val x = ((raw24[b] / agc24).coerceIn(0f, 1f)).pow(1.28f) * loudnessScale
                softCap(x * 1.15f)
            } else 0f
            levels24[b] = if (norm > levels24[b]) {
                levels24[b] + (norm - levels24[b]) * atkFactor
            } else {
                levels24[b] + (norm - levels24[b]) * decFactor
            }
            val lvl = levels24[b]
            if (lvl >= peaks24[b]) {
                peaks24[b] = lvl
                peakHold24[b] = 0.08f
                peakVel24[b] = 0f
            } else if (peakHold24[b] > 0f) {
                peakHold24[b] = (peakHold24[b] - dt).coerceAtLeast(0f)
            } else {
                peakVel24[b] += dt * 3.2f
                peaks24[b] = (peaks24[b] - peakVel24[b] * dt).coerceAtLeast(lvl)
            }

            // Плавное затухание и зажигание искр в этой частотной полосе
            val sparkDecay = exp(-dt * 5.8f)
            for (r in 0 until 12) {
                val idx = b * 12 + r
                sparkMatrix[idx] *= sparkDecay
            }
            if (active && lvl > 0.09f) {
                val maxRow = (lvl * 11.5f).toInt().coerceIn(0, 11)
                if (sparkRnd.nextFloat() < lvl * 0.72f + (if (b < 8) bassHit * 0.35f else 0f)) {
                    val row = sparkRnd.nextInt(maxRow + 1)
                    sparkMatrix[b * 12 + row] = (0.65f + lvl * 0.35f).coerceIn(0f, 1f)
                }
                if (peaks24[b] > 0.32f && sparkRnd.nextFloat() < 0.22f) {
                    val pRow = (peaks24[b] * 11f).toInt().coerceIn(0, 11)
                    sparkMatrix[b * 12 + pRow] = 1f
                }
            }
        }

        bass = bSum / bEnd
        mid = mSum / (mEnd - bEnd)
        high = hSum / max(1, bands - mEnd)
        energy = (bass * 0.50f + mid * 0.35f + high * 0.15f).coerceIn(0f, 1f)
        peakEnergy = if (energy >= peakEnergy) energy else (peakEnergy - dt * 0.48f).coerceAtLeast(0f)

        // Детектор басового удара (быстрая атака, мягкий спад) + живой BPM-счётчик
        bassAvg = bassAvg * exp(-dt * 3.5f) + bass * (1f - exp(-dt * 3.5f))
        val bassJump = bass - bassAvg
        if (active && bassJump > 0.065f && bass > 0.22f) {
            bassHit = max(bassHit, ((bassJump * 5.5f).coerceIn(0.45f, 1f)))
            partyHue = (partyHue + 28f) % 360f
            if (bassJump > 0.08f && bass > 0.25f) {
                val sinceLastMs = (frameNs - lastBeatNs) / 1_000_000L
                if (lastBeatNs > 0L && sinceLastMs in 280L..1150L) {
                    bpmIntervals[bpmIdx] = sinceLastMs / 1000f
                    bpmIdx = (bpmIdx + 1) % bpmIntervals.size
                    if (bpmCount < bpmIntervals.size) bpmCount++
                    if (bpmCount >= 4) {
                        val sorted = bpmIntervals.copyOf(bpmCount).also { it.sort() }
                        val med = sorted[bpmCount / 2]
                        var rawBpm = 60f / med
                        while (rawBpm < 68f) rawBpm *= 2f
                        while (rawBpm > 188f) rawBpm *= 0.5f
                        smoothBpm = if (smoothBpm < 40f) rawBpm else smoothBpm * 0.78f + rawBpm * 0.22f
                        val rounded = smoothBpm.toInt()
                        if (abs(AudioEngine.liveBpm.value - rounded) >= 2 || AudioEngine.liveBpm.value == 0) {
                            AudioEngine.liveBpm.value = rounded
                        }
                    }
                    lastBeatNs = frameNs
                } else if (lastBeatNs == 0L || sinceLastMs > 1150L) {
                    lastBeatNs = frameNs
                }
            }
        } else {
            bassHit *= exp(-dt * 7.5f)
        }
        bassPulse = bassPulse + ((bass * 0.6f + bassHit * 0.4f) - bassPulse) * (1f - exp(-dt * 16f))

        val highDelta = high - prevHigh
        if (active && (bassJump > 0.11f || highDelta > 0.13f) && energy > 0.38f) {
            strobeFlash = 1f
        } else {
            strobeFlash *= exp(-dt * 12f)
        }
        prevHigh = high

        // 62 LED с аналоговым послесвечением
        for (i in 0 until 62) {
            val halfIdx = if (i < 31) i else (61 - i)
            val normPos = halfIdx / 30f
            val bandIdx = (normPos * (bands - 1)).toInt().coerceIn(0, bands - 1)
            val beatLit = if (normPos <= energy * 1.05f) 0.86f else 0f
            val target = max(beatLit, levels[bandIdx]).coerceIn(0f, 1f)
            leds62[i] = if (target > leds62[i]) {
                leds62[i] + (target - leds62[i]) * atkFactor
            } else {
                leds62[i] + (target - leds62[i]) * (1f - exp(-dt * 5.2f))
            }
            ledAfterglow62[i] = max(leds62[i], ledAfterglow62[i] * exp(-dt * 2.4f))
            ledPeaks62[i] = if (leds62[i] >= ledPeaks62[i]) leds62[i] else (ledPeaks62[i] - dt * 0.55f).coerceAtLeast(0f)
        }

        // Обновление горизонтально текущей истории звука для «Волны»
        updateWaveStream(active, dt, rms)

        // Обновление 3 слоёв частиц для «Энергии»
        updateParticles(active, dt)

        // Разделение на 3 инструментальные партии для сцены «Рок-банда» (Барабаны / Вокал / Гитара)
        updateBandChannels(active && loudnessScale > 0.02f, dt, loudnessScale)

        phase += dt * (1.25f + bass * 2.1f)
        if (active) partyHue = (partyHue + dt * (12f + mid * 38f)) % 360f
    }

    private fun updateBandChannels(hasSound: Boolean, dt: Float, loud: Float) {
        if (!hasSound) {
            val dec = exp(-dt * 9f)
            drumsLevel *= dec; drumKick *= dec; drumSnare *= dec
            drumLeftStick *= dec; drumRightStick *= dec
            vocalLevel *= dec; vocalMouth *= dec
            guitarLevel *= dec; guitarStrum *= dec
            return
        }

        // 1. Барабаны и бас (43..172 Гц бочка + транзиенты 2200..6500 Гц малый/тарелки)
        var kickBin = 0f
        for (k in 1..4) kickBin = max(kickBin, hypot(re[k], im[k]))
        var snareBin = 0f
        for (k in 50..150) snareBin += hypot(re[k], im[k])
        snareBin /= 100f

        val kickRaw = (((20f * ln(kickBin + 1e-6f) / ln(10f) + 10f) / 40f).coerceIn(0f, 1f) * loud)
        val snareRaw = (((20f * ln(snareBin + 1e-6f) / ln(10f) + 18f) / 38f).coerceIn(0f, 1f) * loud)
        val snareJump = (snareRaw - prevSnareRaw).coerceAtLeast(0f)
        prevSnareRaw = prevSnareRaw * 0.65f + snareRaw * 0.35f

        val kickTrigger = bassHit > 0.30f || kickRaw > drumsLevel + 0.14f
        if (kickTrigger && kickRaw > 0.22f) {
            drumKick = max(drumKick, (0.55f + kickRaw * 0.45f).coerceIn(0f, 1f))
            drumSideToggle = !drumSideToggle
            if (drumSideToggle) drumLeftStick = 1f else drumRightStick = 1f
        } else {
            drumKick *= exp(-dt * 12f)
        }

        if (snareJump > 0.08f && snareRaw > 0.18f) {
            drumSnare = max(drumSnare, (0.55f + snareJump * 3.5f).coerceIn(0f, 1f))
            drumRightStick = max(drumRightStick, 0.95f)
            if (drumKick > 0.4f) drumLeftStick = max(drumLeftStick, 0.9f)
        } else {
            drumSnare *= exp(-dt * 13f)
        }
        drumLeftStick *= exp(-dt * 10f)
        drumRightStick *= exp(-dt * 10f)
        val targetDrums = max(kickRaw * 0.92f, max(drumKick, drumSnare * 0.85f)).coerceIn(0f, 1f)
        drumsLevel += (targetDrums - drumsLevel) * (1f - exp(-dt * (if (targetDrums > drumsLevel) 24f else 10f)))

        // 2. Вокальный диапазон (300..1150 Гц основная форманта + 1800..3300 Гц присутствие голоса)
        var vLow = 0f
        for (k in 7..26) vLow += hypot(re[k], im[k])
        vLow /= 20f
        var vPres = 0f
        for (k in 42..76) vPres += hypot(re[k], im[k])
        vPres /= 35f
        val vCore = (((20f * ln(vLow + 1e-6f) / ln(10f) + 14f) / 38f).coerceIn(0f, 1f))
        val vAir = (((20f * ln(vPres + 1e-6f) / ln(10f) + 20f) / 36f).coerceIn(0f, 1f))
        // Изоляция вокала: голос проявляется, когда форманты выражены относительно глухого баса
        val vocalFocus = (vCore * 0.62f + vAir * 0.38f) * loud
        val vocalGate = ((vocalFocus - kickRaw * 0.22f - 0.14f) * 1.55f).coerceIn(0f, 1f)
        vocalLevel += (vocalGate - vocalLevel) * (1f - exp(-dt * (if (vocalGate > vocalLevel) 20f else 11f)))
        val mouthTarget = if (vocalLevel > 0.12f) (vocalLevel * (0.75f + 0.25f * sin(phase * 6.5f))).coerceIn(0f, 1f) else 0f
        vocalMouth += (mouthTarget - vocalMouth) * (1f - exp(-dt * 22f))
        if (vocalLevel > 0.14f) vocalNotePhase += dt * (1.2f + vocalLevel * 1.6f)

        // 3. Гитарный диапазон (170..650 Гц корпус/рифф + 1100..3800 Гц струнные гармоники)
        var gBody = 0f
        for (k in 4..15) gBody += hypot(re[k], im[k])
        gBody /= 12f
        var gHarm = 0f
        for (k in 26..88) gHarm += hypot(re[k], im[k])
        gHarm /= 63f
        val gRaw = ((((20f * ln(gBody + 1e-6f) / ln(10f) + 13f) / 38f).coerceIn(0f, 1f) * 0.50f) +
            (((20f * ln(gHarm + 1e-6f) / ln(10f) + 19f) / 36f).coerceIn(0f, 1f) * 0.50f)) * loud
        val gJump = (gRaw - prevGuitarRaw).coerceAtLeast(0f)
        prevGuitarRaw = prevGuitarRaw * 0.72f + gRaw * 0.28f
        val guitarGate = ((gRaw - 0.13f) * 1.45f).coerceIn(0f, 1f)
        guitarLevel += (guitarGate - guitarLevel) * (1f - exp(-dt * (if (guitarGate > guitarLevel) 22f else 10f)))
        if (gJump > 0.045f && guitarLevel > 0.14f) {
            guitarStrum = max(guitarStrum, (0.55f + gJump * 5.5f).coerceIn(0f, 1f))
        } else {
            guitarStrum *= exp(-dt * 9.5f)
        }
        if (guitarLevel > 0.12f) guitarPhase += dt * (4.5f + guitarLevel * 8.5f + guitarStrum * 6f)
    }

    private fun updateWaveStream(active: Boolean, dt: Float, rms: Float) {
        val flowSpeed = if (active) 44f + energy * 18f else 22f
        streamScrollAcc += dt * flowSpeed

        // Формируем свежее плавное сглаженное значение звукового сигнала для ленты
        var freshVal = 0f
        if (active) {
            var acc = 0f
            val span = 48
            val start = n - span
            for (i in start until n) acc += buf[i]
            val meanRecent = acc / span
            waveSubPhase += dt * (11f + mid * 24f + bass * 14f)
            val ampEnv = softCap((rms * 3.1f + energy * 0.45f)).coerceIn(0f, 0.92f)
            val harmonic = sin(waveSubPhase) * 0.62f + sin(waveSubPhase * 1.9f + 0.7f) * 0.25f + meanRecent * 2.6f
            freshVal = tanh(harmonic * (0.45f + ampEnv * 1.15f)) * 0.85f
        }
        waveSampleFilter = waveSampleFilter * 0.55f + freshVal * 0.45f

        var steps = streamScrollAcc.toInt()
        if (steps > 4) steps = 4
        streamScrollAcc -= steps
        streamFrac = streamScrollAcc.coerceIn(0f, 1f)

        repeat(steps) {
            for (i in 0 until streamLen - 1) {
                streamMain[i] = streamMain[i + 1]
            }
            streamMain[streamLen - 1] = waveSampleFilter
        }
        if (steps == 0 && !active) {
            for (i in 0 until streamLen) streamMain[i] *= exp(-dt * 4f)
        }
    }

    private fun updateParticles(active: Boolean, dt: Float) {
        trailTickAcc += dt
        val pushTrail = trailTickAcc >= 0.022f
        if (pushTrail) trailTickAcc = 0f

        for (p in particles) {
            when (p.layer) {
                0 -> {
                    // Крупные — реагируют на удар баса (небольшой разлёт от центра + возврат)
                    if (active && bassHit > 0.35f) {
                        p.radVel += bassHit * 0.42f * dt * 8f
                    }
                    val springForce = -p.radOffset * 14f
                    p.radVel = (p.radVel + springForce * dt) * exp(-dt * 4.5f)
                    p.radOffset = (p.radOffset + p.radVel * dt).coerceIn(-0.08f, 0.26f)
                    p.angle += p.orbitSpeed * dt * (if (active) 1f + bass * 0.6f else 0.25f)
                    p.glow = if (active) (0.35f + bass * 0.55f + bassHit * 0.25f).coerceIn(0.25f, 1f) else p.glow * exp(-dt * 3f)
                }
                1 -> {
                    // Средние — закручиваются потоком середины
                    val spin = if (active) (0.35f + mid * 2.2f) else 0.15f
                    p.angle += p.orbitSpeed * spin * dt
                    p.radOffset = sin(phase * 0.7f + p.phaseOffset) * (0.04f + mid * 0.06f)
                    p.glow = if (active) (0.28f + mid * 0.62f).coerceIn(0.2f, 0.95f) else p.glow * exp(-dt * 3.5f)
                }
                else -> {
                    // Мелкая пыль/искры — активируются высокими частотами
                    val speed = if (active) (0.45f + high * 2.8f + mid * 0.6f) else 0.12f
                    p.angle += p.orbitSpeed * speed * dt
                    p.radOffset = cos(phase * 1.1f + p.phaseOffset) * (0.03f + high * 0.09f)
                    val targetGlow = if (active) (0.12f + high * 0.88f).coerceIn(0.10f, 1f) else 0f
                    p.glow += (targetGlow - p.glow) * (1f - exp(-dt * 12f))
                }
            }

            val r = (p.baseRadiusFrac + p.radOffset).coerceIn(0.06f, 0.94f)
            val nx = cos(p.angle) * r
            val ny = sin(p.angle) * r

            if (!p.trailReadyInit) {
                for (k in 0 until 4) {
                    p.trailX[k] = nx
                    p.trailY[k] = ny
                }
                p.trailCount = 4
            } else if (pushTrail) {
                for (k in 3 downTo 1) {
                    p.trailX[k] = p.trailX[k - 1]
                    p.trailY[k] = p.trailY[k - 1]
                }
                p.trailX[0] = nx
                p.trailY[0] = ny
            } else {
                p.trailX[0] = nx
                p.trailY[0] = ny
            }
        }
    }

    private val EnergyParticle.trailReadyInit: Boolean
        get() = trailCount >= 4

    private fun softCap(x: Float): Float = if (x <= 0f) 0f else x / (1f + x * 0.22f)

    private fun fft(x: FloatArray, y: FloatArray) {
        val n = x.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) {
                var t = x[i]; x[i] = x[j]; x[j] = t
                t = y[i]; y[i] = y[j]; y[j] = t
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2 * PI / len
            val wr = cos(ang).toFloat()
            val wi = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var cr = 1f
                var ci = 0f
                for (k in 0 until len / 2) {
                    val ur = x[i + k]; val ui = y[i + k]
                    val vr = x[i + k + len / 2] * cr - y[i + k + len / 2] * ci
                    val vi = x[i + k + len / 2] * ci + y[i + k + len / 2] * cr
                    x[i + k] = ur + vr; y[i + k] = ui + vi
                    x[i + k + len / 2] = ur - vr; y[i + k + len / 2] = ui - vi
                    val nr = cr * wr - ci * wi
                    ci = cr * wi + ci * wr
                    cr = nr
                }
                i += len
            }
            len = len shl 1
        }
    }
}

@Composable
internal fun AudioVisualizer(
    type: VisualizerType,
    playing: Boolean,
    modifier: Modifier = Modifier,
    bands: Int = 36,
    large: Boolean = false,
    ledDeckSparks: Boolean = false,
    interactiveGame: Boolean = false,
    gameResetKey: Int = 0,
    onHudUpdate: ((RhythmHudSnapshot) -> Unit)? = null,
    onBeat: (Float) -> Unit = {},
) {
    val c = LocalAura.current
    val analyzer = remember(bands) { FrequencyAnalyzer(bands) }
    val horizonGame = remember { HorizonNoteGame() }
    val circleGame = remember { CircleRhythmGame() }
    val palette = remember(c.accent, c.accent2) { VizPalette(c.accent, c.accent2) }
    var tick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(gameResetKey, type, interactiveGame) {
        if (gameResetKey > 0) {
            horizonGame.resetScore()
            circleGame.resetScore()
            onHudUpdate?.invoke(RhythmHudSnapshot())
        }
    }

    LaunchedEffect(playing, bands, type, interactiveGame) {
        var prevNs = 0L
        var hudTick = 0
        while (true) {
            withFrameNanos { frameNs ->
                val dt = if (prevNs == 0L) 0.016f else ((frameNs - prevNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                prevNs = frameNs
                tick = frameNs
                val fresh = System.nanoTime() - AudioEngine.fx.lastWriteNs < 420_000_000L
                val activeAudio = playing && fresh
                analyzer.update(activeAudio, frameNs)
                if (type == VisualizerType.MIRROR) {
                    horizonGame.update(analyzer, dt, activeAudio, interactiveGame && large)
                } else if (type == VisualizerType.RHYTHM) {
                    circleGame.update(analyzer, dt, activeAudio, interactiveGame && large)
                }
                hudTick++
                if (onHudUpdate != null && large && interactiveGame && hudTick % 3 == 0) {
                    if (type == VisualizerType.MIRROR) onHudUpdate(horizonGame.snapshot())
                    else if (type == VisualizerType.RHYTHM) onHudUpdate(circleGame.snapshot())
                }
                onBeat(analyzer.bassPulse)
            }
            if (!playing && !interactiveGame &&
                analyzer.levels.all { it < 0.008f } && analyzer.peaks.all { it < 0.008f } &&
                analyzer.leds62.all { it < 0.008f } && analyzer.ledAfterglow62.all { it < 0.008f } &&
                analyzer.strobeFlash < 0.008f && analyzer.bassHit < 0.008f &&
                analyzer.drumsLevel < 0.008f && analyzer.vocalLevel < 0.008f && analyzer.guitarLevel < 0.008f
            ) break
        }
    }

    val touchMod = if (large && interactiveGame && (type == VisualizerType.MIRROR || type == VisualizerType.RHYTHM)) {
        Modifier.pointerInput(type, interactiveGame) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent()
                    if (ev.type == PointerEventType.Press) {
                        for (ch in ev.changes) {
                            if (ch.pressed && !ch.previousPressed) {
                                ch.consume()
                                val pos = ch.position
                                val sw = size.width.toFloat()
                                val sh = size.height.toFloat()
                                if (type == VisualizerType.MIRROR) {
                                    horizonGame.onTap(pos.x, pos.y, sw, sh)
                                    onHudUpdate?.invoke(horizonGame.snapshot())
                                } else {
                                    circleGame.onTap(pos.x, pos.y, sw, sh)
                                    onHudUpdate?.invoke(circleGame.snapshot())
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(modifier.then(touchMod)) {
        tick
        if (large) {
            // Единый чистый глубокий тёмный фон с минимальной атмосферной глубиной в центре
            drawRoundRect(palette.bgDeep, Offset.Zero, size, CornerRadius(14f))
            val bgCenter = Offset(size.width * 0.5f, size.height * 0.5f)
            val rad = max(size.width, size.height) * 0.62f
            drawCircle(
                Brush.radialGradient(
                    listOf(palette.deep.copy(alpha = 0.08f + analyzer.bassPulse * 0.04f), Color.Transparent),
                    bgCenter,
                    rad,
                ),
                rad,
                bgCenter,
            )
        }
        clipRect {
            when (type) {
                VisualizerType.BARS -> drawBarsPro(analyzer, palette, large)
                VisualizerType.PARTY -> drawPartyPro(analyzer, palette, large)
                VisualizerType.LEDS_62 -> draw62LedsPro(analyzer, palette, large)
                VisualizerType.PIXELS -> drawPixelsPro(analyzer, palette, large)
                VisualizerType.WAVE -> drawFlowingWave(analyzer, palette, large)
                VisualizerType.RADIAL -> drawRadialPro(analyzer, palette, large)
                VisualizerType.LED_VU -> drawLedDeckPro(analyzer, palette, large, ledDeckSparks)
                VisualizerType.PARTICLES -> drawEnergyCloud(analyzer, palette, large)
                VisualizerType.MIRROR -> drawHorizonWithNotes(analyzer, palette, large, horizonGame, interactiveGame && large)
                VisualizerType.BAND -> drawRockBand(analyzer, palette, large)
                VisualizerType.RHYTHM -> drawCircleRhythmGame(analyzer, palette, large, circleGame, interactiveGame && large)
            }
        }
    }
}
