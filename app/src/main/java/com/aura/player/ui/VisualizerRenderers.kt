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
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// =================================================================================================
// ПОЛНОСТЬЮ ОБНОВЛЁННАЯ КОЛЛЕКЦИЯ ВИЗУАЛИЗАЦИЙ (V2.0):
// 1. Спектр   — 3D-кристаллические призмы со скошенными гранями, алмазными пиками и отражением
// 2. Party    — 3D кибер-клуб: перспективная сетка пола, 5 прожекторов, лазеры и звёздный стробоскоп
// 3. 62 LED   — Винтажная Hi-Fi панель со стеклянными 3D-линзами (ровно 62 светодиода в рядах!)
// 4. Пиксели  — 3D изометрические воксельные башни с парящими искрами и CRT-сканлайнами
// 5. Волна    — 3D-ленты северного сияния (Aurora Silk) с вертикальными лучами и светящейся жилой
// 6. Кольцо   — Квантовый реактор 360° с HUD-шкалой, жидкой плазменной короной и басовыми волнами
// 7. LED-дека — Студийная OLED-матрица 24×12 со шкалой дБ и режимом живых искр
// 8. Энергия  — Нейронная плеяда (Neural Plexus): 3 слоя звёзд с динамическими связями и импульсом
// 9. Горизонт — Synthwave / Retrowave закат: полосатое неоновое солнце, 3D-трасса и двойной спектр
// =================================================================================================

// 1. «Спектр» — 3D Crystal Prism Equalizer
internal fun DrawScope.drawBarsPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val count = if (large) min(a.bands, 34) else min(a.bands, 36)
    val padX = if (large) size.width * 0.045f else 2f
    val usableW = (size.width - padX * 2f).coerceAtLeast(10f)
    val gap = usableW / count
    val bw = (gap * 0.62f).coerceIn(2.2f, if (large) 14f else 6.5f)
    val baseLineY = if (large) size.height * 0.80f else size.height * 0.92f
    val maxH = baseLineY - (if (large) size.height * 0.12f else 5f)
    val bevelH = if (large) bw * 0.34f else 1.5f

    if (large) {
        // Едва заметная студийная сетка по уровням
        for (g in 1..4) {
            val gy = baseLineY - maxH * (g / 4f)
            drawLine(
                p.mid.copy(alpha = 0.06f),
                Offset(padX, gy),
                Offset(size.width - padX, gy),
                strokeWidth = 1f,
            )
        }
    }

    // Светящаяся линия горизонта-зеркала
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, p.bright.copy(alpha = 0.42f), Color.Transparent)),
        Offset(padX, baseLineY),
        Offset(size.width - padX, baseLineY),
        strokeWidth = if (large) 1.6f else 1f,
    )

    val capPath = a.pathMain
    for (i in 0 until count) {
        val srcIdx = ((i.toFloat() / count) * a.bands).toInt().coerceIn(0, a.bands - 1)
        val v = a.levels[srcIdx]
        val pk = a.peaks[srcIdx]
        val frac = i.toFloat() / max(1, count - 1)
        val freqCol = p.freq(frac)
        val x = padX + i * gap + (gap - bw) * 0.5f
        val cx = x + bw * 0.5f
        val h = (v * maxH).coerceAtLeast(if (large) 2.5f else 1.5f)
        val topY = baseLineY - h

        // 1) Свечение у вершины призмы
        if (large && v > 0.16f) {
            val glowR = bw * (1.7f + v * 1.1f)
            drawCircle(
                Brush.radialGradient(
                    listOf(lerp(freqCol, p.peak, 0.35f).copy(alpha = 0.14f + v * 0.22f), Color.Transparent),
                    Offset(cx, topY),
                    glowR,
                ),
                glowR,
                Offset(cx, topY),
            )
        }

        // 2) Левая грань кристалла (более светлая)
        val halfW = bw * 0.5f
        drawRect(
            Brush.verticalGradient(
                listOf(lerp(freqCol, p.peak, 0.32f * v), freqCol.copy(alpha = 0.85f), p.deep.copy(alpha = 0.42f)),
                startY = topY,
                endY = baseLineY,
            ),
            Offset(x, topY),
            Size(halfW, h),
        )
        // Правая грань кристалла (слегка притенённая для 3D-объёма)
        drawRect(
            Brush.verticalGradient(
                listOf(freqCol.copy(alpha = 0.92f), p.deep.copy(alpha = 0.68f), p.deep.copy(alpha = 0.28f)),
                startY = topY,
                endY = baseLineY,
            ),
            Offset(cx, topY),
            Size(halfW, h),
        )

        // 3) Скошенная верхняя грань-ромб (3D крышка призмы)
        if (large && v > 0.04f) {
            capPath.reset()
            capPath.moveTo(x, topY)
            capPath.lineTo(cx, topY - bevelH)
            capPath.lineTo(x + bw, topY)
            capPath.lineTo(cx, topY + bevelH * 0.55f)
            capPath.close()
            drawPath(capPath, lerp(freqCol, Color.White, 0.52f + v * 0.32f))
        } else if (v > 0.05f) {
            drawRect(lerp(freqCol, p.peak, 0.55f), Offset(x, topY), Size(bw, 1.8f))
        }

        // 4) Парящий алмазный пик (peak gem)
        if (pk > 0.04f) {
            val py = (baseLineY - pk * maxH - (if (large) bevelH + 6f else 3f)).coerceAtLeast(3f)
            val gemCol = lerp(freqCol, Color.White, 0.72f).copy(alpha = 0.55f + pk * 0.42f)
            if (large) {
                val r = (bw * 0.34f).coerceIn(2.2f, 4.4f)
                capPath.reset()
                capPath.moveTo(cx, py - r)
                capPath.lineTo(cx + r, py)
                capPath.lineTo(cx, py + r)
                capPath.lineTo(cx - r, py)
                capPath.close()
                drawPath(capPath, gemCol)
            } else {
                drawLine(gemCol, Offset(x, py), Offset(x + bw, py), strokeWidth = 1.5f, cap = StrokeCap.Round)
            }
        }

        // 5) Зеркальное отражение внизу
        if (large && v > 0.04f) {
            val reflH = (h * 0.28f).coerceAtMost(size.height - baseLineY - 3f)
            if (reflH > 1.5f) {
                drawRect(
                    Brush.verticalGradient(
                        listOf(freqCol.copy(alpha = 0.28f * v), Color.Transparent),
                        startY = baseLineY + 1.5f,
                        endY = baseLineY + 1.5f + reflH,
                    ),
                    Offset(x, baseLineY + 1.5f),
                    Size(bw, reflH),
                )
            }
        }
    }
}

// 2. «Party» — 3D Cyber-Club Laser Arena (перспективный пол, 5 прожекторов, лазерный веер и звёздный стробоскоп)
internal fun DrawScope.drawPartyPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val horizonY = if (large) h * 0.64f else h * 0.74f

    val colA = Color.hsv(a.partyHue % 360f, 0.86f, 1f)
    val colB = Color.hsv((a.partyHue + 128f) % 360f, 0.82f, 1f)
    val colC = Color.hsv((a.partyHue + 240f) % 360f, 0.78f, 1f)

    // 1) Клубная вспышка при ударе баса
    if (a.strobeFlash > 0.04f) {
        drawRect(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = a.strobeFlash * 0.28f), colA.copy(alpha = a.strobeFlash * 0.14f), Color.Transparent),
                Offset(cx, horizonY * 0.55f),
                max(w, h) * 0.85f,
            ),
        )
    }

    // 2) 3D перспективный танцпол (бегущая сетка навстречу зрителю)
    if (large) {
        drawRect(
            Brush.verticalGradient(
                listOf(colB.copy(alpha = 0.14f + a.bass * 0.14f), Color(0xFF04060E)),
                startY = horizonY,
                endY = h,
            ),
            Offset(0f, horizonY),
            Size(w, h - horizonY),
        )
        // Радиальные направляющие пола
        val cols = 10
        for (i in -cols..cols) {
            val botX = cx + i * (w * 0.13f)
            drawLine(
                colA.copy(alpha = 0.14f + a.bassPulse * 0.16f),
                Offset(cx + i * (w * 0.015f), horizonY),
                Offset(botX, h),
                strokeWidth = 1.1f,
            )
        }
        // Бегущие горизонтальные линии пола
        val scroll = (a.phase * 0.65f) % 1f
        for (r in 0..6) {
            val t = ((r + scroll) / 7f).pow(1.9f)
            val gy = horizonY + t * (h - horizonY)
            drawLine(
                lerp(colA, colB, t).copy(alpha = (0.08f + t * 0.28f) * (0.65f + a.energy * 0.55f)),
                Offset(0f, gy),
                Offset(w, gy),
                strokeWidth = 1f + t * 1.4f,
            )
        }
    }

    // 3) Ферма прожекторов сверху + 5 объёмных качающихся лучей
    val beamCount = if (large) 5 else 4
    val beamPath = a.pathMain
    for (i in 0 until beamCount) {
        val frac = (i + 0.5f) / beamCount
        val srcX = w * (0.08f + frac * 0.84f)
        val srcY = if (large) h * 0.04f else 1f
        val swing = sin(a.phase * (1.1f + i * 0.27f) + i * 1.4f) * (w * 0.36f)
        val targetX = (srcX + swing).coerceIn(-w * 0.1f, w * 1.1f)
        val targetY = if (large) h * 0.96f else h
        val bCol = when (i % 3) {
            0 -> colA
            1 -> colB
            else -> colC
        }
        val spread = (if (large) w * 0.12f else w * 0.16f) * (0.65f + a.energy * 0.7f)
        val alpha = (0.10f + a.energy * 0.17f + a.strobeFlash * 0.12f).coerceIn(0.05f, 0.36f)

        beamPath.reset()
        beamPath.moveTo(srcX - 4f, srcY)
        beamPath.lineTo(srcX + 4f, srcY)
        beamPath.lineTo(targetX + spread, targetY)
        beamPath.lineTo(targetX - spread, targetY)
        beamPath.close()
        drawPath(
            beamPath,
            Brush.verticalGradient(
                listOf(bCol.copy(alpha = alpha * 1.45f), bCol.copy(alpha = alpha * 0.4f), Color.Transparent),
                startY = srcY,
                endY = targetY,
            ),
        )
        // Головка прожектора
        drawCircle(bCol.copy(alpha = 0.85f), if (large) 4.5f else 2.5f, Offset(srcX, srcY + 3f))
        drawCircle(Color.White.copy(alpha = 0.8f + a.strobeFlash * 0.2f), if (large) 2.2f else 1.2f, Offset(srcX, srcY + 3f))
    }

    // 4) Лазерный веер из центра сцены (реагирует на высокие и середину)
    val laserOrigin = Offset(cx, horizonY - (if (large) 10f else 2f))
    val laserCount = if (large) 12 else 8
    val sweepAngle = sin(a.phase * 1.6f) * 0.45f
    for (k in 0 until laserCount) {
        val bandIdx = (k * a.bands / laserCount).coerceIn(0, a.bands - 1)
        val lv = a.levels[bandIdx]
        if (lv < 0.08f) continue
        val ang = -PI.toFloat() * 0.92f + (k.toFloat() / (laserCount - 1)) * PI.toFloat() * 0.84f + sweepAngle
        val len = max(w, h) * (0.45f + lv * 0.65f)
        val ex = laserOrigin.x + cos(ang) * len
        val ey = laserOrigin.y + sin(ang) * len
        val lCol = if (k % 2 == 0) colA else colB
        drawLine(
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f * lv), lCol.copy(alpha = 0.55f * lv), Color.Transparent), laserOrigin, Offset(ex, ey)),
            laserOrigin,
            Offset(ex, ey),
            strokeWidth = if (large) 1.5f + lv * 2f else 1.2f,
            cap = StrokeCap.Round,
        )
    }

    // 5) Центральный басовый стробоскоп-звезда + кольцевой спектр на горизонте
    val coreR = (if (large) min(w, h) * 0.10f else h * 0.28f) * (0.75f + a.bassPulse * 0.65f + a.strobeFlash * 0.45f)
    drawCircle(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.85f * (0.3f + a.bassPulse * 0.7f)), colA.copy(alpha = 0.45f), Color.Transparent),
            laserOrigin,
            coreR * 2.4f,
        ),
        coreR * 2.4f,
        laserOrigin,
    )
    if (a.strobeFlash > 0.18f && large) {
        val rayL = coreR * 3.8f
        drawLine(Color.White.copy(alpha = a.strobeFlash * 0.85f), Offset(laserOrigin.x - rayL, laserOrigin.y), Offset(laserOrigin.x + rayL, laserOrigin.y), strokeWidth = 2.2f)
        drawLine(Color.White.copy(alpha = a.strobeFlash * 0.85f), Offset(laserOrigin.x, laserOrigin.y - rayL * 0.6f), Offset(laserOrigin.x, laserOrigin.y + rayL * 0.6f), strokeWidth = 2.2f)
    }

    // Мини-эквалайзер на линии горизонта
    val bars = if (large) 26 else 22
    val bw = (w * 0.82f) / bars
    val startX = w * 0.09f
    for (i in 0 until bars) {
        val v = a.levels[(i * a.bands / bars).coerceIn(0, a.bands - 1)]
        val bh = v * (if (large) h * 0.22f else h * 0.55f)
        if (bh < 1.5f) continue
        val col = lerp(colA, colB, i.toFloat() / bars)
        drawLine(
            col.copy(alpha = 0.75f),
            Offset(startX + i * bw + bw * 0.5f, horizonY),
            Offset(startX + i * bw + bw * 0.5f, horizonY - bh),
            strokeWidth = (bw * 0.48f).coerceIn(1.5f, 5f),
            cap = StrokeCap.Round,
        )
    }
}

// 3. «62 LED» — Винтажная Hi-Fi панель со стеклянными 3D-линзами (СТРОГО 62 светодиода в рядах!)
internal fun DrawScope.draw62LedsPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    // 12 + 13 + 12 + 13 + 12 = 62 (large) | 31 + 31 = 62 (compact)
    val rows = if (large) intArrayOf(12, 13, 12, 13, 12) else intArrayOf(31, 31)
    val padX = if (large) size.width * 0.055f else 5f
    val padY = if (large) size.height * 0.13f else 5f
    val usableW = (size.width - padX * 2f).coerceAtLeast(10f)
    val usableH = (size.height - padY * 2f).coerceAtLeast(10f)
    val rowH = usableH / rows.size
    val maxCols = rows.max()
    val cellW = usableW / maxCols
    val r = (min(cellW, rowH) * (if (large) 0.34f else 0.39f)).coerceIn(2.0f, if (large) 12.5f else 5.2f)

    // Металлическая рамка Hi-Fi консоли в большом режиме
    if (large) {
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFF141B29), Color(0xFF0A0E17), Color(0xFF121826))),
            Offset(padX - 10f, padY - 12f),
            Size(usableW + 20f, usableH + 24f),
            CornerRadius(14f),
        )
        drawRoundRect(
            Color(0xFF2B364C).copy(alpha = 0.7f),
            Offset(padX - 10f, padY - 12f),
            Size(usableW + 20f, usableH + 24f),
            CornerRadius(14f),
            style = Stroke(1.5f),
        )
    }

    var idx = 0
    for (rowIdx in rows.indices) {
        val colsInRow = rows[rowIdx]
        val rowW = colsInRow * cellW
        val startX = padX + (usableW - rowW) * 0.5f
        val cy = padY + rowIdx * rowH + rowH * 0.5f

        if (large) {
            drawLine(
                Color(0xFF1E293B).copy(alpha = 0.65f),
                Offset(startX, cy),
                Offset(startX + rowW, cy),
                strokeWidth = 1.4f,
            )
        }

        for (col in 0 until colsInRow) {
            val ledIdx = idx.coerceAtMost(61)
            val v = a.leds62[ledIdx]
            val ag = a.ledAfterglow62[ledIdx]
            val pk = a.ledPeaks62[ledIdx]
            val lit = max(v, ag * 0.85f)
            val cx = startX + col * cellW + cellW * 0.5f
            val center = Offset(cx, cy)

            // Классическая Hi-Fi VU-палитра: изумруд -> бирюза -> янтарь -> рубин на пике
            val posFrac = col.toFloat() / max(1, colsInRow - 1)
            val ledCol = when {
                posFrac < 0.50f -> lerp(Color(0xFF10B981), Color(0xFF06B6D4), posFrac / 0.50f)
                posFrac < 0.78f -> lerp(Color(0xFF38BDF8), Color(0xFFF59E0B), (posFrac - 0.50f) / 0.28f)
                else -> lerp(Color(0xFFF59E0B), Color(0xFFEF4444), (posFrac - 0.78f) / 0.22f)
            }

            // 1) Тёмный металлический ободок гнезда светодиода
            drawCircle(Color(0xFF070A12), r * 1.18f, center)
            drawCircle(Color(0xFF283449).copy(alpha = 0.85f), r * 1.16f, center, style = Stroke(if (large) 1.3f else 0.7f))

            // 2) Ореол свечения линзы
            if (lit > 0.08f) {
                val glowR = r * (if (large) 2.5f else 1.9f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(ledCol.copy(alpha = lit * 0.42f), Color.Transparent),
                        center,
                        glowR,
                    ),
                    glowR,
                    center,
                )
            }

            // 3) Тело 3D-линзы
            val bodyCol = if (lit > 0.06f) lerp(ledCol.copy(alpha = 0.22f), ledCol, lit) else Color(0xFF172031)
            drawCircle(bodyCol, r, center)

            // 4) Внутренний светящийся филамент + стеклянный блик сверху слева
            if (lit > 0.14f) {
                drawCircle(lerp(ledCol, Color.White, 0.72f).copy(alpha = lit * 0.92f), r * 0.46f, center)
            }
            if (large) {
                drawCircle(
                    Color.White.copy(alpha = 0.18f + lit * 0.45f),
                    r * 0.22f,
                    Offset(cx - r * 0.30f, cy - r * 0.30f),
                )
            }
            if (pk > 0.55f && lit < 0.25f) {
                drawCircle(ledCol.copy(alpha = pk * 0.45f), r * 0.8f, center, style = Stroke(1.1f))
            }
            idx++
        }
    }
}

// 4. «Пиксели» — 3D Isometric Voxel Towers + Neon Spark Voxels
internal fun DrawScope.drawPixelsPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val cols = if (large) 16 else 24
    val rows = if (large) 14 else 6
    val padX = if (large) size.width * 0.055f else 3f
    val padY = if (large) size.height * 0.10f else 3f
    val usableW = (size.width - padX * 2f).coerceAtLeast(10f)
    val usableH = (size.height - padY * 2f).coerceAtLeast(10f)
    val cellW = usableW / cols
    val cellH = usableH / rows
    val bw = (cellW * 0.76f).coerceAtLeast(2.2f)
    val bh = (cellH * 0.68f).coerceAtLeast(2.0f)
    val iso = if (large) min(bw * 0.22f, bh * 0.38f) else 0f
    val path = a.pathMain

    for (c in 0 until cols) {
        val bandIdx = (c * a.bands / cols).coerceIn(0, a.bands - 1)
        val v = a.levels[bandIdx]
        val pk = a.peaks[bandIdx]
        val litRows = (v * rows + 0.25f).toInt().coerceIn(0, rows)
        val peakRow = (pk * rows).toInt().coerceIn(0, rows - 1)
        val baseCol = p.freq(c.toFloat() / max(1, cols - 1))
        val x = padX + c * cellW + (cellW - bw) * 0.5f

        for (r in 0 until rows) {
            val y = padY + (rows - 1 - r) * cellH + (cellH - bh) * 0.5f
            val isLit = r < litRows
            val isPeak = pk > 0.05f && r == peakRow && !isLit

            if (!isLit && !isPeak) {
                if (large) {
                    drawRect(Color(0xFF101726).copy(alpha = 0.55f), Offset(x, y), Size(bw, bh))
                }
                continue
            }

            val heightFrac = r.toFloat() / max(1, rows - 1)
            val frontCol = if (isPeak) {
                lerp(baseCol, Color.White, 0.72f)
            } else {
                lerp(baseCol, p.peak, heightFrac * 0.48f)
            }

            if (large && iso > 0.8f) {
                // Верхняя изометрическая грань (самая светлая)
                path.reset()
                path.moveTo(x, y)
                path.lineTo(x + iso, y - iso)
                path.lineTo(x + bw + iso, y - iso)
                path.lineTo(x + bw, y)
                path.close()
                drawPath(path, lerp(frontCol, Color.White, 0.42f))

                // Правая изометрическая грань (теневая)
                path.reset()
                path.moveTo(x + bw, y)
                path.lineTo(x + bw + iso, y - iso)
                path.lineTo(x + bw + iso, y + bh - iso)
                path.lineTo(x + bw, y + bh)
                path.close()
                drawPath(path, lerp(frontCol, Color.Black, 0.42f))
            }

            // Фронтальная грань вокселя
            drawRect(frontCol, Offset(x, y), Size(bw, bh))
            if (isLit && r == litRows - 1 && large) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(frontCol.copy(alpha = 0.30f), Color.Transparent),
                        Offset(x + bw * 0.5f, y + bh * 0.3f),
                        bw * 1.4f,
                    ),
                    bw * 1.4f,
                    Offset(x + bw * 0.5f, y + bh * 0.3f),
                )
            }
        }

        // Вылетающий светящийся воксель-искра
        val syNorm = a.sparkY[bandIdx]
        if (syNorm > 0.04f && large) {
            val sy = padY + (1f - syNorm.coerceIn(0f, 1f)) * usableH
            val sq = (bw * 0.36f).coerceIn(2.5f, 5.5f)
            drawRect(Color.White.copy(alpha = 0.85f), Offset(x + bw * 0.5f - sq * 0.5f, sy), Size(sq, sq))
        }
    }

    // Тонкие ретро CRT-линии в большом режиме
    if (large) {
        var sy = padY
        while (sy < size.height - padY) {
            drawLine(Color.Black.copy(alpha = 0.14f), Offset(0f, sy), Offset(size.width, sy), strokeWidth = 1f)
            sy += 4.5f
        }
    }
}

// 5. «Волна» — Aurora Silk 3D Ribbons (5 интерферирующих шёлковых лент северного сияния)
internal fun DrawScope.drawFlowingWave(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val w = size.width
    val h = size.height
    val midY = h * 0.52f
    val len = a.streamLen
    val ampBase = if (large) h * 0.34f else h * 0.40f

    // 1) Мягкие вертикальные столбы северного сияния в большом режиме
    if (large) {
        val curtainCount = 18
        val stepW = w / curtainCount
        for (i in 0 until curtainCount) {
            val sIdx = (i * len / curtainCount).coerceIn(0, len - 1)
            val sv = abs(a.streamMain[sIdx])
            if (sv < 0.06f) continue
            val x = i * stepW + stepW * 0.5f
            val col = p.freq(i.toFloat() / max(1, curtainCount - 1))
            val rayH = h * (0.28f + sv * 0.45f)
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, col.copy(alpha = sv * 0.16f), Color.Transparent),
                    startY = midY - rayH * 0.65f,
                    endY = midY + rayH * 0.35f,
                ),
                Offset(x - stepW * 0.45f, midY - rayH * 0.65f),
                Size(stepW * 0.9f, rayH),
            )
        }
    }

    // 2) 5 шёлковых лент с фазовым сдвигом и мягким затуханием к краям
    val ribbonCount = if (large) 5 else 3
    val samples = if (large) 76 else 52
    val ribbonPath = a.pathMain
    val fillPath = a.pathFill

    for (r in 0 until ribbonCount) {
        val depth = r.toFloat() / max(1, ribbonCount - 1) // 0 = дальняя, 1 = передняя яркая жила
        val isCore = r == ribbonCount - 1
        val freqShift = 0.7f + r * 0.32f
        val yOffset = (r - ribbonCount * 0.5f) * (if (large) 8f else 2.2f)
        val ampMul = (0.45f + depth * 0.62f) * (0.65f + a.energy * 0.55f)

        ribbonPath.reset()
        fillPath.reset()

        for (i in 0 until samples) {
            val xFrac = i.toFloat() / (samples - 1)
            val x = xFrac * w
            val edgeEnv = sin(xFrac * PI).toFloat().pow(0.75f)
            val streamPos = (xFrac * (len - 2) + a.streamFrac).coerceIn(0f, (len - 2).toFloat())
            val idx0 = streamPos.toInt()
            val t = streamPos - idx0
            val sig = a.streamMain[idx0] * (1f - t) + a.streamMain[idx0 + 1] * t
            val harmonic = sin(xFrac * 9.5f * freqShift + a.phase * (1.4f + r * 0.35f) + r * 1.1f) * (0.14f + a.mid * 0.24f)
            val y = midY + yOffset + (sig * 0.82f + harmonic) * ampBase * ampMul * edgeEnv

            if (i == 0) {
                ribbonPath.moveTo(x, y)
                fillPath.moveTo(x, midY)
                fillPath.lineTo(x, y)
            } else {
                ribbonPath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, midY)
        fillPath.close()

        val ribbonCol = when {
            isCore -> lerp(p.bright, Color.White, 0.55f)
            r == 0 -> p.deep
            r == 1 -> p.mid
            else -> p.bright
        }

        // Полупрозрачная шёлковая вуаль под лентой
        if (r == ribbonCount - 2 || isCore) {
            drawPath(
                fillPath,
                Brush.verticalGradient(
                    listOf(ribbonCol.copy(alpha = if (isCore) 0.16f else 0.10f), Color.Transparent),
                    startY = midY - ampBase,
                    endY = midY + ampBase * 0.65f,
                ),
            )
        }

        // Мягкое свечение + чёткая линия
        if (isCore && large) {
            drawPath(
                ribbonPath,
                Brush.horizontalGradient(listOf(Color.Transparent, p.mid.copy(alpha = 0.40f), p.bright.copy(alpha = 0.50f), Color.Transparent)),
                style = Stroke(width = 7.5f, cap = StrokeCap.Round),
            )
        }
        drawPath(
            ribbonPath,
            Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    ribbonCol.copy(alpha = if (isCore) 0.96f else 0.26f + depth * 0.34f),
                    lerp(ribbonCol, p.peak, if (isCore) 0.55f else 0.18f).copy(alpha = if (isCore) 1f else 0.34f + depth * 0.38f),
                    Color.Transparent,
                ),
            ),
            style = Stroke(width = if (isCore) (if (large) 2.8f else 2.0f) else (if (large) 1.5f else 1.1f), cap = StrokeCap.Round),
        )
    }
}

// 6. «Кольцо» — Quantum Energy Reactor 360° (HUD-шкала, жидкая корона, 64 луча и ударные волны баса)
internal fun DrawScope.drawRadialPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    if (!large) {
        // Компактный симметричный реактор-волновод в мини-полоске
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val half = 18
        val step = (size.width * 0.46f) / half
        drawCircle(
            Brush.radialGradient(listOf(p.bright.copy(alpha = 0.45f + a.bassPulse * 0.35f), Color.Transparent), Offset(cx, cy), size.height * 0.55f),
            size.height * 0.55f,
            Offset(cx, cy),
        )
        for (i in 0 until half) {
            val v = a.levels[(i * a.bands / half).coerceIn(0, a.bands - 1)]
            val lh = (v * size.height * 0.44f).coerceAtLeast(1.5f)
            val col = p.amp(v)
            val dx = (i + 1) * step
            drawLine(col, Offset(cx - dx, cy - lh), Offset(cx - dx, cy + lh), strokeWidth = (step * 0.55f).coerceIn(1.5f, 3.5f), cap = StrokeCap.Round)
            drawLine(col, Offset(cx + dx, cy - lh), Offset(cx + dx, cy + lh), strokeWidth = (step * 0.55f).coerceIn(1.5f, 3.5f), cap = StrokeCap.Round)
        }
        return
    }

    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val center = Offset(cx, cy)
    val dim = min(size.width, size.height)
    val innerR = dim * (0.165f + a.bassPulse * 0.022f)
    val ringR = dim * 0.255f
    val maxSpoke = dim * 0.175f

    // 1) Ударная басовая волна (расширяется от кольца при бите)
    val shockProgress = (a.phase * 0.55f) % 1f
    val shockR = ringR + shockProgress * (dim * 0.24f)
    val shockAlpha = (1f - shockProgress) * (0.08f + a.bassPulse * 0.26f)
    drawCircle(p.bright.copy(alpha = shockAlpha), shockR, center, style = Stroke(1.6f))

    // 2) Внутреннее дыхание реактора + вращающиеся дуги HUD
    drawCircle(
        Brush.radialGradient(
            listOf(p.mid.copy(alpha = 0.26f + a.bassPulse * 0.24f), p.deep.copy(alpha = 0.12f), Color.Transparent),
            center,
            ringR * 1.15f,
        ),
        ringR * 1.15f,
        center,
    )
    drawCircle(p.mid.copy(alpha = 0.35f + a.bassPulse * 0.3f), innerR, center, style = Stroke(1.6f))
    // Вращающиеся сегментированные HUD-дуги
    val hudRot = a.phase * 38f
    for (seg in 0..2) {
        drawArc(
            color = p.bright.copy(alpha = 0.55f + a.mid * 0.35f),
            startAngle = hudRot + seg * 120f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = Offset(cx - innerR * 0.78f, cy - innerR * 0.78f),
            size = Size(innerR * 1.56f, innerR * 1.56f),
            style = Stroke(2.2f, cap = StrokeCap.Round),
        )
    }

    // 3) Замкнутая жидкая плазменная корона вокруг кольца
    val crownPath = a.pathMain
    crownPath.reset()
    val crownPts = 64
    for (i in 0 until crownPts) {
        val ang = (i.toFloat() / crownPts) * 2f * PI.toFloat() - PI.toFloat() * 0.5f
        val sym = abs((i % (crownPts / 2)).toFloat() / (crownPts / 2f) * 2f - 1f)
        val bIdx = (sym * (a.bands - 1)).toInt().coerceIn(0, a.bands - 1)
        val v = a.levels[bIdx]
        val rad = ringR + v * maxSpoke * 0.65f + sin(ang * 4f + a.phase * 2.4f) * (2.5f + a.mid * 4f)
        val px = cx + cos(ang) * rad
        val py = cy + sin(ang) * rad
        if (i == 0) crownPath.moveTo(px, py) else crownPath.lineTo(px, py)
    }
    crownPath.close()
    drawPath(crownPath, p.mid.copy(alpha = 0.10f + a.energy * 0.10f))
    drawPath(crownPath, p.bright.copy(alpha = 0.36f + a.energy * 0.24f), style = Stroke(1.8f))

    // 4) 64 точных двухсторонних частотных иглы
    val spokes = 64
    val baseRot = a.phase * 0.12f
    for (i in 0 until spokes) {
        val ang = (i.toFloat() / spokes) * 2f * PI.toFloat() + baseRot
        val symFrac = abs((i % (spokes / 2)).toFloat() / (spokes / 2f) * 2f - 1f)
        val bIdx = (symFrac * (a.bands - 1)).toInt().coerceIn(0, a.bands - 1)
        val v = a.levels[bIdx]
        val outLen = (4f + v.pow(0.9f) * maxSpoke).coerceAtMost(maxSpoke)
        val inLen = 2f + v * (ringR - innerR) * 0.45f
        val cosA = cos(ang)
        val sinA = sin(ang)
        val col = p.amp(v)

        // Внешний луч
        drawLine(
            Brush.linearGradient(
                listOf(p.deep.copy(alpha = 0.55f), col, lerp(col, Color.White, v * 0.65f)),
                Offset(cx + cosA * ringR, cy + sinA * ringR),
                Offset(cx + cosA * (ringR + outLen), cy + sinA * (ringR + outLen)),
            ),
            Offset(cx + cosA * ringR, cy + sinA * ringR),
            Offset(cx + cosA * (ringR + outLen), cy + sinA * (ringR + outLen)),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round,
        )
        // Внутренняя риска-отражение
        if (v > 0.12f) {
            drawLine(
                col.copy(alpha = 0.38f * v),
                Offset(cx + cosA * (ringR - 3f), cy + sinA * (ringR - 3f)),
                Offset(cx + cosA * (ringR - 3f - inLen), cy + sinA * (ringR - 3f - inLen)),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round,
            )
        }
    }

    // Опорное тонкое светящееся кольцо
    drawCircle(p.bright.copy(alpha = 0.55f), ringR, center, style = Stroke(1.4f))
}

// 7. «LED-дека» — Студийная OLED-матрица 24×12 с режимом «Спектр» и «Искры»
internal fun DrawScope.drawLedDeckPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean, sparksMode: Boolean) {
    val cols = a.bands24
    val rows = if (large) 12 else 6
    val padX = if (large) size.width * 0.045f else 3f
    val padY = if (large) size.height * 0.085f else 3f
    val usableW = (size.width - padX * 2f).coerceAtLeast(10f)
    val usableH = (size.height - padY * 2f).coerceAtLeast(10f)
    val cellW = usableW / cols
    val cellH = usableH / rows
    val cw = (cellW * 0.74f).coerceAtLeast(2f)
    val ch = (cellH * 0.62f).coerceAtLeast(1.8f)
    val cr = CornerRadius(if (large) 3.5f else 1.5f)

    // Тёмная стеклянная подложка деки с тонкими dB-линиями
    if (large) {
        drawRoundRect(Color(0xFF070B14), Offset(padX - 6f, padY - 6f), Size(usableW + 12f, usableH + 12f), CornerRadius(10f))
        drawRoundRect(Color(0xFF1E293B), Offset(padX - 6f, padY - 6f), Size(usableW + 12f, usableH + 12f), CornerRadius(10f), style = Stroke(1.2f))
        for (mark in listOf(0.25f, 0.5f, 0.75f)) {
            val my = padY + usableH * mark
            drawLine(Color(0xFF1E293B).copy(alpha = 0.45f), Offset(padX, my), Offset(size.width - padX, my), strokeWidth = 1f)
        }
    }

    for (c in 0 until cols) {
        val freqCol = p.freq(c.toFloat() / max(1, cols - 1))
        val lv = a.levels24[c]
        val pk = a.peaks24[c]
        val litCount = (lv * rows + 0.18f).toInt().coerceIn(0, rows)
        val peakRow = (pk * rows).toInt().coerceIn(0, rows - 1)
        val x = padX + c * cellW + (cellW - cw) * 0.5f

        for (r in 0 until rows) {
            val y = padY + (rows - 1 - r) * cellH + (cellH - ch) * 0.5f
            val hFrac = r.toFloat() / max(1, rows - 1)
            val cellCol = when {
                hFrac < 0.55f -> lerp(p.deep, freqCol, hFrac / 0.55f)
                hFrac < 0.85f -> lerp(freqCol, p.bright, (hFrac - 0.55f) / 0.30f)
                else -> lerp(p.bright, p.peak, (hFrac - 0.85f) / 0.15f)
            }

            if (sparksMode) {
                val sparkAlpha = a.sparkMatrix[c * 12 + (r * 12 / rows).coerceIn(0, 11)]
                val active = r < litCount
                val intensity = max(if (active) 0.45f + hFrac * 0.5f else 0f, sparkAlpha)
                if (intensity > 0.06f) {
                    drawRoundRect(lerp(cellCol, Color.White, sparkAlpha * 0.55f).copy(alpha = intensity.coerceIn(0f, 1f)), Offset(x, y), Size(cw, ch), cr)
                } else if (large) {
                    drawRoundRect(Color(0xFF101726), Offset(x, y), Size(cw, ch), cr)
                }
            } else {
                val isLit = r < litCount
                val isPeak = pk > 0.04f && r == peakRow && !isLit
                when {
                    isLit -> {
                        if (large && r >= litCount - 2) {
                            drawCircle(
                                Brush.radialGradient(listOf(cellCol.copy(alpha = 0.28f), Color.Transparent), Offset(x + cw * 0.5f, y + ch * 0.5f), cw * 1.4f),
                                cw * 1.4f,
                                Offset(x + cw * 0.5f, y + ch * 0.5f),
                            )
                        }
                        drawRoundRect(cellCol, Offset(x, y), Size(cw, ch), cr)
                    }
                    isPeak -> {
                        drawRoundRect(lerp(cellCol, Color.White, 0.72f), Offset(x, y), Size(cw, ch * 0.72f), cr)
                    }
                    large -> {
                        drawRoundRect(Color(0xFF101726).copy(alpha = 0.7f), Offset(x, y), Size(cw, ch), cr)
                    }
                }
            }
        }
    }
}

// 8. «Энергия» — Neural Plexus Constellation (3 слоя живых узлов + динамические нейронные нити, без орбит!)
internal fun DrawScope.drawEnergyCloud(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val scaleX = size.width * 0.45f
    val scaleY = size.height * (if (large) 0.44f else 0.40f)

    // Мягкое ядро туманности в центре
    val nebR = min(size.width, size.height) * (0.36f + a.bassPulse * 0.12f)
    drawCircle(
        Brush.radialGradient(
            listOf(p.mid.copy(alpha = 0.16f + a.bassPulse * 0.16f), p.deep.copy(alpha = 0.06f), Color.Transparent),
            Offset(cx, cy),
            nebR,
        ),
        nebR,
        Offset(cx, cy),
    )

    // Вычисляем текущие экранные координаты всех частиц
    val pts = a.particles
    val xs = FloatArray(pts.size)
    val ys = FloatArray(pts.size)
    for (i in pts.indices) {
        val pt = pts[i]
        val rad = (pt.baseRadiusFrac + pt.radOffset).coerceIn(0.08f, 1.02f)
        val drift = sin(a.phase * 0.9f + pt.phaseOffset) * 0.04f
        xs[i] = cx + cos(pt.angle) * (rad + drift) * scaleX
        ys[i] = cy + sin(pt.angle) * (rad - drift) * scaleY
    }

    // 1) Динамические нейронные связи (Plexus) между близкими активными узлами
    val maxDist = min(size.width, size.height) * (if (large) 0.29f else 0.48f)
    val limitCount = if (large) min(pts.size, 32) else min(pts.size, 18)
    for (i in 0 until limitCount) {
        for (j in i + 1 until limitCount) {
            if (pts[i].layer == 2 && pts[j].layer == 2) continue
            val d = hypot(xs[i] - xs[j], ys[i] - ys[j])
            if (d < maxDist) {
                val closeness = 1f - d / maxDist
                val alpha = closeness * closeness * (0.14f + a.energy * 0.34f + a.mid * 0.18f)
                val lineCol = if (pts[i].layer == 0 || pts[j].layer == 0) p.bright else p.mid
                drawLine(
                    lineCol.copy(alpha = alpha.coerceIn(0f, 0.58f)),
                    Offset(xs[i], ys[i]),
                    Offset(xs[j], ys[j]),
                    strokeWidth = if (large) 0.9f + closeness * 1.1f else 0.8f,
                )
            }
        }
    }

    // 2) Частицы с коротким мягким шлейфом, ореолом и белым ядром
    for (i in pts.indices) {
        val pt = pts[i]
        val px = xs[i]
        val py = ys[i]
        val baseR = when (pt.layer) {
            0 -> (if (large) 6.5f else 2.8f) * pt.sizeSeed * (1f + a.bassPulse * 0.38f)
            1 -> (if (large) 3.8f else 1.8f) * pt.sizeSeed * (1f + a.mid * 0.28f)
            else -> (if (large) 2.1f else 1.1f) * pt.sizeSeed * (0.85f + a.high * 0.5f)
        }
        val col = when (pt.layer) {
            0 -> p.bright
            1 -> p.mid
            else -> lerp(p.bright, p.peak, 0.55f)
        }

        // Короткий затухающий шлейф (3 точки)
        if (large && pt.trailCount >= 2 && pt.layer <= 1) {
            val prevX = cx + pt.trailX[0] * scaleX
            val prevY = cy + pt.trailY[0] * scaleY
            drawLine(
                Brush.linearGradient(listOf(col.copy(alpha = 0.34f), Color.Transparent), Offset(px, py), Offset(prevX, prevY)),
                Offset(px, py),
                Offset(prevX, prevY),
                strokeWidth = baseR * 0.65f,
                cap = StrokeCap.Round,
            )
        }

        // Мягкое свечение (без резких обводок)
        val haloR = baseR * (if (pt.layer == 0) 3.4f else 2.5f)
        drawCircle(
            Brush.radialGradient(
                listOf(col.copy(alpha = (0.36f + pt.glow * 0.42f).coerceIn(0.15f, 0.85f)), Color.Transparent),
                Offset(px, py),
                haloR,
            ),
            haloR,
            Offset(px, py),
        )
        // Яркое ядро
        drawCircle(lerp(col, Color.White, 0.65f + pt.glow * 0.35f), baseR * 0.62f, Offset(px, py))
    }
}

// 9. «Горизонт» — Synthwave / Retrowave Sunset (полосатое неоновое солнце, 3D-дорога и двойной спектр)
internal fun DrawScope.drawHorizonPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val horizonY = if (large) h * 0.56f else h * 0.52f

    val sunTop = Color(0xFFFFD166)
    val sunMid = Color(0xFFFF5D8F)
    val sunBot = lerp(Color(0xFF9D4EDD), p.accentOrMid(), 0.35f)
    val gridCol = lerp(p.bright, Color(0xFF22D3EE), 0.45f)

    if (large) {
        // 1) Небо с лёгким заревом + мерцающие звёзды
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFF050712), Color(0xFF140B29), sunMid.copy(alpha = 0.20f + a.bassPulse * 0.12f)),
                startY = 0f,
                endY = horizonY,
            ),
            Offset.Zero,
            Size(w, horizonY),
        )
        for (s in 0..24) {
            val sx = ((s * 97 + 19) % 100) / 100f * w
            val sy = ((s * 53 + 11) % 100) / 100f * (horizonY * 0.72f)
            val tw = 0.25f + 0.55f * (0.5f + 0.5f * sin(a.phase * 2.1f + s * 1.7f))
            drawCircle(Color.White.copy(alpha = tw * (0.55f + a.high * 0.45f)), if (s % 5 == 0) 1.7f else 1.0f, Offset(sx, sy))
        }

        // 2) Полосатое ретро-солнце на горизонте (пульсирует в такт басу)
        val sunR = min(w, h) * (0.22f + a.bassPulse * 0.025f)
        val sunCenter = Offset(cx, horizonY - sunR * 0.35f)
        // Ореол вокруг солнца
        drawCircle(
            Brush.radialGradient(
                listOf(sunMid.copy(alpha = 0.42f + a.bassPulse * 0.22f), Color.Transparent),
                sunCenter,
                sunR * 1.85f,
            ),
            sunR * 1.85f,
            sunCenter,
        )
        // Диск солнца
        drawCircle(
            Brush.verticalGradient(
                listOf(sunTop, sunMid, sunBot),
                startY = sunCenter.y - sunR,
                endY = horizonY,
            ),
            sunR,
            sunCenter,
        )
        // Фирменные горизонтальные полосы-вырезы в нижней половине солнца
        for (cut in 0..5) {
            val cy = sunCenter.y + sunR * (0.04f + cut * 0.15f)
            if (cy < horizonY) {
                val cutH = 1.6f + cut * 1.2f
                drawRect(Color(0xFF0A081A), Offset(cx - sunR - 2f, cy), Size(sunR * 2f + 4f, cutH))
            }
        }

        // 3) 3D перспективная сетка-дорога под горизонтом
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFF120824), Color(0xFF050712)),
                startY = horizonY,
                endY = h,
            ),
            Offset(0f, horizonY),
            Size(w, h - horizonY),
        )
        for (i in -8..8) {
            drawLine(
                gridCol.copy(alpha = 0.18f + a.energy * 0.14f),
                Offset(cx + i * (w * 0.025f), horizonY),
                Offset(cx + i * (w * 0.15f), h),
                strokeWidth = 1.1f,
            )
        }
        val scroll = (a.phase * 0.72f) % 1f
        for (r in 0..7) {
            val t = ((r + scroll) / 8f).pow(2.0f)
            val gy = horizonY + t * (h - horizonY)
            drawLine(
                lerp(sunMid, gridCol, t).copy(alpha = 0.14f + t * 0.34f),
                Offset(0f, gy),
                Offset(w, gy),
                strokeWidth = 1f + t * 1.2f,
            )
        }
    }

    // 4) Двойная неоновая волна-силуэт вдоль горизонта (верх — горы/спектр, низ — отражение)
    val pts = if (large) 44 else 36
    val maxPeak = if (large) h * 0.26f else h * 0.42f
    val topPath = a.pathMain
    val botPath = a.pathFill
    topPath.reset()
    botPath.reset()

    for (i in 0 until pts) {
        val xFrac = i.toFloat() / (pts - 1)
        val x = xFrac * w
        val sym = 1f - abs(xFrac * 2f - 1f)
        val bIdx = ((1f - sym) * (a.bands - 1)).toInt().coerceIn(0, a.bands - 1)
        val v = a.levels[bIdx]
        val yUp = horizonY - v * maxPeak * (0.45f + sym * 0.65f)
        val yDn = horizonY + v * maxPeak * 0.55f * (0.45f + sym * 0.65f)
        if (i == 0) {
            topPath.moveTo(x, horizonY); topPath.lineTo(x, yUp)
            botPath.moveTo(x, horizonY); botPath.lineTo(x, yDn)
        } else {
            topPath.lineTo(x, yUp)
            botPath.lineTo(x, yDn)
        }
    }
    topPath.lineTo(w, horizonY); topPath.close()
    botPath.lineTo(w, horizonY); botPath.close()

    drawPath(
        topPath,
        Brush.verticalGradient(listOf(sunMid.copy(alpha = 0.55f), Color(0xFF0E0820).copy(alpha = 0.85f)), startY = horizonY - maxPeak, endY = horizonY),
    )
    drawPath(topPath, Brush.horizontalGradient(listOf(gridCol, sunTop, sunMid, gridCol)), style = Stroke(if (large) 2.2f else 1.5f))
    drawPath(
        botPath,
        Brush.verticalGradient(listOf(gridCol.copy(alpha = 0.34f), Color.Transparent), startY = horizonY, endY = horizonY + maxPeak * 0.6f),
    )
    // Неоновая линия горизонта
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, gridCol, Color.White, sunMid, Color.Transparent)),
        Offset(0f, horizonY),
        Offset(w, horizonY),
        strokeWidth = if (large) 2.2f else 1.4f,
    )
}

private fun VizPalette.accentOrMid(): Color = this.mid
