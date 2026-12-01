package com.aura.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.player.data.AudioQualityMode
import com.aura.player.data.StemIsolationMode
import com.aura.player.playback.AudioEngine
import com.aura.player.playback.VoiceEffect
import kotlin.math.roundToInt

@Composable
fun ExtrasHubScreen(
    vm: MainViewModel,
    section: Int,
    onSectionChange: (Int) -> Unit,
    onMenu: () -> Unit,
    onPickAmbienceMp3: () -> Unit,
    onOpenDockCustomizer: () -> Unit,
    onOpenCarMode: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSleep: () -> Unit,
    bottomPadding: Int,
) {
    val c = LocalAura.current
    val s by AudioEngine.sound.collectAsState()
    val now by AudioEngine.now.collectAsState()
    val liveBpm by AudioEngine.liveBpm.collectAsState()
    val analysis by AudioEngine.trackAnalysis.collectAsState()
    val analyzing by AudioEngine.analyzingTrack.collectAsState()
    val uiSettings by vm.settings.collectAsState()
    val sleepAt by AudioEngine.sleepAt.collectAsState()
    val sleepAfterTrack by AudioEngine.sleepAfterTrack.collectAsState()

    Column(Modifier.fillMaxSize()) {
        FlatTopBar(
            title = "Дополнительно",
            subtitle = when (section) {
                0 -> if (s.anyAmbience) "Атмосфера активна" else "Freesound CC0 · 10 DSP · Свой MP3"
                1 -> "Живой BPM · Общий BPM · Тональность"
                2 -> "Голос: ${s.voice.title} · Изоляция"
                else -> "Синхронизация визуала и инструменты"
            },
            onMenu = onMenu,
            actions = {
                if (section == 0 && s.anyAmbience) {
                    TextButton(onClick = { AudioEngine.clearAmbience() }) {
                        Text("Выкл.", color = c.danger)
                    }
                } else if (section == 2) {
                    IconButton(onClick = {
                        AudioEngine.setVoice(VoiceEffect.NORMAL)
                        AudioEngine.setPitch(0f)
                        AudioEngine.setSpeed(1f)
                        AudioEngine.setStemMode(StemIsolationMode.OFF)
                    }) {
                        Icon(Icons.Rounded.RestartAlt, "Сбросить голос", tint = c.text)
                    }
                }
            },
        )

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlatChip("Атмосфера", section == 0, onClick = { onSectionChange(0) }, icon = Icons.Rounded.NightsStay)
            FlatChip("BPM и Тон", section == 1, onClick = { onSectionChange(1) }, icon = Icons.Rounded.MusicNote)
            FlatChip("Голос", section == 2, onClick = { onSectionChange(2) }, icon = Icons.Rounded.RecordVoiceOver)
            FlatChip("Визуал и прочее", section == 3, onClick = { onSectionChange(3) }, icon = Icons.Rounded.Sync)
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (section) {
                0 -> {
                    // ===================== 1. АТМОСФЕРА (10 DSP + БАЛАНС + СВОЙ MP3) =====================
                    item {
                        AmbienceMixerContent(onPickCustomMp3 = onPickAmbienceMp3)
                    }
                }

                1 -> {
                    // ===================== 2. ЖИВОЙ BPM + ОБЩИЙ BPM + ТОНАЛЬНОСТЬ =====================
                    item {
                        FlatCard(Modifier.fillMaxWidth(), color = c.surface, padding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MusicNote, null, tint = c.accent, modifier = Modifier.size(22.dp))
                                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                        Text(
                                            now.title.ifBlank { "Нет активного трека" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            if (now.isRadio) "Онлайн-радио · работает живой BPM" else now.artist.ifBlank { "Выберите локальный трек для анализа" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.textDim,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (!now.isRadio && now.track != null) {
                                        if (analyzing) {
                                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = c.accent)
                                        } else {
                                            IconButton(onClick = { AudioEngine.analyzeCurrentTrack(force = true) }) {
                                                Icon(Icons.Rounded.Refresh, "Пересчитать BPM и тональность", tint = c.accent)
                                            }
                                        }
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricCard(
                                        icon = Icons.Rounded.GraphicEq,
                                        label = "Живой BPM",
                                        value = if (liveBpm in 60..195 && now.isPlaying) "$liveBpm" else "—",
                                        sub = if (now.isPlaying) "в реальном времени" else "на паузе",
                                        highlight = liveBpm in 60..195 && now.isPlaying,
                                        modifier = Modifier.weight(1f),
                                    )
                                    MetricCard(
                                        icon = Icons.Rounded.Speed,
                                        label = "Общий BPM",
                                        value = when {
                                            now.isRadio -> "LIVE"
                                            analyzing -> "…"
                                            (analysis?.overallBpm ?: 0) > 0 -> "${analysis!!.overallBpm}"
                                            else -> "—"
                                        },
                                        sub = "весь трек",
                                        highlight = (analysis?.overallBpm ?: 0) > 0,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                FlatCard(
                                    Modifier.fillMaxWidth(),
                                    color = if (analysis?.musicalKey?.isNotBlank() == true) c.accentSoft else c.surface2,
                                    padding = PaddingValues(14.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = c.accent, modifier = Modifier.size(24.dp))
                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                            Text("Тональность трека (Key)", style = MaterialTheme.typography.labelMedium, color = c.textDim)
                                            Text(
                                                when {
                                                    now.isRadio -> "Доступно для локальных файлов"
                                                    analyzing -> "Анализирую гармонику…"
                                                    !analysis?.musicalKey.isNullOrBlank() -> analysis!!.musicalKey
                                                    else -> "Не определена"
                                                },
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (!analysis?.musicalKey.isNullOrBlank()) c.accent else c.text,
                                            )
                                        }
                                        if (!analysis?.keyShort.isNullOrBlank()) {
                                            Text(
                                                analysis!!.keyShort,
                                                fontSize = 14.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Black,
                                                color = c.onAccent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(c.accent)
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }

                                if (!now.isRadio && now.track != null) {
                                    FlatTonalButton(
                                        text = if (analyzing) "Идёт анализ трека…" else "Определить BPM и тональность заново",
                                        icon = Icons.Rounded.Refresh,
                                        onClick = { if (!analyzing) AudioEngine.analyzeCurrentTrack(force = true) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                Text(
                                    "Общий BPM и тональность вычисляются по спектральной хромаграмме (профили Krumhansl–Schmuckler + Camelot-код) и сохраняются в кэше плеера.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textDim,
                                )
                            }
                        }
                    }
                }

                2 -> {
                    // ===================== 3. ИЗМЕНЕНИЕ ГОЛОСА, ТЕМП И ИЗОЛЯЦИЯ =====================
                    item {
                        if (s.quality == AudioQualityMode.DIRECT_PURE) {
                            FlatCard(
                                Modifier.fillMaxWidth(),
                                color = c.accentSoft,
                                onClick = { AudioEngine.setAudioQuality(AudioQualityMode.STUDIO_FLOAT) },
                                padding = PaddingValues(12.dp),
                            ) {
                                Text(
                                    "Включён режим Direct — эффекты голоса и изоляция в обходе. Нажмите, чтобы переключить на 32-bit DSP.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text,
                                )
                            }
                        }
                        SectionHeader("Эффекты голоса")
                        val effects = VoiceEffect.entries
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            effects.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { v ->
                                        val active = s.voice == v
                                        val shape = RoundedCornerShape(c.controlRadius)
                                        Column(
                                            Modifier
                                                .weight(1f)
                                                .clip(shape)
                                                .background(if (active) c.accentSoft else c.surface)
                                                .border(c.borderWidth, if (active) c.accent else c.border, shape)
                                                .clickable { AudioEngine.setVoice(v) }
                                                .padding(vertical = 11.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(Icons.Rounded.RecordVoiceOver, null, tint = if (active) c.accent else c.textDim, modifier = Modifier.size(18.dp))
                                            Text(
                                                v.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (active) c.accent else c.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("Тон, скорость и быстрые стили")
                        FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FlatChip("Обычный", s.speed == 1f && s.pitchSemis == 0f, onClick = {
                                        AudioEngine.setSpeed(1f); AudioEngine.setPitch(0f); AudioEngine.setVoice(VoiceEffect.NORMAL)
                                    }, icon = Icons.Rounded.RestartAlt)
                                    FlatChip("Slowed + Reverb", s.speed in 0.80f..0.88f, onClick = {
                                        AudioEngine.setSpeed(0.85f); AudioEngine.setPitch(-2f); AudioEngine.setVoice(VoiceEffect.HALL)
                                    }, icon = Icons.Rounded.NightsStay)
                                    FlatChip("Nightcore", s.speed >= 1.2f, onClick = {
                                        AudioEngine.setSpeed(1.25f); AudioEngine.setPitch(3f); AudioEngine.setVoice(VoiceEffect.NORMAL)
                                    }, icon = Icons.Rounded.Speed)
                                }
                                LabeledSlider(
                                    title = "Высота тона",
                                    value = (if (s.pitchSemis > 0) "+" else "") + "${s.pitchSemis.roundToInt()} полут.",
                                    v = s.pitchSemis,
                                    range = -12f..12f,
                                    steps = 23,
                                ) { AudioEngine.setPitch(it.roundToInt().toFloat()) }

                                LabeledSlider(
                                    title = "Скорость",
                                    value = "×" + "%.2f".format(s.speed),
                                    v = s.speed,
                                    range = 0.5f..2f,
                                    steps = 0,
                                ) { AudioEngine.setSpeed((it * 20).roundToInt() / 20f) }
                            }
                        }
                    }

                    item {
                        SectionHeader("Изоляция дорожки (32-bit DSP)")
                        FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlatSegmentedControl(
                                    options = StemIsolationMode.entries.map { it.shortTitle },
                                    selectedIndex = s.stemMode.ordinal,
                                    onSelect = { AudioEngine.setStemMode(StemIsolationMode.entries[it]) },
                                )
                                Text(
                                    s.stemMode.desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (s.stemMode != StemIsolationMode.OFF) c.accent else c.textDim,
                                )
                            }
                        }
                    }
                }

                else -> {
                    // ===================== 4. СИНХРОНИЗАЦИЯ ВИЗУАЛА И ИНСТРУМЕНТЫ =====================
                    item {
                        SectionHeader("Синхронизация визуала со звуком")
                        FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.fillMaxWidth()) {
                                    AudioVisualizer(
                                        type = uiSettings.visualizer,
                                        playing = now.isPlaying,
                                        modifier = Modifier.fillMaxWidth().height(72.dp),
                                        bands = 32,
                                        large = false,
                                        ledDeckSparks = uiSettings.ledDeckSparks,
                                    )
                                    Text(
                                        uiSettings.visualizer.title,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = c.accent,
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    )
                                }
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    VisualizerType.entries.forEach { vt ->
                                        FlatChip(vt.title, uiSettings.visualizer == vt, onClick = { vm.setVisualizer(vt) }, icon = Icons.Rounded.AutoAwesome)
                                    }
                                }
                                val totalDelay = AudioEngine.effectiveVizDelayMs()
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Sync, null, tint = c.accent, modifier = Modifier.size(18.dp))
                                    Text(
                                        "Смещение задержки",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = c.text,
                                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                                    )
                                    Text(
                                        "${if (s.vizSyncOffsetMs > 0) "+" else ""}${s.vizSyncOffsetMs} мс (итого $totalDelay мс)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = c.accent,
                                    )
                                }
                                Slider(
                                    value = s.vizSyncOffsetMs.toFloat(),
                                    onValueChange = { AudioEngine.setVizSyncOffsetMs((it / 10f).roundToInt() * 10) },
                                    valueRange = -150f..450f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = c.accent,
                                        activeTrackColor = c.accent,
                                        inactiveTrackColor = c.surface2,
                                    ),
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Если графика опережает звук — сдвиньте вправо (+)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textDim,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { AudioEngine.setVizSyncOffsetMs(0) }) {
                                        Text("Авто", color = c.accent)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("Дополнительные инструменты")
                        FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                            Column {
                                ExtraToolRow(
                                    icon = Icons.Rounded.Tune,
                                    title = "Нижняя панель плеера",
                                    subtitle = "Выбор кнопок и их порядка (${uiSettings.dockActions.size} кн.)",
                                    onClick = onOpenDockCustomizer,
                                )
                                HorizontalDivider(color = c.border)
                                ExtraToolRow(
                                    icon = Icons.Rounded.DirectionsCar,
                                    title = "Режим Авто",
                                    subtitle = "Крупные кнопки управления, экран не гаснет",
                                    onClick = onOpenCarMode,
                                )
                                HorizontalDivider(color = c.border)
                                ExtraToolRow(
                                    icon = Icons.Rounded.BarChart,
                                    title = "Статистика прослушиваний",
                                    subtitle = "Топ любимых треков и время звучания",
                                    onClick = onOpenStats,
                                )
                                HorizontalDivider(color = c.border)
                                ExtraToolRow(
                                    icon = Icons.Rounded.Bedtime,
                                    title = "Таймер сна",
                                    subtitle = when {
                                        sleepAfterTrack -> "Активен · пауза в конце трека"
                                        sleepAt > 0 -> "Активен · осталось ~${((sleepAt - System.currentTimeMillis()) / 60000).coerceAtLeast(1)} мин"
                                        else -> "Плавное выключение по времени или после трека"
                                    },
                                    onClick = onOpenSleep,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun MetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = LocalAura.current
    Column(
        modifier
            .clip(RoundedCornerShape(c.controlRadius))
            .background(if (highlight) c.accentSoft else c.surface2)
            .border(c.borderWidth, if (highlight) c.accent else c.border, RoundedCornerShape(c.controlRadius))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, tint = if (highlight) c.accent else c.textDim, modifier = Modifier.size(15.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.textDim)
        }
        Text(
            value,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = if (highlight) c.accent else c.text,
        )
        Text(sub, style = MaterialTheme.typography.labelSmall, color = c.textDim, maxLines = 1)
    }
}

@Composable
private fun ExtraToolRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val c = LocalAura.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = c.accent, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = c.textDim, modifier = Modifier.size(20.dp))
    }
}
