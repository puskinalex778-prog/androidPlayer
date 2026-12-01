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
// 10. «Рок-банда» (ПОЛНОСТЬЮ ПЕРЕГЕНЕРИРОВАННАЯ СЦЕНА V2.0):
// • Слева — Таракан-барабанщик в неоновых очках за двойной рок-установкой (бас + барабаны)
// • В центре — Серый шотландский вислоухий кот-вокалист в косухе у ретро-микрофона (вокал)
// • Справа — Белый крыс-гитарист в рокерской бандане с электрогитарой Flying-V (гитарные частоты)
// =================================================================================================

internal fun DrawScope.drawRockBand(a: FrequencyAnalyzer, p: VizPalette, large: Boolean) {
    val w = size.width
    val h = size.height

    val drumCol = Color(0xFFFF9F1C)   // янтарно-огненный свет барабанщика
    val vocalCol = Color(0xFF38BDF8)  // небесно-неоновый свет вокалиста
    val guitarCol = Color(0xFFF43F5E) // малиново-электрический свет гитариста

    if (!large) {
        // Компактная живая сцена для мини-полоски: 3 прожектора + 3 частотных столбика (Барабаны / Вокал / Гитара)
        val segW = w / 3f
        val vals = floatArrayOf(a.drumsLevel, a.vocalLevel, a.guitarLevel)
        val cols = arrayOf(drumCol, vocalCol, guitarCol)
        for (i in 0..2) {
            val cx = segW * (i + 0.5f)
            val lv = vals[i].coerceIn(0f, 1f)
            val col = cols[i]
            // Луч прожектора сверху
            val cone = Path().apply {
                moveTo(cx - 4f, 0f)
                lineTo(cx + 4f, 0f)
                lineTo(cx + segW * 0.44f, h)
                lineTo(cx - segW * 0.44f, h)
                close()
            }
            drawPath(
                cone,
                Brush.verticalGradient(listOf(col.copy(alpha = 0.08f + lv * 0.34f), Color.Transparent), 0f, h),
            )
            // Мини-эквалайзер 5 полосок для каждого участника
            val bars = 5
            val bw = (segW * 0.58f) / bars
            val bx0 = cx - (bars * bw) * 0.5f
            for (b in 0 until bars) {
                val bell = 1f - abs(b - 2) * 0.22f
                val bh = (h * (0.14f + lv * 0.72f * bell)).coerceIn(3f, h * 0.86f)
                drawRoundRect(
                    col.copy(alpha = 0.45f + lv * 0.55f),
                    Offset(bx0 + b * bw + 1f, h - bh),
                    Size((bw - 2f).coerceAtLeast(2f), bh),
                    CornerRadius(3f),
                )
            }
        }
        return
    }

    val floorY = h * 0.77f
    val unit = min(w, h) * 0.01f // адаптивная единица масштаба (1% от меньшей стороны)

    // 1. Ночной концертный фон + неоновая арка сцены
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF060814), Color(0xFF10132A), Color(0xFF1A1128), Color(0xFF0A0A12)),
            startY = 0f,
            endY = h,
        ),
    )

    // Неоновая дуга на заднике сцены (пульсирует в такт общей энергии)
    val archR = w * 0.38f
    val archCenter = Offset(w * 0.5f, floorY - h * 0.02f)
    drawArc(
        color = lerp(vocalCol, guitarCol, 0.45f).copy(alpha = 0.16f + a.energy * 0.25f),
        startAngle = 185f,
        sweepAngle = 170f,
        useCenter = false,
        topLeft = Offset(archCenter.x - archR, archCenter.y - archR * 0.85f),
        size = Size(archR * 2f, archR * 1.7f),
        style = Stroke(width = 6f * (0.8f + a.bassPulse * 0.4f)),
    )
    drawArc(
        color = Color.White.copy(alpha = 0.25f + a.bassPulse * 0.35f),
        startAngle = 185f,
        sweepAngle = 170f,
        useCenter = false,
        topLeft = Offset(archCenter.x - archR, archCenter.y - archR * 0.85f),
        size = Size(archR * 2f, archR * 1.7f),
        style = Stroke(width = 1.8f),
    )

    // 2. Подиум сцены (дерево/металл с неоновой кромкой и перспективной разметкой)
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF1D2236), Color(0xFF0E1220), Color(0xFF05070D)),
            startY = floorY,
            endY = h,
        ),
        Offset(0f, floorY),
        Size(w, h - floorY),
    )
    drawLine(
        Brush.horizontalGradient(listOf(drumCol.copy(alpha = 0.6f), vocalCol, guitarCol.copy(alpha = 0.6f))),
        Offset(0f, floorY),
        Offset(w, floorY),
        strokeWidth = 2.4f,
    )

    // 3. Гигантские концертные колонки (Marshall-стеки) по бокам сцены — динамики пульсируют на басе!
    drawSpeakerStack(Offset(w * 0.02f, floorY - h * 0.44f), w * 0.115f, h * 0.44f, a.drumKick, drumCol)
    drawSpeakerStack(Offset(w * 0.865f, floorY - h * 0.44f), w * 0.115f, h * 0.44f, a.drumKick, guitarCol)

    // 4. Верхняя ферма освещения + 3 индивидуальных частотных прожектора
    drawRect(Color(0xFF1A2033), Offset(0f, h * 0.025f), Size(w, h * 0.032f))
    for (tx in 0..12) {
        val x0 = tx * (w / 12f)
        drawLine(Color(0xFF334155), Offset(x0, h * 0.025f), Offset(x0 + w / 24f, h * 0.057f), strokeWidth = 1.2f)
        drawLine(Color(0xFF334155), Offset(x0 + w / 24f, h * 0.057f), Offset(x0 + w / 12f, h * 0.025f), strokeWidth = 1.2f)
    }

    val drumX = w * 0.23f
    val catX = w * 0.50f
    val ratX = w * 0.77f

    drawStageSpotlight(drumX, h * 0.055f, floorY + h * 0.04f, w * 0.17f, drumCol, 0.14f + a.drumsLevel * 0.45f)
    drawStageSpotlight(catX, h * 0.055f, floorY + h * 0.05f, w * 0.18f, vocalCol, 0.14f + a.vocalLevel * 0.48f)
    drawStageSpotlight(ratX, h * 0.055f, floorY + h * 0.04f, w * 0.17f, guitarCol, 0.14f + a.guitarLevel * 0.46f)

    // Лёгкий сценический дым/туман у пола
    drawOval(
        Brush.radialGradient(
            listOf(vocalCol.copy(alpha = 0.08f + a.energy * 0.09f), Color.Transparent),
            Offset(w * 0.5f, floorY + h * 0.03f),
            w * 0.48f,
        ),
        topLeft = Offset(w * 0.05f, floorY - h * 0.06f),
        size = Size(w * 0.90f, h * 0.18f),
    )

    // 5. ТРИ ПЕРЕГЕНЕРИРОВАННЫХ УЧАСТНИКА РОК-БАНДЫ
    // А) Таракан за барабанной установкой (слева — реагирует на барабаны и бас)
    drawNewCockroachDrummer(
        base = Offset(drumX, floorY + unit * 1.4f),
        u = unit,
        level = a.drumsLevel,
        kick = a.drumKick,
        snare = a.drumSnare,
        leftStick = a.drumLeftStick,
        rightStick = a.drumRightStick,
        phase = a.phase,
        accent = drumCol,
    )

    // Б) Серый шотландский вислоухий кот с ретро-микрофоном (в центре — реагирует на вокал)
    drawNewScottishFoldCat(
        base = Offset(catX, floorY + unit * 3.0f),
        u = unit,
        vocal = a.vocalLevel,
        mouth = a.vocalMouth,
        notePhase = a.vocalNotePhase,
        phase = a.phase,
        accent = vocalCol,
    )

    // В) Белый крыс с электрогитарой Flying-V (справа — реагирует на гитарные частоты)
    drawNewWhiteRatGuitarist(
        base = Offset(ratX, floorY + unit * 2.4f),
        u = unit,
        guitar = a.guitarLevel,
        strum = a.guitarStrum,
        gPhase = a.guitarPhase,
        phase = a.phase,
        accent = guitarCol,
    )

    // 6. Тёмный силуэт прыгающей толпы фанатов у самого нижнего края сцены
    drawCrowdSilhouettes(w, h, a.bassPulse, a.phase)
}

private fun DrawScope.drawSpeakerStack(topLeft: Offset, sw: Float, sh: Float, kick: Float, glowCol: Color) {
    val cr = CornerRadius(6f)
    // Корпус стека
    drawRoundRect(Color(0xFF141824), topLeft, Size(sw, sh), cr)
    drawRoundRect(Color(0xFF2D3748), topLeft, Size(sw, sh), cr, style = Stroke(1.6f))
    // Золотая полоска Marshall посередине
    drawLine(Color(0xFFD4AF37).copy(alpha = 0.7f), Offset(topLeft.x + 3f, topLeft.y + sh * 0.48f), Offset(topLeft.x + sw - 3f, topLeft.y + sh * 0.48f), strokeWidth = 1.6f)

    // Два крупных динамика (верхний и нижний)
    val rBase = sw * 0.34f
    val centers = listOf(
        Offset(topLeft.x + sw * 0.5f, topLeft.y + sh * 0.25f),
        Offset(topLeft.x + sw * 0.5f, topLeft.y + sh * 0.73f),
    )
    centers.forEach { c ->
        val r = rBase * (1f + kick * 0.14f)
        if (kick > 0.15f) {
            drawCircle(
                Brush.radialGradient(listOf(glowCol.copy(alpha = kick * 0.35f), Color.Transparent), c, r * 1.8f),
                r * 1.8f,
                c,
            )
        }
        drawCircle(Color(0xFF0A0D14), r * 1.08f, c)
        drawCircle(Color(0xFF334155), r, c, style = Stroke(2.2f))
        drawCircle(Color(0xFF1E293B), r * 0.72f, c)
        drawCircle(lerp(Color(0xFF475569), glowCol, kick * 0.65f), r * 0.32f, c)
    }
}

private fun DrawScope.drawStageSpotlight(srcX: Float, srcY: Float, floorY: Float, halfSpread: Float, col: Color, alpha: Float) {
    val clamped = alpha.coerceIn(0.05f, 0.65f)
    val beam = Path().apply {
        moveTo(srcX - 6f, srcY)
        lineTo(srcX + 6f, srcY)
        lineTo(srcX + halfSpread, floorY)
        lineTo(srcX - halfSpread, floorY)
        close()
    }
    drawPath(
        beam,
        Brush.verticalGradient(
            listOf(col.copy(alpha = clamped * 0.9f), col.copy(alpha = clamped * 0.22f), Color.Transparent),
            startY = srcY,
            endY = floorY,
        ),
    )
    // Световое пятно на полу сцены
    drawOval(
        Brush.radialGradient(
            listOf(col.copy(alpha = clamped * 0.68f), Color.Transparent),
            Offset(srcX, floorY),
            halfSpread * 0.95f,
        ),
        topLeft = Offset(srcX - halfSpread * 0.95f, floorY - halfSpread * 0.20f),
        size = Size(halfSpread * 1.9f, halfSpread * 0.40f),
    )
    // Корпус прожектора на ферме
    drawRoundRect(Color(0xFF0F172A), Offset(srcX - 7f, srcY - 5f), Size(14f, 9f), CornerRadius(3f))
    drawCircle(lerp(col, Color.White, 0.55f), 3.6f, Offset(srcX, srcY + 3f))
}

// ======================= 1. НОВЫЙ ТАРАКАН-БАРАБАНЩИК =======================
private fun DrawScope.drawNewCockroachDrummer(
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
    val bob = (kick * 2.2f + sin(phase * 6f) * level * 1.1f) * u
    val chitinDark = Color(0xFF4A210D)
    val chitinMid = Color(0xFF8B3E16)
    val chitinLight = Color(0xFFC86D2D)

    // --- А) Стойки и 3 золотые тарелки (слева крэш, справа райд, сбоку хай-хэт) ---
    val standCol = Color(0xFF94A3B8)
    val leftCym = Offset(bx - 12.5f * u, by - 22.5f * u)
    val rightCym = Offset(bx + 12.8f * u, by - 21.5f * u)
    val hiHat = Offset(bx - 15.5f * u, by - 13.5f * u)

    drawLine(standCol, Offset(leftCym.x, by - 1f * u), leftCym, strokeWidth = 2.0f)
    drawLine(standCol, Offset(rightCym.x, by - 1f * u), rightCym, strokeWidth = 2.0f)
    drawLine(standCol, Offset(hiHat.x, by - 1f * u), hiHat, strokeWidth = 1.8f)

    // --- Б) Сам таракан за установкой (сидит за барабанами) ---
    val torsoCenter = Offset(bx, by - 17.5f * u + bob * 0.5f)
    val headCenter = Offset(bx, by - 25.0f * u + bob)

    // Нижние/средние лапки таракана (6 суставчатых лапок: 2 пары по бокам + 1 пара держит палочки!)
    for (side in listOf(-1f, 1f)) {
        val hip = Offset(torsoCenter.x + side * 4.2f * u, torsoCenter.y + 1.2f * u)
        val knee = Offset(torsoCenter.x + side * 8.2f * u, torsoCenter.y - 0.5f * u)
        val foot = Offset(torsoCenter.x + side * 9.5f * u, torsoCenter.y + 4.8f * u)
        drawLine(chitinDark, hip, knee, strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(chitinDark, knee, foot, strokeWidth = 2.0f, cap = StrokeCap.Round)
    }

    // Блестящий сегментированный панцирь груди и плеч (в рокерской куртке/наплечниках)
    drawOval(
        Brush.verticalGradient(listOf(chitinLight, chitinMid, chitinDark), torsoCenter.y - 6f * u, torsoCenter.y + 7f * u),
        topLeft = Offset(torsoCenter.x - 5.8f * u, torsoCenter.y - 5.5f * u),
        size = Size(11.6f * u, 12.5f * u),
    )
    // Сегменты хитина на груди
    for (seg in -1..1) {
        val sy = torsoCenter.y + seg * 2.5f * u
        drawArc(
            chitinDark.copy(alpha = 0.65f),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(torsoCenter.x - 4.8f * u, sy - 1.5f * u),
            size = Size(9.6f * u, 3.2f * u),
            style = Stroke(1.6f),
        )
    }

    // Голова таракана (овальный хитиновый щиток + рокерский хохолок)
    val headW = 8.4f * u
    val headH = 7.4f * u
    drawOval(
        Brush.radialGradient(listOf(chitinLight, chitinMid, chitinDark), headCenter, headW * 0.7f),
        topLeft = Offset(headCenter.x - headW * 0.5f, headCenter.y - headH * 0.5f),
        size = Size(headW, headH),
    )
    // Панк-хохолок на макушке
    val mohawk = Path().apply {
        moveTo(headCenter.x - 2.2f * u, headCenter.y - headH * 0.42f)
        lineTo(headCenter.x - 1.0f * u, headCenter.y - headH * 0.85f)
        lineTo(headCenter.x + 0.2f * u, headCenter.y - headH * 0.52f)
        lineTo(headCenter.x + 1.4f * u, headCenter.y - headH * 0.82f)
        lineTo(headCenter.x + 2.4f * u, headCenter.y - headH * 0.42f)
        close()
    }
    drawPath(mohawk, accent)

    // Длинные пружинистые усы-антенны (динамично качаются при каждом ударе!)
    for (side in listOf(-1f, 1f)) {
        val whip = (if (side < 0) leftStick else rightStick) * 4.5f * u + sin(phase * 7f + side) * (1.5f * u * (0.3f + level))
        val antPath = Path().apply {
            moveTo(headCenter.x + side * 2.2f * u, headCenter.y - 3.0f * u)
            quadraticBezierTo(
                headCenter.x + side * 7.8f * u,
                headCenter.y - 10.5f * u - whip,
                headCenter.x + side * 12.5f * u,
                headCenter.y - 7.5f * u - whip * 0.5f,
            )
        }
        drawPath(antPath, chitinLight, style = Stroke(1.8f, cap = StrokeCap.Round))
    }

    // Крутые неоновые рок-очки таракана
    val glassY = headCenter.y - 0.5f * u
    val lensCol = lerp(Color(0xFF0EA5E9), accent, 0.45f + snare * 0.4f)
    drawRoundRect(Color(0xFF090D16), Offset(headCenter.x - 4.3f * u, glassY - 1.6f * u), Size(3.9f * u, 2.8f * u), CornerRadius(3f))
    drawRoundRect(Color(0xFF090D16), Offset(headCenter.x + 0.4f * u, glassY - 1.6f * u), Size(3.9f * u, 2.8f * u), CornerRadius(3f))
    drawRoundRect(lensCol, Offset(headCenter.x - 3.9f * u, glassY - 1.2f * u), Size(3.1f * u, 2.0f * u), CornerRadius(2f))
    drawRoundRect(lensCol, Offset(headCenter.x + 0.8f * u, glassY - 1.2f * u), Size(3.1f * u, 2.0f * u), CornerRadius(2f))
    drawLine(Color(0xFF090D16), Offset(headCenter.x - 0.4f * u, glassY - 0.5f * u), Offset(headCenter.x + 0.4f * u, glassY - 0.5f * u), strokeWidth = 2f)
    // Блик на очках
    drawLine(Color.White.copy(alpha = 0.85f), Offset(headCenter.x - 3.3f * u, glassY - 0.7f * u), Offset(headCenter.x - 2.0f * u, glassY - 0.7f * u), strokeWidth = 1.4f)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(headCenter.x + 1.4f * u, glassY - 0.7f * u), Offset(headCenter.x + 2.7f * u, glassY - 0.7f * u), strokeWidth = 1.4f)

    // Ухмылка барабанщика
    drawArc(
        Color(0xFFFFE4C4),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(headCenter.x - 1.8f * u, headCenter.y + 1.0f * u),
        size = Size(3.6f * u, 1.8f * u),
        style = Stroke(1.6f, cap = StrokeCap.Round),
    )

    // --- В) Передние лапки и СВЕТЯЩИЕСЯ БАРАБАННЫЕ ПАЛОЧКИ ---
    val leftHand = Offset(bx - 6.8f * u, by - 14.5f * u - leftStick * 4.8f * u)
    val rightHand = Offset(bx + 6.8f * u, by - 14.5f * u - rightStick * 4.8f * u)
    // Руки от плеч к кистям
    drawLine(chitinMid, Offset(torsoCenter.x - 4.8f * u, torsoCenter.y - 2.5f * u), leftHand, strokeWidth = 3.0f, cap = StrokeCap.Round)
    drawLine(chitinMid, Offset(torsoCenter.x + 4.8f * u, torsoCenter.y - 2.5f * u), rightHand, strokeWidth = 3.0f, cap = StrokeCap.Round)
    drawCircle(chitinLight, 1.4f * u, leftHand)
    drawCircle(chitinLight, 1.4f * u, rightHand)

    // Палочки: при ударе резко бьют по тарелке / рабочему барабану!
    val leftTip = if (leftStick > 0.35f) Offset(bx - 10.5f * u, by - 21.5f * u + leftStick * 2f * u)
    else Offset(bx - 3.0f * u, by - 13.0f * u - leftStick * 7f * u)
    val rightTip = if (rightStick > 0.35f) Offset(bx + 10.8f * u, by - 20.5f * u + rightStick * 2f * u)
    else Offset(bx + 3.2f * u, by - 13.0f * u - rightStick * 7f * u)

    val stickCol = Color(0xFFFFF3C4)
    drawLine(accent.copy(alpha = 0.55f), leftHand, leftTip, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(stickCol, leftHand, leftTip, strokeWidth = 2.0f, cap = StrokeCap.Round)
    drawLine(accent.copy(alpha = 0.55f), rightHand, rightTip, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(stickCol, rightHand, rightTip, strokeWidth = 2.0f, cap = StrokeCap.Round)

    // --- Г) Новая рок-установка: 2 навесных тома, малый барабан и огромная бочка с молнией ---
    // Томы
    for (tx in listOf(-5.6f, 5.6f)) {
        val tomC = Offset(bx + tx * u, by - 13.5f * u)
        drawRoundRect(Color(0xFF7F1D1D), Offset(tomC.x - 3.6f * u, tomC.y - 2.4f * u), Size(7.2f * u, 4.8f * u), CornerRadius(4f))
        drawOval(Color(0xFFF1F5F9), Offset(tomC.x - 3.6f * u, tomC.y - 3.2f * u), Size(7.2f * u, 2.2f * u))
        drawOval(Color(0xFFCBD5E1), Offset(tomC.x - 3.6f * u, tomC.y - 3.2f * u), Size(7.2f * u, 2.2f * u), style = Stroke(1.4f))
    }

    // Малый барабан (Snare) справа с белой вспышкой на ударе
    val snareC = Offset(bx + 8.6f * u, by - 8.2f * u)
    drawRoundRect(Color(0xFFCBD5E1), Offset(snareC.x - 3.8f * u, snareC.y - 1.8f * u), Size(7.6f * u, 3.6f * u), CornerRadius(3f))
    drawOval(if (snare > 0.3f) Color.White else Color(0xFFE2E8F0), Offset(snareC.x - 3.8f * u, snareC.y - 2.6f * u), Size(7.6f * u, 2.0f * u))
    if (snare > 0.25f) {
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = snare * 0.7f), accent.copy(alpha = snare * 0.3f), Color.Transparent), snareC, 6.5f * u),
            6.5f * u,
            snareC,
        )
    }

    // Большая бас-бочка в центре (мощно пульсирует на drumKick!)
    val kickR = (7.2f + kick * 1.15f) * u
    val kickCenter = Offset(bx, by - 7.0f * u)
    if (kick > 0.15f) {
        drawCircle(
            Brush.radialGradient(listOf(accent.copy(alpha = kick * 0.50f), Color.Transparent), kickCenter, kickR * 1.75f),
            kickR * 1.75f,
            kickCenter,
        )
    }
    drawCircle(Color(0xFF991B1B), kickR * 1.07f, kickCenter)
    drawCircle(Color(0xFF111827), kickR, kickCenter)
    drawCircle(Color(0xFFE2E8F0), kickR * 0.96f, kickCenter, style = Stroke(2.2f))
    // Неоновая молния рок-банды на пластике бочки
    val bolt = Path().apply {
        moveTo(kickCenter.x + 1.0f * u, kickCenter.y - 4.2f * u)
        lineTo(kickCenter.x - 2.2f * u, kickCenter.y + 0.3f * u)
        lineTo(kickCenter.x + 0.3f * u, kickCenter.y + 0.3f * u)
        lineTo(kickCenter.x - 1.1f * u, kickCenter.y + 4.3f * u)
        lineTo(kickCenter.x + 2.4f * u, kickCenter.y - 0.6f * u)
        lineTo(kickCenter.x - 0.1f * u, kickCenter.y - 0.6f * u)
        close()
    }
    drawPath(bolt, lerp(accent, Color.White, kick * 0.6f))

    // 3 золотые тарелки (наклоняются и искрят при ударах!)
    drawCymbal(leftCym, 5.2f * u, -14f - leftStick * 16f, leftStick, accent)
    drawCymbal(rightCym, 5.4f * u, 14f + rightStick * 16f, rightStick, accent)
    drawCymbal(hiHat, 3.8f * u, -4f + snare * 10f, snare * 0.7f, accent)
}

private fun DrawScope.drawCymbal(center: Offset, rx: Float, angleDeg: Float, hit: Float, glowCol: Color) {
    rotate(angleDeg, center) {
        if (hit > 0.25f) {
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = hit * 0.6f), glowCol.copy(alpha = hit * 0.3f), Color.Transparent), center, rx * 1.6f),
                rx * 1.6f,
                center,
            )
        }
        drawOval(
            Brush.horizontalGradient(listOf(Color(0xFFB45309), Color(0xFFFDE047), Color(0xFFD97706)), center.x - rx, center.x + rx),
            topLeft = Offset(center.x - rx, center.y - rx * 0.22f),
            size = Size(rx * 2f, rx * 0.44f),
        )
        drawCircle(Color(0xFFFEF08A), rx * 0.22f, Offset(center.x, center.y - rx * 0.08f))
    }
}

// ======================= 2. НОВЫЙ СЕРЫЙ ШОТЛАНДСКИЙ ВИСЛОУХИЙ КОТ-ВОКАЛИСТ =======================
private fun DrawScope.drawNewScottishFoldCat(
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
    val sway = sin(phase * 2.8f) * (1.6f * u * (0.25f + vocal * 0.9f))
    val bob = sin(phase * 5.6f) * (0.9f * u * vocal)

    val furBase = Color(0xFF8C96A6)      // плюшевый дымчато-серый шотландский окрас
    val furLight = Color(0xFFC0C9D6)     // светлые щёчки/грудка
    val furDark = Color(0xFF566070)      // тени и полоски
    val jacketCol = Color(0xFF141824)    // чёрная рок-косуха

    // --- А) Хвост кота позади ---
    val tailWag = sin(phase * 3.4f) * 3.2f * u
    val tailPath = Path().apply {
        moveTo(cx - 4f * u + sway * 0.4f, by - 5.5f * u)
        quadraticBezierTo(cx - 12.5f * u, by - 7.5f * u + tailWag, cx - 10.5f * u, by - 14.5f * u + tailWag * 0.6f)
    }
    drawPath(tailPath, furDark, style = Stroke(3.2f * u * 0.48f, cap = StrokeCap.Round))
    drawPath(tailPath, furBase, style = Stroke(2.2f * u * 0.48f, cap = StrokeCap.Round))

    // --- Б) Лапы (ноги в рок-ботинках) ---
    drawRoundRect(Color(0xFF1F2937), Offset(cx - 4.8f * u, by - 7.5f * u), Size(3.6f * u, 7.5f * u), CornerRadius(6f))
    drawRoundRect(Color(0xFF1F2937), Offset(cx + 1.2f * u, by - 7.5f * u), Size(3.6f * u, 7.5f * u), CornerRadius(6f))

    // --- В) Туловище в чёрной кожаной рок-косухе с белой футболкой и шипами ---
    val bodyCenter = Offset(cx + sway * 0.55f, by - 15.0f * u + bob * 0.5f)
    drawRoundRect(
        jacketCol,
        Offset(bodyCenter.x - 6.6f * u, bodyCenter.y - 7.5f * u),
        Size(13.2f * u, 14.8f * u),
        CornerRadius(14f),
    )
    // Лацканы куртки + белая майка V-вырезом
    val vShirt = Path().apply {
        moveTo(bodyCenter.x - 2.8f * u, bodyCenter.y - 7.5f * u)
        lineTo(bodyCenter.x + 2.8f * u, bodyCenter.y - 7.5f * u)
        lineTo(bodyCenter.x, bodyCenter.y + 1.0f * u)
        close()
    }
    drawPath(vShirt, furLight)
    drawLine(Color(0xFF475569), Offset(bodyCenter.x - 3.0f * u, bodyCenter.y - 7.2f * u), Offset(bodyCenter.x - 0.4f * u, bodyCenter.y + 1.2f * u), strokeWidth = 2.0f)
    drawLine(Color(0xFF475569), Offset(bodyCenter.x + 3.0f * u, bodyCenter.y - 7.2f * u), Offset(bodyCenter.x + 0.4f * u, bodyCenter.y + 1.2f * u), strokeWidth = 2.0f)
    // Ошейник с металлическими заклёпками
    drawRoundRect(Color(0xFF090D16), Offset(bodyCenter.x - 4.5f * u, bodyCenter.y - 8.4f * u), Size(9.0f * u, 2.0f * u), CornerRadius(4f))
    for (st in -2..2) {
        drawCircle(accent, 0.55f * u, Offset(bodyCenter.x + st * 1.7f * u, bodyCenter.y - 7.4f * u))
    }

    // --- Г) КРУГЛАЯ ПЛЮШЕВАЯ ГОЛОВА ШОТЛАНДСКОГО ВИСЛОУХОГО КОТА ---
    val headCenter = Offset(cx + sway, by - 27.5f * u + bob)
    val headR = 7.6f * u

    // Фирменные ВИСЯЧИЕ ЗАГНУТЫЕ УШИ шотландского вислоухого кота (прижаты к круглой голове!)
    for (side in listOf(-1f, 1f)) {
        val earPath = Path().apply {
            moveTo(headCenter.x + side * 2.4f * u, headCenter.y - 6.6f * u)
            quadraticBezierTo(
                headCenter.x + side * 7.4f * u,
                headCenter.y - 7.4f * u,
                headCenter.x + side * 8.1f * u,
                headCenter.y - 2.6f * u,
            )
            quadraticBezierTo(
                headCenter.x + side * 5.8f * u,
                headCenter.y - 2.2f * u,
                headCenter.x + side * 5.2f * u,
                headCenter.y - 4.4f * u,
            )
            close()
        }
        drawPath(earPath, furDark)
        // Светлая кромка сложенного уха
        drawPath(earPath, furLight.copy(alpha = 0.45f), style = Stroke(1.3f))
    }

    // Мягкая круглая голова с 3D-градиентом меха
    drawCircle(
        Brush.radialGradient(
            listOf(furLight, furBase, furDark),
            Offset(headCenter.x - 1.5f * u, headCenter.y - 1.5f * u),
            headR * 1.25f,
        ),
        headR,
        headCenter,
    )

    // Фирменные нежные полоски-табби на лбу
    for (stripe in -1..1) {
        val sx = headCenter.x + stripe * 1.5f * u
        drawLine(
            furDark.copy(alpha = 0.55f),
            Offset(sx, headCenter.y - 6.4f * u),
            Offset(sx, headCenter.y - 4.0f * u),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round,
        )
    }

    // Пухлые светлые щёчки шотландца
    drawCircle(furLight.copy(alpha = 0.72f), 2.5f * u, Offset(headCenter.x - 2.2f * u, headCenter.y + 2.2f * u))
    drawCircle(furLight.copy(alpha = 0.72f), 2.5f * u, Offset(headCenter.x + 2.2f * u, headCenter.y + 2.2f * u))

    // Выразительные золотисто-янтарные глаза (при мощном вокале жмурятся от драйва!)
    val eyeY = headCenter.y - 0.8f * u
    val belting = vocal > 0.58f
    for (side in listOf(-1f, 1f)) {
        val ex = headCenter.x + side * 2.9f * u
        if (belting) {
            // Эмоционально зажмуренные глаза при высокой ноте (^ ^)
            drawArc(
                Color(0xFF111827),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(ex - 2.0f * u, eyeY - 1.4f * u),
                size = Size(4.0f * u, 2.8f * u),
                style = Stroke(2.4f, cap = StrokeCap.Round),
            )
        } else {
            drawCircle(Color(0xFF111827), 2.05f * u, Offset(ex, eyeY))
            drawCircle(Color(0xFFF59E0B), 1.75f * u, Offset(ex, eyeY)) // медно-янтарная радужка
            drawCircle(Color(0xFF090D16), 0.95f * u, Offset(ex, eyeY))
            drawCircle(Color.White, 0.52f * u, Offset(ex - 0.6f * u, eyeY - 0.6f * u))
        }
    }

    // Розовый носик-треугольник
    val nose = Path().apply {
        moveTo(headCenter.x - 1.1f * u, headCenter.y + 1.0f * u)
        lineTo(headCenter.x + 1.1f * u, headCenter.y + 1.0f * u)
        lineTo(headCenter.x, headCenter.y + 2.2f * u)
        close()
    }
    drawPath(nose, Color(0xFFF472B6))

    // Анимированный поющий рот (открывается СТРОГО в такт вокальным частотам!)
    val openH = (0.4f + mouth * 3.4f) * u
    val openW = (2.0f + mouth * 2.1f) * u
    if (mouth > 0.08f) {
        drawOval(
            Color(0xFF7F1D1D),
            topLeft = Offset(headCenter.x - openW * 0.5f, headCenter.y + 2.4f * u),
            size = Size(openW, openH),
        )
        // Розовый язычок
        drawOval(
            Color(0xFFFB7185),
            topLeft = Offset(headCenter.x - openW * 0.30f, headCenter.y + 2.4f * u + openH * 0.48f),
            size = Size(openW * 0.60f, openH * 0.45f),
        )
        // Милые маленькие клычки при громком пении
        if (mouth > 0.35f) {
            drawCircle(Color.White, 0.42f * u, Offset(headCenter.x - openW * 0.30f, headCenter.y + 2.8f * u))
            drawCircle(Color.White, 0.42f * u, Offset(headCenter.x + openW * 0.30f, headCenter.y + 2.8f * u))
        }
    } else {
        // Спокойная кошачья улыбка
        drawArc(
            furDark,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(headCenter.x - 1.6f * u, headCenter.y + 2.0f * u),
            size = Size(3.2f * u, 1.4f * u),
            style = Stroke(1.5f, cap = StrokeCap.Round),
        )
    }

    // Белые чёткие усы
    for (side in listOf(-1f, 1f)) {
        for (wIdx in -1..1) {
            drawLine(
                Color.White.copy(alpha = 0.72f),
                Offset(headCenter.x + side * 3.2f * u, headCenter.y + (1.8f + wIdx * 0.9f) * u),
                Offset(headCenter.x + side * 8.6f * u, headCenter.y + (1.3f + wIdx * 1.4f) * u),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round,
            )
        }
    }

    // --- Д) Хромированная микрофонная стойка + винтажный ретро-микрофон + лапа кота на микрофоне ---
    val micX = cx + 4.8f * u + sway * 0.45f
    val micY = headCenter.y + 4.8f * u
    val micStandBase = Offset(cx + 6.4f * u, by)
    drawLine(Color(0xFF94A3B8), micStandBase, Offset(micX, micY + 2.2f * u), strokeWidth = 2.4f, cap = StrokeCap.Round)
    drawOval(Color(0xFF334155), Offset(micStandBase.x - 4.2f * u, micStandBase.y - 1.0f * u), Size(8.4f * u, 2.0f * u))

    // Правая лапа кота держит стойку микрофона, левая — рокерский жест вверх на припеве!
    drawLine(jacketCol, Offset(bodyCenter.x + 5.6f * u, bodyCenter.y - 4.0f * u), Offset(micX - 0.5f * u, micY + 4.5f * u), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawCircle(furBase, 1.8f * u, Offset(micX - 0.5f * u, micY + 4.5f * u))
    val leftArmUp = vocal * 7.5f * u
    val leftPaw = Offset(bodyCenter.x - 9.2f * u, bodyCenter.y - 1.0f * u - leftArmUp)
    drawLine(jacketCol, Offset(bodyCenter.x - 5.6f * u, bodyCenter.y - 4.0f * u), leftPaw, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawCircle(furBase, 1.8f * u, leftPaw)

    // Сам ретро-микрофон (хромированная решётка)
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFFCBD5E1), Color.White, Color(0xFF64748B)), micX - 2.1f * u, micX + 2.1f * u),
        Offset(micX - 2.1f * u, micY - 3.0f * u),
        Size(4.2f * u, 5.2f * u),
        CornerRadius(8f),
    )
    for (g in -1..1) {
        drawLine(Color(0xFF334155), Offset(micX - 1.7f * u, micY - 0.4f * u + g * 1.1f * u), Offset(micX + 1.7f * u, micY - 0.4f * u + g * 1.1f * u), strokeWidth = 1.1f)
    }

    // --- Е) Звуковые вокальные кольца и светящиеся летящие ноты ТОЛЬКО когда кот поёт! ---
    if (vocal > 0.14f) {
        val ringR = (3.5f + ((notePhase * 1.6f) % 1f) * 8.5f) * u
        val ringA = (1f - ((notePhase * 1.6f) % 1f)) * vocal * 0.72f
        drawCircle(accent.copy(alpha = ringA), ringR, Offset(micX, micY - 0.5f * u), style = Stroke(1.8f))

        for (n in 0..2) {
            val prog = (notePhase * 0.62f + n * 0.33f) % 1f
            val nx = micX + sin(prog * 5.2f + n * 2.1f) * 5.5f * u + (n - 1) * 3.0f * u
            val ny = micY - 3.5f * u - prog * 17.5f * u
            val na = sin(prog * PI).toFloat() * vocal.coerceIn(0f, 1f)
            if (na > 0.06f) {
                val nCol = lerp(accent, Color.White, 0.45f).copy(alpha = na)
                // Рисуем изящную музыкальную нотку (♪)
                drawOval(nCol, Offset(nx - 1.5f * u, ny - 1.0f * u), Size(2.8f * u, 2.0f * u))
                drawLine(nCol, Offset(nx + 1.1f * u, ny), Offset(nx + 1.1f * u, ny - 4.4f * u), strokeWidth = 1.8f, cap = StrokeCap.Round)
                drawLine(nCol, Offset(nx + 1.1f * u, ny - 4.4f * u), Offset(nx + 3.4f * u, ny - 3.2f * u), strokeWidth = 1.8f, cap = StrokeCap.Round)
            }
        }
    }
}

// ======================= 3. НОВЫЙ БЕЛЫЙ КРЫС-ГИТАРИСТ С FLYING-V =======================
private fun DrawScope.drawNewWhiteRatGuitarist(
    base: Offset,
    u: Float,
    guitar: Float,
    strum: Float,
    gPhase: Float,
    phase: Float,
    accent: Color,
) {
    val rx = base.x
    val by = base.y
    val rockBob = sin(gPhase * 1.3f) * (1.8f * u * (0.25f + guitar))
    val headTilt = sin(gPhase * 1.6f) * (10f * guitar + strum * 12f)

    val whiteFur = Color(0xFFF8FAFC)
    val whiteShade = Color(0xFFCBD5E1)
    val pink = Color(0xFFF9A8D4)
    val pinkDeep = Color(0xFFEC4899)
    val vestCol = Color(0xFF181825)

    // --- А) Длинный гибкий розовый крысиный хвост сзади ---
    val tailWave = sin(phase * 4.2f + gPhase * 0.4f) * 3.5f * u
    val tailPath = Path().apply {
        moveTo(rx + 4.5f * u, by - 5.5f * u)
        cubicTo(
            rx + 12.5f * u, by - 4.5f * u + tailWave,
            rx + 14.5f * u, by - 12.5f * u - tailWave * 0.6f,
            rx + 10.2f * u, by - 16.5f * u + tailWave * 0.4f,
        )
    }
    drawPath(tailPath, pink, style = Stroke(2.2f, cap = StrokeCap.Round))

    // --- Б) Лапы-ноги и туловище в панк-жилетке ---
    drawRoundRect(Color(0xFF1E293B), Offset(rx - 4.2f * u, by - 7.0f * u), Size(3.2f * u, 7.0f * u), CornerRadius(5f))
    drawRoundRect(Color(0xFF1E293B), Offset(rx + 1.0f * u, by - 7.0f * u), Size(3.2f * u, 7.0f * u), CornerRadius(5f))

    val torso = Offset(rx, by - 14.2f * u + rockBob * 0.45f)
    drawOval(whiteFur, Offset(torso.x - 5.5f * u, torso.y - 6.8f * u), Size(11.0f * u, 13.6f * u))
    // Тёмная жилетка рокера поверх белого меха
    drawRoundRect(vestCol, Offset(torso.x - 5.6f * u, torso.y - 6.4f * u), Size(11.2f * u, 11.4f * u), CornerRadius(12f))
    drawRect(whiteFur, Offset(torso.x - 1.5f * u, torso.y - 6.2f * u), Size(3.0f * u, 10.6f * u))

    // --- В) ГОЛОВА БЕЛОГО КРЫСА (острая мордочка, круглые розовые уши, яркая бандана!) ---
    val head = Offset(rx - 0.8f * u, by - 25.0f * u + rockBob)
    rotate(headTilt, head) {
        // Большие круглые крысиные уши (белые снаружи, розовые внутри)
        for (earOff in listOf(Offset(-4.2f * u, -4.8f * u), Offset(4.4f * u, -4.4f * u))) {
            val ec = head + earOff
            drawCircle(whiteShade, 3.6f * u, ec)
            drawCircle(whiteFur, 3.2f * u, ec)
            drawCircle(pink, 2.2f * u, ec)
        }

        // Голова + вытянутая заострённая крысиная мордочка (повёрнута чуть влево к центру сцены)
        drawCircle(whiteFur, 5.4f * u, head)
        val snout = Path().apply {
            moveTo(head.x - 2.0f * u, head.y - 3.0f * u)
            lineTo(head.x - 9.4f * u, head.y + 0.6f * u)
            lineTo(head.x - 1.8f * u, head.y + 4.0f * u)
            close()
        }
        drawPath(snout, whiteFur)
        drawPath(snout, whiteShade.copy(alpha = 0.55f), style = Stroke(1.2f))

        // Крутая рокерская красная/неоновая бандана на лбу + развевающиеся концы сзади
        drawRoundRect(accent, Offset(head.x - 4.8f * u, head.y - 4.5f * u), Size(9.8f * u, 2.5f * u), CornerRadius(4f))
        val bandTail = Path().apply {
            moveTo(head.x + 4.8f * u, head.y - 3.6f * u)
            lineTo(head.x + 9.2f * u, head.y - 5.2f * u + strum * 2f * u)
            lineTo(head.x + 8.4f * u, head.y - 2.0f * u + strum * 2f * u)
            close()
        }
        drawPath(bandTail, accent)

        // Выразительный рубиново-алый глаз альбиноса-крыса с бликом
        drawCircle(Color(0xFFDC2626), 1.45f * u, Offset(head.x - 2.6f * u, head.y - 0.5f * u))
        drawCircle(Color(0xFF7F1D1D), 0.7f * u, Offset(head.x - 2.6f * u, head.y - 0.5f * u))
        drawCircle(Color.White, 0.45f * u, Offset(head.x - 3.0f * u, head.y - 0.9f * u))

        // Розовый носик на самом кончике острой мордочки
        drawCircle(pinkDeep, 1.15f * u, Offset(head.x - 9.4f * u, head.y + 0.6f * u))
        // Крысиные усики
        for (wIdx in -1..1) {
            drawLine(
                whiteShade,
                Offset(head.x - 7.8f * u, head.y + (0.8f + wIdx * 0.7f) * u),
                Offset(head.x - 12.2f * u, head.y + (0.2f + wIdx * 1.4f) * u),
                strokeWidth = 1.1f,
            )
        }
    }

    // --- Г) ОСТРАЯ ЭЛЕКТРОГИТАРА FLYING-V + ВИБРИРУЮЩИЕ СТРУНЫ + ЭЛЕКТРИЧЕСКИЕ МОЛНИИ ---
    val gPivot = Offset(rx - 0.5f * u, by - 13.0f * u + rockBob * 0.5f)
    val gAngle = -24f - guitar * 10f - strum * 11f
    rotate(gAngle, gPivot) {
        // Неоновое свечение электрогитары при игре гитарных риффов
        if (guitar > 0.14f) {
            drawCircle(
                Brush.radialGradient(listOf(accent.copy(alpha = guitar * 0.45f), Color.Transparent), gPivot, 14f * u),
                14f * u,
                gPivot,
            )
        }

        // Корпус Flying-V (острая стрела!)
        val vBody = Path().apply {
            moveTo(gPivot.x - 5.5f * u, gPivot.y)           // нос гитары у грифа
            lineTo(gPivot.x + 8.5f * u, gPivot.y - 6.8f * u) // верхнее острое крыло
            lineTo(gPivot.x + 3.2f * u, gPivot.y)           // центральный вырез V
            lineTo(gPivot.x + 8.5f * u, gPivot.y + 6.8f * u) // нижнее острое крыло
            close()
        }
        drawPath(
            vBody,
            Brush.linearGradient(listOf(lerp(accent, Color.White, 0.25f), accent, Color(0xFF881337))),
        )
        drawPath(vBody, Color.White.copy(alpha = 0.75f), style = Stroke(1.4f))

        // Звукосниматели (хамбакеры)
        drawRoundRect(Color(0xFF0F172A), Offset(gPivot.x - 2.6f * u, gPivot.y - 1.9f * u), Size(2.2f * u, 3.8f * u), CornerRadius(2f))
        drawRoundRect(Color(0xFF0F172A), Offset(gPivot.x + 0.4f * u, gPivot.y - 1.9f * u), Size(2.2f * u, 3.8f * u), CornerRadius(2f))

        // Длинный гриф и острая голова грифа влево
        drawRect(Color(0xFF1E293B), Offset(gPivot.x - 17.5f * u, gPivot.y - 1.1f * u), Size(12.5f * u, 2.2f * u))
        // Лады
        for (f in 1..6) {
            val fx = gPivot.x - 5.5f * u - f * 1.8f * u
            drawLine(Color(0xFF94A3B8), Offset(fx, gPivot.y - 1.0f * u), Offset(fx, gPivot.y + 1.0f * u), strokeWidth = 1f)
        }
        // Голова грифа
        val headStock = Path().apply {
            moveTo(gPivot.x - 17.5f * u, gPivot.y - 1.2f * u)
            lineTo(gPivot.x - 21.8f * u, gPivot.y - 2.6f * u)
            lineTo(gPivot.x - 21.0f * u, gPivot.y + 1.6f * u)
            lineTo(gPivot.x - 17.5f * u, gPivot.y + 1.2f * u)
            close()
        }
        drawPath(headStock, accent)

        // 4-6 вибрирующих светящихся струн!
        val vib = (strum * 1.1f + guitar * 0.45f) * u * sin(gPhase * 24f)
        for (s in -1..1) {
            val sy = gPivot.y + s * 0.65f * u
            val strPath = Path().apply {
                moveTo(gPivot.x - 17.5f * u, sy)
                quadraticBezierTo(gPivot.x - 8.0f * u, sy + vib * (if (s == 0) 1f else -0.8f), gPivot.x + 2.4f * u, sy)
            }
            drawPath(strPath, lerp(Color.White, accent, guitar * 0.4f).copy(alpha = 0.65f + guitar * 0.35f), style = Stroke(0.95f))
        }

        // Лапки белого крыса: левая зажимает аккорд на грифе, правая бьёт по струнам!
        val fretPaw = Offset(gPivot.x - 11.2f * u + sin(gPhase * 2.2f) * 2.2f * u, gPivot.y + 0.5f * u)
        val strumPaw = Offset(gPivot.x - 0.8f * u, gPivot.y + sin(gPhase * 12f) * (2.6f * u * (0.2f + strum)))
        drawCircle(whiteFur, 1.7f * u, fretPaw)
        drawCircle(pink, 0.8f * u, fretPaw)
        drawCircle(whiteFur, 1.8f * u, strumPaw)
        drawCircle(pink, 0.85f * u, strumPaw)

        // Электрические искры-молнии от гитары на гитарных риффах!
        if (guitar > 0.24f || strum > 0.30f) {
            val boltCol = lerp(accent, Color.White, 0.65f).copy(alpha = (guitar * 0.85f + strum * 0.4f).coerceIn(0f, 1f))
            val sparkOrigin = Offset(gPivot.x - 19.5f * u, gPivot.y - 1.0f * u)
            for (b in 0..2) {
                val ang = -2.2f + b * 0.85f + sin(gPhase * 4f + b) * 0.3f
                val l1 = (4.5f + strum * 5.0f) * u
                val p1 = Offset(sparkOrigin.x + cos(ang) * l1 * 0.55f, sparkOrigin.y + sin(ang) * l1 * 0.55f)
                val p2 = Offset(sparkOrigin.x + cos(ang + 0.35f) * l1, sparkOrigin.y + sin(ang + 0.35f) * l1)
                drawLine(boltCol, sparkOrigin, p1, strokeWidth = 1.9f, cap = StrokeCap.Round)
                drawLine(boltCol, p1, p2, strokeWidth = 1.4f, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawCrowdSilhouettes(w: Float, h: Float, bassPulse: Float, phase: Float) {
    val count = 11
    val step = w / count
    val crowdCol = Color(0xFF04060D)
    for (i in 0..count) {
        val x = i * step + sin(i * 1.7f) * step * 0.16f
        val jump = abs(sin(phase * 3.8f + i * 0.9f)) * (h * 0.022f * (0.25f + bassPulse * 1.2f))
        val headR = min(w, h) * (0.028f + (i % 3) * 0.005f)
        val cy = h - headR * 0.8f - jump
        drawCircle(crowdCol, headR * 1.55f, Offset(x, cy + headR * 1.35f))
        drawCircle(crowdCol, headR, Offset(x, cy))
        // Поднятые руки фанатов на ударах баса
        if (i % 2 == 0 && bassPulse > 0.25f) {
            drawLine(crowdCol, Offset(x - headR * 0.6f, cy + headR * 0.4f), Offset(x - headR * 1.1f, cy - headR * (1.2f + bassPulse)), strokeWidth = headR * 0.45f, cap = StrokeCap.Round)
            drawLine(crowdCol, Offset(x + headR * 0.6f, cy + headR * 0.4f), Offset(x + headR * 1.1f, cy - headR * (1.2f + bassPulse)), strokeWidth = headR * 0.45f, cap = StrokeCap.Round)
        }
    }
}
