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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// =================================================================================================
// 10. «Рок-банда» V3.0 — ПОЛНОСТЬЮ НОВАЯ СЦЕНА И ПЕРСОНАЖИ С НУЛЯ:
// • Задник: гигантская живая LED-стена эквалайзера + 3 неоновых подиума + лазерная сцена
// • Слева: Таракан-барабанщик в кибер-визоре за неоновой ударной установкой (барабаны и бас)
// • В центре: Серый вислоухий певец в неоновом бомбере с беспроводным микрофоном (вокал)
// • Справа: Белый крыс в наушниках за двухъярусным световым СИНТЕЗАТОРОМ (синтезатор/мелодия)
// =================================================================================================

internal fun DrawScope.drawRockBand(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val w = size.width
    val h = size.height

    val drumCol = Color(0xFFFF9F1C)   // янтарь — Таракан на барабанах
    val vocalCol = Color(0xFF38BDF8)  // циан — Серый вислоухий певец
    val synthCol = Color(0xFFE879F9)  // неоновый фиолет/маджента — Белый крыс на синтезаторе

    if (!large) {
        // Компактная 3-канальная мини-сцена (Барабаны / Вокал / Синтезатор)
        val segW = w / 3f
        val levels = floatArrayOf(a.drumsLevel, a.vocalLevel, a.guitarLevel)
        val cols = arrayOf(drumCol, vocalCol, synthCol)
        for (i in 0..2) {
            val cx = segW * (i + 0.5f)
            val lv = levels[i].coerceIn(0f, 1f)
            val col = cols[i]
            drawCircle(
                Brush.radialGradient(listOf(col.copy(alpha = 0.20f + lv * 0.45f), Color.Transparent), Offset(cx, h * 0.5f), segW * 0.5f),
                segW * 0.5f,
                Offset(cx, h * 0.5f),
            )
            val bars = 6
            val bw = (segW * 0.62f) / bars
            val x0 = cx - bars * bw * 0.5f
            for (b in 0 until bars) {
                val shape = 1f - abs(b - 2.5f) * 0.22f
                val bh = (h * (0.14f + lv * 0.76f * shape)).coerceIn(3f, h * 0.88f)
                drawRoundRect(
                    col.copy(alpha = 0.5f + lv * 0.5f),
                    Offset(x0 + b * bw + 1f, h * 0.5f - bh * 0.5f),
                    Size((bw - 2f).coerceAtLeast(2f), bh),
                    CornerRadius(3f),
                )
            }
        }
        return
    }

    val floorY = h * 0.77f
    val u = min(w, h) * 0.01f

    // 1. Футуристический тёмный концертный зал
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF040610), Color(0xFF0D1026), Color(0xFF170D2C), Color(0xFF070912)),
            0f,
            h,
        ),
    )

    // 2. ГИГАНТСКАЯ LED-СТЕНА ЭКВАЛАЙЗЕРА НА ЗАДНИКЕ СЦЕНЫ (реагирует на реальный спектр!)
    val wallCols = 16
    val wallPad = w * 0.06f
    val wallW = w - wallPad * 2f
    val colStep = wallW / wallCols
    val wallTop = h * 0.09f
    val wallBot = floorY - h * 0.04f
    val wallH = wallBot - wallTop

    drawRoundRect(
        Color(0xFF080C18).copy(alpha = 0.82f),
        Offset(wallPad - 6f, wallTop - 6f),
        Size(wallW + 12f, wallH + 12f),
        CornerRadius(12f),
    )
    drawRoundRect(
        Color(0xFF28344E),
        Offset(wallPad - 6f, wallTop - 6f),
        Size(wallW + 12f, wallH + 12f),
        CornerRadius(12f),
        style = Stroke(1.6f),
    )

    for (c in 0 until wallCols) {
        val lv = a.levels[(c * a.bands / wallCols).coerceIn(0, a.bands - 1)]
        val segs = 10
        val lit = (lv * segs + 0.15f).toInt().coerceIn(0, segs)
        val cx = wallPad + c * colStep + 2.5f
        val cw = (colStep - 5f).coerceAtLeast(3f)
        val sh = (wallH / segs) - 2.5f
        val col = when {
            c < 5 -> drumCol
            c < 11 -> vocalCol
            else -> synthCol
        }
        for (r in 0 until segs) {
            val sy = wallBot - (r + 1) * (wallH / segs) + 1.2f
            val on = r < lit
            drawRoundRect(
                if (on) col.copy(alpha = 0.20f + (r.toFloat() / segs) * 0.30f) else Color(0xFF101728).copy(alpha = 0.45f),
                Offset(cx, sy),
                Size(cw, sh.coerceAtLeast(2f)),
                CornerRadius(2.5f),
            )
        }
    }

    // 3. Потолочные лазерные лучи (качаются в такт музыке)
    for (l in 0..3) {
        val sx = w * (0.14f + l * 0.24f)
        val swing = sin(a.phase * (1.3f + l * 0.25f) + l) * w * 0.18f
        val lCol = when (l % 3) { 0 -> drumCol; 1 -> vocalCol; else -> synthCol }
        drawLine(
            Brush.verticalGradient(listOf(lCol.copy(alpha = 0.45f + a.energy * 0.35f), Color.Transparent), 0f, floorY),
            Offset(sx, h * 0.03f),
            Offset(sx + swing, floorY),
            strokeWidth = 2.0f,
        )
    }

    // 4. Неоновый сценический пол + перспективная сетка + 3 светящихся подиума под музыкантами
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF171D34), Color(0xFF090C18)), floorY, h),
        Offset(0f, floorY),
        Size(w, h - floorY),
    )
    for (g in -5..5) {
        drawLine(
            Color(0xFF38BDF8).copy(alpha = 0.14f),
            Offset(w * 0.5f + g * w * 0.07f, floorY),
            Offset(w * 0.5f + g * w * 0.16f, h),
            strokeWidth = 1.1f,
        )
    }
    drawLine(
        Brush.horizontalGradient(listOf(drumCol, vocalCol, synthCol)),
        Offset(0f, floorY),
        Offset(w, floorY),
        strokeWidth = 2.4f,
    )

    val drumX = w * 0.21f
    val singerX = w * 0.50f
    val synthX = w * 0.79f

    drawNeonPodium(Offset(drumX, floorY + 2.2f * u), 14.5f * u, 3.0f * u, drumCol, a.drumsLevel)
    drawNeonPodium(Offset(singerX, floorY + 4.0f * u), 13.5f * u, 3.0f * u, vocalCol, a.vocalLevel)
    drawNeonPodium(Offset(synthX, floorY + 2.6f * u), 14.5f * u, 3.0f * u, synthCol, a.guitarLevel)

    // 5. ТРИ ПОЛНОСТЬЮ НОВЫХ УЧАСТНИКА РОК-БАНДЫ V3.0
    drawCyberCockroachDrummer(
        base = Offset(drumX, floorY + 1.8f * u),
        u = u,
        level = a.drumsLevel,
        kick = a.drumKick,
        snare = a.drumSnare,
        leftStick = a.drumLeftStick,
        rightStick = a.drumRightStick,
        phase = a.phase,
        accent = drumCol,
    )

    drawCyberFoldSinger(
        base = Offset(singerX, floorY + 3.6f * u),
        u = u,
        vocal = a.vocalLevel,
        mouth = a.vocalMouth,
        notePhase = a.vocalNotePhase,
        phase = a.phase,
        accent = vocalCol,
    )

    drawWhiteRatSynthesizer(
        base = Offset(synthX, floorY + 2.2f * u),
        u = u,
        synth = a.guitarLevel,
        strum = a.guitarStrum,
        sPhase = a.guitarPhase,
        phase = a.phase,
        accent = synthCol,
    )
}

private fun DrawScope.drawNeonPodium(center: Offset, rx: Float, ry: Float, col: Color, energy: Float) {
    drawOval(
        Brush.radialGradient(listOf(col.copy(alpha = 0.22f + energy * 0.45f), Color.Transparent), center, rx * 1.2f),
        Offset(center.x - rx * 1.2f, center.y - ry * 1.3f),
        Size(rx * 2.4f, ry * 2.6f),
    )
    drawOval(Color(0xFF0E1424), Offset(center.x - rx, center.y - ry), Size(rx * 2f, ry * 2f))
    drawOval(
        lerp(col, Color.White, energy * 0.55f),
        Offset(center.x - rx, center.y - ry),
        Size(rx * 2f, ry * 2f),
        style = Stroke(2.2f + energy * 1.2f),
    )
}

// ======================= 1. НОВЫЙ ТАРАКАН-БАРАБАНЩИК (V3 КИБЕР-УСТАНОВКА) =======================
private fun DrawScope.drawCyberCockroachDrummer(
    base: Offset,
    u: Float,
    level: Float,
    kick: Float,
    snare: Float,
    leftStick: Float,
    rightStick: Float,
    phase: Float,
    accent: Color,
) {
    val bx = base.x
    val by = base.y
    val groove = (kick * 2.1f + sin(phase * 6.2f) * level * 1.0f) * u

    val shellDark = Color(0xFF3E1908)
    val shellMid = Color(0xFF7C3211)
    val shellBright = Color(0xFFCA6626)

    // --- Неоновые стойки тарелок ---
    val leftCym = Offset(bx - 12.2f * u, by - 23.0f * u)
    val rightCym = Offset(bx + 12.2f * u, by - 22.0f * u)
    drawLine(Color(0xFF64748B), Offset(leftCym.x, by - 0.5f * u), leftCym, strokeWidth = 2.0f)
    drawLine(Color(0xFF64748B), Offset(rightCym.x, by - 0.5f * u), rightCym, strokeWidth = 2.0f)

    // --- Таракан в футуристичном рок-образе (сидит за кибер-установкой) ---
    val torso = Offset(bx, by - 18.0f * u + groove * 0.5f)
    val head = Offset(bx, by - 25.8f * u + groove)

    // Сегментированный хитиновый торс с неоновой полосой-бронёй
    drawRoundRect(
        Brush.verticalGradient(listOf(shellBright, shellMid, shellDark), torso.y - 6f * u, torso.y + 7f * u),
        Offset(torso.x - 5.4f * u, torso.y - 5.6f * u),
        Size(10.8f * u, 12.0f * u),
        CornerRadius(16f),
    )
    drawLine(accent.copy(alpha = 0.85f), Offset(torso.x, torso.y - 4.8f * u), Offset(torso.x, torso.y + 3.5f * u), strokeWidth = 2.2f, cap = StrokeCap.Round)

    // Нижняя пара лап по бокам
    for (side in listOf(-1f, 1f)) {
        drawLine(shellMid, Offset(torso.x + side * 5.0f * u, torso.y + 1.5f * u), Offset(torso.x + side * 8.6f * u, torso.y + 4.2f * u), strokeWidth = 2.4f, cap = StrokeCap.Round)
    }

    // Новая стилизованная голова таракана
    drawOval(
        Brush.radialGradient(listOf(shellBright, shellMid, shellDark), head, 6.2f * u),
        Offset(head.x - 4.6f * u, head.y - 3.8f * u),
        Size(9.2f * u, 7.6f * u),
    )
    // Неоновый ирокез-гребень
    for (sp in -1..1) {
        val sx = head.x + sp * 1.4f * u
        drawLine(lerp(accent, Color.White, 0.3f), Offset(sx, head.y - 3.4f * u), Offset(sx + sp * 0.8f * u, head.y - 6.4f * u), strokeWidth = 2.2f, cap = StrokeCap.Round)
    }

    // Длинные живые усы-антенны (пружинят в такт ударам!)
    for (side in listOf(-1f, 1f)) {
        val whip = (if (side < 0) leftStick else rightStick) * 4.6f * u + sin(phase * 7.5f + side) * (1.4f * u)
        val ant = Path().apply {
            moveTo(head.x + side * 2.0f * u, head.y - 3.2f * u)
            quadraticTo(head.x + side * 7.5f * u, head.y - 11.0f * u - whip, head.x + side * 12.8f * u, head.y - 8.2f * u - whip * 0.4f)
        }
        drawPath(ant, shellBright, style = Stroke(1.9f, cap = StrokeCap.Round))
        drawCircle(accent, 0.8f * u, Offset(head.x + side * 12.8f * u, head.y - 8.2f * u - whip * 0.4f))
    }

    // Цельный светящийся КИБЕР-ВИЗОР (широкий неоновый экран-очки)
    val visorCol = lerp(Color(0xFF22D3EE), accent, 0.45f + snare * 0.45f)
    drawRoundRect(Color(0xFF070B14), Offset(head.x - 4.6f * u, head.y - 1.9f * u), Size(9.2f * u, 3.0f * u), CornerRadius(6f))
    drawRoundRect(
        Brush.horizontalGradient(listOf(accent, visorCol, Color.White, visorCol, accent), head.x - 4.2f * u, head.x + 4.2f * u),
        Offset(head.x - 4.1f * u, head.y - 1.4f * u),
        Size(8.2f * u, 2.0f * u),
        CornerRadius(5f),
    )

    // 2 пары передних лапок с 2 парами светящихся лазерных палочек!
    val lh = Offset(bx - 6.8f * u, by - 15.0f * u - leftStick * 4.5f * u)
    val rh = Offset(bx + 6.8f * u, by - 15.0f * u - rightStick * 4.5f * u)
    drawLine(shellBright, Offset(torso.x - 4.8f * u, torso.y - 2.6f * u), lh, strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(shellBright, Offset(torso.x + 4.8f * u, torso.y - 2.6f * u), rh, strokeWidth = 2.8f, cap = StrokeCap.Round)

    val lTip = if (leftStick > 0.32f) Offset(bx - 10.6f * u, by - 22.0f * u + leftStick * 1.8f * u) else Offset(bx - 4.2f * u, by - 11.8f * u - leftStick * 6.5f * u)
    val rTip = if (rightStick > 0.32f) Offset(bx + 10.6f * u, by - 21.2f * u + rightStick * 1.8f * u) else Offset(bx + 4.2f * u, by - 11.8f * u - rightStick * 6.5f * u)
    drawLine(accent.copy(alpha = 0.55f), lh, lTip, strokeWidth = 4.6f, cap = StrokeCap.Round)
    drawLine(Color.White, lh, lTip, strokeWidth = 2.0f, cap = StrokeCap.Round)
    drawLine(accent.copy(alpha = 0.55f), rh, rTip, strokeWidth = 4.6f, cap = StrokeCap.Round)
    drawLine(Color.White, rh, rTip, strokeWidth = 2.0f, cap = StrokeCap.Round)

    // --- Новая электронно-неоновая ударная установка ---
    // Боковые светящиеся пэды-барабаны
    for (pair in listOf(-8.0f to snare, 8.0f to (snare * 0.8f + rightStick * 0.4f))) {
        val px = bx + pair.first * u
        val py = by - 11.2f * u
        val hit = pair.second.coerceIn(0f, 1f)
        drawOval(Color(0xFF111827), Offset(px - 3.9f * u, py - 2.0f * u), Size(7.8f * u, 4.0f * u))
        drawOval(lerp(accent, Color.White, hit * 0.8f), Offset(px - 3.9f * u, py - 2.0f * u), Size(7.8f * u, 4.0f * u), style = Stroke(2.0f + hit * 1.5f))
        if (hit > 0.25f) {
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = hit * 0.65f), accent.copy(alpha = hit * 0.3f), Color.Transparent), Offset(px, py), 6.2f * u), 6.2f * u, Offset(px, py))
        }
    }

    // Прозрачно-неоновая бас-бочка в центре с пульсирующими кольцами баса
    val kickR = (6.8f + kick * 1.3f) * u
    val kickC = Offset(bx, by - 6.8f * u)
    if (kick > 0.14f) {
        drawCircle(accent.copy(alpha = kick * 0.45f), kickR * (1.25f + kick * 0.45f), kickC, style = Stroke(2.2f))
    }
    drawCircle(Color(0xFF0A0F1E), kickR, kickC)
    drawCircle(lerp(accent, Color.White, kick * 0.6f), kickR, kickC, style = Stroke(3.0f))
    drawCircle(accent.copy(alpha = 0.55f + kick * 0.4f), kickR * 0.58f, kickC, style = Stroke(1.8f))
    drawCircle(lerp(accent, Color.White, kick * 0.8f), kickR * (0.20f + kick * 0.12f), kickC)

    // 2 лазерные неоновые тарелки сверху
    drawLaserCymbal(leftCym, 5.2f * u, -15f - leftStick * 18f, leftStick, accent)
    drawLaserCymbal(rightCym, 5.2f * u, 15f + rightStick * 18f, rightStick, accent)
}

private fun DrawScope.drawLaserCymbal(center: Offset, rx: Float, angle: Float, hit: Float, col: Color) {
    rotate(angle, center) {
        if (hit > 0.2f) {
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = hit * 0.65f), col.copy(alpha = hit * 0.35f), Color.Transparent), center, rx * 1.6f), rx * 1.6f, center)
        }
        drawOval(
            Brush.horizontalGradient(listOf(Color(0xFFD97706), Color(0xFFFEF08A), col), center.x - rx, center.x + rx),
            Offset(center.x - rx, center.y - rx * 0.21f),
            Size(rx * 2f, rx * 0.42f),
        )
        drawOval(Color.White.copy(alpha = 0.6f + hit * 0.4f), Offset(center.x - rx, center.y - rx * 0.21f), Size(rx * 2f, rx * 0.42f), style = Stroke(1.2f))
    }
}

// ======================= 2. НОВЫЙ СЕРЫЙ ВИСЛОУХИЙ ПЕВЕЦ (V3 НЕОНОВЫЙ ФРОНТМЕН) =======================
private fun DrawScope.drawCyberFoldSinger(
    base: Offset,
    u: Float,
    vocal: Float,
    mouth: Float,
    notePhase: Float,
    phase: Float,
    accent: Color,
) {
    val cx = base.x
    val by = base.y
    val sway = sin(phase * 3.0f) * (1.8f * u * (0.25f + vocal))
    val bounce = abs(sin(phase * 5.2f)) * (1.1f * u * vocal)

    val furMid = Color(0xFF94A3B8)    // бархатный серебристо-серый окрас
    val furLight = Color(0xFFDCE4EE)  // светлые щёки и грудка
    val furDark = Color(0xFF475569)   // тени и ушки
    val hoodie = Color(0xFF111827)    // тёмный неоновый бомбер

    // Хвостик позади
    val tailWag = sin(phase * 3.8f) * 3.0f * u
    val tail = Path().apply {
        moveTo(cx - 4.2f * u + sway * 0.4f, by - 5.2f * u)
        quadraticTo(cx - 12.0f * u, by - 7.5f * u + tailWag, cx - 10.2f * u, by - 14.0f * u + tailWag * 0.5f)
    }
    drawPath(tail, furDark, style = Stroke(2.8f, cap = StrokeCap.Round))
    drawPath(tail, furMid, style = Stroke(1.8f, cap = StrokeCap.Round))

    // Кроссовки с неоновой подошвой
    for (sx in listOf(-4.5f, 1.3f)) {
        drawRoundRect(Color(0xFF1E293B), Offset(cx + sx * u, by - 7.2f * u), Size(3.3f * u, 7.2f * u), CornerRadius(6f))
        drawLine(accent, Offset(cx + sx * u, by - 0.8f * u), Offset(cx + (sx + 3.3f) * u, by - 0.8f * u), strokeWidth = 2.0f, cap = StrokeCap.Round)
    }

    // Неоновый бомбер/худи с яркой окантовкой
    val body = Offset(cx + sway * 0.55f, by - 15.2f * u - bounce * 0.4f)
    drawRoundRect(hoodie, Offset(body.x - 6.8f * u, body.y - 7.4f * u), Size(13.6f * u, 14.6f * u), CornerRadius(18f))
    drawRoundRect(accent.copy(alpha = 0.65f + vocal * 0.35f), Offset(body.x - 6.8f * u, body.y - 7.4f * u), Size(13.6f * u, 14.6f * u), CornerRadius(18f), style = Stroke(1.8f))
    // Светящаяся молния и знак эквалайзера на груди худи
    drawLine(accent, Offset(body.x, body.y - 7.0f * u), Offset(body.x, body.y + 6.4f * u), strokeWidth = 1.6f)
    for (b in -2..2) {
        val bh = (1.2f + vocal * 2.6f * (1f - abs(b) * 0.25f)) * u
        drawLine(Color.White.copy(alpha = 0.85f), Offset(body.x + b * 1.4f * u, body.y - bh * 0.5f), Offset(body.x + b * 1.4f * u, body.y + bh * 0.5f), strokeWidth = 1.6f, cap = StrokeCap.Round)
    }

    // ГОЛОВА СЕРОГО ВИСЛОУХОГО ПЕВЦА (круглая, с мягкими прижатыми висячими ушами!)
    val head = Offset(cx + sway, by - 27.8f * u - bounce)
    val headR = 7.6f * u

    // Висячие сложенные ушки (вислоухий силуэт!)
    for (side in listOf(-1f, 1f)) {
        val ear = Path().apply {
            moveTo(head.x + side * 2.2f * u, head.y - 6.8f * u)
            quadraticTo(head.x + side * 7.8f * u, head.y - 7.4f * u, head.x + side * 8.4f * u, head.y - 2.2f * u)
            quadraticTo(head.x + side * 5.8f * u, head.y - 1.6f * u, head.x + side * 5.2f * u, head.y - 4.2f * u)
            close()
        }
        drawPath(ear, furDark)
        drawPath(ear, furLight.copy(alpha = 0.55f), style = Stroke(1.3f))
    }

    // Объёмная серая голова
    drawCircle(
        Brush.radialGradient(listOf(furLight, furMid, furDark), Offset(head.x - 1.5f * u, head.y - 1.5f * u), headR * 1.25f),
        headR,
        head,
    )
    // Нежные щёчки и полоски
    drawCircle(furLight.copy(alpha = 0.72f), 2.5f * u, Offset(head.x - 2.3f * u, head.y + 2.2f * u))
    drawCircle(furLight.copy(alpha = 0.72f), 2.5f * u, Offset(head.x + 2.3f * u, head.y + 2.2f * u))

    // Сияющие изумрудно-золотые глаза (при мощном вокале жмурятся от эмоций!)
    val eyeY = head.y - 0.8f * u
    val belting = vocal > 0.56f
    for (side in listOf(-1f, 1f)) {
        val ex = head.x + side * 2.9f * u
        if (belting) {
            drawArc(Color(0xFF0F172A), 195f, 150f, false, Offset(ex - 2.0f * u, eyeY - 1.4f * u), Size(4.0f * u, 2.8f * u), style = Stroke(2.4f, cap = StrokeCap.Round))
        } else {
            drawCircle(Color(0xFF0F172A), 2.0f * u, Offset(ex, eyeY))
            drawCircle(Color(0xFF34D399), 1.68f * u, Offset(ex, eyeY))
            drawCircle(Color(0xFF06101C), 0.9f * u, Offset(ex, eyeY))
            drawCircle(Color.White, 0.5f * u, Offset(ex - 0.55f * u, eyeY - 0.55f * u))
        }
    }

    // Розовый носик
    val nose = Path().apply {
        moveTo(head.x - 1.1f * u, head.y + 1.0f * u)
        lineTo(head.x + 1.1f * u, head.y + 1.0f * u)
        lineTo(head.x, head.y + 2.2f * u)
        close()
    }
    drawPath(nose, Color(0xFFF472B6))

    // Поющий рот строго по вокалу!
    if (mouth > 0.08f) {
        val ow = (2.1f + mouth * 2.1f) * u
        val oh = (0.5f + mouth * 3.3f) * u
        drawOval(Color(0xFF7F1D1D), Offset(head.x - ow * 0.5f, head.y + 2.4f * u), Size(ow, oh))
        drawOval(Color(0xFFFB7185), Offset(head.x - ow * 0.28f, head.y + 2.4f * u + oh * 0.5f), Size(ow * 0.56f, oh * 0.42f))
    } else {
        drawArc(furDark, 15f, 150f, false, Offset(head.x - 1.6f * u, head.y + 2.0f * u), Size(3.2f * u, 1.4f * u), style = Stroke(1.5f, cap = StrokeCap.Round))
    }

    // Белые усы
    for (side in listOf(-1f, 1f)) {
        for (k in -1..1) {
            drawLine(Color.White.copy(alpha = 0.72f), Offset(head.x + side * 3.2f * u, head.y + (1.7f + k * 0.9f) * u), Offset(head.x + side * 8.4f * u, head.y + (1.3f + k * 1.4f) * u), strokeWidth = 1.2f)
        }
    }

    // Беспроводной НЕОНОВЫЙ МИКРОФОН в правой лапе прямо у рта + левая лапа качает зал!
    val micPos = Offset(head.x + 3.6f * u, head.y + 5.2f * u)
    val rArm = Offset(body.x + 5.6f * u, body.y - 3.6f * u)
    drawLine(hoodie, rArm, Offset(micPos.x + 2.2f * u, micPos.y + 3.4f * u), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawCircle(furMid, 1.8f * u, Offset(micPos.x + 1.8f * u, micPos.y + 3.2f * u))

    // Ручка и сияющая сетка беспроводного микрофона
    drawLine(Color(0xFF0F172A), Offset(micPos.x + 2.4f * u, micPos.y + 4.4f * u), micPos, strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(accent, Offset(micPos.x + 1.8f * u, micPos.y + 3.2f * u), Offset(micPos.x + 0.8f * u, micPos.y + 1.4f * u), strokeWidth = 1.8f)
    drawCircle(Color(0xFFE2E8F0), 2.0f * u, micPos)
    drawCircle(accent.copy(alpha = 0.45f + vocal * 0.55f), 2.0f * u, micPos, style = Stroke(1.5f))

    // Левая лапа вскидывается вверх на припеве!
    val lPaw = Offset(body.x - 9.2f * u, body.y - 1.5f * u - vocal * 8.2f * u)
    drawLine(hoodie, Offset(body.x - 5.6f * u, body.y - 3.6f * u), lPaw, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawCircle(furMid, 1.8f * u, lPaw)

    // Голографические вокальные волны и ноты ТОЛЬКО когда звучит вокал
    if (vocal > 0.14f) {
        val ringR = (3.4f + ((notePhase * 1.5f) % 1f) * 9.0f) * u
        val ringA = (1f - ((notePhase * 1.5f) % 1f)) * vocal * 0.78f
        drawCircle(accent.copy(alpha = ringA), ringR, micPos, style = Stroke(2.0f))

        for (n in 0..2) {
            val prog = (notePhase * 0.65f + n * 0.33f) % 1f
            val nx = micPos.x + sin(prog * 5f + n * 2f) * 5.2f * u + (n - 1) * 3.0f * u
            val ny = micPos.y - 3.5f * u - prog * 17.0f * u
            val na = sin(prog * PI).toFloat() * vocal.coerceIn(0f, 1f)
            if (na > 0.06f) {
                val nCol = lerp(accent, Color.White, 0.45f).copy(alpha = na)
                drawOval(nCol, Offset(nx - 1.5f * u, ny - 1.0f * u), Size(2.8f * u, 2.0f * u))
                drawLine(nCol, Offset(nx + 1.1f * u, ny), Offset(nx + 1.1f * u, ny - 4.4f * u), strokeWidth = 1.8f, cap = StrokeCap.Round)
                drawLine(nCol, Offset(nx + 1.1f * u, ny - 4.4f * u), Offset(nx + 3.4f * u, ny - 3.2f * u), strokeWidth = 1.8f, cap = StrokeCap.Round)
            }
        }
    }
}

// ======================= 3. НОВЫЙ БЕЛЫЙ КРЫС НА СИНТЕЗАТОРЕ (V3 SYNTH-WAVE!) =======================
private fun DrawScope.drawWhiteRatSynthesizer(
    base: Offset,
    u: Float,
    synth: Float,
    strum: Float,
    sPhase: Float,
    phase: Float,
    accent: Color,
) {
    val rx = base.x
    val by = base.y
    val bob = sin(sPhase * 1.5f) * (1.6f * u * (0.25f + synth))
    val headNod = sin(sPhase * 2.1f) * (8f * synth + strum * 9f)

    val whiteFur = Color(0xFFF8FAFC)
    val whiteShade = Color(0xFFCBD5E1)
    val pink = Color(0xFFF9A8D4)
    val pinkDeep = Color(0xFFEC4899)

    // --- А) Длинный гибкий розовый хвост крыса позади ---
    val tailWave = sin(phase * 4.0f + sPhase * 0.4f) * 3.2f * u
    val tail = Path().apply {
        moveTo(rx + 4.5f * u, by - 6.0f * u)
        cubicTo(rx + 12.2f * u, by - 5.2f * u + tailWave, rx + 13.8f * u, by - 13.0f * u - tailWave * 0.5f, rx + 9.8f * u, by - 16.5f * u)
    }
    drawPath(tail, pink, style = Stroke(2.2f, cap = StrokeCap.Round))

    // --- Б) Белый крыс (стоит за синтезатором, в стильной жилетке + наушниках на шее) ---
    val torso = Offset(rx + 1.2f * u, by - 16.0f * u + bob * 0.45f)
    drawRoundRect(Color(0xFF18182C), Offset(torso.x - 5.4f * u, torso.y - 6.0f * u), Size(10.8f * u, 13.0f * u), CornerRadius(14f))
    drawRoundRect(accent.copy(alpha = 0.65f), Offset(torso.x - 5.4f * u, torso.y - 6.0f * u), Size(10.8f * u, 13.0f * u), CornerRadius(14f), style = Stroke(1.6f))
    // Студийные наушники на шее крыса
    drawCircle(Color(0xFF0F172A), 1.9f * u, Offset(torso.x - 3.6f * u, torso.y - 5.4f * u))
    drawCircle(accent, 1.1f * u, Offset(torso.x - 3.6f * u, torso.y - 5.4f * u))
    drawCircle(Color(0xFF0F172A), 1.9f * u, Offset(torso.x + 3.6f * u, torso.y - 5.4f * u))
    drawCircle(accent, 1.1f * u, Offset(torso.x + 3.6f * u, torso.y - 5.4f * u))

    // ГОЛОВА БЕЛОГО КРЫСА (белая острая мордочка, большие розовые уши, неоновый синт-визор!)
    val head = Offset(rx + 0.6f * u, by - 26.2f * u + bob)
    rotate(headNod, head) {
        // Большие круглые крысиные уши (белые + нежно-розовые внутри)
        for (earOff in listOf(Offset(-3.8f * u, -4.6f * u), Offset(4.4f * u, -4.4f * u))) {
            val ec = head + earOff
            drawCircle(whiteShade, 3.6f * u, ec)
            drawCircle(whiteFur, 3.2f * u, ec)
            drawCircle(pink, 2.2f * u, ec)
        }

        // Белая голова + заострённая мордочка (смотрит влево на зал и клавиши)
        drawCircle(whiteFur, 5.2f * u, head)
        val snout = Path().apply {
            moveTo(head.x - 1.8f * u, head.y - 3.0f * u)
            lineTo(head.x - 9.2f * u, head.y + 0.8f * u)
            lineTo(head.x - 1.6f * u, head.y + 3.8f * u)
            close()
        }
        drawPath(snout, whiteFur)
        drawPath(snout, whiteShade.copy(alpha = 0.55f), style = Stroke(1.2f))

        // Крутые футуристичные синтвейв-очки на мордочке
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF22D3EE), accent, Color(0xFFF43F5E)), head.x - 5.6f * u, head.x + 1.2f * u),
            Offset(head.x - 5.4f * u, head.y - 2.1f * u),
            Size(6.2f * u, 2.5f * u),
            CornerRadius(4f),
        )
        drawLine(Color.White.copy(alpha = 0.85f), Offset(head.x - 4.6f * u, head.y - 1.3f * u), Offset(head.x - 2.2f * u, head.y - 1.3f * u), strokeWidth = 1.2f)

        // Розовый носик и крысиные усики
        drawCircle(pinkDeep, 1.15f * u, Offset(head.x - 9.2f * u, head.y + 0.8f * u))
        for (k in -1..1) {
            drawLine(whiteShade, Offset(head.x - 7.6f * u, head.y + (0.9f + k * 0.7f) * u), Offset(head.x - 11.8f * u, head.y + (0.4f + k * 1.3f) * u), strokeWidth = 1.1f)
        }
    }

    // --- В) ДВУХЪЯРУСНЫЙ НЕОНОВЫЙ СИНТЕЗАТОР НА X-СТОЙКЕ! ---
    val standX = rx - 1.8f * u
    val keyY = by - 12.6f * u
    // X-стойка под синтезатор
    drawLine(Color(0xFF64748B), Offset(standX - 7.5f * u, by), Offset(standX + 7.5f * u, keyY + 1.8f * u), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(Color(0xFF64748B), Offset(standX + 7.5f * u, by), Offset(standX - 7.5f * u, keyY + 1.8f * u), strokeWidth = 2.6f, cap = StrokeCap.Round)

    // Светящийся корпус синтезатора (широкая клавиатура с неоновой подсветкой)
    val synthW = 21.0f * u
    val synthH = 5.0f * u
    val synthLeft = standX - synthW * 0.5f
    val synthTop = keyY - synthH * 0.5f

    if (synth > 0.14f) {
        drawOval(
            Brush.radialGradient(listOf(accent.copy(alpha = synth * 0.42f), Color.Transparent), Offset(standX, keyY), synthW * 0.75f),
            Offset(standX - synthW * 0.75f, keyY - 6f * u),
            Size(synthW * 1.5f, 12f * u),
        )
    }

    drawRoundRect(Color(0xFF0F172A), Offset(synthLeft, synthTop), Size(synthW, synthH), CornerRadius(6f))
    drawRoundRect(lerp(accent, Color.White, synth * 0.5f), Offset(synthLeft, synthTop), Size(synthW, synthH), CornerRadius(6f), style = Stroke(1.8f))

    // 10 светящихся белых клавиш + чёрные полутона (загораются неоном в такт музыке!)
    val keys = 10
    val kw = (synthW - 2.0f * u) / keys
    val kx0 = synthLeft + 1.0f * u
    val activeKeyL = (((sin(sPhase * 2.1f) * 0.5f + 0.5f) * 4.5f)).toInt().coerceIn(0, 4)
    val activeKeyR = (5 + ((cos(sPhase * 2.7f) * 0.5f + 0.5f) * 4.5f).toInt()).coerceIn(5, 9)

    for (k in 0 until keys) {
        val lit = synth > 0.14f && (k == activeKeyL || k == activeKeyR || (strum > 0.4f && (k == (activeKeyL + 2) % 10)))
        val kCol = when {
            lit && k < 5 -> Color(0xFF22D3EE)
            lit -> accent
            else -> Color(0xFFF1F5F9)
        }
        drawRect(kCol, Offset(kx0 + k * kw + 0.6f, synthTop + 1.3f * u), Size((kw - 1.2f).coerceAtLeast(1.4f), synthH - 2.0f * u))
        // Чёрные клавиши сверху
        if (k % 7 != 2 && k % 7 != 6 && k < keys - 1) {
            drawRect(Color(0xFF090D16), Offset(kx0 + (k + 0.66f) * kw, synthTop + 1.3f * u), Size(kw * 0.58f, (synthH - 2.0f * u) * 0.55f))
        }
    }

    // Ручки-крутилки и LED-индикаторы на верхней панели синтезатора
    for (knob in 0..3) {
        val kbx = synthLeft + (2.5f + knob * 4.8f) * u
        drawCircle(if (knob % 2 == 0) Color(0xFF22D3EE) else accent, 0.7f * u, Offset(kbx, synthTop + 0.65f * u))
    }

    // Две белые лапки крыса активно играют по клавишам синтезатора!
    val leftPawX = kx0 + (activeKeyL + 0.5f) * kw
    val rightPawX = kx0 + (activeKeyR + 0.5f) * kw
    val pawTapL = sin(sPhase * 11f) * (1.2f * u * synth)
    val pawTapR = cos(sPhase * 13f) * (1.2f * u * synth)
    val lPaw = Offset(leftPawX, synthTop + 1.6f * u - abs(pawTapL))
    val rPaw = Offset(rightPawX, synthTop + 1.6f * u - abs(pawTapR))

    drawLine(whiteFur, Offset(torso.x - 4.4f * u, torso.y - 2.4f * u), lPaw, strokeWidth = 3.0f, cap = StrokeCap.Round)
    drawLine(whiteFur, Offset(torso.x + 4.0f * u, torso.y - 2.4f * u), rPaw, strokeWidth = 3.0f, cap = StrokeCap.Round)
    drawCircle(whiteFur, 1.55f * u, lPaw)
    drawCircle(pink, 0.7f * u, lPaw)
    drawCircle(whiteFur, 1.55f * u, rPaw)
    drawCircle(pink, 0.7f * u, rPaw)

    // --- Г) ГОЛОГРАФИЧЕСКАЯ СИНТ-ВОЛНА И ИСКРЫ НАД СИНТЕЗАТОРОМ! ---
    if (synth > 0.16f) {
        val holoY = synthTop - 4.6f * u
        val holoPath = Path()
        val pts = 18
        for (i in 0 until pts) {
            val f = i.toFloat() / (pts - 1)
            val hx = synthLeft + f * synthW
            val hy = holoY + sin(f * 14f + sPhase * 3.2f) * (2.6f * u * synth) * sin(f * PI).toFloat()
            if (i == 0) holoPath.moveTo(hx, hy) else holoPath.lineTo(hx, hy)
        }
        drawPath(holoPath, accent.copy(alpha = 0.45f * synth), style = Stroke(4.5f, cap = StrokeCap.Round))
        drawPath(holoPath, Color.White.copy(alpha = 0.85f * synth), style = Stroke(1.7f, cap = StrokeCap.Round))

        // Вылетающие световые клавишные искры
        for (sp in 0..2) {
            val prog = ((sPhase * 0.45f + sp * 0.33f) % 1f)
            val sx = synthLeft + (0.2f + sp * 0.3f) * synthW + sin(prog * 6f + sp) * 2.2f * u
            val sy = synthTop - prog * 14.0f * u
            val sa = sin(prog * PI).toFloat() * synth
            drawCircle(lerp(Color(0xFF22D3EE), accent, sp / 2f).copy(alpha = sa), 1.6f * u, Offset(sx, sy))
        }
    }
}
