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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// =================================================================================================
// ПОЛНОСТЬЮ ПЕРЕСОБРАННЫЕ С НУЛЯ ВИЗУАЛИЗАЦИИ (V3.0):
// 1. Спектр   — Двусторонний левитирующий плазменный спектр с огибающей волной и магнитными пиками
// 2. Party    — Вращающийся 3D зеркальный диско-шар, клубные салюты и угловые стробо-пушки
// 3. 62 LED   — Авиационная приборная панель на 62 стеклянных капсульных светодиода (строго 62 в рядах!)
// 4. Пиксели  — Пиксельный ночной кибер-город: небоскрёбы с горящими окнами и цифровой дождь
// 5. Волна    — 3D Двойная спираль ДНК звука с перекладинами частот и биолюминесценцией
// 6. Кольцо   — Сакральный неоновый лотос-мандала 360° (3 встречно вращающихся яруса лепестков)
// 7. LED-дека — Студийная консоль: два аналоговых стрелочных VU-метра (L/R) + OLED-матрица 24×12
// 8. Энергия  — Спиральная галактика и аккреционный диск чёрной дыры с басовыми ударными волнами
// =================================================================================================

// 1. «Спектр» V3 — Двусторонний левитирующий плазменный спектр с плавной огибающей кривой
internal fun DrawScope.drawBarsPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val count = if (large) min(a.bands, 32) else min(a.bands, 34)
    val padX = if (large) size.width * 0.05f else 3f
    val usableW = (size.width - padX * 2f).coerceAtLeast(10f)
    val gap = usableW / count
    val bw = (gap * 0.46f).coerceIn(2.0f, if (large) 10f else 5f)
    val midY = size.height * 0.50f
    val maxHalfH = size.height * (if (large) 0.40f else 0.44f)

    // Центральный лазерный экватор
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, p.bright.copy(alpha = 0.65f), Color.White.copy(alpha = 0.7f), p.bright.copy(alpha = 0.65f), Color.Transparent)),
        Offset(padX, midY),
        Offset(size.width - padX, midY),
        strokeWidth = if (large) 1.8f else 1.0f,
    )

    // Огибающая верхняя и нижняя плазменная вуаль в большом режиме
    val topEnv = a.pathMain
    val botEnv = a.pathFill
    topEnv.reset()
    botEnv.reset()

    for (i in 0 until count) {
        val srcIdx = ((i.toFloat() / count) * a.bands).toInt().coerceIn(0, a.bands - 1)
        val v = a.levels[srcIdx]
        val pk = a.peaks[srcIdx]
        val frac = i.toFloat() / max(1, count - 1)
        val cx = padX + i * gap + gap * 0.5f
        val upH = (v * maxHalfH).coerceAtLeast(if (large) 3f else 1.8f)
        val dnH = upH * (if (large) 0.78f else 0.65f)
        val col = p.freq(frac)
        val hotCol = lerp(col, Color.White, v * 0.55f)

        if (i == 0) {
            topEnv.moveTo(cx, midY - upH)
            botEnv.moveTo(cx, midY + dnH)
        } else {
            topEnv.lineTo(cx, midY - upH)
            botEnv.lineTo(cx, midY + dnH)
        }

        // Ореол свечения вдоль столбика
        if (large && v > 0.14f) {
            drawCircle(
                Brush.radialGradient(listOf(col.copy(alpha = 0.20f + v * 0.22f), Color.Transparent), Offset(cx, midY - upH), bw * 2.2f),
                bw * 2.2f,
                Offset(cx, midY - upH),
            )
        }

        // Верхняя плазменная капсула
        drawRoundRect(
            Brush.verticalGradient(listOf(hotCol, col, p.deep.copy(alpha = 0.55f)), midY - upH, midY),
            Offset(cx - bw * 0.5f, midY - upH),
            Size(bw, upH - 1.5f),
            CornerRadius(bw * 0.5f),
        )
        // Нижняя зеркальная плазменная капсула
        drawRoundRect(
            Brush.verticalGradient(listOf(p.deep.copy(alpha = 0.55f), col.copy(alpha = 0.72f), hotCol.copy(alpha = 0.65f)), midY, midY + dnH),
            Offset(cx - bw * 0.5f, midY + 1.5f),
            Size(bw, dnH),
            CornerRadius(bw * 0.5f),
        )

        // Парящие магнитные точки-пики сверху и снизу
        if (pk > 0.05f) {
            val pyUp = (midY - pk * maxHalfH - (if (large) 7f else 3f)).coerceAtLeast(3f)
            val dotR = (bw * 0.42f).coerceIn(1.5f, 3.6f)
            drawCircle(Color.White.copy(alpha = 0.75f + pk * 0.25f), dotR, Offset(cx, pyUp))
            if (large) {
                val pyDn = (midY + pk * maxHalfH * 0.78f + 7f).coerceAtMost(size.height - 3f)
                drawCircle(col.copy(alpha = 0.55f + pk * 0.35f), dotR * 0.8f, Offset(cx, pyDn))
            }
        }
    }

    if (large) {
        drawPath(topEnv, p.peak.copy(alpha = 0.30f + a.energy * 0.25f), style = Stroke(1.6f, cap = StrokeCap.Round))
        drawPath(botEnv, p.bright.copy(alpha = 0.20f + a.energy * 0.18f), style = Stroke(1.3f, cap = StrokeCap.Round))
    }
}

// 2. «Party» V3 — 3D Вращающийся зеркальный диско-шар + Клубные фейерверки и стробо-пушки
internal fun DrawScope.drawPartyPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    val colA = Color.hsv(a.partyHue % 360f, 0.90f, 1f)
    val colB = Color.hsv((a.partyHue + 115f) % 360f, 0.88f, 1f)
    val colC = Color.hsv((a.partyHue + 230f) % 360f, 0.85f, 1f)

    if (!large) {
        // Компактная вечеринка: 2 встречных луча + россыпь неоновых вспышек
        for (i in 0..11) {
            val lv = a.levels[(i * a.bands / 12).coerceIn(0, a.bands - 1)]
            val x = (i + 0.5f) * (w / 12f)
            val y = h * 0.5f + sin(a.phase * 3f + i * 0.9f) * h * 0.28f
            val col = when (i % 3) { 0 -> colA; 1 -> colB; else -> colC }
            drawCircle(col.copy(alpha = 0.25f + lv * 0.75f), 2.5f + lv * 6.5f, Offset(x, y))
        }
        return
    }

    // 1. Вспышка зала при ударе баса
    if (a.strobeFlash > 0.04f) {
        drawRect(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = a.strobeFlash * 0.26f), colA.copy(alpha = a.strobeFlash * 0.14f), Color.Transparent),
                Offset(cx, h * 0.36f),
                max(w, h) * 0.85f,
            ),
        )
    }

    // 2. Угловые стробо-пушки снизу слева и справа (лучи пересекаются вверху)
    val beamPath = a.pathMain
    for (side in listOf(-1f, 1f)) {
        val origin = Offset(if (side < 0) w * 0.06f else w * 0.94f, h * 0.96f)
        for (k in 0..1) {
            val sweep = sin(a.phase * (1.5f + k * 0.6f) + side * 1.2f) * w * 0.28f
            val tipX = cx + sweep + (k - 0.5f) * w * 0.18f
            val bCol = if ((side < 0) xor (k == 0)) colA else colB
            val alpha = (0.10f + a.energy * 0.18f + a.strobeFlash * 0.12f).coerceIn(0.06f, 0.34f)
            beamPath.reset()
            beamPath.moveTo(origin.x - 4f, origin.y)
            beamPath.lineTo(origin.x + 4f, origin.y)
            beamPath.lineTo(tipX + w * 0.11f, 0f)
            beamPath.lineTo(tipX - w * 0.11f, 0f)
            beamPath.close()
            drawPath(beamPath, Brush.verticalGradient(listOf(Color.Transparent, bCol.copy(alpha = alpha * 0.5f), bCol.copy(alpha = alpha * 1.3f)), 0f, h))
        }
    }

    // 3. Зеркальные «зайчики» от диско-шара, бегущие по стенам клуба
    val speckCount = 34
    for (s in 0 until speckCount) {
        val ang = s * 0.72f + a.phase * (0.45f + (s % 3) * 0.12f)
        val band = a.levels[(s * a.bands / speckCount).coerceIn(0, a.bands - 1)]
        val sx = ((cx + cos(ang) * w * (0.28f + (s % 5) * 0.11f)) % w + w) % w
        val sy = h * (0.16f + (s % 7) * 0.115f) + sin(ang * 1.3f) * h * 0.05f
        val sc = when (s % 3) { 0 -> colA; 1 -> colB; else -> colC }
        val r = 1.8f + band * 4.2f + a.strobeFlash * 2f
        drawCircle(sc.copy(alpha = 0.25f + band * 0.65f), r * 2.1f, Offset(sx, sy))
        drawCircle(Color.White.copy(alpha = 0.5f + band * 0.5f), r * 0.6f, Offset(sx, sy))
    }

    // 4. Клубные салюты-вспышки по бокам на ударах баса и снейра
    val fwCenters = listOf(Offset(w * 0.20f, h * 0.34f), Offset(w * 0.80f, h * 0.38f))
    fwCenters.forEachIndexed { idx, fc ->
        val prog = ((a.phase * 0.85f + idx * 0.5f) % 1f)
        val rays = 14
        val fCol = if (idx == 0) colB else colC
        val maxR = min(w, h) * (0.14f + a.bassPulse * 0.12f)
        val alpha = (1f - prog) * (0.22f + a.energy * 0.68f)
        for (r in 0 until rays) {
            val ang = (r.toFloat() / rays) * 2f * PI.toFloat() + idx * 0.3f
            val r0 = maxR * (prog * 0.55f)
            val r1 = maxR * prog
            drawLine(
                fCol.copy(alpha = alpha),
                Offset(fc.x + cos(ang) * r0, fc.y + sin(ang) * r0),
                Offset(fc.x + cos(ang) * r1, fc.y + sin(ang) * r1),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round,
            )
            drawCircle(Color.White.copy(alpha = alpha), 1.8f, Offset(fc.x + cos(ang) * r1, fc.y + sin(ang) * r1))
        }
    }

    // 5. Главный 3D ВРАЩАЮЩИЙСЯ ЗЕРКАЛЬНЫЙ ДИСКО-ШАР сверху по центру!
    val ballR = min(w, h) * (0.175f + a.bassPulse * 0.022f)
    val ballCenter = Offset(cx, h * 0.30f)
    // Трос подвеса
    drawLine(Color(0xFF94A3B8), Offset(cx, 0f), Offset(cx, ballCenter.y - ballR), strokeWidth = 2.6f)
    // Ореол вокруг диско-шара
    drawCircle(
        Brush.radialGradient(listOf(colA.copy(alpha = 0.38f + a.strobeFlash * 0.28f), Color.Transparent), ballCenter, ballR * 2.1f),
        ballR * 2.1f,
        ballCenter,
    )
    // Сфера шара
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFF8FAFC), Color(0xFF64748B), Color(0xFF0F172A)),
            Offset(ballCenter.x - ballR * 0.25f, ballCenter.y - ballR * 0.25f),
            ballR * 1.25f,
        ),
        ballR,
        ballCenter,
    )
    // Вращающиеся зеркальные плитки на поверхности 3D-сферы
    val latRows = 7
    val lonCols = 12
    val spin = a.phase * 1.15f
    for (r in 1 until latRows) {
        val lat = -PI.toFloat() * 0.44f + (r.toFloat() / latRows) * PI.toFloat() * 0.88f
        val ringR = cos(lat) * ballR
        val py = ballCenter.y + sin(lat) * ballR
        val tileH = (ballR * 0.22f) * cos(lat).coerceAtLeast(0.35f)
        for (c in 0 until lonCols) {
            val lon = (c.toFloat() / lonCols) * 2f * PI.toFloat() + spin
            if (cos(lon) < -0.15f) continue // обратная сторона шара
            val px = ballCenter.x + sin(lon) * ringR
            val depth = ((cos(lon) + 0.15f) / 1.15f).coerceIn(0f, 1f)
            val tileW = (ballR * 0.21f) * depth
            val shimmer = (0.5f + 0.5f * sin(lon * 3f + r * 1.7f + a.phase * 4f))
            val tCol = when {
                shimmer > 0.82f -> Color.White
                (r + c) % 3 == 0 -> lerp(Color(0xFFCBD5E1), colA, 0.35f + a.energy * 0.45f)
                (r + c) % 3 == 1 -> lerp(Color(0xFF94A3B8), colB, 0.35f + a.energy * 0.45f)
                else -> Color(0xFFE2E8F0)
            }
            drawRect(tCol.copy(alpha = 0.45f + depth * 0.55f), Offset(px - tileW * 0.5f, py - tileH * 0.5f), Size(tileW, tileH))
        }
    }
    drawCircle(Color.White.copy(alpha = 0.45f), ballR, ballCenter, style = Stroke(1.6f))

    // 6. Нижний неоновый пульсирующий танцпол-эквалайзер
    val bars = 24
    val step = (w * 0.88f) / bars
    val x0 = w * 0.06f
    val baseY = h * 0.94f
    for (i in 0 until bars) {
        val v = a.levels[(i * a.bands / bars).coerceIn(0, a.bands - 1)]
        val bh = v * h * 0.28f
        val col = lerp(colA, colC, i.toFloat() / bars)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.9f), col, col.copy(alpha = 0.15f)), baseY - bh, baseY),
            Offset(x0 + i * step + 2f, baseY - bh),
            Size((step - 4f).coerceAtLeast(2f), bh.coerceAtLeast(2f)),
            CornerRadius(4f),
        )
    }
}

// 3. «62 LED» V3 — Авиационная/приборная панель со стеклянными капсульными светодиодами (СТРОГО 62 в рядах!)
internal fun DrawScope.draw62LedsPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    // Строго 62 LED в рядах: 12 + 13 + 12 + 13 + 12 = 62 (large), 31 + 31 = 62 (compact)
    val rows = if (large) intArrayOf(12, 13, 12, 13, 12) else intArrayOf(31, 31)
    val padX = if (large) size.width * 0.055f else 5f
    val padY = if (large) size.height * 0.11f else 4f
    val usableW = (size.width - padX * 2f).coerceAtLeast(10f)
    val usableH = (size.height - padY * 2f).coerceAtLeast(10f)
    val rowH = usableH / rows.size
    val maxCols = rows.max()
    val cellW = usableW / maxCols

    // Корпус приборного блока с металлическими заклёпками
    if (large) {
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFF1A202E), Color(0xFF0C101A), Color(0xFF151C2B))),
            Offset(padX - 10f, padY - 12f),
            Size(usableW + 20f, usableH + 24f),
            CornerRadius(16f),
        )
        drawRoundRect(
            Color(0xFF334155),
            Offset(padX - 10f, padY - 12f),
            Size(usableW + 20f, usableH + 24f),
            CornerRadius(16f),
            style = Stroke(1.8f),
        )
        // 4 угловых винта-заклёпки
        for (rx in listOf(padX - 2f, size.width - padX + 2f)) {
            for (ry in listOf(padY - 4f, size.height - padY + 4f)) {
                drawCircle(Color(0xFF475569), 3.4f, Offset(rx, ry))
                drawCircle(Color(0xFF0F172A), 1.4f, Offset(rx, ry))
            }
        }
    }

    var idx = 0
    for (rowIdx in rows.indices) {
        val colsInRow = rows[rowIdx]
        val rowW = colsInRow * cellW
        val startX = padX + (usableW - rowW) * 0.5f
        val cy = padY + rowIdx * rowH + rowH * 0.5f

        val capW = (cellW * (if (large) 0.56f else 0.64f)).coerceIn(2.6f, if (large) 14f else 5.5f)
        val capH = (rowH * (if (large) 0.62f else 0.72f)).coerceIn(4.5f, if (large) 26f else 11f)
        val cr = CornerRadius(capW * 0.48f)

        for (col in 0 until colsInRow) {
            val ledIdx = idx.coerceAtMost(61)
            val v = a.leds62[ledIdx]
            val ag = a.ledAfterglow62[ledIdx]
            val lit = max(v, ag * 0.82f)
            val cx = startX + col * cellW + cellW * 0.5f
            val posFrac = col.toFloat() / max(1, colsInRow - 1)

            // Новая цветовая шкала V3: сапфир -> небесный -> тёплый янтарь -> неоновый коралл
            val ledCol = when {
                posFrac < 0.35f -> lerp(Color(0xFF3B82F6), Color(0xFF22D3EE), posFrac / 0.35f)
                posFrac < 0.72f -> lerp(Color(0xFF22D3EE), Color(0xFFFBBF24), (posFrac - 0.35f) / 0.37f)
                else -> lerp(Color(0xFFFBBF24), Color(0xFFF43F5E), (posFrac - 0.72f) / 0.28f)
            }

            // Глубокий паз под капсулу
            drawRoundRect(
                Color(0xFF070A11),
                Offset(cx - capW * 0.5f - 1f, cy - capH * 0.5f - 1f),
                Size(capW + 2f, capH + 2f),
                cr,
            )

            // Свечение активной стеклянной капсулы
            if (lit > 0.08f && large) {
                drawCircle(
                    Brush.radialGradient(listOf(ledCol.copy(alpha = lit * 0.38f), Color.Transparent), Offset(cx, cy), capH * 0.95f),
                    capH * 0.95f,
                    Offset(cx, cy),
                )
            }

            // Тело вертикальной стеклянной капсулы
            val fillCol = if (lit > 0.06f) lerp(ledCol.copy(alpha = 0.24f), ledCol, lit) else Color(0xFF172133)
            drawRoundRect(fillCol, Offset(cx - capW * 0.5f, cy - capH * 0.5f), Size(capW, capH), cr)

            // Внутренняя светящаяся нить накала и стеклянный блик
            if (lit > 0.14f) {
                drawRoundRect(
                    lerp(ledCol, Color.White, 0.72f).copy(alpha = lit * 0.92f),
                    Offset(cx - capW * 0.22f, cy - capH * 0.36f),
                    Size(capW * 0.44f, capH * 0.72f),
                    CornerRadius(capW * 0.25f),
                )
            }
            if (large) {
                drawLine(
                    Color.White.copy(alpha = 0.22f + lit * 0.45f),
                    Offset(cx - capW * 0.25f, cy - capH * 0.34f),
                    Offset(cx - capW * 0.25f, cy + capH * 0.20f),
                    strokeWidth = 1.1f,
                    cap = StrokeCap.Round,
                )
            }
            idx++
        }
    }
}

// 4. «Пиксели» V3 — Пиксельный ночной кибер-город (небоскрёбы с окнами-частотами + цифровой дождь!)
internal fun DrawScope.drawPixelsPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val w = size.width
    val h = size.height
    val buildings = if (large) 12 else 18
    val padX = if (large) w * 0.04f else 2f
    val bStep = (w - padX * 2f) / buildings
    val groundY = if (large) h * 0.92f else h * 0.96f

    // 1. Ночное пиксельное небо + цифровой дождь (падающие зелёно-циановые пиксели)
    if (large) {
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF040712), Color(0xFF0D132B), Color(0xFF170E2E)), 0f, groundY),
            Offset.Zero,
            Size(w, groundY),
        )
        // Пиксельная луна в правом верхнем углу
        val moonX = w * 0.84f
        val moonY = h * 0.16f
        val px = 4.5f
        for (dx in -3..3) {
            for (dy in -3..3) {
                if (dx * dx + dy * dy <= 10) {
                    drawRect(Color(0xFFFEF08A).copy(alpha = 0.82f), Offset(moonX + dx * px, moonY + dy * px), Size(px - 0.6f, px - 0.6f))
                }
            }
        }
        // Падающие капли цифрового пиксельного дождя
        for (d in 0..23) {
            val rx = ((d * 67 + 11) % 100) / 100f * w
            val ry = ((a.phase * (55f + (d % 4) * 24f) + d * 39f) % groundY)
            val dCol = if (d % 2 == 0) Color(0xFF22D3EE) else p.bright
            drawRect(dCol.copy(alpha = 0.55f), Offset(rx, ry), Size(3.5f, 3.5f))
            drawRect(dCol.copy(alpha = 0.22f), Offset(rx, (ry - 6f).coerceAtLeast(0f)), Size(3.5f, 3.5f))
        }
    }

    // 2. Пиксельные небоскрёбы — высота и светящиеся окна реагируют на частотные полосы!
    for (i in 0 until buildings) {
        val bIdx = (i * a.bands / buildings).coerceIn(0, a.bands - 1)
        val v = a.levels[bIdx]
        val pk = a.peaks[bIdx]
        val bw = (bStep * 0.84f).coerceAtLeast(6f)
        val bx = padX + i * bStep + (bStep - bw) * 0.5f
        val baseSeedH = 0.22f + ((i * 37 + 13) % 5) * 0.055f
        val bh = (groundY * (baseSeedH + v * (if (large) 0.58f else 0.72f))).coerceIn(8f, groundY - 8f)
        val topY = groundY - bh
        val neonCol = p.freq(i.toFloat() / max(1, buildings - 1))

        // Силуэт небоскрёба
        drawRect(Color(0xFF0B1020), Offset(bx, topY), Size(bw, bh))
        drawRect(neonCol.copy(alpha = 0.45f + v * 0.45f), Offset(bx, topY), Size(bw, bh), style = Stroke(if (large) 1.5f else 0.9f))
        // Неоновая крыша + антенна с маячком на пиках
        drawRect(lerp(neonCol, Color.White, v * 0.5f), Offset(bx, topY), Size(bw, if (large) 3f else 2f))
        if (large && i % 2 == 0) {
            val antH = 8f + pk * 14f
            drawLine(neonCol.copy(alpha = 0.7f), Offset(bx + bw * 0.5f, topY), Offset(bx + bw * 0.5f, topY - antH), strokeWidth = 2f)
            drawRect(Color(0xFFF43F5E).copy(alpha = 0.4f + pk * 0.6f), Offset(bx + bw * 0.5f - 2f, topY - antH - 2f), Size(4f, 4f))
        }

        // Светящиеся пиксельные окна (3 колонки окон на каждом здании!)
        val winCols = if (large) 3 else 2
        val winW = (bw * 0.18f).coerceAtLeast(2f)
        val winH = if (large) 4.2f else 2.2f
        val stepY = if (large) 8.5f else 4.5f
        var wy = groundY - stepY
        var rowNum = 0
        val litRows = ((bh / stepY) * (0.35f + v * 0.75f)).toInt()
        while (wy > topY + 6f) {
            for (wc in 0 until winCols) {
                val wx = bx + (wc + 0.5f) * (bw / winCols) - winW * 0.5f
                val isOn = rowNum <= litRows && ((i * 7 + rowNum * 3 + wc * 5) % 4 != 0 || v > 0.55f)
                val wCol = if (isOn) {
                    if ((rowNum + wc) % 3 == 0) Color(0xFFFDE047) else lerp(neonCol, Color.White, 0.35f)
                } else {
                    Color(0xFF172036)
                }
                drawRect(wCol, Offset(wx, wy), Size(winW, winH))
            }
            wy -= stepY
            rowNum++
        }
    }

    // Пиксельный асфальт и неоновые фары летающего пиксельного авто
    if (large) {
        drawRect(Color(0xFF060812), Offset(0f, groundY), Size(w, h - groundY))
        val carX = ((a.phase * 140f) % (w + 60f)) - 30f
        val carY = groundY + (h - groundY) * 0.45f
        drawRect(Color(0xFFF43F5E), Offset(carX, carY), Size(14f, 4f))
        drawRect(Color(0xFF22D3EE), Offset(w - carX, carY - 6f), Size(14f, 4f))
    }
}

// 5. «Волна» V3 — 3D Двойная спираль ДНК звука (переплетающиеся нити + светящиеся перекладины частот)
internal fun DrawScope.drawFlowingWave(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val w = size.width
    val h = size.height
    val midY = h * 0.50f
    val amp = h * (if (large) 0.27f else 0.38f) * (0.65f + a.energy * 0.52f)
    val steps = if (large) 42 else 28
    val strandA = a.pathMain
    val strandB = a.pathFill
    strandA.reset()
    strandB.reset()

    val colA = lerp(p.bright, Color(0xFF22D3EE), 0.45f)
    val colB = lerp(p.mid, Color(0xFFF43F5E), 0.45f)

    // 1. Перекладины ДНК (базовые пары, реагируют на спектр и сжимаются в 3D-перспективе!)
    for (i in 0 until steps) {
        val xf = i.toFloat() / (steps - 1)
        val x = xf * w
        val edge = sin(xf * PI).toFloat().pow(0.55f)
        val bIdx = (xf * (a.bands - 1)).toInt().coerceIn(0, a.bands - 1)
        val lv = a.levels[bIdx]
        val theta = xf * 10.5f - a.phase * (2.6f + a.mid * 1.4f)
        val waveMod = a.streamMain[(xf * (a.streamLen - 1)).toInt().coerceIn(0, a.streamLen - 1)] * (if (large) h * 0.08f else h * 0.05f)
        val y1 = midY + waveMod + sin(theta) * amp * (0.72f + lv * 0.52f) * edge
        val y2 = midY + waveMod + sin(theta + PI.toFloat()) * amp * (0.72f + lv * 0.52f) * edge

        if (i == 0) {
            strandA.moveTo(x, y1)
            strandB.moveTo(x, y2)
        } else {
            strandA.lineTo(x, y1)
            strandB.lineTo(x, y2)
        }

        // Рисуем перекладину на каждом 2-м шаге
        if (i % 2 == 1 && abs(y1 - y2) > 4f) {
            val depth = 0.45f + 0.55f * abs(cos(theta))
            val rungCol = lerp(colA, colB, 0.5f + 0.5f * sin(theta))
            drawLine(
                rungCol.copy(alpha = (0.28f + lv * 0.55f) * depth * edge),
                Offset(x, y1),
                Offset(x, y2),
                strokeWidth = if (large) 2.2f + lv * 2.0f else 1.3f,
                cap = StrokeCap.Round,
            )
            // Светящиеся узлы-нуклеотиды на концах перекладины
            val nodeR = (if (large) 3.4f else 1.8f) * (0.75f + lv * 0.65f) * edge
            drawCircle(lerp(colA, Color.White, lv * 0.6f), nodeR, Offset(x, y1))
            drawCircle(lerp(colB, Color.White, lv * 0.6f), nodeR, Offset(x, y2))
        }
    }

    // 2. Две переплетающиеся неоновые нити ДНК со свечением
    if (large) {
        drawPath(strandA, colA.copy(alpha = 0.28f), style = Stroke(9f, cap = StrokeCap.Round))
        drawPath(strandB, colB.copy(alpha = 0.28f), style = Stroke(9f, cap = StrokeCap.Round))
    }
    drawPath(strandA, Brush.horizontalGradient(listOf(Color.Transparent, colA, Color.White, colA, Color.Transparent)), style = Stroke(if (large) 3.0f else 1.8f, cap = StrokeCap.Round))
    drawPath(strandB, Brush.horizontalGradient(listOf(Color.Transparent, colB, Color.White, colB, Color.Transparent)), style = Stroke(if (large) 3.0f else 1.8f, cap = StrokeCap.Round))
}

// 6. «Кольцо» V3 — Сакральный неоновый Лотос-Мандала 360° (3 яруса лепестков + сияющие лучи)
internal fun DrawScope.drawRadialPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    if (!large) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val petals = 14
        val step = (size.width * 0.45f) / petals
        for (i in 0 until petals) {
            val v = a.levels[(i * a.bands / petals).coerceIn(0, a.bands - 1)]
            val lh = (v * size.height * 0.44f).coerceAtLeast(2f)
            val col = p.amp(v)
            val dx = (i + 0.5f) * step
            drawOval(col.copy(alpha = 0.78f), Offset(cx + dx - step * 0.35f, cy - lh), Size(step * 0.7f, lh * 2f))
            drawOval(col.copy(alpha = 0.78f), Offset(cx - dx - step * 0.35f, cy - lh), Size(step * 0.7f, lh * 2f))
        }
        return
    }

    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val center = Offset(cx, cy)
    val dim = min(size.width, size.height)

    // Глубокий ореол лотоса
    drawCircle(
        Brush.radialGradient(listOf(p.bright.copy(alpha = 0.22f + a.bassPulse * 0.22f), p.deep.copy(alpha = 0.10f), Color.Transparent), center, dim * 0.46f),
        dim * 0.46f,
        center,
    )

    // 3 встречно вращающихся яруса лепестков (внешний — бас, средний — середина, внутренний — верха)
    val tiers = listOf(
        Triple(16, dim * (0.27f + a.bass * 0.16f), a.phase * 0.18f),
        Triple(12, dim * (0.20f + a.mid * 0.14f), -a.phase * 0.28f),
        Triple(8, dim * (0.12f + a.high * 0.10f), a.phase * 0.42f),
    )
    val petalPath = a.pathMain
    tiers.forEachIndexed { tIdx, (count, radius, rot) ->
        val tierCol = when (tIdx) {
            0 -> p.deep
            1 -> p.mid
            else -> lerp(p.bright, Color.White, 0.35f)
        }
        val baseR = dim * (0.11f - tIdx * 0.025f)
        for (i in 0 until count) {
            val bIdx = ((i.toFloat() / count) * a.bands).toInt().coerceIn(0, a.bands - 1)
            val lv = a.levels[bIdx]
            val ang = (i.toFloat() / count) * 2f * PI.toFloat() + rot
            val tipR = radius + lv * dim * (0.095f - tIdx * 0.015f)
            val spread = (PI.toFloat() / count) * 0.82f

            val tipX = cx + cos(ang) * tipR
            val tipY = cy + sin(ang) * tipR
            val c1X = cx + cos(ang - spread) * (tipR * 0.62f)
            val c1Y = cy + sin(ang - spread) * (tipR * 0.62f)
            val c2X = cx + cos(ang + spread) * (tipR * 0.62f)
            val c2Y = cy + sin(ang + spread) * (tipR * 0.62f)
            val bX = cx + cos(ang) * baseR
            val bY = cy + sin(ang) * baseR

            petalPath.reset()
            petalPath.moveTo(bX, bY)
            petalPath.quadraticTo(c1X, c1Y, tipX, tipY)
            petalPath.quadraticTo(c2X, c2Y, bX, bY)
            petalPath.close()

            val fillCol = lerp(tierCol, p.peak, lv * 0.45f)
            drawPath(petalPath, fillCol.copy(alpha = 0.16f + lv * 0.28f))
            drawPath(petalPath, lerp(fillCol, Color.White, 0.38f).copy(alpha = 0.48f + lv * 0.48f), style = Stroke(if (tIdx == 2) 2.0f else 1.5f))
            if (lv > 0.35f && tIdx == 0) {
                drawCircle(Color.White.copy(alpha = lv * 0.85f), 2.5f, Offset(tipX, tipY))
            }
        }
    }

    // Светящаяся сердцевина мандалы
    val coreR = dim * (0.055f + a.bassPulse * 0.022f)
    drawCircle(Brush.radialGradient(listOf(Color.White, p.bright, Color.Transparent), center, coreR * 1.9f), coreR * 1.9f, center)
    drawCircle(Color.White, coreR * 0.55f, center)
}

// 7. «LED-дека» V3 — Два аналоговых стрелочных VU-метра (L/R) + OLED-матрица 24×12
internal fun DrawScope.drawLedDeckPro(a: FrequencyAnalyzer, p: VizPalette, large: Boolean, sparksMode: Boolean) {
    val cols = a.bands24
    val padX = if (large) size.width * 0.045f else 3f
    val usableW = (size.width - padX * 2f).coerceAtLeast(10f)

    // В большом режиме сверху рисуем 2 винтажных тёплых стрелочных VU-метра (Left / Right)
    val matrixTopY = if (large) size.height * 0.34f else 3f
    if (large) {
        val vuH = size.height * 0.25f
        val vuW = (usableW - 10f) * 0.5f
        val leftVu = (a.bass * 0.65f + a.mid * 0.35f).coerceIn(0f, 1f)
        val rightVu = (a.mid * 0.55f + a.high * 0.45f).coerceIn(0f, 1f)
        drawAnalogVuMeter(Offset(padX, size.height * 0.055f), Size(vuW, vuH), leftVu, p.bright)
        drawAnalogVuMeter(Offset(padX + vuW + 10f, size.height * 0.055f), Size(vuW, vuH), rightVu, p.mid)
    }

    val rows = if (large) 12 else 6
    val padBot = if (large) size.height * 0.07f else 3f
    val usableH = (size.height - matrixTopY - padBot).coerceAtLeast(10f)
    val cellW = usableW / cols
    val cellH = usableH / rows
    val cw = (cellW * 0.74f).coerceAtLeast(2f)
    val ch = (cellH * 0.64f).coerceAtLeast(1.8f)
    val cr = CornerRadius(if (large) 3f else 1.5f)

    if (large) {
        drawRoundRect(Color(0xFF070B14), Offset(padX - 4f, matrixTopY - 4f), Size(usableW + 8f, usableH + 8f), CornerRadius(10f))
        drawRoundRect(Color(0xFF233047), Offset(padX - 4f, matrixTopY - 4f), Size(usableW + 8f, usableH + 8f), CornerRadius(10f), style = Stroke(1.3f))
    }

    for (c in 0 until cols) {
        val lv = a.levels24[c]
        val pk = a.peaks24[c]
        val litCount = (lv * rows + 0.18f).toInt().coerceIn(0, rows)
        val peakRow = (pk * rows).toInt().coerceIn(0, rows - 1)
        val x = padX + c * cellW + (cellW - cw) * 0.5f

        for (r in 0 until rows) {
            val y = matrixTopY + (rows - 1 - r) * cellH + (cellH - ch) * 0.5f
            val hFrac = r.toFloat() / max(1, rows - 1)
            val cellCol = when {
                hFrac < 0.55f -> lerp(Color(0xFF10B981), Color(0xFF34D399), hFrac / 0.55f)
                hFrac < 0.82f -> lerp(Color(0xFFFBBF24), Color(0xFFF59E0B), (hFrac - 0.55f) / 0.27f)
                else -> Color(0xFFF43F5E)
            }

            if (sparksMode) {
                val sparkAlpha = a.sparkMatrix[c * 12 + (r * 12 / rows).coerceIn(0, 11)]
                val active = r < litCount
                val intensity = max(if (active) 0.45f + hFrac * 0.5f else 0f, sparkAlpha)
                if (intensity > 0.06f) {
                    drawRoundRect(lerp(cellCol, Color.White, sparkAlpha * 0.6f).copy(alpha = intensity.coerceIn(0f, 1f)), Offset(x, y), Size(cw, ch), cr)
                } else if (large) {
                    drawRoundRect(Color(0xFF101726), Offset(x, y), Size(cw, ch), cr)
                }
            } else {
                val isLit = r < litCount
                val isPeak = pk > 0.04f && r == peakRow && !isLit
                when {
                    isLit -> drawRoundRect(cellCol, Offset(x, y), Size(cw, ch), cr)
                    isPeak -> drawRoundRect(Color.White.copy(alpha = 0.92f), Offset(x, y), Size(cw, ch * 0.72f), cr)
                    large -> drawRoundRect(Color(0xFF111827), Offset(x, y), Size(cw, ch), cr)
                }
            }
        }
    }
}

private fun DrawScope.drawAnalogVuMeter(topLeft: Offset, sz: Size, level: Float, accent: Color) {
    // Тёплое янтарное окошко стрелочного индикатора
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF2B2216), Color(0xFF1A140E)), topLeft.y, topLeft.y + sz.height),
        topLeft,
        sz,
        CornerRadius(10f),
    )
    drawRoundRect(Color(0xFF475569), topLeft, sz, CornerRadius(10f), style = Stroke(1.4f))

    val pivot = Offset(topLeft.x + sz.width * 0.5f, topLeft.y + sz.height * 0.96f)
    val arcR = min(sz.width * 0.44f, sz.height * 0.80f)
    // Шкала-дуга (-20 dB ... 0 dB ... +3 dB красная зона)
    drawArc(
        Color(0xFFFDE68A).copy(alpha = 0.65f),
        startAngle = 212f,
        sweepAngle = 82f,
        useCenter = false,
        topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(2.2f, cap = StrokeCap.Round),
    )
    drawArc(
        Color(0xFFEF4444).copy(alpha = 0.9f),
        startAngle = 294f,
        sweepAngle = 34f,
        useCenter = false,
        topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(2.8f, cap = StrokeCap.Round),
    )
    // Стрелка прибора
    val needleDeg = 214f + level.coerceIn(0f, 1f) * 112f
    val rad = needleDeg * (PI.toFloat() / 180f)
    val tip = Offset(pivot.x + cos(rad) * (arcR * 0.95f), pivot.y + sin(rad) * (arcR * 0.95f))
    drawLine(accent.copy(alpha = 0.45f), pivot, tip, strokeWidth = 4.5f, cap = StrokeCap.Round)
    drawLine(Color(0xFFFFFBEB), pivot, tip, strokeWidth = 2.0f, cap = StrokeCap.Round)
    drawCircle(Color(0xFF94A3B8), 4.2f, pivot)
}

// 8. «Энергия» V3 — Спиральная галактика и чёрная дыра с аккреционным диском
internal fun DrawScope.drawEnergyCloud(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val center = Offset(cx, cy)
    val dim = min(size.width, size.height)

    // 1. Аккреционное свечение галактического ядра
    val haloR = dim * (0.42f + a.bassPulse * 0.14f)
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFF02040A), p.mid.copy(alpha = 0.34f + a.bassPulse * 0.25f), p.deep.copy(alpha = 0.12f), Color.Transparent),
            center,
            haloR,
        ),
        haloR,
        center,
    )

    // 2. 3 логарифмических спиральных рукава звёздной пыли!
    val arms = 3
    val starsPerArm = if (large) 26 else 14
    val rot = a.phase * (0.42f + a.mid * 0.35f)
    for (arm in 0 until arms) {
        val armBase = arm * (2f * PI.toFloat() / arms) + rot
        for (s in 0 until starsPerArm) {
            val frac = s.toFloat() / starsPerArm
            val bIdx = (frac * (a.bands - 1)).toInt().coerceIn(0, a.bands - 1)
            val lv = a.levels[bIdx]
            val r = dim * (0.09f + frac * (0.39f + a.bassPulse * 0.06f))
            val ang = armBase + frac * 3.8f + sin(s * 1.9f) * 0.18f
            val sx = cx + cos(ang) * r * (if (large) 1.05f else 2.2f)
            val sy = cy + sin(ang) * r * (if (large) 0.92f else 0.72f)
            val col = p.freq(frac)
            val starR = (if (large) 1.6f else 1.0f) + lv * (if (large) 3.8f else 2.0f)

            if (large && lv > 0.22f) {
                drawCircle(
                    Brush.radialGradient(listOf(col.copy(alpha = 0.38f * lv), Color.Transparent), Offset(sx, sy), starR * 3.2f),
                    starR * 3.2f,
                    Offset(sx, sy),
                )
            }
            drawCircle(lerp(col, Color.White, 0.45f + lv * 0.5f), starR, Offset(sx, sy))
        }
    }

    // 3. Огненно-неоновое кольцо горизонта событий и чёрное ядро в центре
    val bhR = dim * (if (large) 0.088f else 0.24f) * (1f + a.bassPulse * 0.16f)
    drawCircle(
        Brush.sweepGradient(listOf(p.bright, Color.White, p.mid, p.deep, p.bright), center),
        bhR * 1.22f,
        center,
        style = Stroke(width = if (large) 3.2f + a.bassPulse * 2.5f else 1.8f),
    )
    drawCircle(Color(0xFF02040A), bhR, center)

    // Ударная волна сверхновой на сильном басу
    if (large && a.bassHit > 0.25f) {
        val shockR = bhR * 1.5f + (1f - a.bassHit) * dim * 0.34f
        drawCircle(p.peak.copy(alpha = a.bassHit * 0.55f), shockR, center, style = Stroke(2.2f))
    }
}
