package com.nocturne.player.data

import android.content.Context
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.lyrics.animation.LyricsAnimationStyle
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class BackupImportResult(
    val favoritesImported: Int,
    val statsImported: Int
)

object BackupManager {

    private const val FORMAT = "nocturne-backup"
    private const val VERSION = 1

    suspend fun exportToJson(
        context: Context,
        settingsStore: SettingsStore
    ): String {
        val database = DatabaseProvider.getDatabase(context)
        val tracksById = database.audioDao()
            .getAllTracks()
            .associateBy { it.id }

        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("settings", exportSettings(settingsStore))
        root.put(
            "favorites",
            exportFavorites(database.favoriteDao().getAllFavorites(), tracksById)
        )
        root.put("stats", exportStats(database, tracksById))

        return root.toString()
    }

    suspend fun importFromJson(
        context: Context,
        settingsStore: SettingsStore,
        jsonText: String
    ): Result<BackupImportResult> = runCatching {
        val root = JSONObject(jsonText)

        require(root.optString("format") == FORMAT) {
            "Formato de copia no válido"
        }

        val version = root.optInt("version", 0)
        require(version in 1..VERSION) {
            "Versión de copia no compatible"
        }

        val database = DatabaseProvider.getDatabase(context)
        val localTracks = database.audioDao().getAllTracks()
        val localIds = localTracks.mapTo(HashSet()) { it.id }
        val byFullKey = HashMap<String, Long>()
        val byNameKey = HashMap<String, Long>()

        localTracks.forEach { track ->
            byFullKey.putIfAbsent(
                trackKey(track.title, track.artist, track.album),
                track.id
            )
            byNameKey.putIfAbsent(
                trackKey(track.title, track.artist, ""),
                track.id
            )
        }

        root.optJSONObject("settings")?.let { settings ->
            applySettings(settingsStore, settings)
        }

        val favoritesImported = importFavorites(
            database = database,
            favoritesJson = root.optJSONArray("favorites"),
            localIds = localIds,
            byFullKey = byFullKey,
            byNameKey = byNameKey
        )

        val statsImported = importStats(
            database = database,
            statsJson = root.optJSONObject("stats"),
            localIds = localIds,
            byFullKey = byFullKey,
            byNameKey = byNameKey
        )

        BackupImportResult(
            favoritesImported = favoritesImported,
            statsImported = statsImported
        )
    }

    private fun exportSettings(settingsStore: SettingsStore): JSONObject {
        val animations = settingsStore.getLyricsAnimationSettings()

        val folders = JSONArray()
        settingsStore.getExcludedFolders().forEach { folder -> folders.put(folder) }

        val animationJson = JSONObject()
            .put("animationsEnabled", animations.animationsEnabled)
            .put("reduceMotion", animations.reduceMotion)
            .put("specialEffectsEnabled", animations.specialEffectsEnabled)
            .put("miniStyle", animations.miniStyle.name)
            .put("compactStyle", animations.compactStyle.name)
            .put("fullscreenStyle", animations.fullscreenStyle.name)
            .put("lineOpacityEnabled", animations.lineOpacityEnabled)
            .put("lineBlurEnabled", animations.lineBlurEnabled)
            .put("lineTranslationEnabled", animations.lineTranslationEnabled)
            .put("lineScaleEnabled", animations.lineScaleEnabled)
            .put("wordGlowEnabled", animations.wordGlowEnabled)

        return JSONObject()
            .put("excludedFolders", folders)
            .put("onlineLyrics", settingsStore.isOnlineLyricsEnabled())
            .put("miniLyricsPreview", settingsStore.isMiniLyricsPreviewEnabled())
            .put("miniPlayerEffect", settingsStore.getMiniPlayerEffect())
            .put("miniPlayerPosition", settingsStore.getMiniPlayerPosition())
            .put("appSkin", settingsStore.getAppSkin())
            .put("accentColor", settingsStore.getAccentColorArgb())
            .put("secondaryAccentColor", settingsStore.getSecondaryAccentColorArgb())
            .put("useCoverPalette", settingsStore.isCoverPaletteEnabled())
            .put("lyricsAnimations", animationJson)
    }

    private fun exportFavorites(
        favorites: List<FavoriteEntity>,
        tracksById: Map<Long, AudioEntity>
    ): JSONArray {
        val array = JSONArray()

        favorites.forEach { favorite ->
            val item = JSONObject()
                .put("type", favorite.type)
                .put("itemId", favorite.itemId)
                .put("title", favorite.title)
                .put("artist", favorite.artist)
                .put("addedAt", favorite.addedAt)

            if (favorite.type == "track") {
                favorite.itemId.toLongOrNull()
                    ?.let(tracksById::get)
                    ?.let { track ->
                        item.put("trackTitle", track.title)
                        item.put("trackArtist", track.artist)
                        item.put("trackAlbum", track.album)
                    }
            }

            array.put(item)
        }

        return array
    }

    private suspend fun exportStats(
        database: MusicDatabase,
        tracksById: Map<Long, AudioEntity>
    ): JSONObject {
        val tracks = JSONArray()
        database.playStatsDao().getAllStats().forEach { stat ->
            val item = JSONObject()
                .put("trackId", stat.trackId)
                .put("playCount", stat.playCount)
            stat.lastPlayed?.let { item.put("lastPlayed", it) }
            putTrackIdentity(item, tracksById[stat.trackId])
            tracks.put(item)
        }

        val daily = JSONArray()
        database.dailyPlayStatsDao().getAllStats().forEach { stat ->
            val item = JSONObject()
                .put("trackId", stat.trackId)
                .put("date", stat.date)
                .put("playCount", stat.playCount)
            putTrackIdentity(item, tracksById[stat.trackId])
            daily.put(item)
        }

        val events = JSONArray()
        database.playbackEventDao().getAllEvents().forEach { event ->
            events.put(event.playedAt)
        }

        return JSONObject()
            .put("tracks", tracks)
            .put("daily", daily)
            .put("events", events)
    }

    private fun putTrackIdentity(
        item: JSONObject,
        track: AudioEntity?
    ) {
        if (track == null) return
        item.put("trackTitle", track.title)
        item.put("trackArtist", track.artist)
        item.put("trackAlbum", track.album)
    }

    private fun applySettings(
        settingsStore: SettingsStore,
        json: JSONObject
    ) {
        json.optJSONArray("excludedFolders")?.let { array ->
            val folders = HashSet<String>()
            for (index in 0 until array.length()) {
                val folder = array.optString(index)
                if (folder.isNotBlank()) folders.add(folder)
            }
            settingsStore.setExcludedFolders(folders)
        }

        if (json.has("onlineLyrics")) {
            settingsStore.updateOnlineLyricsEnabled(
                json.optBoolean("onlineLyrics", settingsStore.isOnlineLyricsEnabled())
            )
        }

        if (json.has("miniLyricsPreview")) {
            settingsStore.updateMiniLyricsPreviewEnabled(
                json.optBoolean("miniLyricsPreview", settingsStore.isMiniLyricsPreviewEnabled())
            )
        }

        if (json.has("miniPlayerEffect")) {
            settingsStore.setMiniPlayerEffect(
                json.optString("miniPlayerEffect", settingsStore.getMiniPlayerEffect())
            )
        }

        if (json.has("miniPlayerPosition")) {
            settingsStore.setMiniPlayerPosition(
                json.optString("miniPlayerPosition", settingsStore.getMiniPlayerPosition())
            )
        }

        if (json.has("appSkin")) {
            settingsStore.setAppSkin(
                json.optString("appSkin", settingsStore.getAppSkin())
            )
        }

        if (json.has("accentColor")) {
            settingsStore.setAccentColorArgb(
                json.optInt("accentColor", settingsStore.getAccentColorArgb())
            )
        }

        if (json.has("secondaryAccentColor")) {
            settingsStore.setSecondaryAccentColorArgb(
                json.optInt("secondaryAccentColor", settingsStore.getSecondaryAccentColorArgb())
            )
        }

        if (json.has("useCoverPalette")) {
            settingsStore.updateCoverPaletteEnabled(
                json.optBoolean("useCoverPalette", settingsStore.isCoverPaletteEnabled())
            )
        }

        json.optJSONObject("lyricsAnimations")?.let { animationJson ->
            val current = settingsStore.getLyricsAnimationSettings()

            settingsStore.updateLyricsAnimationSettings(
                LyricsAnimationSettings(
                    animationsEnabled = animationJson.optBoolean(
                        "animationsEnabled",
                        current.animationsEnabled
                    ),
                    reduceMotion = animationJson.optBoolean(
                        "reduceMotion",
                        current.reduceMotion
                    ),
                    specialEffectsEnabled = animationJson.optBoolean(
                        "specialEffectsEnabled",
                        current.specialEffectsEnabled
                    ),
                    miniStyle = parseStyle(
                        animationJson.optString("miniStyle"),
                        current.miniStyle
                    ),
                    compactStyle = parseStyle(
                        animationJson.optString("compactStyle"),
                        current.compactStyle
                    ),
                    fullscreenStyle = parseStyle(
                        animationJson.optString("fullscreenStyle"),
                        current.fullscreenStyle
                    ),
                    lineOpacityEnabled = animationJson.optBoolean(
                        "lineOpacityEnabled",
                        current.lineOpacityEnabled
                    ),
                    lineBlurEnabled = animationJson.optBoolean(
                        "lineBlurEnabled",
                        current.lineBlurEnabled
                    ),
                    lineTranslationEnabled = animationJson.optBoolean(
                        "lineTranslationEnabled",
                        current.lineTranslationEnabled
                    ),
                    lineScaleEnabled = animationJson.optBoolean(
                        "lineScaleEnabled",
                        current.lineScaleEnabled
                    ),
                    wordGlowEnabled = animationJson.optBoolean(
                        "wordGlowEnabled",
                        current.wordGlowEnabled
                    )
                )
            )
        }
    }

    private suspend fun importFavorites(
        database: MusicDatabase,
        favoritesJson: JSONArray?,
        localIds: Set<Long>,
        byFullKey: Map<String, Long>,
        byNameKey: Map<String, Long>
    ): Int {
        if (favoritesJson == null) return 0

        val favorites = ArrayList<FavoriteEntity>()

        for (index in 0 until favoritesJson.length()) {
            val item = favoritesJson.optJSONObject(index) ?: continue
            val type = item.optString("type")
            var itemId = item.optString("itemId")

            if (type.isBlank() || itemId.isBlank()) continue

            if (type == "track") {
                val resolvedId = resolveTrackId(
                    oldId = itemId.toLongOrNull() ?: -1L,
                    item = item,
                    localIds = localIds,
                    byFullKey = byFullKey,
                    byNameKey = byNameKey
                )

                if (resolvedId > 0L) {
                    itemId = resolvedId.toString()
                }
            }

            favorites.add(
                FavoriteEntity(
                    type = type,
                    itemId = itemId,
                    title = item.optString("title"),
                    artist = item.optString("artist"),
                    addedAt = item.optLong("addedAt", System.currentTimeMillis())
                )
            )
        }

        if (favorites.isNotEmpty()) {
            database.favoriteDao().addFavorites(favorites)
        }

        return favorites.size
    }

    private suspend fun importStats(
        database: MusicDatabase,
        statsJson: JSONObject?,
        localIds: Set<Long>,
        byFullKey: Map<String, Long>,
        byNameKey: Map<String, Long>
    ): Int {
        if (statsJson == null) return 0

        var imported = 0

        val trackStats = database.playStatsDao()
            .getAllStats()
            .associateBy { it.trackId }
            .toMutableMap()

        statsJson.optJSONArray("tracks")?.let { array ->
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val trackId = resolveTrackId(
                    oldId = item.optLong("trackId", -1L),
                    item = item,
                    localIds = localIds,
                    byFullKey = byFullKey,
                    byNameKey = byNameKey
                )

                if (trackId <= 0L) continue

                val current = trackStats[trackId]
                val backupLastPlayed = if (item.has("lastPlayed")) {
                    item.optLong("lastPlayed")
                } else {
                    null
                }

                trackStats[trackId] = PlayStatsEntity(
                    trackId = trackId,
                    playCount = maxOf(
                        current?.playCount ?: 0,
                        item.optInt("playCount", 0).coerceAtLeast(0)
                    ),
                    lastPlayed = listOfNotNull(
                        current?.lastPlayed,
                        backupLastPlayed
                    ).maxOrNull()
                )
                imported++
            }

            if (trackStats.isNotEmpty()) {
                database.playStatsDao().upsertStats(trackStats.values.toList())
            }
        }

        val dailyStats = database.dailyPlayStatsDao()
            .getAllStats()
            .associateBy { it.trackId to it.date }
            .toMutableMap()

        statsJson.optJSONArray("daily")?.let { array ->
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val date = item.optString("date")
                if (date.isBlank()) continue

                val trackId = resolveTrackId(
                    oldId = item.optLong("trackId", -1L),
                    item = item,
                    localIds = localIds,
                    byFullKey = byFullKey,
                    byNameKey = byNameKey
                )

                if (trackId <= 0L) continue

                val key = trackId to date
                val current = dailyStats[key]

                dailyStats[key] = DailyPlayStatsEntity(
                    trackId = trackId,
                    date = date,
                    playCount = maxOf(
                        current?.playCount ?: 0,
                        item.optInt("playCount", 0).coerceAtLeast(0)
                    )
                )
                imported++
            }

            if (dailyStats.isNotEmpty()) {
                database.dailyPlayStatsDao().upsertStats(dailyStats.values.toList())
            }
        }

        statsJson.optJSONArray("events")?.let { array ->
            val timestamps = sortedSetOf<Long>()

            database.playbackEventDao()
                .getAllEvents()
                .forEach { event -> timestamps.add(event.playedAt) }

            for (index in 0 until array.length()) {
                val playedAt = array.optLong(index, -1L)
                if (playedAt > 0L) timestamps.add(playedAt)
            }

            database.playbackEventDao().deleteAll()

            if (timestamps.isNotEmpty()) {
                database.playbackEventDao().insertAll(
                    timestamps.map { playedAt ->
                        PlaybackEventEntity(playedAt = playedAt)
                    }
                )
            }
        }

        return imported
    }

    private fun resolveTrackId(
        oldId: Long,
        item: JSONObject,
        localIds: Set<Long>,
        byFullKey: Map<String, Long>,
        byNameKey: Map<String, Long>
    ): Long {
        if (oldId > 0L && oldId in localIds) return oldId

        val title = item.optString("trackTitle")
        val artist = item.optString("trackArtist")
        val album = item.optString("trackAlbum")

        if (title.isNotBlank()) {
            byFullKey[trackKey(title, artist, album)]?.let { return it }
            byNameKey[trackKey(title, artist, "")]?.let { return it }
        }

        return oldId
    }

    private fun trackKey(
        title: String,
        artist: String,
        album: String
    ): String = listOf(title, artist, album)
        .joinToString("|") { value -> value.trim().lowercase(Locale.ROOT) }

    private fun parseStyle(
        value: String,
        fallback: LyricsAnimationStyle
    ): LyricsAnimationStyle = runCatching {
        LyricsAnimationStyle.valueOf(value)
    }.getOrDefault(fallback)
}
