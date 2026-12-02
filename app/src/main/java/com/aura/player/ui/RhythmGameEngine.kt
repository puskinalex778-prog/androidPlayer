package com.aura.player.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal data class RhythmHudSnapshot(
    val score: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val accuracy: Int = 100,
    val lastJudge: String = "",
    val judgeColorArgb: Long = 0xFF38BDF8L,
)

// =================================================================================================
// 1. HORIZON 4-LANE NOTE HIGHWAY (для визуализации «Горизонт» — и визуал, и интерактивная игра!)
// =================================================================================================

internal class HighwayNote(
    var lane: Int,        // 0..3
    var z: Float,         // 0.0 (горизонт) -> 1.0 (линия удара)
    var active: Boolean,
    var hit: Boolean = false,
)

internal class LaneBurst(
    var lane: Int = 0,
    var life: Float = 0f, // 1f -> 0f
    var color: Color = Color.Cyan,
    var radiusScale: Float = 1f,
)

internal class HorizonNoteGame {
    val notes = Array(42) { HighwayNote(0, 0f, false) }
    val bursts = Array(16) { LaneBurst() }
    val laneFlash = FloatArray(4)
    val lanePress = FloatArray(4)

    var score = 0
    var combo = 0
    var maxCombo = 0
    var hits = 0
    var totalJudged = 0
    var lastJudge = ""
    var judgeTimer = 0f
    var judgeColor = Color(0xFF38BDF8)

    private var globalCd = 0f
    private val laneCd = FloatArray(4)
    private var prevMid = 0f
    private var prevHigh = 0f
    private var prevVocal = 0f
    private val rnd = Random(77)

    fun resetScore() {
        score = 0; combo = 0; maxCombo = 0; hits = 0; totalJudged = 0
        lastJudge = ""; judgeTimer = 0f
        for (n in notes) n.active = false
        for (b in bursts) b.life = 0f
    }

    fun snapshot(): RhythmHudSnapshot {
        val acc = if (totalJudged == 0) 100 else ((hits * 100f) / totalJudged).roundToInt().coerceIn(0, 100)
        return RhythmHudSnapshot(
            score = score,
            combo = combo,
            maxCombo = maxCombo,
            accuracy = acc,
            lastJudge = if (judgeTimer > 0f) lastJudge else "",
        )
    }

    fun update(a: FrequencyAnalyzer, dt: Float, activeMusic: Boolean, interactive: Boolean) {
        val speed = 0.68f + a.energy * 0.22f
        globalCd = (globalCd - dt).coerceAtLeast(0f)
        judgeTimer = (judgeTimer - dt).coerceAtLeast(0f)
        for (i in 0..3) {
            laneCd[i] = (laneCd[i] - dt).coerceAtLeast(0f)
            laneFlash[i] *= exp(-dt * 9.5f)
            lanePress[i] *= exp(-dt * 12f)
        }
        for (b in bursts) {
            if (b.life > 0f) b.life = (b.life - dt * 2.7f).coerceAtLeast(0f)
        }

        // Генерация нот строго по музыкальным импульсам на 4 дорожках
        if (activeMusic && globalCd <= 0f) {
            val midJump = (a.mid - prevMid).coerceAtLeast(0f)
            val highJump = (a.high - prevHigh).coerceAtLeast(0f)
            val vocalJump = (a.vocalLevel - prevVocal).coerceAtLeast(0f)
            prevMid = prevMid * 0.65f + a.mid * 0.35f
            prevHigh = prevHigh * 0.65f + a.high * 0.35f
            prevVocal = prevVocal * 0.65f + a.vocalLevel * 0.35f

            val wantLane = when {
                (a.bassHit > 0.34f || a.drumKick > 0.56f) && laneCd[0] <= 0f -> 0
                (a.drumSnare > 0.48f || midJump > 0.085f) && laneCd[1] <= 0f -> 1
                (a.guitarStrum > 0.44f || vocalJump > 0.09f) && laneCd[2] <= 0f -> 2
                (highJump > 0.08f || a.high > 0.58f) && laneCd[3] <= 0f -> 3
                a.energy > 0.36f && laneCd.min() <= 0f -> {
                    val cands = (0..3).filter { laneCd[it] <= 0f }
                    if (cands.isNotEmpty() && rnd.nextFloat() < 0.22f) cands[rnd.nextInt(cands.size)] else -1
                }
                else -> -1
            }

            if (wantLane in 0..3) {
                spawnNote(wantLane)
                laneCd[wantLane] = if (interactive) 0.34f else 0.26f
                globalCd = if (interactive) 0.22f else 0.16f
            }
        } else {
            prevMid *= exp(-dt * 4f)
            prevHigh *= exp(-dt * 4f)
            prevVocal *= exp(-dt * 4f)
        }

        // Движение нот по 3D-дорожке к линии удара
        for (n in notes) {
            if (!n.active) continue
            n.z += dt * speed
            if (!interactive) {
                // В режиме визуала нота сама красиво вспыхивает на линии удара
                if (n.z >= 1.0f) {
                    n.active = false
                    laneFlash[n.lane] = 1f
                    spawnBurst(n.lane, highwayLaneColor(n.lane), 0.9f)
                }
            } else {
                // В игровом режиме пропуск ноты ниже 1.15f = МИМО
                if (n.z > 1.15f) {
                    n.active = false
                    combo = 0
                    totalJudged++
                    lastJudge = "МИМО"
                    judgeColor = Color(0xFFFB7185)
                    judgeTimer = 0.7f
                }
            }
        }
    }

    fun onTap(x: Float, y: Float, w: Float, h: Float) {
        val lane = ((x / w.coerceAtLeast(1f)) * 4f).toInt().coerceIn(0, 3)
        lanePress[lane] = 1f

        // Ищем ближайшую активную ноту на выбранной дорожке рядом с линией удара (z ≈ 1.0)
        var best: HighwayNote? = null
        var bestDist = Float.MAX_VALUE
        for (n in notes) {
            if (!n.active || n.lane != lane) continue
            val d = abs(n.z - 1.0f)
            if (d < bestDist && n.z in 0.72f..1.14f) {
                bestDist = d
                best = n
            }
        }

        if (best != null) {
            best.active = false
            totalJudged++
            hits++
            combo++
            if (combo > maxCombo) maxCombo = combo
            val mult = 1 + (combo / 10).coerceAtMost(4)
            laneFlash[lane] = 1f
            if (bestDist <= 0.095f) {
                score += 100 * mult
                lastJudge = "ИДЕАЛЬНО! +${100 * mult}"
                judgeColor = Color(0xFF38BDF8)
                spawnBurst(lane, Color(0xFFFDE047), 1.35f)
            } else {
                score += 50 * mult
                lastJudge = "ХОРОШО +${50 * mult}"
                judgeColor = Color(0xFF34D399)
                spawnBurst(lane, highwayLaneColor(lane), 1.05f)
            }
            judgeTimer = 0.75f
        } else {
            // Тап по пустой дорожке
            laneFlash[lane] = 0.35f
        }
    }

    private fun spawnNote(lane: Int) {
        val slot = notes.firstOrNull { !it.active } ?: return
        slot.lane = lane
        slot.z = 0.02f
        slot.active = true
        slot.hit = false
    }

    private fun spawnBurst(lane: Int, col: Color, scale: Float) {
        val slot = bursts.firstOrNull { it.life <= 0f } ?: bursts[0]
        slot.lane = lane
        slot.life = 1f
        slot.color = col
        slot.radiusScale = scale
    }
}

internal fun highwayLaneColor(lane: Int): Color = when (lane) {
    0 -> Color(0xFF22D3EE) // Cyan (Бас)
    1 -> Color(0xFFFBBF24) // Gold (Ударные/Середина)
    2 -> Color(0xFFF43F5E) // Neon Rose (Вокал/Мелодия)
    else -> Color(0xFFA855F7) // Electric Violet (Верха/Синт)
}

// =================================================================================================
// 2. OSU!-STYLE TAP CIRCLE RHYTHM GAME (интерактивная визуализация-игра «Ритм-круги»)
// =================================================================================================

internal class RhythmCircleTarget(
    var active: Boolean = false,
    var nx: Float = 0.5f,       // 0.16..0.84
    var ny: Float = 0.5f,       // 0.22..0.82
    var progress: Float = 0f,   // 0.0 -> 1.0 (идеальный удар!) -> 1.24 (промах)
    var color: Color = Color.Cyan,
    var number: Int = 1,
)

internal class CircleBurst(
    var active: Boolean = false,
    var nx: Float = 0.5f,
    var ny: Float = 0.5f,
    var life: Float = 0f,
    var color: Color = Color.Cyan,
    var missed: Boolean = false,
)

internal class CircleRhythmGame {
    val targets = Array(12) { RhythmCircleTarget() }
    val bursts = Array(18) { CircleBurst() }

    var score = 0
    var combo = 0
    var maxCombo = 0
    var hits = 0
    var totalJudged = 0
    var lastJudge = ""
    var judgeTimer = 0f
    var judgeColor = Color(0xFF38BDF8)

    private var spawnCd = 0f
    private var nextNum = 1
    private var lastNx = 0.5f
    private var lastNy = 0.52f
    private val rnd = Random(2026)

    private val palette = arrayOf(
        Color(0xFF22D3EE),
        Color(0xFFF43F5E),
        Color(0xFFFBBF24),
        Color(0xFFA855F7),
        Color(0xFF34D399),
    )

    fun resetScore() {
        score = 0; combo = 0; maxCombo = 0; hits = 0; totalJudged = 0
        lastJudge = ""; judgeTimer = 0f; nextNum = 1
        for (t in targets) t.active = false
        for (b in bursts) b.active = false
    }

    fun snapshot(): RhythmHudSnapshot {
        val acc = if (totalJudged == 0) 100 else ((hits * 100f) / totalJudged).roundToInt().coerceIn(0, 100)
        return RhythmHudSnapshot(
            score = score,
            combo = combo,
            maxCombo = maxCombo,
            accuracy = acc,
            lastJudge = if (judgeTimer > 0f) lastJudge else "",
        )
    }

    fun update(a: FrequencyAnalyzer, dt: Float, activeMusic: Boolean, interactive: Boolean) {
        spawnCd = (spawnCd - dt).coerceAtLeast(0f)
        judgeTimer = (judgeTimer - dt).coerceAtLeast(0f)

        for (b in bursts) {
            if (!b.active) continue
            b.life -= dt * 2.4f
            if (b.life <= 0f) b.active = false
        }

        // Спавн кружков строго в ритме музыки (бас, снейр, гитара/синт или вокал)
        val beatPower = max(max(a.bassHit, a.drumSnare * 0.9f), max(a.guitarStrum * 0.85f, a.vocalLevel * 0.6f))
        val activeCount = targets.count { it.active }
        if (activeMusic && spawnCd <= 0f && activeCount < 5 && (beatPower > 0.36f || (activeCount == 0 && a.energy > 0.14f))) {
            spawnTarget(a)
            spawnCd = (0.72f - a.energy * 0.30f).coerceIn(0.36f, 0.72f)
        }

        // Плавное сужение кольца подхода (approach ring)
        val approachSpeed = 0.76f + a.energy * 0.16f
        for (t in targets) {
            if (!t.active) continue
            t.progress += dt * approachSpeed
            if (!interactive) {
                // В режиме авто-визуала кружок идеально взрывается сам в момент progress = 1.0
                if (t.progress >= 1.0f) {
                    t.active = false
                    spawnBurst(t.nx, t.ny, t.color, missed = false)
                }
            } else {
                // В режиме игры — пропуск после 1.24f
                if (t.progress > 1.24f) {
                    t.active = false
                    combo = 0
                    totalJudged++
                    lastJudge = "МИМО"
                    judgeColor = Color(0xFFFB7185)
                    judgeTimer = 0.75f
                    spawnBurst(t.nx, t.ny, Color(0xFFFB7185), missed = true)
                }
            }
        }
    }

    fun onTap(x: Float, y: Float, w: Float, h: Float) {
        val baseR = min(w, h) * 0.105f
        val hitRadius = baseR * 1.72f // комфортная зона попадания пальцем

        // Ищем самый ранний (самый близкий к 1.0) активный кружок под пальцем
        var best: RhythmCircleTarget? = null
        var bestProg = -1f
        for (t in targets) {
            if (!t.active) continue
            val cx = t.nx * w
            val cy = t.ny * h
            if (hypot(x - cx, y - cy) <= hitRadius && t.progress > bestProg) {
                bestProg = t.progress
                best = t
            }
        }
        val target = best ?: return

        target.active = false
        val diff = abs(target.progress - 1.0f)
        totalJudged++
        if (diff <= 0.44f) {
            hits++
            combo++
            if (combo > maxCombo) maxCombo = combo
            val mult = 1 + (combo / 8).coerceAtMost(5)
            when {
                diff <= 0.15f -> {
                    score += 300 * mult
                    lastJudge = "ИДЕАЛЬНО! +${300 * mult}"
                    judgeColor = Color(0xFF38BDF8)
                    spawnBurst(target.nx, target.ny, Color(0xFFFDE047), missed = false)
                }
                diff <= 0.29f -> {
                    score += 100 * mult
                    lastJudge = "ОТЛИЧНО +${100 * mult}"
                    judgeColor = Color(0xFF34D399)
                    spawnBurst(target.nx, target.ny, target.color, missed = false)
                }
                else -> {
                    score += 50 * mult
                    lastJudge = if (target.progress < 1f) "РАНО +${50 * mult}" else "ПОЗДНО +${50 * mult}"
                    judgeColor = Color(0xFFFBBF24)
                    spawnBurst(target.nx, target.ny, Color(0xFFFBBF24), missed = false)
                }
            }
        } else {
            combo = 0
            lastJudge = "СЛИШКОМ РАНО"
            judgeColor = Color(0xFFFB7185)
            spawnBurst(target.nx, target.ny, Color(0xFFFB7185), missed = true)
        }
        judgeTimer = 0.8f
    }

    private fun spawnTarget(a: FrequencyAnalyzer) {
        val slot = targets.firstOrNull { !it.active } ?: return
        // Выбираем новую точку по плавному музыкальному маршруту, без наложения на существующие кружки
        var bestX = 0.5f
        var bestY = 0.55f
        for (attempt in 0..8) {
            val angle = rnd.nextFloat() * 2f * PI.toFloat()
            val dist = 0.18f + rnd.nextFloat() * 0.22f
            val candX = (lastNx + cos(angle) * dist).coerceIn(0.17f, 0.83f)
            val candY = (lastNy + sin(angle) * dist).coerceIn(0.24f, 0.82f)
            val overlaps = targets.any { it.active && hypot(it.nx - candX, it.ny - candY) < 0.21f }
            bestX = candX
            bestY = candY
            if (!overlaps) break
        }
        lastNx = bestX
        lastNy = bestY

        slot.active = true
        slot.nx = bestX
        slot.ny = bestY
        slot.progress = 0f
        slot.color = palette[(nextNum - 1) % palette.size]
        slot.number = nextNum
        nextNum = if (nextNum >= 9) 1 else nextNum + 1
    }

    private fun spawnBurst(nx: Float, ny: Float, col: Color, missed: Boolean) {
        val slot = bursts.firstOrNull { !it.active } ?: bursts[0]
        slot.active = true
        slot.nx = nx
        slot.ny = ny
        slot.life = 1f
        slot.color = col
        slot.missed = missed
    }
}

// =================================================================================================
// 9. «Горизонт» V3 — Synthwave закат + 4 перспективные игровые дорожки с летящими нотами!
// =================================================================================================

internal fun DrawScope.drawHorizonWithNotes(
    a: FrequencyAnalyzer,
    p: VizPalette,
    large: Boolean,
    game: HorizonNoteGame,
    interactive: Boolean,
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val horizonY = if (large) h * 0.42f else h * 0.48f
    val hitY = if (large) h * 0.87f else h * 0.88f

    val sunTop = Color(0xFFFFD166)
    val sunMid = Color(0xFFFF4D8D)
    val sunBot = Color(0xFF7B2CBF)
    val neonCyan = Color(0xFF22D3EE)

    // 1. Ночное ретро-небо + звёзды + полосатое солнце на горизонте
    if (large) {
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFF050612), Color(0xFF160A2E), sunMid.copy(alpha = 0.24f + a.bassPulse * 0.14f)),
                startY = 0f,
                endY = horizonY,
            ),
            Offset.Zero,
            Size(w, horizonY),
        )
        for (s in 0..22) {
            val sx = ((s * 89 + 17) % 100) / 100f * w
            val sy = ((s * 47 + 13) % 100) / 100f * (horizonY * 0.78f)
            val tw = 0.25f + 0.65f * (0.5f + 0.5f * sin(a.phase * 2.2f + s * 1.4f))
            drawCircle(Color.White.copy(alpha = tw * (0.5f + a.high * 0.5f)), if (s % 4 == 0) 1.6f else 1.0f, Offset(sx, sy))
        }

        val sunR = min(w, h) * (0.175f + a.bassPulse * 0.02f)
        val sunCenter = Offset(cx, horizonY - sunR * 0.30f)
        drawCircle(
            Brush.radialGradient(listOf(sunMid.copy(alpha = 0.48f + a.bassPulse * 0.2f), Color.Transparent), sunCenter, sunR * 1.9f),
            sunR * 1.9f,
            sunCenter,
        )
        drawCircle(
            Brush.verticalGradient(listOf(sunTop, sunMid, sunBot), sunCenter.y - sunR, horizonY),
            sunR,
            sunCenter,
        )
        for (cut in 0..4) {
            val cy = sunCenter.y + sunR * (0.05f + cut * 0.18f)
            if (cy < horizonY) {
                drawRect(Color(0xFF0D0820), Offset(cx - sunR - 2f, cy), Size(sunR * 2f + 4f, 1.5f + cut * 1.1f))
            }
        }
    }

    // 2. Спектр-силуэт гор вдоль линии горизонта
    val pts = if (large) 40 else 28
    val maxPeak = if (large) h * 0.16f else h * 0.38f
    val ridge = a.pathMain
    ridge.reset()
    for (i in 0 until pts) {
        val xf = i.toFloat() / (pts - 1)
        val sym = 1f - abs(xf * 2f - 1f)
        val v = a.levels[((1f - sym) * (a.bands - 1)).toInt().coerceIn(0, a.bands - 1)]
        val y = horizonY - v * maxPeak * (0.4f + sym * 0.7f)
        if (i == 0) { ridge.moveTo(0f, horizonY); ridge.lineTo(0f, y) } else ridge.lineTo(xf * w, y)
    }
    ridge.lineTo(w, horizonY); ridge.close()
    drawPath(ridge, Brush.verticalGradient(listOf(sunMid.copy(alpha = 0.55f), Color(0xFF100722)), horizonY - maxPeak, horizonY))
    drawPath(ridge, Brush.horizontalGradient(listOf(neonCyan, sunTop, sunMid, neonCyan)), style = Stroke(if (large) 2.0f else 1.4f))

    // 3. 3D-ТРАССА С 4 ИГРОВЫМИ ДОРОЖКАМИ ДЛЯ НОТ (снизу от горизонта до линии удара!)
    val topHalfW = w * 0.16f
    val botHalfW = w * 0.47f
    val roadPath = a.pathFill
    roadPath.reset()
    roadPath.moveTo(cx - topHalfW, horizonY)
    roadPath.lineTo(cx + topHalfW, horizonY)
    roadPath.lineTo(cx + botHalfW, h)
    roadPath.lineTo(cx - botHalfW, h)
    roadPath.close()

    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF120826), Color(0xFF050712)), horizonY, h),
        Offset(0f, horizonY),
        Size(w, h - horizonY),
    )
    drawPath(
        roadPath,
        Brush.verticalGradient(listOf(Color(0xFF1B1038), Color(0xFF0A0D1E)), horizonY, h),
    )

    // Подсветка нажатых/активных дорожек
    for (lane in 0..3) {
        val glow = max(game.laneFlash[lane], game.lanePress[lane])
        if (glow > 0.03f) {
            val f0 = (lane - 2) / 2f
            val f1 = (lane - 1) / 2f
            val lanePath = Path().apply {
                moveTo(cx + f0 * topHalfW, horizonY)
                lineTo(cx + f1 * topHalfW, horizonY)
                lineTo(cx + f1 * botHalfW, h)
                lineTo(cx + f0 * botHalfW, h)
                close()
            }
            drawPath(
                lanePath,
                Brush.verticalGradient(
                    listOf(Color.Transparent, highwayLaneColor(lane).copy(alpha = glow * 0.34f)),
                    horizonY,
                    h,
                ),
            )
        }
    }

    // Бегущие поперечные линии ритм-сетки трассы
    val scroll = (a.phase * 0.82f) % 1f
    for (r in 0..7) {
        val t = ((r + scroll) / 8f).pow(1.75f)
        val gy = horizonY + t * (h - horizonY)
        val hw = topHalfW + (botHalfW - topHalfW) * t
        drawLine(
            neonCyan.copy(alpha = 0.12f + t * 0.24f),
            Offset(cx - hw, gy),
            Offset(cx + hw, gy),
            strokeWidth = 1f + t * 1.1f,
        )
    }

    // 5 разделительных неоновых линий 4-х дорожек
    for (edge in 0..4) {
        val f = (edge - 2) / 2f // -1, -0.5, 0, 0.5, 1
        val isBorder = edge == 0 || edge == 4
        drawLine(
            if (isBorder) sunMid.copy(alpha = 0.85f) else neonCyan.copy(alpha = 0.42f),
            Offset(cx + f * topHalfW, horizonY),
            Offset(cx + f * botHalfW, h),
            strokeWidth = if (isBorder) (if (large) 2.6f else 1.4f) else (if (large) 1.4f else 0.9f),
        )
    }

    // Неоновая линия горизонта
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, neonCyan, Color.White, sunMid, Color.Transparent)),
        Offset(0f, horizonY),
        Offset(w, horizonY),
        strokeWidth = if (large) 2.2f else 1.2f,
    )

    // 4. ЛИНИЯ УДАРА (4 светящихся кружка-пэда внизу трассы)
    val hitT = ((hitY - horizonY) / (h - horizonY).coerceAtLeast(1f)).coerceIn(0f, 1f)
    val hitHalfW = topHalfW + (botHalfW - topHalfW) * hitT
    drawLine(
        Color.White.copy(alpha = if (interactive) 0.55f else 0.25f),
        Offset(cx - hitHalfW, hitY),
        Offset(cx + hitHalfW, hitY),
        strokeWidth = if (interactive) 2.4f else 1.4f,
    )
    for (lane in 0..3) {
        val centerFrac = (lane - 1.5f) / 2f // -0.75, -0.25, +0.25, +0.75
        val px = cx + centerFrac * hitHalfW
        val padRx = (hitHalfW * 0.21f)
        val padRy = if (large) padRx * 0.48f else padRx * 0.35f
        val col = highwayLaneColor(lane)
        val fl = max(game.laneFlash[lane], game.lanePress[lane])

        // Подсветка пэда
        drawOval(
            col.copy(alpha = (if (interactive) 0.20f else 0.10f) + fl * 0.55f),
            Offset(px - padRx, hitY - padRy),
            Size(padRx * 2f, padRy * 2f),
        )
        drawOval(
            lerp(col, Color.White, fl * 0.7f).copy(alpha = 0.75f + fl * 0.25f),
            Offset(px - padRx, hitY - padRy),
            Size(padRx * 2f, padRy * 2f),
            style = Stroke(if (large) 2.2f + fl * 1.6f else 1.2f),
        )
    }

    // 5. ЛЕТЯЩИЕ МУЗЫКАЛЬНЫЕ НОТЫ ПО 4 ДОРОЖКАМ!
    for (n in game.notes) {
        if (!n.active) continue
        val zClamped = n.z.coerceIn(0f, 1.15f)
        val persp = zClamped.pow(1.65f)
        val ny = horizonY + persp * (hitY - horizonY)
        val curHalfW = topHalfW + (botHalfW - topHalfW) * ((ny - horizonY) / (h - horizonY).coerceAtLeast(1f))
        val centerFrac = (n.lane - 1.5f) / 2f
        val nx = cx + centerFrac * curHalfW
        val noteRx = (curHalfW * 0.195f).coerceAtLeast(2.2f)
        val noteRy = (noteRx * (if (large) 0.44f else 0.34f)).coerceAtLeast(1.5f)
        val col = highwayLaneColor(n.lane)
        val alpha = (zClamped * 3.2f).coerceIn(0f, 1f)

        // Ореол летящей ноты
        if (large) {
            drawCircle(
                Brush.radialGradient(listOf(col.copy(alpha = 0.45f * alpha), Color.Transparent), Offset(nx, ny), noteRx * 1.7f),
                noteRx * 1.7f,
                Offset(nx, ny),
            )
        }
        // Трёхмерная капсула-нота (как в Guitar Hero / Beatstar)
        drawOval(
            Brush.verticalGradient(listOf(lerp(col, Color.White, 0.55f), col, lerp(col, Color.Black, 0.35f)), ny - noteRy, ny + noteRy),
            Offset(nx - noteRx, ny - noteRy),
            Size(noteRx * 2f, noteRy * 2f),
        )
        drawOval(
            Color.White.copy(alpha = 0.9f * alpha),
            Offset(nx - noteRx * 0.55f, ny - noteRy * 0.45f),
            Size(noteRx * 1.1f, noteRy * 0.72f),
        )
    }

    // 6. Взрывы/кольца при попадании в ритм на линии удара
    for (b in game.bursts) {
        if (b.life <= 0f) continue
        val centerFrac = (b.lane - 1.5f) / 2f
        val px = cx + centerFrac * hitHalfW
        val expand = 1f - b.life
        val r = (hitHalfW * 0.16f + expand * hitHalfW * 0.28f) * b.radiusScale
        drawCircle(
            b.color.copy(alpha = b.life * 0.75f),
            r,
            Offset(px, hitY),
            style = Stroke(width = (3.5f * b.life).coerceAtLeast(1f)),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = b.life * 0.6f), b.color.copy(alpha = b.life * 0.3f), Color.Transparent), Offset(px, hitY), r),
            r,
            Offset(px, hitY),
        )
    }
}

// =================================================================================================
// 11. «Ритм-круги» — Интерактивная osu!-подобная ритм-игра (успей попасть пальцем в кружок!)
// =================================================================================================

internal fun DrawScope.drawCircleRhythmGame(
    a: FrequencyAnalyzer,
    p: VizPalette,
    large: Boolean,
    game: CircleRhythmGame,
    interactive: Boolean,
) {
    val w = size.width
    val h = size.height

    if (!large) {
        // Компактная мини-полоска для «Ритм-круги»: пульсирующие ритм-кольца по ширине
        val count = 7
        val step = w / (count + 1)
        for (i in 0 until count) {
            val lv = a.levels[(i * a.bands / count).coerceIn(0, a.bands - 1)]
            val cx = step * (i + 1)
            val cy = h * 0.5f
            val r = (h * 0.18f + lv * h * 0.24f).coerceAtMost(h * 0.44f)
            val col = highwayLaneColor(i % 4)
            drawCircle(col.copy(alpha = 0.28f + lv * 0.5f), r, Offset(cx, cy))
            drawCircle(lerp(col, Color.White, 0.5f), r * (1.2f + (1f - lv) * 0.5f), Offset(cx, cy), style = Stroke(1.3f))
        }
        return
    }

    // 1. Глубокий космический фон-арена с мягкой басовой сеткой
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xFF131B36), Color(0xFF070A16), Color(0xFF04060D)),
            Offset(w * 0.5f, h * 0.5f),
            max(w, h) * 0.78f,
        ),
    )
    // Центральное дыхание ритма
    val pulseR = min(w, h) * (0.28f + a.bassPulse * 0.14f)
    drawCircle(
        Brush.radialGradient(listOf(p.mid.copy(alpha = 0.14f + a.bassPulse * 0.14f), Color.Transparent), Offset(w * 0.5f, h * 0.5f), pulseR),
        pulseR,
        Offset(w * 0.5f, h * 0.5f),
    )

    // Тонкий кольцевой спектр по периметру арены (не мешает видеть кружки!)
    val ringR = min(w, h) * 0.44f
    val spk = 40
    for (i in 0 until spk) {
        val ang = (i.toFloat() / spk) * 2f * PI.toFloat() + a.phase * 0.15f
        val lv = a.levels[(i * a.bands / spk).coerceIn(0, a.bands - 1)]
        val r0 = ringR
        val r1 = ringR + 3f + lv * min(w, h) * 0.055f
        drawLine(
            p.freq(i.toFloat() / spk).copy(alpha = 0.22f + lv * 0.35f),
            Offset(w * 0.5f + cos(ang) * r0, h * 0.5f + sin(ang) * r0),
            Offset(w * 0.5f + cos(ang) * r1, h * 0.5f + sin(ang) * r1),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round,
        )
    }

    // 2. Направляющие линии между последовательными активными кружками (как в osu!)
    val ordered = game.targets.filter { it.active }.sortedByDescending { it.progress }
    for (i in 0 until ordered.size - 1) {
        val t1 = ordered[i]
        val t2 = ordered[i + 1]
        drawLine(
            Color.White.copy(alpha = 0.14f),
            Offset(t1.nx * w, t1.ny * h),
            Offset(t2.nx * w, t2.ny * h),
            strokeWidth = 1.6f,
        )
    }

    // 3. Эффекты взрывов и попаданий
    val baseR = min(w, h) * 0.105f
    for (b in game.bursts) {
        if (!b.active) continue
        val center = Offset(b.nx * w, b.ny * h)
        val expProg = 1f - b.life
        if (b.missed) {
            val cr = baseR * 0.48f
            drawLine(b.color.copy(alpha = b.life * 0.9f), Offset(center.x - cr, center.y - cr), Offset(center.x + cr, center.y + cr), strokeWidth = 3.5f, cap = StrokeCap.Round)
            drawLine(b.color.copy(alpha = b.life * 0.9f), Offset(center.x + cr, center.y - cr), Offset(center.x - cr, center.y + cr), strokeWidth = 3.5f, cap = StrokeCap.Round)
        } else {
            val br = baseR * (1.0f + expProg * 1.45f)
            drawCircle(b.color.copy(alpha = b.life * 0.85f), br, center, style = Stroke(width = (5f * b.life).coerceAtLeast(1.2f)))
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = b.life * 0.7f), b.color.copy(alpha = b.life * 0.25f), Color.Transparent), center, br),
                br,
                center,
            )
            // 8 разлетающихся искорок
            for (k in 0..7) {
                val ang = k * (PI.toFloat() / 4f) + expProg * 0.5f
                val dist = baseR * (0.8f + expProg * 1.7f)
                drawCircle(Color.White.copy(alpha = b.life), 3.0f * b.life, Offset(center.x + cos(ang) * dist, center.y + sin(ang) * dist))
            }
        }
    }

    // 4. Активные ритм-кружки с сужающимся кольцом подхода (Approach Circle)
    // Рисуем сначала самые новые, сверху — самые срочные (чтобы ближайший удар был сверху!)
    for (t in ordered.reversed()) {
        val center = Offset(t.nx * w, t.ny * h)
        val prog = t.progress.coerceIn(0f, 1.24f)
        val fadeIn = (prog * 4.5f).coerceIn(0f, 1f)
        val sweetSpot = abs(prog - 1.0f) < 0.16f

        // Ореол кружка
        drawCircle(
            Brush.radialGradient(
                listOf(t.color.copy(alpha = (0.35f + if (sweetSpot) 0.35f else 0f) * fadeIn), Color.Transparent),
                center,
                baseR * 1.75f,
            ),
            baseR * 1.75f,
            center,
        )

        // Внешнее сужающееся кольцо подхода (2.55R -> 1.0R)
        val approachR = baseR * (2.55f - prog.coerceAtMost(1.08f) * 1.55f).coerceAtLeast(baseR * 0.90f)
        val approachCol = if (sweetSpot) Color(0xFFFDE047) else lerp(t.color, Color.White, 0.35f)
        drawCircle(
            approachCol.copy(alpha = (0.45f + prog.coerceAtMost(1f) * 0.55f) * fadeIn),
            approachR,
            center,
            style = Stroke(width = if (sweetSpot) 4.4f else 2.8f),
        )

        // Тело самого кружка (цель для тапа)
        drawCircle(
            Brush.radialGradient(
                listOf(lerp(t.color, Color.White, if (sweetSpot) 0.55f else 0.25f), t.color.copy(alpha = 0.85f), lerp(t.color, Color.Black, 0.45f)),
                center,
                baseR,
            ),
            baseR,
            center,
        )
        // Белый чёткий ободок кружка
        drawCircle(
            Color.White.copy(alpha = (if (sweetSpot) 1f else 0.88f) * fadeIn),
            baseR,
            center,
            style = Stroke(width = if (sweetSpot) 4.0f else 2.8f),
        )
        // Внутренняя пульсирующая точка-прицел в центре кружка
        drawCircle(
            Color.White.copy(alpha = 0.92f * fadeIn),
            baseR * (if (sweetSpot) 0.34f else 0.22f),
            center,
        )
    }
}
