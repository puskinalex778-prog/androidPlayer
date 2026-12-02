package com.aura.player.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.player.data.AudioQualityMode
import com.aura.player.data.FreesoundCatalog
import com.aura.player.data.FreesoundItem
import com.aura.player.data.LyricsStore
import com.aura.player.data.OutputMode
import com.aura.player.data.PlayerDockAction
import com.aura.player.data.Track
import com.aura.player.playback.AudioEngine
import com.aura.player.playback.VoiceEffect
import kotlin.math.roundToInt

fun dockActionIcon(action: PlayerDockAction, outputMode: OutputMode = OutputMode.AUTO): ImageVector = when (action) {
    PlayerDockAction.VOICE -> Icons.Rounded.RecordVoiceOver
    PlayerDockAction.EQ -> Icons.Rounded.Equalizer
    PlayerDockAction.TIMER -> Icons.Rounded.Bedtime
    PlayerDockAction.OUTPUT -> if (outputMode == OutputMode.SPEAKER) Icons.Rounded.Speaker else Icons.Rounded.Headphones
    PlayerDockAction.RADIO -> Icons.Rounded.Radio
    PlayerDockAction.PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
    PlayerDockAction.QUEUE -> Icons.AutoMirrored.Rounded.QueueMusic
    PlayerDockAction.LYRICS -> Icons.Rounded.Lyrics
    PlayerDockAction.SPEED -> Icons.Rounded.Speed
    PlayerDockAction.VISUALIZER -> Icons.Rounded.AutoAwesome
    PlayerDockAction.BOOKMARK -> Icons.Rounded.BookmarkAdd
    PlayerDockAction.NOTE -> Icons.Rounded.Description
    PlayerDockAction.AMBIENCE -> Icons.Rounded.NightsStay
    PlayerDockAction.CAR_MODE -> Icons.Rounded.DirectionsCar
    PlayerDockAction.INFO -> Icons.Rounded.Info
}

// ===================== 1. Настройка нижней панели плеера =====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DockCustomizerSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val c = LocalAura.current
    val settings by vm.settings.collectAsState()
    val active = settings.dockActions
    val inactive = PlayerDockAction.entries.filter { it !in active }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Нижняя панель плеера", style = MaterialTheme.typography.titleLarge, color = c.text)
                    Text("Выберите от 2 до 5 кнопок и их порядок", style = MaterialTheme.typography.bodySmall, color = c.textDim)
                }
                TextButton(onClick = { vm.setDockActions(PlayerDockAction.defaultDock) }) {
                    Text("Сброс", color = c.accent)
                }
            }

            // Живое превью нижней панели
            FlatCard(Modifier.fillMaxWidth(), color = c.surface2, padding = PaddingValues(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    active.forEach { act ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(c.controlRadius))
                                .background(c.surfaceSolid)
                                .border(c.borderWidth, c.border, RoundedCornerShape(c.controlRadius))
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(dockActionIcon(act), null, tint = c.accent, modifier = Modifier.size(18.dp))
                            Text(act.title, fontSize = 11.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            SectionHeader("Активные кнопки (${active.size}/5)")
            active.forEachIndexed { idx, act ->
                FlatCard(Modifier.fillMaxWidth(), color = c.accentSoft, padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(dockActionIcon(act), null, tint = c.accent, modifier = Modifier.size(20.dp))
                        Text(act.title, style = MaterialTheme.typography.titleSmall, color = c.text, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val list = active.toMutableList()
                                    list[idx] = list[idx - 1].also { list[idx - 1] = list[idx] }
                                    vm.setDockActions(list)
                                }
                            },
                            enabled = idx > 0,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, "Вверх", tint = if (idx > 0) c.text else c.textDim.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (idx < active.lastIndex) {
                                    val list = active.toMutableList()
                                    list[idx] = list[idx + 1].also { list[idx + 1] = list[idx] }
                                    vm.setDockActions(list)
                                }
                            },
                            enabled = idx < active.lastIndex,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, "Вниз", tint = if (idx < active.lastIndex) c.text else c.textDim.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { if (active.size > 2) vm.setDockActions(active - act) },
                            enabled = active.size > 2,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Rounded.Close, "Убрать", tint = if (active.size > 2) c.danger else c.textDim.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (inactive.isNotEmpty()) {
                SectionHeader("Доступные кнопки — нажмите, чтобы добавить")
                inactive.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { act ->
                            FlatCard(
                                Modifier.weight(1f),
                                onClick = {
                                    if (active.size < 5) vm.setDockActions(active + act)
                                    else vm.toast.value = "Максимум 5 кнопок на нижней панели"
                                },
                                padding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
                            ) {
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(dockActionIcon(act), null, tint = c.accent, modifier = Modifier.size(19.dp))
                                    Text(act.title, style = MaterialTheme.typography.labelMedium, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

// ===================== 2. Текст песни / LRC-караоке =====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSheet(vm: MainViewModel, track: Track?, posMs: Long, onDismiss: () -> Unit) {
    val c = LocalAura.current
    val ctx = LocalContext.current
    val key = track?.uri ?: ""
    var rawText by remember(key) { mutableStateOf(if (key.isNotBlank()) vm.loadLyrics(key) else "") }
    var editing by remember(key) { mutableStateOf(false) }
    val lines = remember(rawText) { LyricsStore.parse(rawText) }
    val hasSync = remember(lines) { lines.any { it.timeMs != null } }

    val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && key.isNotBlank()) {
            val loaded = runCatching {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!loaded.isNullOrBlank()) {
                rawText = loaded
                vm.saveLyrics(key, loaded)
                editing = false
            }
        }
    }

    val activeIdx = remember(lines, posMs, hasSync) {
        if (!hasSync) -1 else lines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= posMs }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && !editing) {
            runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Текст песни", style = MaterialTheme.typography.titleLarge, color = c.text)
                    Text(track?.title ?: "Только для локальных треков", style = MaterialTheme.typography.bodySmall, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (key.isNotBlank()) {
                    IconButton(onClick = { runCatching { lrcPicker.launch(arrayOf("text/*", "*/*")) } }) {
                        Icon(Icons.Rounded.UploadFile, "Загрузить .lrc", tint = c.accent)
                    }
                    IconButton(onClick = { editing = !editing }) {
                        Icon(if (editing) Icons.Rounded.Check else Icons.Rounded.Edit, "Редактировать", tint = c.accent)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (key.isBlank()) {
                FlatEmptyState(Icons.Rounded.Lyrics, "Недоступно для радио", "Тексты и синхронизация .lrc работают для добавленных треков.", Modifier.fillMaxWidth())
            } else if (editing) {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Текст или LRC ([00:15.20] Строка)") },
                    modifier = Modifier.fillMaxWidth().height(300.dp),
                )
                Spacer(Modifier.height(10.dp))
                FlatPrimaryButton("Сохранить текст", Icons.Rounded.Check, {
                    vm.saveLyrics(key, rawText)
                    editing = false
                }, Modifier.fillMaxWidth())
            } else if (lines.isEmpty()) {
                FlatEmptyState(
                    icon = Icons.Rounded.Lyrics,
                    title = "Текст не добавлен",
                    text = "Нажмите кнопку выше, чтобы вставить текст или загрузить файл .lrc для караоке-синхронизации.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlatPrimaryButton("Вставить текст", Icons.Rounded.Edit, { editing = true })
                        FlatTonalButton(".LRC файл", Icons.Rounded.UploadFile, {
                            runCatching { lrcPicker.launch(arrayOf("text/*", "*/*")) }
                        })
                    }
                }
            } else {
                LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().height(360.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(lines) { i, line ->
                        val active = i == activeIdx
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(c.controlRadius))
                                .background(if (active) c.accentSoft else Color.Transparent)
                                .clickable(enabled = line.timeMs != null) { line.timeMs?.let { AudioEngine.seekTo(it) } }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (line.timeMs != null) {
                                Text(
                                    fmtTime(line.timeMs),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (active) c.accent else c.textDim,
                                    modifier = Modifier.padding(end = 10.dp),
                                )
                            }
                            Text(
                                line.text,
                                style = if (active) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) c.accent else c.text,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ===================== 3. Закладки времени внутри трека =====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksSheet(vm: MainViewModel, track: Track?, posMs: Long, onDismiss: () -> Unit) {
    val c = LocalAura.current
    val allBookmarks by vm.bookmarks.collectAsState()
    val trackUri = track?.uri ?: ""
    val list = remember(allBookmarks, trackUri) { allBookmarks.filter { it.trackUri == trackUri }.sortedBy { it.positionMs } }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Закладки времени", style = MaterialTheme.typography.titleLarge, color = c.text)
            if (trackUri.isBlank()) {
                FlatEmptyState(Icons.Rounded.Bookmark, "Только для треков", "Закладки запоминают точные моменты в песнях, миксах или аудиокнигах.", Modifier.fillMaxWidth())
            } else {
                Text(track?.title ?: "", style = MaterialTheme.typography.bodySmall, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("Подпись (например, Припев)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    FlatPrimaryButton("+ ${fmtTime(posMs)}", Icons.Rounded.BookmarkAdd, {
                        vm.addBookmark(trackUri, posMs, note)
                        note = ""
                    })
                }
                if (list.isEmpty()) {
                    FlatEmptyState(Icons.Rounded.BookmarkAdd, "Закладок пока нет", "Нажмите кнопку выше, чтобы запомнить текущий момент трека.", Modifier.fillMaxWidth())
                } else {
                    LazyColumn(Modifier.fillMaxWidth().height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(list, key = { it.id }) { bm ->
                            FlatCard(
                                Modifier.fillMaxWidth(),
                                color = c.surface2,
                                onClick = { AudioEngine.seekTo(bm.positionMs); onDismiss() },
                                padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        fmtTime(bm.positionMs),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = c.accent,
                                    )
                                    Text(
                                        bm.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.text,
                                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    IconButton(onClick = { vm.deleteBookmark(bm.id) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, "Удалить", tint = c.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ===================== 4. Быстрая скорость + Slowed+Reverb / Nightcore =====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSpeedPitchSheet(onDismiss: () -> Unit) {
    val c = LocalAura.current
    val s by AudioEngine.sound.collectAsState()
    val now by AudioEngine.now.collectAsState()

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Скорость и тон", style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    AudioEngine.setVoice(VoiceEffect.NORMAL)
                    AudioEngine.setSpeed(1f)
                    AudioEngine.setPitch(0f)
                }) { Text("Сброс", color = c.accent) }
            }

            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlatChip("Обычно", s.voice == VoiceEffect.NORMAL && s.speed == 1f && s.pitchSemis == 0f, onClick = {
                    AudioEngine.setVoice(VoiceEffect.NORMAL); AudioEngine.setSpeed(1f); AudioEngine.setPitch(0f)
                })
                FlatChip("Slowed+Reverb", s.voice == VoiceEffect.SLOWED_REVERB, onClick = {
                    AudioEngine.setSpeed(1f); AudioEngine.setPitch(0f); AudioEngine.setVoice(VoiceEffect.SLOWED_REVERB)
                })
                FlatChip("Nightcore", s.voice == VoiceEffect.NIGHTCORE, onClick = {
                    AudioEngine.setSpeed(1f); AudioEngine.setPitch(0f); AudioEngine.setVoice(VoiceEffect.NIGHTCORE)
                })
                FlatChip("8D Звук", s.voice == VoiceEffect.AUDIO_8D, onClick = {
                    AudioEngine.setVoice(VoiceEffect.AUDIO_8D)
                })
                FlatChip("×1.25", s.voice == VoiceEffect.NORMAL && s.speed == 1.25f, onClick = {
                    AudioEngine.setVoice(VoiceEffect.NORMAL); AudioEngine.setSpeed(1.25f)
                })
                FlatChip("×1.50", s.voice == VoiceEffect.NORMAL && s.speed == 1.5f, onClick = {
                    AudioEngine.setVoice(VoiceEffect.NORMAL); AudioEngine.setSpeed(1.5f)
                })
            }

            FlatCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LabeledSlider("Скорость", "×" + "%.2f".format(s.speed), s.speed, 0.5f..2f, 0) {
                        AudioEngine.setSpeed((it * 20).roundToInt() / 20f)
                    }
                    LabeledSlider("Тон", (if (s.pitchSemis > 0) "+" else "") + "${s.pitchSemis.roundToInt()} полут.", s.pitchSemis, -12f..12f, 23) {
                        AudioEngine.setPitch(it.roundToInt().toFloat())
                    }
                    if (now.isRadio) {
                        Text("Скорость для радио фиксирована ×1.00 (прямой эфир)", style = MaterialTheme.typography.bodySmall, color = c.textDim)
                    }
                }
            }
        }
    }
}

// ===================== 5. Выбор визуализации прямо из плеера =====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualizerPickerSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val c = LocalAura.current
    val settings by vm.settings.collectAsState()
    val now by AudioEngine.now.collectAsState()

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Визуализация частот", style = MaterialTheme.typography.titleLarge, color = c.text)
            FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) {
                AudioVisualizer(
                    type = settings.visualizer,
                    playing = now.isPlaying,
                    modifier = Modifier.fillMaxWidth().height(98.dp),
                    bands = 36,
                    large = true,
                    ledDeckSparks = settings.ledDeckSparks,
                )
            }
            if (settings.visualizer == VisualizerType.LED_VU) {
                FlatSegmentedControl(
                    options = listOf("LED-дека: Спектр", "LED-дека: Искры"),
                    selectedIndex = if (settings.ledDeckSparks) 1 else 0,
                    onSelect = { vm.setLedDeckSparks(it == 1) },
                )
            }
            VisualizerType.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { vt ->
                        val sel = settings.visualizer == vt
                        FlatCard(
                            Modifier.weight(1f),
                            color = if (sel) c.accent else c.surface2,
                            onClick = { vm.setVisualizer(vt) },
                            padding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
                        ) {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    when (vt) {
                                        VisualizerType.BARS -> Icons.Rounded.Equalizer
                                        VisualizerType.PARTY -> Icons.Rounded.AutoAwesome
                                        VisualizerType.LEDS_62 -> Icons.Rounded.GraphicEq
                                        VisualizerType.PIXELS -> Icons.Rounded.BarChart
                                        VisualizerType.WAVE -> Icons.Rounded.Waves
                                        VisualizerType.RADIAL -> Icons.Rounded.Album
                                        VisualizerType.LED_VU -> Icons.Rounded.Tune
                                        VisualizerType.PARTICLES -> Icons.Rounded.NightsStay
                                        VisualizerType.MIRROR -> Icons.Rounded.Air
                                        VisualizerType.BAND -> Icons.Rounded.MusicNote
                                        VisualizerType.RHYTHM -> Icons.Rounded.SportsEsports
                                    },
                                    null,
                                    tint = if (sel) c.onAccent else c.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    vt.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (sel) c.onAccent else c.text,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ===================== 6. Инфо о файле + Переименование + Поделиться =====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackInfoSheet(
    vm: MainViewModel,
    track: Track,
    onDeletePhysical: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val c = LocalAura.current
    val ctx = LocalContext.current
    val stats by AudioEngine.stats.collectAsState()
    val notes by vm.trackNotes.collectAsState()
    val noteText = notes[track.uri].orEmpty()
    val stat = remember(stats, track.id) { stats.firstOrNull { it.id == track.id } }
    val sizeBytes = remember(track.uri) { querySizeBytes(ctx, Uri.parse(track.uri)) }
    var renameOpen by remember { mutableStateOf(false) }
    var noteOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtThumb(track.uri, track.title, size = 56.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodySmall, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("Формат", track.format.ifBlank { "Аудио" })
                    InfoRow("Длительность", if (track.durationMs > 0) fmtTime(track.durationMs) else "—")
                    InfoRow("Размер файла", if (sizeBytes > 0) "%.2f МБ".format(sizeBytes / (1024.0 * 1024.0)) else "—")
                    InfoRow("Память", if (track.onSdCard) "SD-карта" else "Телефон")
                    if (track.folder.isNotBlank()) InfoRow("Папка", track.folder)
                    if (track.album.isNotBlank()) InfoRow("Альбом", track.album)
                    InfoRow("Прослушиваний", "${stat?.plays ?: 0}")
                }
            }

            FlatCard(
                Modifier.fillMaxWidth(),
                color = if (noteText.isNotBlank()) c.accentSoft else c.surface2,
                onClick = { noteOpen = true },
                padding = PaddingValues(12.dp),
            ) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Description, null, tint = c.accent, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (noteText.isNotBlank()) "Заметка к файлу" else "Добавить заметку к файлу",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.text,
                        )
                        Text(
                            noteText.ifBlank { "Нажмите, чтобы записать комментарий, идею или пометку к треку" },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (noteText.isNotBlank()) c.text else c.textDim,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlatTonalButton("Переименовать", Icons.Rounded.Edit, { renameOpen = true }, Modifier.weight(1f))
                FlatPrimaryButton("Поделиться", Icons.Rounded.Share, {
                    shareAudio(ctx, track)
                }, Modifier.weight(1f))
            }

            if (onDeletePhysical != null) {
                FlatCard(
                    Modifier.fillMaxWidth(),
                    color = c.danger.copy(alpha = 0.12f),
                    onClick = {
                        onDismiss()
                        onDeletePhysical()
                    },
                    padding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.DeleteForever, null, tint = c.danger, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Удалить файл с устройства", style = MaterialTheme.typography.titleSmall, color = c.danger)
                    }
                }
            }
        }
    }

    if (renameOpen) {
        RenameTrackDialog(
            track = track,
            onDismiss = { renameOpen = false },
            onSave = { t, a ->
                vm.editTrackMeta(track.uri, t, a)
                renameOpen = false
                onDismiss()
            },
        )
    }

    if (noteOpen) {
        TrackNoteDialog(
            track = track,
            initialNote = noteText,
            onDismiss = { noteOpen = false },
            onSave = { txt ->
                vm.saveTrackNote(track.uri, txt)
                noteOpen = false
            },
        )
    }
}

@Composable
fun TrackNoteDialog(
    track: Track,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val c = LocalAura.current
    val ctx = LocalContext.current
    var text by remember(track.uri, initialNote) { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceSolid,
        title = {
            Column {
                Text("Заметка к файлу", color = c.text)
                Text(track.title, style = MaterialTheme.typography.bodySmall, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Например: классный бит с 1:20, для монтажа, текст…") },
                    minLines = 3,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (text.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Заметка: ${track.title}")
                                    putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artist}\n\n$text")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                ctx.startActivity(Intent.createChooser(intent, "Поделиться заметкой"))
                            }
                        }) { Text("Поделиться", color = c.accent) }
                        TextButton(onClick = { text = "" }) { Text("Очистить", color = c.danger) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
fun ConfirmPhysicalDeleteDialog(
    track: Track,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val c = LocalAura.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceSolid,
        title = { Text("Удалить файл с устройства?", color = c.danger) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("«${track.title}»", style = MaterialTheme.typography.titleSmall, color = c.text)
                Text(
                    "Аудиофайл будет безвозвратно удалён из памяти ${if (track.onSdCard) "SD-карты" else "телефона"}, а также из всех плейлистов. Отменить это действие нельзя.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textDim,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Удалить навсегда", color = c.danger, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
fun RenameTrackDialog(track: Track, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    val c = LocalAura.current
    var title by remember { mutableStateOf(track.title) }
    var artist by remember { mutableStateOf(track.artist) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceSolid,
        title = { Text("Переименовать в списке", color = c.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(artist, { artist = it }, label = { Text("Исполнитель") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onSave(title, artist) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun InfoRow(k: String, v: String) {
    val c = LocalAura.current
    Row(Modifier.fillMaxWidth()) {
        Text(k, style = MaterialTheme.typography.bodySmall, color = c.textDim, modifier = Modifier.weight(1f))
        Text(v, style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun querySizeBytes(context: Context, uri: Uri): Long = try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getLong(0) else 0L
    } ?: 0L
} catch (_: Exception) {
    0L
}

private fun shareAudio(context: Context, track: Track) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(track.uri))
            putExtra(Intent.EXTRA_SUBJECT, track.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться треком").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

// ===================== 7. Статистика прослушиваний =====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val c = LocalAura.current
    val stats by AudioEngine.stats.collectAsState()
    val totalPlays = remember(stats) { stats.sumOf { it.plays } }
    val totalSec = remember(stats) { stats.sumOf { it.listenSec } }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Статистика прослушиваний", style = MaterialTheme.typography.titleLarge, color = c.text)
                    Text("Ваш личный хит-парад в PoliSANPlayer", style = MaterialTheme.typography.bodySmall, color = c.textDim)
                }
                if (stats.isNotEmpty()) {
                    IconButton(onClick = { AudioEngine.clearStats() }) {
                        Icon(Icons.Rounded.RestartAlt, "Сбросить", tint = c.danger)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlatCard(Modifier.weight(1f), color = c.accentSoft, padding = PaddingValues(12.dp)) {
                    Column {
                        Text("$totalPlays", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace, color = c.accent)
                        Text("Включений", style = MaterialTheme.typography.bodySmall, color = c.textDim)
                    }
                }
                FlatCard(Modifier.weight(1f), color = c.surface2, padding = PaddingValues(12.dp)) {
                    Column {
                        val mins = totalSec / 60
                        val timeText = if (mins >= 60) "${mins / 60}ч ${mins % 60}м" else "${mins} мин"
                        Text(timeText, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace, color = c.text)
                        Text("Прослушано", style = MaterialTheme.typography.bodySmall, color = c.textDim)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            if (stats.isEmpty()) {
                FlatEmptyState(Icons.Rounded.BarChart, "Пока пусто", "Включите любую песню или радио — здесь появится ваш топ.", Modifier.fillMaxWidth())
            } else {
                LazyColumn(Modifier.fillMaxWidth().height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(stats.take(20)) { idx, st ->
                        FlatCard(
                            Modifier.fillMaxWidth(),
                            color = c.surface2,
                            onClick = { vm.playFromStat(st.id); onDismiss() },
                            padding = PaddingValues(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (idx < 3) c.accent else c.textDim,
                                    modifier = Modifier.width(34.dp),
                                )
                                Icon(
                                    if (st.isRadio) Icons.Rounded.Radio else Icons.Rounded.MusicNote,
                                    null,
                                    tint = c.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                    Text(st.title, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${st.plays} раз · ${st.listenSec / 60} мин" + if (st.artist.isNotBlank()) " · ${st.artist}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textDim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ===================== 8. Режим Авто (крупные кнопки, экран не гаснет) =====================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CarModeOverlay(vm: MainViewModel, onClose: () -> Unit) {
    val c = LocalAura.current
    val ctx = LocalContext.current
    val now by AudioEngine.now.collectAsState()
    val settings by vm.settings.collectAsState()
    val (pos, dur) = rememberProgress()

    DisposableEffect(Unit) {
        val win = (ctx as? Activity)?.window
        win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.DirectionsCar, null, tint = c.accent, modifier = Modifier.size(18.dp))
                Text("РЕЖИМ АВТО", style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
            Spacer(Modifier.weight(1f))
            FlatChip("Выйти", false, onClick = onClose, icon = Icons.Rounded.Close)
        }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                now.title.ifBlank { "Ничего не играет" },
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = c.text,
                maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (now.isRadio) (now.streamTitle ?: now.artist) else now.artist,
                fontSize = 18.sp,
                color = c.textDim,
                maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
            )
            Spacer(Modifier.height(22.dp))
            FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                AudioVisualizer(settings.visualizer, now.isPlaying, Modifier.fillMaxWidth().height(110.dp), bands = 32, large = true)
            }
            if (!now.isRadio && dur > 0) {
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.surface2)) {
                    Box(Modifier.fillMaxWidth((pos.toFloat() / dur).coerceIn(0f, 1f)).height(8.dp).background(c.accent))
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text(fmtTime(pos), fontFamily = FontFamily.Monospace, color = c.textDim)
                    Spacer(Modifier.weight(1f))
                    Text(fmtTime(dur), fontFamily = FontFamily.Monospace, color = c.textDim)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.surface)
                    .border(c.borderWidth, c.border, RoundedCornerShape(24.dp))
                    .clickable(enabled = !now.isRadio) { AudioEngine.prev() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SkipPrevious, "Назад", tint = c.text.copy(alpha = if (now.isRadio) 0.25f else 1f), modifier = Modifier.size(48.dp))
            }

            Box(
                Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(c.accent)
                    .clickable { AudioEngine.toggle() },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(now.isPlaying, transitionSpec = { (scaleIn() + fadeIn()) togetherWith fadeOut() }, label = "carPlay") { p ->
                    Icon(if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = c.onAccent, modifier = Modifier.size(58.dp))
                }
            }

            Box(
                Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.surface)
                    .border(c.borderWidth, c.border, RoundedCornerShape(24.dp))
                    .clickable(enabled = !now.isRadio) { AudioEngine.next() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SkipNext, "Далее", tint = c.text.copy(alpha = if (now.isRadio) 0.25f else 1f), modifier = Modifier.size(48.dp))
            }
        }
    }
}

// ===================== 9. 10-канальный DSP-микшер атмосферы + Баланс + Свой MP3 (луп) =====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbienceMixerSheet(
    onPickCustomMp3: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val c = LocalAura.current
    val s by AudioEngine.sound.collectAsState()

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NightsStay, null, tint = c.accent, modifier = Modifier.size(24.dp))
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("Атмосферный микшер", style = MaterialTheme.typography.titleLarge, color = c.text)
                    Text("16 живых записей Freesound CC0 · 10 DSP · свой MP3", style = MaterialTheme.typography.bodySmall, color = c.textDim)
                }
                if (s.anyAmbience) {
                    TextButton(onClick = { AudioEngine.clearAmbience() }) { Text("Выкл. всё", color = c.danger) }
                }
            }
            AmbienceMixerContent(onPickCustomMp3 = onPickCustomMp3)
        }
    }
}

@Composable
fun AmbienceMixerContent(onPickCustomMp3: () -> Unit = {}) {
    val c = LocalAura.current
    val s by AudioEngine.sound.collectAsState()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (s.quality == AudioQualityMode.DIRECT_PURE && s.anyProceduralAmbience) {
            FlatCard(
                Modifier.fillMaxWidth(),
                color = c.accentSoft,
                onClick = { AudioEngine.setAudioQuality(AudioQualityMode.STUDIO_FLOAT) },
                padding = PaddingValues(12.dp),
            ) {
                Text(
                    "В режиме Direct встроенные DSP-звуки в обходе. Нажмите сюда, чтобы переключить на 32-bit DSP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text,
                )
            }
        }

        // ---- Баланс громкости Музыка <-> Атмосфера ----
        FlatCard(Modifier.fillMaxWidth(), color = c.surface, padding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val bal = s.ambMixBalance
                val musicPct = (if (bal <= 0.5f) 100 else (100 - ((bal - 0.5f) * 164f).roundToInt())).coerceIn(18, 100)
                val ambPct = ((bal * 145f).roundToInt()).coerceIn(0, 135)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tune, null, tint = c.accent, modifier = Modifier.size(18.dp))
                    Text(
                        "Баланс: Музыка / Атмосфера",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.text,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.MusicNote, null, tint = c.accent, modifier = Modifier.size(15.dp))
                        Text("Музыка $musicPct%", style = MaterialTheme.typography.labelMedium, color = c.text, fontFamily = FontFamily.Monospace)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Фон $ambPct%", style = MaterialTheme.typography.labelMedium, color = c.accent, fontFamily = FontFamily.Monospace)
                        Icon(Icons.Rounded.NightsStay, null, tint = c.accent, modifier = Modifier.size(15.dp))
                    }
                }
                androidx.compose.material3.Slider(
                    value = bal,
                    onValueChange = { AudioEngine.setAmbMixBalance(it) },
                    valueRange = 0f..1f,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = c.accent,
                        activeTrackColor = c.accent,
                        inactiveTrackColor = c.surface2,
                    ),
                )
                Text(
                    "Влево — музыка громче, фон мягче; вправо — атмосфера выходит на передний план",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textDim,
                )
            }
        }

        // ---- Живые записи Freesound.org (CC0 — свободная лицензия Public Domain) ----
        FlatCard(Modifier.fillMaxWidth(), color = c.surface, padding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Public, null, tint = c.accent, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text("Живые звуки Freesound.org (CC0)", style = MaterialTheme.typography.titleSmall, color = c.text)
                        Text(
                            "12 реальных стерео-записей встроены офлайн + 4 длинных онлайн-трека",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textDim,
                        )
                    }
                }

                // Переключатель «Играть фон даже на паузе»
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(c.controlRadius))
                        .background(c.surface2)
                        .clickable { AudioEngine.setAmbPlayStandalone(!s.ambPlayStandalone) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Играть живой фон даже на паузе", style = MaterialTheme.typography.labelLarge, color = c.text)
                        Text(
                            "Удобно для сна, отдыха или прослушки звуков без музыки",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textDim,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = s.ambPlayStandalone,
                        onCheckedChange = { AudioEngine.setAmbPlayStandalone(it) },
                        colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = c.accent),
                    )
                }

                if (s.customAmbUri.isNotBlank()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(c.controlRadius))
                            .background(c.accentSoft)
                            .border(c.borderWidth, c.accent, RoundedCornerShape(c.controlRadius))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AllInclusive, null, tint = c.accent, modifier = Modifier.size(18.dp))
                        Text(
                            "Сейчас играет: ${s.customAmbName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.accent,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TextButton(onClick = { AudioEngine.selectCustomAmbienceLoop(null) }) {
                            Text("Стоп", color = c.danger)
                        }
                    }
                    LabeledSlider(
                        title = "Громкость живой записи / своего MP3",
                        value = "${(s.customAmbVol * 100).roundToInt()}%",
                        v = s.customAmbVol,
                        range = 0f..1f,
                        steps = 0,
                    ) { AudioEngine.setCustomAmbVol(it) }
                }

                Text("ВСТРОЕННЫЕ ОФЛАЙН (РАБОТАЮТ БЕЗ ИНТЕРНЕТА)", style = MaterialTheme.typography.labelSmall, color = c.textDim)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FreesoundCatalog.offline.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { item ->
                                FreesoundTile(
                                    item = item,
                                    active = s.customAmbUri == item.uri,
                                    modifier = Modifier.weight(1f),
                                    onClick = { AudioEngine.selectFreesoundLoop(item) },
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Text("ДЛИННЫЕ ОНЛАЙН-АТМОСФЕРЫ (FREESOUND CC0)", style = MaterialTheme.typography.labelSmall, color = c.textDim)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FreesoundCatalog.online.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { item ->
                                FreesoundTile(
                                    item = item,
                                    active = s.customAmbUri == item.uri,
                                    modifier = Modifier.weight(1f),
                                    onClick = { AudioEngine.selectFreesoundLoop(item) },
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // ---- Свой зацикленный MP3 поверх музыки ----
        FlatCard(
            Modifier.fillMaxWidth(),
            color = if (s.customAmbUri.isNotBlank()) c.accentSoft else c.surface,
            padding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AllInclusive, null, tint = c.accent, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text("Свой зацикленный MP3 (луп)", style = MaterialTheme.typography.titleSmall, color = c.text)
                        Text(
                            if (s.customAmbUri.isNotBlank()) "Активен: ${s.customAmbName} (повтор ∞)"
                            else "Загрузите любой MP3/WAV/OGG — будет играть по кругу поверх музыки",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (s.customAmbUri.isNotBlank()) c.accent else c.textDim,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlatPrimaryButton(
                        text = "Загрузить MP3",
                        icon = Icons.Rounded.UploadFile,
                        onClick = onPickCustomMp3,
                        modifier = Modifier.weight(1f),
                    )
                    if (s.customAmbUri.isNotBlank()) {
                        FlatTonalButton(
                            text = "Стоп",
                            icon = Icons.Rounded.Close,
                            onClick = { AudioEngine.selectCustomAmbienceLoop(null) },
                        )
                    }
                }

                if (s.customAmbUri.isNotBlank() && !s.customAmbUri.startsWith("asset:///") && !s.customAmbUri.startsWith("https://cdn.freesound.org/")) {
                    LabeledSlider(
                        title = "Громкость своего MP3",
                        value = "${(s.customAmbVol * 100).roundToInt()}%",
                        v = s.customAmbVol,
                        range = 0f..1f,
                        steps = 0,
                    ) { AudioEngine.setCustomAmbVol(it) }
                }

                if (s.customAmbLoops.isNotEmpty()) {
                    Text("Сохранённые звуки (нажмите, чтобы включить/выключить):", style = MaterialTheme.typography.labelSmall, color = c.textDim)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.customAmbLoops.forEach { (uriStr, name) ->
                            val active = s.customAmbUri == uriStr
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(c.controlRadius))
                                    .background(if (active) c.surfaceSolid else c.surface2)
                                    .border(c.borderWidth, if (active) c.accent else c.border, RoundedCornerShape(c.controlRadius))
                                    .clickable {
                                        if (active) AudioEngine.selectCustomAmbienceLoop(null)
                                        else AudioEngine.selectCustomAmbienceLoop(uriStr)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    null,
                                    tint = if (active) c.accent else c.textDim,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) c.accent else c.text,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                IconButton(
                                    onClick = { AudioEngine.removeCustomAmbienceLoop(uriStr) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, "Убрать", tint = c.textDim, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- Быстрые атмосферные сцены ----
        Text("БЫСТРЫЕ СЦЕНЫ", style = MaterialTheme.typography.labelSmall, color = c.textDim)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlatChip("Ливень и гроза", s.ambRain > 0.3f && s.ambStorm > 0.2f, onClick = {
                AudioEngine.applyAmbiencePreset(rain = 0.55f, storm = 0.50f, wind = 0.22f)
            }, icon = Icons.Rounded.Thunderstorm)
            FlatChip("Уютный камин", s.ambFire > 0.35f, onClick = {
                AudioEngine.applyAmbiencePreset(rain = 0.25f, fire = 0.65f, vinyl = 0.12f)
            }, icon = Icons.Rounded.LocalFireDepartment)
            FlatChip("Ночной океан", s.ambWaves > 0.35f, onClick = {
                AudioEngine.applyAmbiencePreset(waves = 0.65f, wind = 0.25f, brown = 0.12f)
            }, icon = Icons.Rounded.Waves)
            FlatChip("Ночной поезд", s.ambTrain > 0.35f, onClick = {
                AudioEngine.applyAmbiencePreset(train = 0.65f, rain = 0.28f)
            }, icon = Icons.Rounded.Train)
            FlatChip("Лес и сверчки", s.ambForest > 0.35f, onClick = {
                AudioEngine.applyAmbiencePreset(forest = 0.60f, fire = 0.35f, wind = 0.18f)
            }, icon = Icons.Rounded.Forest)
            FlatChip("Кофейня", s.ambCafe > 0.35f, onClick = {
                AudioEngine.applyAmbiencePreset(cafe = 0.60f, rain = 0.22f, vinyl = 0.18f)
            }, icon = Icons.Rounded.LocalCafe)
            FlatChip("Lo-Fi Винил", s.ambVinyl > 0.35f && s.ambCafe < 0.1f, onClick = {
                AudioEngine.applyAmbiencePreset(rain = 0.20f, vinyl = 0.60f)
            }, icon = Icons.Rounded.Album)
            FlatChip("Глубокий сон", s.ambBrown > 0.35f, onClick = {
                AudioEngine.applyAmbiencePreset(rain = 0.20f, brown = 0.60f, wind = 0.15f)
            }, icon = Icons.Rounded.Bedtime)
        }

        // ---- 10 процедурных DSP-каналов ----
        FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AmbienceChannelRow(Icons.Rounded.WaterDrop, "Дождь за окном", s.ambRain) { AudioEngine.setAmbRain(it) }
                AmbienceChannelRow(Icons.Rounded.Thunderstorm, "Гроза и раскаты грома", s.ambStorm) { AudioEngine.setAmbStorm(it) }
                AmbienceChannelRow(Icons.Rounded.LocalFireDepartment, "Камин и треск дров", s.ambFire) { AudioEngine.setAmbFire(it) }
                AmbienceChannelRow(Icons.Rounded.Waves, "Морской прибой", s.ambWaves) { AudioEngine.setAmbWaves(it) }
                AmbienceChannelRow(Icons.Rounded.Air, "Горный ветер", s.ambWind) { AudioEngine.setAmbWind(it) }
                AmbienceChannelRow(Icons.Rounded.Forest, "Ночной лес и сверчки", s.ambForest) { AudioEngine.setAmbForest(it) }
                AmbienceChannelRow(Icons.Rounded.Train, "Поезд (стук колёс)", s.ambTrain) { AudioEngine.setAmbTrain(it) }
                AmbienceChannelRow(Icons.Rounded.LocalCafe, "Уютное кафе (гул)", s.ambCafe) { AudioEngine.setAmbCafe(it) }
                AmbienceChannelRow(Icons.Rounded.Album, "Виниловый шорох", s.ambVinyl) { AudioEngine.setAmbVinyl(it) }
                AmbienceChannelRow(Icons.Rounded.GraphicEq, "Коричневый шум (Brown Noise)", s.ambBrown) { AudioEngine.setAmbBrown(it) }
            }
        }
    }
}

@Composable
private fun AmbienceChannelRow(
    icon: ImageVector,
    title: String,
    value: Float,
    onChange: (Float) -> Unit,
) {
    val c = LocalAura.current
    val active = value > 0.01f
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (active) c.accent else c.textDim, modifier = Modifier.size(18.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = if (active) c.accent else c.text,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = if (active) c.accent else c.textDim,
            )
        }
        androidx.compose.material3.Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = c.accent,
                activeTrackColor = c.accent,
                inactiveTrackColor = c.surface2,
            ),
        )
    }
}

@Composable
private fun FreesoundTile(
    item: FreesoundItem,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LocalAura.current
    val icon = when (item.iconKey) {
        "rain" -> Icons.Rounded.WaterDrop
        "storm" -> Icons.Rounded.Thunderstorm
        "fire" -> Icons.Rounded.LocalFireDepartment
        "ocean" -> Icons.Rounded.Waves
        "forest" -> Icons.Rounded.Forest
        "night" -> Icons.Rounded.NightsStay
        "train" -> Icons.Rounded.Train
        "wind" -> Icons.Rounded.Air
        "river" -> Icons.Rounded.WaterDrop
        "cat" -> Icons.Rounded.Pets
        "vinyl" -> Icons.Rounded.Album
        else -> Icons.Rounded.LocalCafe
    }
    val shape = RoundedCornerShape(c.controlRadius)
    Row(
        modifier
            .clip(shape)
            .background(if (active) c.accentSoft else c.surface2)
            .border(c.borderWidth, if (active) c.accent else c.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (active) Icons.Rounded.Pause else icon,
            null,
            tint = if (active) c.accent else c.textDim,
            modifier = Modifier.size(19.dp),
        )
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(
                item.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                color = if (active) c.accent else c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                item.durationLabel,
                style = MaterialTheme.typography.labelSmall,
                color = c.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
