package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

/**
 * Result of resolving lyrics from local files, cache, or online providers.
 */
data class ResolvedLyrics(
    val rawText: String,
    val sourceLabel: String,
    val isSynced: Boolean,
)

/**
 * Provider configuration mirrored from GeetSettingsState.
 */
data class LyricsFetchOptions(
    val autoFetchOnline: Boolean = true,
    val enableZarzLrc: Boolean = true,
    val enableLrcLib: Boolean = true,
    val enableLyricsPlus: Boolean = true,
    val preferSynced: Boolean = true,
)

/**
 * Lifecycle-safe, offline-caching online lyrics repository supporting:
 * 0. Local embedded lyrics (`track.lyrics`) or matching `.lrc` sidecar file
 * 1. Persistent SharedPreferences cache keyed by track ID + normalized title/artist
 * 2. Zarz-LRC (`https://api.zarz.moe/apple-music/lyrics?id=<id>&v=1` via Apple Music web catalog JWT)
 * 3. LRCLIB (`https://lrclib.net/api/get` with `/api/search` fallback)
 * 4. LyricsPlus (`lyricsplus.prjktla.my.id` with `lyricsplus.binimum.org` fallback)
 */
class OnlineLyricsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedAppleToken: String? = null

    private val tokenLock = Any()

    /**
     * Resolves lyrics following strict priority:
     * local embedded / sidecar `.lrc` -> persistent cache -> online providers (if enabled).
     */
    suspend fun resolveLyrics(
        track: Track,
        options: LyricsFetchOptions,
    ): ResolvedLyrics? = withContext(Dispatchers.IO) {
        // Priority 0: local embedded lyrics
        track.lyrics?.trim()?.takeIf { it.isNotEmpty() }?.let { local ->
            return@withContext ResolvedLyrics(
                rawText = local,
                sourceLabel = "Embedded",
                isSynced = isLrcSynced(local),
            )
        }

        // Priority 0b: matching .lrc sidecar file next to audio file
        findSidecarLrc(track.localFilePath)?.let { sidecarText ->
            return@withContext ResolvedLyrics(
                rawText = sidecarText,
                sourceLabel = "Local LRC",
                isSynced = isLrcSynced(sidecarText),
            )
        }

        val cacheKey = cacheKeyForTrack(track.id, track.title, track.artist)
        // Priority 1: local persistent cache (always works offline)
        readFromCache(cacheKey)?.let { cached ->
            return@withContext cached
        }

        if (!options.autoFetchOnline) return@withContext null
        val title = track.title.trim()
        val artist = track.artist.trim()
        if (title.isEmpty()) return@withContext null
        val album = track.album.trim()
        val durationSec = if (track.durationMs > 0L) track.durationMs / 1000.0 else 0.0

        val providers = buildList<suspend () -> ResolvedLyrics?> {
            if (options.enableZarzLrc) add { fetchFromZarzLrc(title, artist, durationSec) }
            if (options.enableLrcLib) add { fetchFromLrcLib(title, artist, album, durationSec, options.preferSynced) }
            if (options.enableLyricsPlus) add { fetchFromLyricsPlus(title, artist, durationSec) }
        }

        var bestUnsyncedFallback: ResolvedLyrics? = null
        for (provider in providers) {
            currentCoroutineContext().ensureActive()
            val candidate = runCatching { provider() }.getOrNull()
            if (candidate != null && candidate.rawText.isNotBlank()) {
                if (!options.preferSynced || candidate.isSynced) {
                    writeToCache(cacheKey, candidate)
                    return@withContext candidate
                }
                if (bestUnsyncedFallback == null) {
                    bestUnsyncedFallback = candidate
                }
            }
        }

        bestUnsyncedFallback?.let {
            writeToCache(cacheKey, it)
            return@withContext it
        }
        null
    }

    fun clearCache() {
        prefs.edit().clear().apply()
        synchronized(tokenLock) {
            cachedAppleToken = null
        }
    }

    fun cachedEntryCount(): Int {
        return prefs.all.keys.count { it.startsWith(CACHE_PREFIX) }
    }

    private fun readFromCache(cacheKey: String): ResolvedLyrics? {
        val rawJson = prefs.getString(CACHE_PREFIX + cacheKey, null) ?: return null
        return runCatching {
            val obj = JSONObject(rawJson)
            val text = obj.optString("text").trim()
            if (text.isEmpty()) return@runCatching null
            ResolvedLyrics(
                rawText = text,
                sourceLabel = obj.optString("source", "Cached"),
                isSynced = obj.optBoolean("synced", isLrcSynced(text)),
            )
        }.getOrNull()
    }

    private fun writeToCache(cacheKey: String, resolved: ResolvedLyrics) {
        val payload = JSONObject()
            .put("text", resolved.rawText)
            .put("source", resolved.sourceLabel)
            .put("synced", resolved.isSynced)
            .put("savedAt", System.currentTimeMillis())
        prefs.edit().putString(CACHE_PREFIX + cacheKey, payload.toString()).apply()
    }

    // -------------------------------------------------------------------------
    // Priority 2: Zarz-LRC (Apple Music web catalog JWT -> api.zarz.moe)
    // -------------------------------------------------------------------------

    private suspend fun fetchFromZarzLrc(
        title: String,
        artist: String,
        durationSec: Double,
    ): ResolvedLyrics? {
        val query = "$title $artist".trim()
        if (query.isEmpty()) return null
        val token = getAppleWebToken() ?: return null
        var searchResult = searchAppleSongId(token, query, title, artist, durationSec)
        if (searchResult.unauthorized) {
            synchronized(tokenLock) {
                if (cachedAppleToken == token) {
                    cachedAppleToken = null
                }
            }
            val refreshed = getAppleWebToken() ?: return null
            searchResult = searchAppleSongId(refreshed, query, title, artist, durationSec)
        }
        val songId = searchResult.songId?.takeIf { it.isNotBlank() } ?: return null
        currentCoroutineContext().ensureActive()

        val encodedId = urlEncode(songId)
        val url = "https://api.zarz.moe/apple-music/lyrics?id=$encodedId&v=1"
        val response = httpGet(
            url = url,
            headers = mapOf(
                "Accept" to "application/json",
                "User-Agent" to BROWSER_UA,
            ),
        ) ?: return null
        if (response.code != 200) return null
        val parsed = parseZarzLrcPayload(response.body) ?: return null
        return ResolvedLyrics(
            rawText = parsed,
            sourceLabel = "Zarz-LRC",
            isSynced = isLrcSynced(parsed),
        )
    }

    private fun getAppleWebToken(): String? {
        cachedAppleToken?.takeIf { it.isNotBlank() }?.let { return it }
        synchronized(tokenLock) {
            cachedAppleToken?.takeIf { it.isNotBlank() }?.let { return it }
            val page = httpGet(
                url = "https://beta.music.apple.com",
                headers = mapOf("User-Agent" to BROWSER_UA),
            ) ?: return null
            if (page.code != 200) return null
            val indexPath = extractAppleIndexPath(page.body) ?: return null
            val script = httpGet(
                url = "https://beta.music.apple.com$indexPath",
                headers = mapOf("User-Agent" to BROWSER_UA),
            ) ?: return null
            if (script.code != 200) return null
            val token = extractAppleTokenFromJs(script.body) ?: return null
            cachedAppleToken = token
            return token
        }
    }

    private data class AppleSearchOutcome(
        val songId: String? = null,
        val unauthorized: Boolean = false,
    )

    private fun searchAppleSongId(
        token: String,
        query: String,
        title: String,
        artist: String,
        durationSec: Double,
    ): AppleSearchOutcome {
        val params = buildString {
            append("term=").append(urlEncode(query))
            append("&types=songs&limit=25&l=en-US&platform=web")
            append("&format%5Bresources%5D=map&include%5Bsongs%5D=artists&extend=artistUrl")
        }
        val response = httpGet(
            url = "https://amp-api.music.apple.com/v1/catalog/us/search?$params",
            headers = mapOf(
                "Authorization" to "Bearer $token",
                "Origin" to "https://music.apple.com",
                "Referer" to "https://music.apple.com/",
                "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:95.0) Gecko/20100101 Firefox/95.0",
                "Accept" to "application/json",
                "Accept-Language" to "en-US,en;q=0.5",
                "x-apple-renewal" to "true",
            ),
        ) ?: return AppleSearchOutcome()
        if (response.code == 401) {
            return AppleSearchOutcome(unauthorized = true)
        }
        if (response.code != 200) return AppleSearchOutcome()
        val id = selectBestAppleSongId(response.body, title, artist, durationSec)
        return AppleSearchOutcome(songId = id)
    }

    // -------------------------------------------------------------------------
    // Priority 3: LRCLIB (/api/get with /api/search fallback)
    // -------------------------------------------------------------------------

    private suspend fun fetchFromLrcLib(
        title: String,
        artist: String,
        album: String,
        durationSec: Double,
        preferSynced: Boolean,
    ): ResolvedLyrics? {
        val params = buildString {
            append("track_name=").append(urlEncode(title))
            append("&artist_name=").append(urlEncode(artist))
            if (album.isNotEmpty()) append("&album_name=").append(urlEncode(album))
            if (durationSec > 1.0) append("&duration=").append(durationSec.toInt())
        }
        val exactResp = httpGet(
            url = "https://lrclib.net/api/get?$params",
            headers = mapOf("User-Agent" to GEET_USER_AGENT, "Accept" to "application/json"),
        )
        if (exactResp != null && exactResp.code == 200) {
            parseLrcLibResponse(exactResp.body, preferSynced)?.let { return it }
        }

        currentCoroutineContext().ensureActive()
        val searchQuery = urlEncode("$title $artist".trim())
        val searchResp = httpGet(
            url = "https://lrclib.net/api/search?q=$searchQuery",
            headers = mapOf("User-Agent" to GEET_USER_AGENT, "Accept" to "application/json"),
        ) ?: return null
        if (searchResp.code != 200) return null
        return parseLrcLibSearch(searchResp.body, title, artist, durationSec, preferSynced)
    }

    // -------------------------------------------------------------------------
    // Priority 4: LyricsPlus (KPOE endpoints)
    // -------------------------------------------------------------------------

    private suspend fun fetchFromLyricsPlus(
        title: String,
        artist: String,
        durationSec: Double,
    ): ResolvedLyrics? {
        val endpoints = listOf(
            "https://lyricsplus.prjktla.my.id/v2/lyrics/get",
            "https://lyricsplus.binimum.org/v2/lyrics/get",
        )
        val params = buildString {
            append("title=").append(urlEncode(title))
            append("&artist=").append(urlEncode(artist))
            if (durationSec > 1.0) {
                append("&duration=").append(String.format(Locale.US, "%.3f", durationSec))
            }
        }
        for (endpoint in endpoints) {
            currentCoroutineContext().ensureActive()
            val resp = httpGet(
                url = "$endpoint?$params",
                headers = mapOf("User-Agent" to GEET_USER_AGENT, "Accept" to "application/json"),
            ) ?: continue
            if (resp.code != 200) continue
            parseLyricsPlusResponse(resp.body)?.let { return it }
        }
        return null
    }

    private data class HttpResponse(val code: Int, val body: String)

    private fun httpGet(url: String, headers: Map<String, String>): HttpResponse? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                for ((k, v) in headers) setRequestProperty(k, v)
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResponse(code, body)
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        private const val PREFS_NAME = "geet_online_lyrics_cache"
        private const val CACHE_PREFIX = "track_"
        private const val TIMEOUT_MS = 10_000
        private const val BROWSER_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        private const val GEET_USER_AGENT = "GEET-Android/2.9.1 (https://github.com/AstroDev3D/Geet)"

        private val APPLE_INDEX_REGEX = Regex("""/assets/index~[^"' <]+\.js""")
        private val APPLE_TOKEN_REGEX = Regex("""eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+""")
        private val LRC_TIMESTAMP_REGEX = Regex("""\[\d{2,}:\d{2}\.\d{2,3}]""")

        internal fun urlEncode(value: String): String =
            URLEncoder.encode(value, Charsets.UTF_8.name())

        fun cacheKeyForTrack(trackId: Int, title: String, artist: String): String {
            val normTitle = normalizeText(title)
            val normArtist = normalizeText(artist)
            return "${trackId}_${normTitle}_${normArtist}".take(160)
        }

        fun isLrcSynced(text: String): Boolean = LRC_TIMESTAMP_REGEX.containsMatchIn(text)

        fun formatTimestampMs(timeMs: Long): String {
            val clamped = timeMs.coerceAtLeast(0L)
            val totalSeconds = clamped / 1000L
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            val centis = (clamped % 1000L) / 10L
            return String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, centis)
        }

        private fun formatInlineTimestampMs(timeMs: Long): String {
            val clamped = timeMs.coerceAtLeast(0L)
            val totalSeconds = clamped / 1000L
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            val centis = (clamped % 1000L) / 10L
            return String.format(Locale.US, "<%02d:%02d.%02d>", minutes, seconds, centis)
        }

        internal fun extractAppleIndexPath(html: String): String? =
            APPLE_INDEX_REGEX.find(html)?.value

        internal fun extractAppleTokenFromJs(javascript: String): String? =
            APPLE_TOKEN_REGEX.find(javascript)?.value

        fun findSidecarLrc(localFilePath: String): String? {
            if (localFilePath.isBlank()) return null
            return runCatching {
                val audioFile = File(localFilePath)
                val parent = audioFile.parentFile ?: return null
                val lrcFile = File(parent, "${audioFile.nameWithoutExtension}.lrc")
                if (lrcFile.exists() && lrcFile.isFile && lrcFile.length() in 1L..512_000L) {
                    lrcFile.readText(Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
                } else {
                    null
                }
            }.getOrNull()
        }

        /**
         * Selects the best matching Apple Music catalog song ID based on title, artist, and duration.
         */
        fun selectBestAppleSongId(
            searchJson: String,
            targetTitle: String,
            targetArtist: String,
            targetDurationSec: Double,
        ): String? = runCatching {
            val root = JSONObject(searchJson)
            val data = root.optJSONObject("results")
                ?.optJSONObject("songs")
                ?.optJSONArray("data")
                ?: return null
            val resources = root.optJSONObject("resources")
                ?.optJSONObject("songs")
                ?: return null

            var bestId: String? = null
            var bestScore = Int.MIN_VALUE
            for (i in 0 until data.length()) {
                val id = data.optJSONObject(i)?.optString("id")?.trim().orEmpty()
                if (id.isEmpty()) continue
                val attrs = resources.optJSONObject(id)?.optJSONObject("attributes") ?: continue
                val name = attrs.optString("name")
                val artistName = attrs.optString("artistName")
                val durSec = attrs.optDouble("durationInMillis", 0.0) / 1000.0
                val score = scoreMatch(name, artistName, durSec, targetTitle, targetArtist, targetDurationSec)
                if (score > bestScore) {
                    bestScore = score
                    bestId = id
                }
            }
            if (bestScore >= 20) bestId else null
        }.getOrNull()

        /**
         * Pure parser for Zarz-LRC / ApplePayload JSON (`kind` or `type` = `syllable | line | unsynced`).
         * Emits standard `[mm:ss.xx]` LRC lines (with optional `<mm:ss.xx>` word timestamps for `syllable`)
         * or plain text for `unsynced`.
         */
        fun parseZarzLrcPayload(rawJson: String): String? = runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("<")) return null
            val root = JSONObject(trimmed)
            val kind = (root.optString("type").ifBlank { root.optString("kind") })
                .trim()
                .lowercase(Locale.US)
            val plain = root.optString("plain").trim()
            if (kind == "unsynced" && plain.isNotEmpty()) {
                return@runCatching plain
            }
            if (kind != "syllable" && kind != "line" && kind != "unsynced") {
                return@runCatching null
            }
            val content = root.optJSONArray("content") ?: return@runCatching if (plain.isNotEmpty()) plain else null
            val timed = kind != "unsynced"
            val wordTimed = kind == "syllable"
            val out = StringBuilder()

            for (i in 0 until content.length()) {
                val lineObj = content.optJSONObject(i) ?: continue
                val textArr = lineObj.optJSONArray("text") ?: continue
                var hasVisibleText = false
                for (j in 0 until textArr.length()) {
                    val partText = textArr.optJSONObject(j)?.optString("text").orEmpty()
                    if (partText.isNotBlank()) {
                        hasVisibleText = true
                        break
                    }
                }
                if (!hasVisibleText) continue

                if (out.isNotEmpty()) out.append('\n')
                if (timed) {
                    val ts = lineObj.optLong("timestamp", 0L)
                    out.append(formatTimestampMs(ts))
                }
                for (j in 0 until textArr.length()) {
                    val detail = textArr.optJSONObject(j) ?: continue
                    val partText = detail.optString("text")
                    val part = detail.optBoolean("part", false)
                    val wStart = if (detail.has("timestamp") && !detail.isNull("timestamp")) {
                        detail.optLong("timestamp", -1L).takeIf { it >= 0L }
                    } else null
                    if (wordTimed && wStart != null) {
                        out.append(formatInlineTimestampMs(wStart))
                    }
                    out.append(partText)
                    if (!part && j < textArr.length() - 1 && !partText.endsWith(" ")) {
                        val nextText = textArr.optJSONObject(j + 1)?.optString("text").orEmpty()
                        if (nextText.isNotEmpty() && !nextText.startsWith(" ")) {
                            out.append(' ')
                        }
                    }
                }
            }
            out.toString().trim().takeIf { it.isNotEmpty() }
        }.getOrNull()

        /**
         * Pure parser for LRCLIB single-track `/api/get` response.
         */
        fun parseLrcLibResponse(
            rawJson: String,
            preferSynced: Boolean = true,
        ): ResolvedLyrics? = runCatching {
            val obj = JSONObject(rawJson)
            if (obj.optBoolean("instrumental", false)) return null
            val synced = obj.optString("syncedLyrics").trim().takeIf { it.isNotEmpty() && it != "null" }
            val plain = obj.optString("plainLyrics").trim().takeIf { it.isNotEmpty() && it != "null" }
            val chosen = if (preferSynced) (synced ?: plain) else (plain ?: synced)
            chosen?.let {
                ResolvedLyrics(
                    rawText = it,
                    sourceLabel = "LRCLIB",
                    isSynced = it == synced && isLrcSynced(it),
                )
            }
        }.getOrNull()

        /**
         * Pure parser for LRCLIB `/api/search` JSON array response.
         */
        fun parseLrcLibSearch(
            rawJson: String,
            targetTitle: String,
            targetArtist: String,
            targetDurationSec: Double,
            preferSynced: Boolean = true,
        ): ResolvedLyrics? = runCatching {
            val arr = JSONArray(rawJson)
            var best: ResolvedLyrics? = null
            var bestScore = Int.MIN_VALUE
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("instrumental", false)) continue
                val synced = obj.optString("syncedLyrics").trim().takeIf { it.isNotEmpty() && it != "null" }
                val plain = obj.optString("plainLyrics").trim().takeIf { it.isNotEmpty() && it != "null" }
                val chosen = if (preferSynced) (synced ?: plain) else (plain ?: synced)
                if (chosen.isNullOrEmpty()) continue

                val hasSynced = chosen == synced && isLrcSynced(chosen)
                val baseScore = scoreMatch(
                    candidateTitle = obj.optString("trackName").ifBlank { obj.optString("name") },
                    candidateArtist = obj.optString("artistName"),
                    candidateDurationSec = obj.optDouble("duration", 0.0),
                    targetTitle = targetTitle,
                    targetArtist = targetArtist,
                    targetDurationSec = targetDurationSec,
                )
                val totalScore = baseScore + if (preferSynced && hasSynced) 25 else 0
                if (totalScore > bestScore && baseScore >= 20) {
                    bestScore = totalScore
                    best = ResolvedLyrics(
                        rawText = chosen,
                        sourceLabel = "LRCLIB",
                        isSynced = hasSynced,
                    )
                }
            }
            best
        }.getOrNull()

        /**
         * Pure parser for LyricsPlus (KPOE v2) JSON response.
         */
        fun parseLyricsPlusResponse(rawJson: String): ResolvedLyrics? = runCatching {
            val root = JSONObject(rawJson)
            val lines = root.optJSONArray("lyrics") ?: return null
            if (lines.length() == 0) return null
            val type = root.optString("type").lowercase(Locale.US)
            val out = StringBuilder()
            for (i in 0 until lines.length()) {
                val lineObj = lines.optJSONObject(i) ?: continue
                val timeMs = lineObj.optDouble("time", -1.0).toLong()
                val text = lineObj.optString("text").trim()
                val syllabus = lineObj.optJSONArray("syllabus")
                if (text.isEmpty() && (syllabus == null || syllabus.length() == 0)) continue
                if (out.isNotEmpty()) out.append('\n')
                if (timeMs >= 0L) {
                    out.append(formatTimestampMs(timeMs))
                }
                if (type == "word" && syllabus != null && syllabus.length() > 0) {
                    for (j in 0 until syllabus.length()) {
                        val s = syllabus.optJSONObject(j) ?: continue
                        val sTime = s.optDouble("time", -1.0).toLong()
                        val sText = s.optString("text")
                        if (sTime >= 0L) out.append(formatInlineTimestampMs(sTime))
                        out.append(sText)
                    }
                } else {
                    out.append(text)
                }
            }
            val result = out.toString().trim()
            if (result.isEmpty()) null else ResolvedLyrics(result, "LyricsPlus", isLrcSynced(result))
        }.getOrNull()

        private fun normalizeText(raw: String): String =
            raw.lowercase(Locale.US)
                .replace(Regex("""\([^)]*\)|\[[^]]*]"""), " ")
                .replace(Regex("""[^a-z0-9\s]"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()

        private fun scoreMatch(
            candidateTitle: String,
            candidateArtist: String,
            candidateDurationSec: Double,
            targetTitle: String,
            targetArtist: String,
            targetDurationSec: Double,
        ): Int {
            val cTitle = normalizeText(candidateTitle)
            val tTitle = normalizeText(targetTitle)
            val cArtist = normalizeText(candidateArtist)
            val tArtist = normalizeText(targetArtist)
            if (cTitle.isEmpty() || tTitle.isEmpty()) return -100

            var score = 0
            score += when {
                cTitle == tTitle -> 60
                cTitle.contains(tTitle) || tTitle.contains(cTitle) -> 35
                else -> -25
            }
            if (tArtist.isNotEmpty() && cArtist.isNotEmpty()) {
                score += when {
                    cArtist == tArtist -> 40
                    cArtist.contains(tArtist) || tArtist.contains(cArtist) -> 24
                    else -> -15
                }
            }
            if (targetDurationSec > 1.0 && candidateDurationSec > 1.0) {
                val diff = abs(targetDurationSec - candidateDurationSec)
                score += when {
                    diff <= 2.0 -> 30
                    diff <= 5.0 -> 18
                    diff <= 10.0 -> 5
                    diff <= 20.0 -> -15
                    else -> -40
                }
            }
            return score
        }
    }
}
