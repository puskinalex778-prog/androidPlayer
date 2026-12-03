package com.aura.player.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aura.player.data.ArtLoader
import com.aura.player.data.BookmarkStore
import com.aura.player.data.CustomTheme
import com.aura.player.data.Library
import com.aura.player.data.LyricsStore
import com.aura.player.data.PlayerDockAction
import com.aura.player.data.Playlist
import com.aura.player.data.RadioBrowser
import com.aura.player.data.RadioCatalog
import com.aura.player.data.SafEntry
import com.aura.player.data.SafListing
import com.aura.player.data.Station
import com.aura.player.data.StreamOption
import com.aura.player.data.Track
import com.aura.player.data.TrackBookmark
import com.aura.player.data.TrackNotesStore
import com.aura.player.playback.AudioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiSettings(
    val theme: AuraTheme = AuraTheme.COBALT,
    val activeCustomThemeId: String = "",
    val style: UiStyle = UiStyle.FLAT,
    val visualizer: VisualizerType = VisualizerType.BARS,
    val ledDeckSparks: Boolean = false,
    val darkMode: Int = 0,
    val amoled: Boolean = false,
    val adaptive: Boolean = false,
    val playerStage: Int = 0, // 0 = Кассета, 1 = Обложка, 2 = Визуал
    val quality: Int = 1,
    val dockActions: List<PlayerDockAction> = PlayerDockAction.defaultDock,
    val shakeSensitivity: Int = 0,
    val autoCrossfade: Boolean = false,
)

data class DeviceFolder(
    val key: String,
    val name: String,
    val fullPath: String,
    val onSdCard: Boolean,
    val hasSubfolders: Boolean = false,
    val tracks: List<Track>,
)

data class SafBrowserState(
    val treeUri: Uri,
    val stack: List<Pair<String, String>>, // (docId, folderName)
    val listing: SafListing?,
    val loading: Boolean = false,
    val targetPlaylistId: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = AudioEngine.prefs
    private val ctx get() = getApplication<Application>()

    // ---------- медиатека (только добавленные пользователем треки; файлы не копируются) ----------
    val tracks = MutableStateFlow<List<Track>>(emptyList())
    val playlists = MutableStateFlow<List<Playlist>>(Library.loadPlaylists(ctx))
    val bookmarks = MutableStateFlow<List<TrackBookmark>>(BookmarkStore.load(ctx))
    val trackNotes = MutableStateFlow<Map<String, String>>(TrackNotesStore.loadAll(ctx))
    val favoriteTracks = MutableStateFlow(prefs.favoriteTracks)
    val customThemes = MutableStateFlow(prefs.customThemes)
    val previewCustomTheme = MutableStateFlow<CustomTheme?>(null)
    val addProgress = MutableStateFlow<Int?>(null)
    val toast = MutableStateFlow<String?>(null)
    val sort = MutableStateFlow(prefs.sort)
    private var userTracks: List<Track> = Library.loadUser(ctx)

    // выборочный импорт песен и папок с телефона (MediaStore — только музыка, без png/jpg/m4a/mp4!)
    val pickerFolders = MutableStateFlow<List<DeviceFolder>>(emptyList())
    val pickerAllTracks = MutableStateFlow<List<Track>>(emptyList())
    val pickerLoading = MutableStateFlow(false)
    val pickerTargetPlaylistId = MutableStateFlow<String?>(null)

    // встроенный проводник по выбранному дереву SD / памяти (не сканирует всю карту!)
    val safBrowser = MutableStateFlow<SafBrowserState?>(null)

    // ---------- настройки ----------
    val settings = MutableStateFlow(
        UiSettings(
            theme = AuraTheme.fromName(prefs.theme),
            activeCustomThemeId = prefs.activeCustomThemeId,
            style = UiStyle.fromName(prefs.uiStyle),
            visualizer = VisualizerType.fromName(prefs.visualizer),
            ledDeckSparks = prefs.ledDeckSparks,
            darkMode = prefs.darkMode,
            amoled = prefs.amoled,
            adaptive = prefs.adaptiveColor,
            playerStage = prefs.playerStage.coerceIn(0, 2),
            quality = prefs.quality,
            dockActions = PlayerDockAction.parseList(prefs.playerDockActions),
            shakeSensitivity = prefs.shakeSensitivity.coerceIn(0, 3),
            autoCrossfade = prefs.autoCrossfade,
        )
    )

    // ---------- радио ----------
    val favorites = MutableStateFlow(prefs.favorites)
    val customStations = MutableStateFlow(prefs.customStations)
    val savedOnline = MutableStateFlow(prefs.savedOnline)
    val country = MutableStateFlow(prefs.lastCountry)
    val online = MutableStateFlow<List<Station>>(emptyList())
    val onlineLoading = MutableStateFlow(false)
    val onlineError = MutableStateFlow<String?>(null)
    private var onlineJob: Job? = null

    init {
        publish()
        if (tracks.value.isNotEmpty()) {
            AudioEngine.restoreLast(tracks.value)
        }
    }

    // ===================== Медиатека =====================

    fun loadDeviceFolders(targetPlaylistId: String? = null) {
        pickerTargetPlaylistId.value = targetPlaylistId
        if (pickerLoading.value) return
        pickerLoading.value = true
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) { Library.scanDevice(ctx) }
            val sortedAll = found.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

            // Строим полную иерархию папок и подпапок (например Music -> Music/pesni -> Music/pesni/moi_pesni),
            // чтобы каждая папка включала и все треки из своих вложенных подпапок!
            val folderTracks = LinkedHashMap<String, LinkedHashMap<String, Track>>() // key -> (uri -> Track)
            val folderMeta = LinkedHashMap<String, Triple<String, String, Boolean>>() // key -> (leafName, fullPath, onSd)
            val hasChildren = HashSet<String>()

            for (t in sortedAll) {
                val prefix = if (t.onSdCard) "sd:" else "in:"
                val cleanPath = t.folder.trim('/').trim()
                if (cleanPath.isBlank()) {
                    val key = "${prefix}__root__"
                    val rootName = if (t.onSdCard) "Корень SD-карты" else "Корень памяти телефона"
                    folderMeta.putIfAbsent(key, Triple(rootName, rootName, t.onSdCard))
                    folderTracks.getOrPut(key) { LinkedHashMap() }[t.uri] = t
                } else {
                    val parts = cleanPath.split('/').filter { it.isNotBlank() }
                    var acc = ""
                    parts.forEachIndexed { idx, part ->
                        acc = if (acc.isEmpty()) part else "$acc/$part"
                        val key = "$prefix$acc"
                        folderMeta.putIfAbsent(key, Triple(part, acc.replace("/", " / "), t.onSdCard))
                        folderTracks.getOrPut(key) { LinkedHashMap() }[t.uri] = t
                        if (idx < parts.lastIndex) hasChildren += key
                    }
                }
            }

            val grouped = folderTracks.map { (k, map) ->
                val (leaf, fullPath, onSd) = folderMeta[k]!!
                DeviceFolder(
                    key = k,
                    name = leaf,
                    fullPath = fullPath,
                    onSdCard = onSd,
                    hasSubfolders = k in hasChildren,
                    tracks = map.values.toList(),
                )
            }.sortedWith(
                compareByDescending<DeviceFolder> { it.onSdCard }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.fullPath }
            )

            pickerAllTracks.value = sortedAll
            pickerFolders.value = grouped
            pickerLoading.value = false
        }
    }

    fun importTracks(list: List<Track>, targetPlaylistId: String? = null) {
        if (list.isEmpty()) return
        val marked = list.map { it.copy(userAdded = true) }
        val before = userTracks.size
        mergeUser(marked)
        if (targetPlaylistId != null) {
            addTracksToPlaylist(targetPlaylistId, marked.map { it.uri })
        }
        val diff = (userTracks.size - before).coerceAtLeast(0)
        toast.value = when {
            targetPlaylistId != null -> "Добавлено в плейлист: ${marked.size}"
            diff > 0 -> "Добавлено треков: $diff"
            else -> "Эти треки уже есть в списке"
        }
    }

    private fun publish() {
        tracks.value = sorted(userTracks, sort.value)
    }

    private fun sorted(list: List<Track>, s: Int): List<Track> = when (s) {
        1 -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
        2 -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.album })
        3 -> list.sortedByDescending { it.durationMs }
        4 -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.folder })
        else -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }

    fun setSort(s: Int) { sort.value = s; prefs.sort = s; publish() }

    fun addFiles(uris: List<Uri>, targetPlaylistId: String? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            addProgress.value = 0
            var skipped = 0
            val list = withContext(Dispatchers.IO) {
                val res = ArrayList<Track>()
                uris.forEach { u ->
                    if (!Library.isAllowedUri(ctx, u)) {
                        skipped++
                        return@forEach
                    }
                    Library.persist(ctx, u)
                    res += Library.readTrack(ctx, u)
                    addProgress.value = res.size
                }
                res
            }
            val before = userTracks.size
            mergeUser(list)
            if (targetPlaylistId != null && list.isNotEmpty()) {
                addTracksToPlaylist(targetPlaylistId, list.map { it.uri })
            }
            addProgress.value = null
            val diff = (userTracks.size - before).coerceAtLeast(0)
            toast.value = when {
                list.isEmpty() && skipped > 0 -> "Пропущено неподдерживаемых файлов (m4a/mp4): $skipped"
                targetPlaylistId != null -> "Добавлено в плейлист: ${list.size}" + if (skipped > 0) " (пропущено m4a/mp4: $skipped)" else ""
                diff > 0 -> "Добавлено треков: $diff" + if (skipped > 0) " (пропущено m4a/mp4: $skipped)" else ""
                else -> "Файлы уже есть в списке"
            }
        }
    }

    // ===================== Безопасный выбор папки (в т.ч. SD — не сканирует всю карту!) =====================

    fun openSafTree(treeUri: Uri, targetPlaylistId: String? = null) {
        Library.persist(ctx, treeUri)
        viewModelScope.launch {
            safBrowser.value = SafBrowserState(treeUri, emptyList(), null, loading = true, targetPlaylistId = targetPlaylistId)
            val listing = withContext(Dispatchers.IO) { Library.listSafDirectory(ctx, treeUri) }
            // Всегда открываем встроенный проводник, чтобы можно было выбрать 1 файл, несколько файлов
            // или добавить всю папку вместе со всеми вложенными подпапками!
            safBrowser.value = SafBrowserState(
                treeUri = treeUri,
                stack = listOf(listing.docId to listing.folderName),
                listing = listing,
                loading = false,
                targetPlaylistId = targetPlaylistId,
            )
        }
    }

    fun safNavigateInto(folder: SafEntry) {
        val st = safBrowser.value ?: return
        viewModelScope.launch {
            safBrowser.value = st.copy(loading = true)
            val listing = withContext(Dispatchers.IO) {
                Library.listSafDirectory(ctx, st.treeUri, folder.docId, folder.name)
            }
            safBrowser.value = st.copy(
                stack = st.stack + (folder.docId to folder.name),
                listing = listing,
                loading = false,
            )
        }
    }

    fun safNavigateUp() {
        val st = safBrowser.value ?: return
        if (st.stack.size <= 1) {
            safBrowser.value = null
            return
        }
        val newStack = st.stack.dropLast(1)
        val (docId, name) = newStack.last()
        viewModelScope.launch {
            safBrowser.value = st.copy(loading = true)
            val listing = withContext(Dispatchers.IO) {
                Library.listSafDirectory(ctx, st.treeUri, docId, name)
            }
            safBrowser.value = st.copy(stack = newStack, listing = listing, loading = false)
        }
    }

    fun safClose() { safBrowser.value = null }

    fun safImportCurrent(recursive: Boolean) {
        val st = safBrowser.value ?: return
        val cur = st.listing ?: return
        safBrowser.value = null
        importSafFiles(st.treeUri, cur.docId, cur.folderName, recursive = recursive, targetPlaylistId = st.targetPlaylistId)
    }

    fun safImportSelected(entries: List<SafEntry>) {
        val st = safBrowser.value ?: return
        val cur = st.listing ?: return
        if (entries.isEmpty()) return
        val plId = st.targetPlaylistId
        safBrowser.value = null
        viewModelScope.launch {
            addProgress.value = 0
            val list = withContext(Dispatchers.IO) {
                entries.mapIndexed { i, e ->
                    addProgress.value = i + 1
                    Library.readTrack(ctx, e.uri, userAdded = true, fallbackFolder = cur.folderName)
                }
            }
            val before = userTracks.size
            mergeUser(list)
            if (plId != null && list.isNotEmpty()) addTracksToPlaylist(plId, list.map { it.uri })
            addProgress.value = null
            val diff = (userTracks.size - before).coerceAtLeast(0)
            toast.value = when {
                plId != null -> "Добавлено в плейлист: ${list.size}"
                diff > 0 -> "Добавлено треков: $diff"
                else -> "Выбранные треки уже есть в списке"
            }
        }
    }

    private fun importSafFiles(
        treeUri: Uri,
        docId: String,
        folderName: String,
        recursive: Boolean,
        targetPlaylistId: String?,
    ) {
        viewModelScope.launch {
            addProgress.value = 0
            val list = withContext(Dispatchers.IO) {
                Library.scanSafFolder(ctx, treeUri, docId, folderName, recursive = recursive) { n -> addProgress.value = n }
            }
            val before = userTracks.size
            mergeUser(list)
            if (targetPlaylistId != null && list.isNotEmpty()) {
                addTracksToPlaylist(targetPlaylistId, list.map { it.uri })
            }
            addProgress.value = null
            val diff = (userTracks.size - before).coerceAtLeast(0)
            toast.value = when {
                list.isEmpty() -> "В папке «$folderName» не найдено музыкальных файлов"
                targetPlaylistId != null -> "Добавлено в плейлист из «$folderName»: ${list.size}"
                diff > 0 -> "Добавлено из «$folderName»: $diff"
                else -> "Треки из «$folderName» уже есть в списке"
            }
        }
    }

    private fun mergeUser(list: List<Track>) {
        if (list.isEmpty()) return
        val map = LinkedHashMap<String, Track>()
        userTracks.forEach { map[it.uri] = it }
        list.forEach { map[it.uri] = it.copy(userAdded = true) }
        userTracks = map.values.toList()
        Library.saveUser(ctx, userTracks)
        publish()
    }

    fun remove(t: Track) {
        userTracks = userTracks.filterNot { it.uri == t.uri }
        Library.saveUser(ctx, userTracks)
        // чистим ссылку из плейлистов
        val updatedPl = playlists.value.map { p -> p.copy(uris = p.uris.filterNot { it == t.uri }) }
        playlists.value = updatedPl
        Library.savePlaylists(ctx, updatedPl)
        publish()
    }

    fun clearLibrary() {
        userTracks = emptyList()
        Library.saveUser(ctx, emptyList())
        if (!AudioEngine.now.value.isRadio) AudioEngine.stop()
        prefs.lastUri = ""
        ArtLoader.clearMisses()
        publish()
        toast.value = "Список музыки очищен"
    }

    /** Проверяет доступность всех сохранённых URI и убирает «мёртвые» ссылки, если файлы были удалены извне. */
    fun cleanMissingTracks() {
        val snapshot = userTracks.toList()
        if (snapshot.isEmpty()) {
            toast.value = "Список пуст"
            return
        }
        viewModelScope.launch {
            val alive = withContext(Dispatchers.IO) {
                val cr = ctx.contentResolver
                snapshot.filter { t ->
                    val u = runCatching { Uri.parse(t.uri) }.getOrNull() ?: return@filter false
                    if (u.scheme == "file") {
                        u.path?.let { java.io.File(it).exists() } == true
                    } else {
                        runCatching { cr.openFileDescriptor(u, "r")?.use { true } ?: false }.getOrDefault(false)
                    }
                }
            }
            val removedCount = snapshot.size - alive.size
            ArtLoader.clearMisses()
            if (removedCount <= 0) {
                toast.value = "Все ${snapshot.size} файлов на месте!"
            } else {
                val aliveSet = alive.map { it.uri }.toSet()
                userTracks = alive
                Library.saveUser(ctx, alive)
                val nextPl = playlists.value.map { p -> p.copy(uris = p.uris.filter { it in aliveSet }) }
                playlists.value = nextPl
                Library.savePlaylists(ctx, nextPl)
                publish()
                toast.value = "Убрано пропавших ссылок: $removedCount"
            }
        }
    }

    fun openExternal(uri: Uri) {
        viewModelScope.launch {
            if (!Library.isAllowedUri(ctx, uri)) {
                toast.value = "Формат m4a/mp4 отключён в плеере"
                return@launch
            }
            Library.persist(ctx, uri)
            val t = withContext(Dispatchers.IO) { Library.readTrack(ctx, uri) }
            val persisted = ctx.contentResolver.persistedUriPermissions.any { it.uri == uri }
            if (persisted || uri.scheme == "file") mergeUser(listOf(t))
            AudioEngine.playTracks(listOf(t), 0)
        }
    }

    fun play(list: List<Track>, t: Track) {
        val i = list.indexOfFirst { it.uri == t.uri }.coerceAtLeast(0)
        AudioEngine.playTracks(list, i)
    }

    fun shuffle(list: List<Track>) {
        if (list.isEmpty()) return
        AudioEngine.player.shuffleModeEnabled = true
        AudioEngine.playTracks(list, list.indices.random())
    }

    // ===================== Плейлисты =====================

    fun createPlaylist(name: String, initialUris: List<String> = emptyList()): Playlist {
        val clean = name.trim().ifBlank { "Плейлист ${playlists.value.size + 1}" }
        val p = Playlist("pl_" + System.currentTimeMillis(), clean, initialUris.distinct())
        val next = playlists.value + p
        playlists.value = next
        Library.savePlaylists(ctx, next)
        toast.value = "Создан плейлист «$clean»"
        return p
    }

    fun renamePlaylist(id: String, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val next = playlists.value.map { if (it.id == id) it.copy(name = clean) else it }
        playlists.value = next
        Library.savePlaylists(ctx, next)
    }

    fun deletePlaylist(id: String) {
        val next = playlists.value.filterNot { it.id == id }
        playlists.value = next
        Library.savePlaylists(ctx, next)
        toast.value = "Плейлист удалён"
    }

    fun toggleTrackInPlaylist(playlistId: String, uri: String) {
        val next = playlists.value.map { p ->
            if (p.id != playlistId) p
            else if (uri in p.uris) p.copy(uris = p.uris.filterNot { it == uri })
            else p.copy(uris = p.uris + uri)
        }
        playlists.value = next
        Library.savePlaylists(ctx, next)
    }

    fun addTracksToPlaylist(playlistId: String, uris: List<String>) {
        if (uris.isEmpty()) return
        val next = playlists.value.map { p ->
            if (p.id != playlistId) p else p.copy(uris = (p.uris + uris).distinct())
        }
        playlists.value = next
        Library.savePlaylists(ctx, next)
    }

    fun removeTrackFromPlaylist(playlistId: String, uri: String) {
        val next = playlists.value.map { p ->
            if (p.id != playlistId) p else p.copy(uris = p.uris.filterNot { it == uri })
        }
        playlists.value = next
        Library.savePlaylists(ctx, next)
    }

    fun tracksOf(p: Playlist): List<Track> {
        val map = userTracks.associateBy { it.uri }
        return p.uris.mapNotNull { map[it] }
    }

    // ===================== Избранные треки =====================

    fun toggleFavoriteTrack(uri: String) {
        val next = favoriteTracks.value.toMutableSet()
        if (!next.add(uri)) next.remove(uri)
        favoriteTracks.value = next
        prefs.favoriteTracks = next
    }

    // ===================== Настройки и пользовательские темы =====================

    fun setTheme(t: AuraTheme) {
        prefs.theme = t.name
        prefs.activeCustomThemeId = ""
        prefs.adaptiveColor = false
        previewCustomTheme.value = null
        settings.update { it.copy(theme = t, activeCustomThemeId = "", adaptive = false) }
    }

    fun selectCustomTheme(id: String) {
        prefs.activeCustomThemeId = id
        prefs.adaptiveColor = false
        previewCustomTheme.value = null
        settings.update { it.copy(activeCustomThemeId = id, adaptive = false) }
    }

    fun saveCustomTheme(ct: CustomTheme) {
        val clean = ct.copy(name = ct.name.trim().ifBlank { "Моя тема ${customThemes.value.size + 1}" })
        val list = customThemes.value.filterNot { it.id == clean.id } + clean
        customThemes.value = list
        prefs.customThemes = list
        selectCustomTheme(clean.id)
        toast.value = "Тема «${clean.name}» сохранена"
    }

    fun deleteCustomTheme(id: String) {
        val list = customThemes.value.filterNot { it.id == id }
        customThemes.value = list
        prefs.customThemes = list
        if (settings.value.activeCustomThemeId == id) {
            prefs.activeCustomThemeId = ""
            settings.update { it.copy(activeCustomThemeId = "") }
        }
    }

    fun setUiStyle(s: UiStyle) { prefs.uiStyle = s.name; settings.update { it.copy(style = s) } }
    fun setVisualizer(v: VisualizerType) { prefs.visualizer = v.name; settings.update { it.copy(visualizer = v) } }
    fun setLedDeckSparks(v: Boolean) { prefs.ledDeckSparks = v; settings.update { it.copy(ledDeckSparks = v) } }
    fun cycleVisualizer() { setVisualizer(settings.value.visualizer.next()) }
    fun setDarkMode(m: Int) { prefs.darkMode = m; settings.update { it.copy(darkMode = m) } }
    fun setAmoled(v: Boolean) { prefs.amoled = v; settings.update { it.copy(amoled = v) } }
    fun setAdaptive(v: Boolean) {
        prefs.adaptiveColor = v
        if (v) {
            prefs.activeCustomThemeId = ""
            settings.update { it.copy(adaptive = true, activeCustomThemeId = "") }
        } else {
            settings.update { it.copy(adaptive = false) }
        }
    }
    fun setPlayerStage(stage: Int) {
        val s = stage.coerceIn(0, 2)
        prefs.playerStage = s
        settings.update { it.copy(playerStage = s) }
    }

    fun setDockActions(list: List<PlayerDockAction>) {
        val valid = list.distinct().take(5)
        if (valid.size < 2) return
        prefs.playerDockActions = valid.joinToString(",") { it.name }
        settings.update { it.copy(dockActions = valid) }
    }

    fun setShakeSensitivity(level: Int) {
        val v = level.coerceIn(0, 3)
        prefs.shakeSensitivity = v
        settings.update { it.copy(shakeSensitivity = v) }
    }

    fun setAutoCrossfade(on: Boolean) {
        AudioEngine.setAutoCrossfade(on)
        settings.update { it.copy(autoCrossfade = on) }
    }

    // ===================== Тексты песен, закладки, редактирование тегов =====================

    fun loadLyrics(uri: String): String =
        LyricsStore.load(ctx, uri) ?: LyricsStore.readEmbedded(ctx, uri) ?: ""

    fun saveLyrics(uri: String, text: String) {
        LyricsStore.save(ctx, uri, text)
        toast.value = if (text.isBlank()) "Текст удалён" else "Текст сохранён"
    }

    fun addBookmark(trackUri: String, positionMs: Long, label: String) {
        val clean = label.trim().ifBlank { "Метка ${fmtTime(positionMs)}" }
        val bm = TrackBookmark("bm_" + System.currentTimeMillis(), trackUri, positionMs.coerceAtLeast(0L), clean)
        val next = bookmarks.value + bm
        bookmarks.value = next
        BookmarkStore.save(ctx, next)
        toast.value = "Закладка «$clean» добавлена"
    }

    fun deleteBookmark(id: String) {
        val next = bookmarks.value.filterNot { it.id == id }
        bookmarks.value = next
        BookmarkStore.save(ctx, next)
    }

    fun saveTrackNote(uri: String, note: String) {
        val updated = TrackNotesStore.save(ctx, uri, note)
        trackNotes.value = updated
        toast.value = if (note.isBlank()) "Заметка удалена" else "Заметка сохранена"
    }

    /** Вызывается после успешного физического удаления файла с устройства. */
    fun onPhysicalFileDeleted(t: Track) {
        AudioEngine.stopIfPlaying(t.uri)
        userTracks = userTracks.filterNot { it.uri == t.uri }
        Library.saveUser(ctx, userTracks)
        val updatedPl = playlists.value.map { p -> p.copy(uris = p.uris.filterNot { it == t.uri }) }
        playlists.value = updatedPl
        Library.savePlaylists(ctx, updatedPl)
        if (t.uri in favoriteTracks.value) {
            val nextFav = favoriteTracks.value - t.uri
            favoriteTracks.value = nextFav
            prefs.favoriteTracks = nextFav
        }
        val nextBm = bookmarks.value.filterNot { it.trackUri == t.uri }
        if (nextBm.size != bookmarks.value.size) {
            bookmarks.value = nextBm
            BookmarkStore.save(ctx, nextBm)
        }
        if (t.uri in trackNotes.value) {
            trackNotes.value = TrackNotesStore.remove(ctx, t.uri)
        }
        pickerAllTracks.value = pickerAllTracks.value.filterNot { it.uri == t.uri }
        pickerFolders.value = pickerFolders.value.mapNotNull { f ->
            val rem = f.tracks.filterNot { it.uri == t.uri }
            if (rem.isEmpty()) null else f.copy(tracks = rem)
        }
        publish()
        toast.value = "Файл «${t.title}» удалён с устройства"
    }

    fun editTrackMeta(uri: String, newTitle: String, newArtist: String) {
        val cleanTitle = newTitle.trim()
        val cleanArtist = newArtist.trim().ifBlank { Library.UNKNOWN_ARTIST }
        if (cleanTitle.isBlank()) return
        userTracks = userTracks.map { t ->
            if (t.uri == uri) t.copy(title = cleanTitle, artist = cleanArtist) else t
        }
        Library.saveUser(ctx, userTracks)
        publish()
        toast.value = "Название обновлено"
    }

    fun playFromStat(statId: String) {
        if (statId.startsWith("radio:")) {
            val stId = statId.removePrefix("radio:")
            val st = allKnown().firstOrNull { it.id == stId }
            if (st != null) AudioEngine.playStation(st)
            else toast.value = "Станция не найдена"
        } else if (statId.startsWith("local:")) {
            val uri = statId.removePrefix("local:")
            val list = tracks.value
            val t = list.firstOrNull { it.uri == uri }
            if (t != null) play(list, t)
            else toast.value = "Трек убран из списка"
        }
    }
    fun setQuality(q: Int) { prefs.quality = q; settings.update { it.copy(quality = q) } }

    // ===================== Радио =====================

    fun stationsFor(code: String): List<Station> = when (code) {
        "FAV" -> allKnown().filter { it.id in favorites.value }
        "MY" -> customStations.value
        else -> RadioCatalog.defaults.filter { it.country == code }
    }

    private fun allKnown(): List<Station> =
        (RadioCatalog.defaults + customStations.value + savedOnline.value + online.value).distinctBy { it.id }

    fun setCountry(c: String) {
        country.value = c
        prefs.lastCountry = c
        online.value = emptyList()
        onlineError.value = null
    }

    fun toggleFav(st: Station) {
        val f = favorites.value.toMutableSet()
        if (!f.add(st.id)) f.remove(st.id)
        favorites.value = f
        prefs.favorites = f
        if (st.id.startsWith("rb_")) {
            val list = savedOnline.value.filterNot { it.id == st.id }.let { if (st.id in f) it + st else it }
            savedOnline.value = list
            prefs.savedOnline = list
        }
    }

    fun loadOnline(code: String?, query: String?) {
        onlineJob?.cancel()
        onlineLoading.value = true
        onlineError.value = null
        onlineJob = viewModelScope.launch {
            try {
                val list = withContext(Dispatchers.IO) {
                    RadioBrowser.search(code?.takeIf { it.length == 2 }, query)
                }
                val known = RadioCatalog.defaults.map { it.name.lowercase() }.toSet()
                online.value = list.filter { it.name.lowercase() !in known }
                if (list.isEmpty()) onlineError.value = "Ничего не найдено"
            } catch (_: Exception) {
                onlineError.value = "Онлайн-каталог недоступен. Проверьте интернет."
            }
            onlineLoading.value = false
        }
    }

    fun addCustom(name: String, url: String) {
        val u = url.trim()
        if (u.isBlank()) return
        val st = Station("my_" + System.currentTimeMillis(), name.ifBlank { "Моя станция" }, "", "Своя станция",
            listOf(StreamOption(0, u, if (u.contains("m3u8")) "HLS" else "")), custom = true)
        val list = customStations.value + st
        customStations.value = list
        prefs.customStations = list
    }

    fun removeCustom(st: Station) {
        val list = customStations.value.filterNot { it.id == st.id }
        customStations.value = list
        prefs.customStations = list
    }
}
