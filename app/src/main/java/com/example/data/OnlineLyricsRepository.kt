package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.resume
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
 * 1. Bounded file cache under `cacheDir/lyrics` (evicts oldest beyond [MAX_CACHE_ENTRIES])
 * 2. Zarz-LRC (`https://api.zarz.moe/apple-music/lyrics?id=<id>&v=1` via Apple Music web catalog JWT)
 * 3. LRCLIB (`https://lrclib.net/api/get` with `/api/search` fallback)
 * 4. LyricsPlus (`lyricsplus.prjktla.my.id` with `lyricsplus.binimum.org` fallback)
 */
class OnlineLyricsRepository(context: Context) {

    private val appContext = context.applicationContext ?: context
    private val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME)
    private val legacyPrefs: SharedPreferences =
        appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedAppleToken: String? = null

    private val tokenMutex = Mutex()
    private val cacheLock = Any()

    /**
     * Resolves lyrics following strict priority:
     * local embedded / sidecar `.lrc` -> bounded disk cache -> online providers (if enabled).
     */
    suspend fun resolveLyrics(
        track: Track,
        options: LyricsFetchOptions,
    ): ResolvedLyrics? = withContext(Dispatchers.IO) {
        // Priority 0: local embedded lyrics
        track.lyrics?.trim()?.removePrefix("\uFEFF")?.trim()?.takeIf { it.isNotEmpty() }?.let { local ->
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
            val candidate = try {
                provider()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                null
            }
            if (candidate != null && candidate.rawText.isNotBlank()) {
                currentCoroutineContext().ensureActive()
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
            currentCoroutineContext().ensureActive()
            writeToCache(cacheKey, it)
            return@withContext it
        }
        null
    }

    fun clearCache() {
        synchronized(cacheLock) {
            runCatching { cacheDir.deleteRecursively() }
        }
        runCatching { legacyPrefs.edit().clear().apply() }
        cachedAppleToken = null
    }

    fun cachedEntryCount(): Int = synchronized(cacheLock) {
        cacheDir.listFiles()?.count { it.isFile && it.name.endsWith(".json") } ?: 0
    }

    private fun cacheFileForKey(cacheKey: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(cacheKey.toByteArray(Charsets.UTF_8))
        val name = digest.take(16).joinToString("") { "%02x".format(Locale.ROOT, it) }
        return File(cacheDir, "$name.json")
    }

    private fun readFromCache(cacheKey: String): ResolvedLyrics? = synchronized(cacheLock) {
        val file = cacheFileForKey(cacheKey)
        if (!file.isFile || file.length() !in 1L..MAX_RESPONSE_BYTES.toLong()) return null
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val text = obj.optString("text").removePrefix("\uFEFF").trim()
            if (text.isEmpty()) return@runCatching null
            file.setLastModified(System.currentTimeMillis())
            ResolvedLyrics(
                rawText = text,
                sourceLabel = obj.optString("source", "Cached"),
                isSynced = obj.optBoolean("synced", isLrcSynced(text)),
            )
        }.getOrNull()
    }

    private fun writeToCache(cacheKey: String, resolved: ResolvedLyrics) = synchronized(cacheLock) {
        runCatching {
            if (!cacheDir.exists() && !cacheDir.mkdirs()) return@runCatching
            val file = cacheFileForKey(cacheKey)
            val tmp = File(cacheDir, "${file.name}.tmp")
            val payload = JSONObject()
                .put("text", resolved.rawText)
                .put("source", resolved.sourceLabel)
                .put("synced", resolved.isSynced)
                .put("savedAt", System.currentTimeMillis())
            tmp.writeText(payload.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
            val files = cacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".json") }.orEmpty()
            if (files.size > MAX_CACHE_ENTRIES) {
                files.sortedBy { it.lastModified() }
                    .take(files.size - MAX_CACHE_ENTRIES)
                    .forEach { it.delete() }
            }
        }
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
            tokenMutex.withLock {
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

    private suspend fun getAppleWebToken(): String? {
        cachedAppleToken?.takeIf { it.isNotBlank() }?.let { return it }
        return tokenMutex.withLock {
            cachedAppleToken?.takeIf { it.isNotBlank() }?.let { return@withLock it }
            val page = httpGet(
                url = "https://beta.music.apple.com",
                headers = mapOf("User-Agent" to BROWSER_UA),
            ) ?: return@withLock null
            if (page.code != 200) return@withLock null
            val indexPath = extractAppleIndexPath(page.body) ?: return@withLock null
            currentCoroutineContext().ensureActive()
            val script = httpGet(
                url = "https://beta.music.apple.com$indexPath",
                headers = mapOf("User-Agent" to BROWSER_UA),
            ) ?: return@withLock null
            if (script.code != 200) return@withLock null
            val token = extractAppleTokenFromJs(script.body) ?: return@withLock null
            cachedAppleToken = token
            token
        }
    }

    private data class AppleSearchOutcome(
        val songId: String? = null,
        val unauthorized: Boolean = false,
    )

    private suspend fun searchAppleSongId(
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

    private suspend fun httpGet(url: String, headers: Map<String, String>): HttpResponse? =
        suspendCancellableCoroutine { cont ->
            var conn: HttpURLConnection? = null
            cont.invokeOnCancellation {
                runCatching { conn?.disconnect() }
            }
            val result = try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    instanceFollowRedirects = true
                    for ((k, v) in headers) setRequestProperty(k, v)
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.use { readBoundedUtf8(it, MAX_RESPONSE_BYTES) }.orEmpty()
                HttpResponse(code, body)
            } catch (_: Exception) {
                null
            } finally {
                runCatching { conn?.disconnect() }
            }
            if (cont.isActive) cont.resume(result)
        }

    private fun readBoundedUtf8(input: java.io.InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read < 0) break
            val allowed = minOf(read, maxBytes - total)
            if (allowed > 0) {
                out.write(buf, 0, allowed)
                total += allowed
            }
            if (total >= maxBytes) break
        }
        return out.toString(Charsets.UTF_8.name())
    }

    companion object {
        private const val CACHE_DIR_NAME = "lyrics"
        private const val LEGACY_PREFS_NAME = "geet_online_lyrics_cache"
        private const val MAX_CACHE_ENTRIES = 200
        private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
        private const val TIMEOUT_MS = 10_000
        private const val BROWSER_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        private val GEET_USER_AGENT: String
            get() = "GEET-Android/${BuildConfig.VERSION_NAME} (https://github.com/AstroDev3D/Geet)"

        private val APPLE_INDEX_REGEX = Regex("""/assets/index~[^"' <]+\.js""")
        private val APPLE_TOKEN_REGEX = Regex("""eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+""")
        private val LRC_TIMESTAMP_REGEX = Regex("""\[\d+:\d{2}\.\d{2,3}]""")
        private val PAREN_BLOCK_REGEX = Regex("""\([^)]*\)|\[[^]]*]""")
        private val NON_ALNUM_UNICODE_REGEX = Regex("""[^\p{L}\p{M}\p{N}\s]""")
        private val WHITESPACE_REGEX = Regex("""\s+""")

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
                if (!lrcFile.exists() || !lrcFile.isFile || lrcFile.length() !in 1L..512_000L) {
                    return null
                }
                val bytes = lrcFile.readBytes()
                val text = when {
                    bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                        String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
                    bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                        String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
                    bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                        String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
                    else -> String(bytes, Charsets.UTF_8)
                }
                text.removePrefix("\uFEFF").trim().takeIf { it.isNotEmpty() }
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
         */
        fun parseZarzLrcPayload(rawJson: String): String? = runCatching {
            val trimmed = rawJson.removePrefix("\uFEFF").trim()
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
                    val ts = if (lineObj.has("timestamp") && !lineObj.isNull("timestamp")) {
                        lineObj.optLong("timestamp", -1L).takeIf { it >= 0L }
                    } else null
                    if (ts != null) {
                        out.append(formatTimestampMs(ts))
                    }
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
            val obj = JSONObject(rawJson.removePrefix("\uFEFF"))
            if (obj.optBoolean("instrumental", false)) return null
            val synced = obj.optString("syncedLyrics").removePrefix("\uFEFF").trim().takeIf { it.isNotEmpty() && it != "null" }
            val plain = obj.optString("plainLyrics").removePrefix("\uFEFF").trim().takeIf { it.isNotEmpty() && it != "null" }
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
            val arr = JSONArray(rawJson.removePrefix("\uFEFF"))
            var best: ResolvedLyrics? = null
            var bestScore = Int.MIN_VALUE
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("instrumental", false)) continue
                val synced = obj.optString("syncedLyrics").removePrefix("\uFEFF").trim().takeIf { it.isNotEmpty() && it != "null" }
                val plain = obj.optString("plainLyrics").removePrefix("\uFEFF").trim().takeIf { it.isNotEmpty() && it != "null" }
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
            val root = JSONObject(rawJson.removePrefix("\uFEFF"))
            val lines = root.optJSONArray("lyrics") ?: return null
            if (lines.length() == 0) return null
            val type = root.optString("type").lowercase(Locale.US)
            val out = StringBuilder()
            for (i in 0 until lines.length()) {
                val lineObj = lines.optJSONObject(i) ?: continue
                val rawTime = lineObj.optDouble("time", -1.0)
                val timeMs = if (rawTime.isFinite() && rawTime >= 0.0) rawTime.toLong() else -1L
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
                        val rawWordTime = s.optDouble("time", -1.0)
                        val sTime = if (rawWordTime.isFinite() && rawWordTime >= 0.0) rawWordTime.toLong() else -1L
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

        internal fun normalizeText(raw: String): String {
            val lowered = raw.lowercase(Locale.ROOT)
            val stripped = lowered
                .replace(PAREN_BLOCK_REGEX, " ")
                .replace(NON_ALNUM_UNICODE_REGEX, " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
            if (stripped.isNotEmpty()) return stripped
            return lowered
                .replace(NON_ALNUM_UNICODE_REGEX, " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        }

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
            if (targetDurationSec.isFinite() && candidateDurationSec.isFinite() &&
                targetDurationSec > 1.0 && candidateDurationSec > 1.0
            ) {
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
