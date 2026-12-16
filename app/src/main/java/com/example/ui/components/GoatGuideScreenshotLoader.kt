package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.localization.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

data class GuideScreenshotAsset(
    val bitmap: Bitmap,
    val fromGithub: Boolean = false,
    val skipAutoArrows: Boolean = false,
    val measuredAnchors: Map<String, Pair<Float, Float>> = emptyMap(),
)

/**
 * Loads custom PDF Guide screenshots uploaded through GitHub into the repository's
 * `guide-screenshots/` directory (`medrockonlineworks-cyber/GOAT`).
 *
 * Resolution priority per [GuideScreenShotKey] and [AppLanguage]:
 * 1. Live HTTPS sync from GitHub (`api.github.com/repos/.../contents/guide-screenshots` with
 *    language-specific `<key>_<lang>` priority, case-insensitive + alias matching, and
 *    `raw.githubusercontent.com` fallback), cached on disk for instant offline reuse.
 * 2. Local disk cache (`cacheDir/guide_screenshots/...`) when offline.
 * 3. Bundled APK assets (`assets/guide-screenshots/...`, automatically packaged by GitHub Actions).
 * 4. Returns null for any slot not present in GitHub/assets so [GoatGuidePdfGenerator] seamlessly
 *    falls back to the live APK Jetpack Compose screenshot captured by [GoatGuideApkScreenCapturer].
 */
object GoatGuideScreenshotLoader {
    private const val REPO_SLUG = "medrockonlineworks-cyber/GOAT"
    private const val GITHUB_CONTENTS_API_URL =
        "https://api.github.com/repos/$REPO_SLUG/contents/guide-screenshots"
    private const val MAX_IMAGE_BYTES = 6 * 1024 * 1024 // 6 MB safety cap for phone screenshots
    private const val MAX_DECODED_PX = 1400
    private const val INDEX_TTL_MS = 3 * 60 * 1000L

    private val EXTENSIONS = listOf("png", "jpg", "jpeg", "webp")
    private val CASE_EXTENSIONS = listOf("png", "jpg", "jpeg", "webp", "PNG", "JPG", "JPEG", "WEBP")
    private val BRANCHES = listOf("main", "master")
    private val ALL_LANG_CODES = AppLanguage.entries.map { it.code.lowercase(Locale.US) }.toSet()

    private val KEY_PRIMARY_NAMES: Map<GuideScreenShotKey, String> = mapOf(
        GuideScreenShotKey.AUTH to "register",
        GuideScreenShotKey.TAP_ARENA to "tap",
        GuideScreenShotKey.GAMES to "games",
        GuideScreenShotKey.DAILY_TASKS to "daily_tasks",
        GuideScreenShotKey.VIP_LEVELS to "vip_levels",
        GuideScreenShotKey.GIFT_SHARE to "gift_share",
        GuideScreenShotKey.GIFT_REDEEM to "gift_redeem",
        GuideScreenShotKey.WALLET_EXCHANGE to "exchange",
        GuideScreenShotKey.WALLET_TRANSFER to "transfer",
        GuideScreenShotKey.WALLET_RECHARGE to "recharge",
        GuideScreenShotKey.WALLET_WITHDRAW to "withdraw",
    )

    private val KEY_ALIASES: Map<GuideScreenShotKey, Set<String>> = mapOf(
        GuideScreenShotKey.AUTH to setOf(
            "register", "auth", "registration", "signup", "login", "createaccount", "account",
        ),
        GuideScreenShotKey.TAP_ARENA to setOf(
            "tap", "taparena", "taptap", "taptaparena", "tapscreen", "boost", "tapboost",
        ),
        GuideScreenShotKey.GAMES to setOf(
            "games", "game", "wheel", "fortunewheel", "spin", "spinwheel", "betwheel",
        ),
        GuideScreenShotKey.DAILY_TASKS to setOf(
            "dailytasks", "dailytask", "tasks", "task", "checkin", "dailycheckin", "missions", "dailymissions",
        ),
        GuideScreenShotKey.VIP_LEVELS to setOf(
            "viplevels", "viplevel", "vip", "levels", "level", "purchaselevel", "purchaselevels",
            "buylevel", "buylevels", "buyvip", "upgrade", "vipupgrade",
        ),
        GuideScreenShotKey.GIFT_SHARE to setOf(
            "giftshare", "shareapk", "share", "invite", "invitation", "inviter", "sharecode", "shareapkcode",
        ),
        GuideScreenShotKey.GIFT_REDEEM to setOf(
            "giftredeem", "gift", "redeemgift", "redeem", "sendreceivegift", "giftcode", "giftbonus",
        ),
        GuideScreenShotKey.WALLET_EXCHANGE to setOf(
            "exchange", "walletexchange", "swap", "convert", "coinexchange",
        ),
        GuideScreenShotKey.WALLET_TRANSFER to setOf(
            "transfer", "wallettransfer", "viptransfer", "sendreceive", "moneytransfer",
        ),
        GuideScreenShotKey.WALLET_RECHARGE to setOf(
            "recharge", "walletrecharge", "cberecharge", "deposit", "topup", "cbe",
        ),
        GuideScreenShotKey.WALLET_WITHDRAW to setOf(
            "withdraw", "walletwithdraw", "withdrawal", "cashout", "payout",
        ),
    )

    internal data class RemoteFileEntry(
        val name: String,
        val downloadUrl: String,
        val sha: String,
    )

    private val indexMutex = Mutex()

    @Volatile
    private var cachedRemoteEntries: List<RemoteFileEntry> = emptyList()

    @Volatile
    private var cachedRemoteTimeMs: Long = 0L

    @Volatile
    private var cachedAssetFiles: List<String>? = null

    fun primaryFileId(key: GuideScreenShotKey): String =
        KEY_PRIMARY_NAMES[key] ?: key.name.lowercase(Locale.US)

    fun buildRemoteScreenshotUrl(
        key: GuideScreenShotKey,
        branch: String = "main",
        extension: String = "png",
        languageCode: String? = null,
    ): String {
        val base = primaryFileId(key)
        val suffix = if (!languageCode.isNullOrBlank()) "_${languageCode.lowercase(Locale.US)}" else ""
        return "https://raw.githubusercontent.com/$REPO_SLUG/$branch/guide-screenshots/$base$suffix.$extension"
    }

    internal fun isSafeScreenshotDownloadUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        if (scheme != "https") return false
        return host == "raw.githubusercontent.com" ||
            host == "github.com" ||
            host == "objects.githubusercontent.com"
    }

    internal fun isPreAnnotatedFileName(fileName: String): Boolean {
        val dotIndex = fileName.lastIndexOf('.')
        val stem = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
        val tokens = stem.lowercase(Locale.US)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }
        return tokens.any { it == "annotated" || it == "arrows" || it == "witharrows" || it == "final" }
    }

    /**
     * Checks whether [fileName] matches [key] for [language] (either a language-specific match
     * like `recharge_am.png` or a language-neutral match like `recharge.png`).
     * Returns match score: `2` for exact language-specific match, `1` for language-neutral match,
     * `0` for no match (including when the file explicitly targets a different language).
     */
    internal fun matchScoreForFileName(
        fileName: String,
        key: GuideScreenShotKey,
        language: AppLanguage,
    ): Int {
        val dotIndex = fileName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex >= fileName.length - 1) return 0
        val ext = fileName.substring(dotIndex + 1).lowercase(Locale.US)
        if (ext !in EXTENSIONS) return 0

        val rawStem = fileName.substring(0, dotIndex).trim().lowercase(Locale.US)
        val rawTokens = rawStem.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.toMutableList()
        if (rawTokens.isEmpty()) return 0

        // Strip leading numeric ordering prefix like "01_register.png" or "10-recharge.png"
        if (rawTokens.size > 1 && rawTokens.first().all { it.isDigit() }) {
            rawTokens.removeAt(0)
        }

        // Strip optional trailing annotation/screenshot descriptors
        while (rawTokens.size > 1 && rawTokens.last() in setOf("annotated", "arrows", "witharrows", "final", "screenshot", "screen", "img")) {
            rawTokens.removeAt(rawTokens.lastIndex)
        }

        // Check for optional language suffix (e.g., _am, _en, _om, _ti, _so, _ar, _fr, _sw)
        var detectedLang: String? = null
        if (rawTokens.size > 1 && rawTokens.last() in ALL_LANG_CODES) {
            detectedLang = rawTokens.removeAt(rawTokens.lastIndex)
        }
        // Also strip annotation words that appeared right before language suffix (e.g., recharge_annotated_am)
        while (rawTokens.size > 1 && rawTokens.last() in setOf("annotated", "arrows", "witharrows", "final", "screenshot", "screen", "img")) {
            rawTokens.removeAt(rawTokens.lastIndex)
        }

        val targetLang = language.code.lowercase(Locale.US)
        if (detectedLang != null && detectedLang != targetLang) {
            return 0
        }

        val compact = rawTokens.joinToString("")
        val aliases = KEY_ALIASES[key].orEmpty()
        val matched = compact in aliases || compact == key.name.lowercase(Locale.US).replace("_", "")
        if (!matched) return 0

        return if (detectedLang == targetLang) 2 else 1
    }

    internal fun fileNameMatchesScreenshotKey(
        fileName: String,
        key: GuideScreenShotKey,
        language: AppLanguage = AppLanguage.ENGLISH,
    ): Boolean = matchScoreForFileName(fileName, key, language) > 0

    internal fun resolveBestFileNameFromList(
        fileNames: Collection<String>,
        key: GuideScreenShotKey,
        language: AppLanguage,
    ): String? {
        var bestName: String? = null
        var bestScore = 0
        for (name in fileNames) {
            val score = matchScoreForFileName(name, key, language)
            if (score > bestScore) {
                bestScore = score
                bestName = name
            }
        }
        return bestName
    }

    /**
     * Fetches the current GitHub `guide-screenshots/` directory listing (cached for 3 min unless
     * [forceRefresh] is true) and computes a compact fingerprint representing all available
     * GitHub + bundled screenshots for [language].
     */
    suspend fun resolveRemoteFingerprint(
        context: Context,
        language: AppLanguage,
        forceRefresh: Boolean = false,
    ): String = withContext(Dispatchers.IO) {
        val remote = fetchOrReuseRemoteEntries(forceRefresh = forceRefresh)
        val assets = listBundledAssets(context)
        val sb = StringBuilder()
        for (key in GuideScreenShotKey.entries) {
            val remoteBest = resolveBestEntry(remote, key, language)
            if (remoteBest != null) {
                sb.append(key.name).append(":gh:").append(remoteBest.name).append(':').append(remoteBest.sha.take(8)).append(';')
            } else {
                val assetBest = resolveBestFileNameFromList(assets, key, language)
                if (assetBest != null) {
                    sb.append(key.name).append(":as:").append(assetBest).append(';')
                }
            }
        }
        val raw = sb.toString()
        if (raw.isEmpty()) "apk_live" else Integer.toHexString(raw.hashCode())
    }

    /**
     * Loads any screenshots uploaded on GitHub (`guide-screenshots/`) or bundled in APK assets
     * (`assets/guide-screenshots/`) for [language]. Keys that do not exist in GitHub/assets are
     * omitted from the returned map so the caller can fall back to live APK screenshots.
     */
    suspend fun loadGithubOrBundledScreenshots(
        context: Context,
        language: AppLanguage,
        forceRefresh: Boolean = false,
    ): Map<GuideScreenShotKey, GuideScreenshotAsset> = withContext(Dispatchers.IO) {
        val remoteEntries = fetchOrReuseRemoteEntries(forceRefresh = forceRefresh)
        val assetFiles = listBundledAssets(context)
        val result = LinkedHashMap<GuideScreenShotKey, GuideScreenshotAsset>()

        for (key in GuideScreenShotKey.entries) {
            val loaded = loadSingleScreenshot(
                context = context,
                key = key,
                language = language,
                remoteEntries = remoteEntries,
                assetFiles = assetFiles,
                forceRefresh = forceRefresh,
            )
            if (loaded != null) {
                result[key] = loaded
            }
        }
        result
    }

    private fun loadSingleScreenshot(
        context: Context,
        key: GuideScreenShotKey,
        language: AppLanguage,
        remoteEntries: List<RemoteFileEntry>,
        assetFiles: List<String>,
        forceRefresh: Boolean,
    ): GuideScreenshotAsset? {
        // 1. Live GitHub Contents API match (with SHA-aware disk cache)
        val remoteMatch = resolveBestEntry(remoteEntries, key, language)
        if (remoteMatch != null) {
            val cacheFile = cacheFileFor(context, key, language, remoteMatch.sha)
            if (!forceRefresh && cacheFile.exists() && cacheFile.length() in 1L..MAX_IMAGE_BYTES.toLong()) {
                val decoded = decodeBounded(cacheFile.readBytes())
                if (decoded != null) {
                    return GuideScreenshotAsset(
                        bitmap = decoded,
                        fromGithub = true,
                        skipAutoArrows = isPreAnnotatedFileName(remoteMatch.name),
                    )
                }
            }

            val bytes = downloadBounded(remoteMatch.downloadUrl)
            if (bytes != null) {
                val decoded = decodeBounded(bytes)
                if (decoded != null) {
                    writeToDiskCache(context, key, language, remoteMatch.sha, remoteMatch.name, bytes)
                    return GuideScreenshotAsset(
                        bitmap = decoded,
                        fromGithub = true,
                        skipAutoArrows = isPreAnnotatedFileName(remoteMatch.name),
                    )
                }
            }
        }

        // 2. Fallback to most recently cached GitHub image on disk (offline support)
        val offlineCached = readLatestDiskCached(context, key, language)
        if (offlineCached != null) {
            return offlineCached
        }

        // 3. Direct raw.githubusercontent.com fallback if GitHub API was rate-limited
        if (remoteEntries.isEmpty() && forceRefresh) {
            val direct = fetchDirectRawFallback(key, language)
            if (direct != null) {
                val (fileName, bytes) = direct
                val decoded = decodeBounded(bytes)
                if (decoded != null) {
                    writeToDiskCache(context, key, language, "raw", fileName, bytes)
                    return GuideScreenshotAsset(
                        bitmap = decoded,
                        fromGithub = true,
                        skipAutoArrows = isPreAnnotatedFileName(fileName),
                    )
                }
            }
        }

        // 4. Bundled APK asset (packaged from guide-screenshots/ by GitHub Actions)
        val assetName = resolveBestFileNameFromList(assetFiles, key, language)
        if (assetName != null) {
            val bytes = readSingleAsset(context, "guide-screenshots/$assetName")
            if (bytes != null) {
                val decoded = decodeBounded(bytes)
                if (decoded != null) {
                    return GuideScreenshotAsset(
                        bitmap = decoded,
                        fromGithub = true,
                        skipAutoArrows = isPreAnnotatedFileName(assetName),
                    )
                }
            }
        }

        return null
    }

    private fun resolveBestEntry(
        entries: List<RemoteFileEntry>,
        key: GuideScreenShotKey,
        language: AppLanguage,
    ): RemoteFileEntry? {
        var best: RemoteFileEntry? = null
        var bestScore = 0
        for (entry in entries) {
            val score = matchScoreForFileName(entry.name, key, language)
            if (score > bestScore) {
                bestScore = score
                best = entry
            }
        }
        return best
    }

    private suspend fun fetchOrReuseRemoteEntries(forceRefresh: Boolean): List<RemoteFileEntry> {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedRemoteEntries.isNotEmpty() && now - cachedRemoteTimeMs < INDEX_TTL_MS) {
            return cachedRemoteEntries
        }
        return indexMutex.withLock {
            val lockedNow = System.currentTimeMillis()
            if (!forceRefresh && cachedRemoteEntries.isNotEmpty() && lockedNow - cachedRemoteTimeMs < INDEX_TTL_MS) {
                return@withLock cachedRemoteEntries
            }
            val fetched = queryGithubContentsApi()
            if (fetched != null) {
                cachedRemoteEntries = fetched
                cachedRemoteTimeMs = System.currentTimeMillis()
                fetched
            } else {
                cachedRemoteEntries
            }
        }
    }

    private fun queryGithubContentsApi(): List<RemoteFileEntry>? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(GITHUB_CONTENTS_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "GOAT-Android")
            }
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return emptyList()
            }
            if (code != HttpURLConnection.HTTP_OK) {
                return null
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(body)
            val entries = ArrayList<RemoteFileEntry>(jsonArray.length())
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.optJSONObject(i) ?: continue
                if (item.optString("type") != "file") continue
                val name = item.optString("name").trim()
                val downloadUrl = item.optString("download_url").trim()
                val sha = item.optString("sha").trim()
                if (name.isNotEmpty() && downloadUrl.isNotEmpty() && isSafeScreenshotDownloadUrl(downloadUrl)) {
                    entries.add(RemoteFileEntry(name = name, downloadUrl = downloadUrl, sha = sha))
                }
            }
            entries
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun fetchDirectRawFallback(
        key: GuideScreenShotKey,
        language: AppLanguage,
    ): Pair<String, ByteArray>? {
        val base = primaryFileId(key)
        val langCandidates = listOf(language.code.lowercase(Locale.US), null)
        for (langCode in langCandidates) {
            for (branch in BRANCHES) {
                for (ext in CASE_EXTENSIONS) {
                    val url = buildRemoteScreenshotUrl(key, branch, ext, langCode)
                    val bytes = downloadBounded(url)
                    if (bytes != null) {
                        val fileName = if (langCode != null) "${base}_${langCode}.$ext" else "$base.$ext"
                        return fileName to bytes
                    }
                }
            }
        }
        return null
    }

    private fun listBundledAssets(context: Context): List<String> {
        cachedAssetFiles?.let { return it }
        return runCatching {
            context.assets.list("guide-screenshots")?.toList().orEmpty()
        }.getOrDefault(emptyList()).also { cachedAssetFiles = it }
    }

    private fun cacheDirFor(context: Context): File =
        File(context.cacheDir, "guide_screenshots").apply { mkdirs() }

    private fun cacheFileFor(
        context: Context,
        key: GuideScreenShotKey,
        language: AppLanguage,
        sha: String,
    ): File {
        val safeSha = sha.filter { it.isLetterOrDigit() }.take(10).ifEmpty { "v1" }
        return File(cacheDirFor(context), "${key.name.lowercase(Locale.US)}_${language.code}_$safeSha.img")
    }

    private fun metaFileFor(
        context: Context,
        key: GuideScreenShotKey,
        language: AppLanguage,
    ): File = File(cacheDirFor(context), "${key.name.lowercase(Locale.US)}_${language.code}.meta")

    private fun writeToDiskCache(
        context: Context,
        key: GuideScreenShotKey,
        language: AppLanguage,
        sha: String,
        originalName: String,
        bytes: ByteArray,
    ) {
        runCatching {
            val dir = cacheDirFor(context)
            val prefix = "${key.name.lowercase(Locale.US)}_${language.code}_"
            dir.listFiles()?.forEach { old ->
                if (old.name.startsWith(prefix) && old.name.endsWith(".img")) {
                    old.delete()
                }
            }
            val file = cacheFileFor(context, key, language, sha)
            file.writeBytes(bytes)
            metaFileFor(context, key, language).writeText("${file.name}\n$originalName")
        }
    }

    private fun readLatestDiskCached(
        context: Context,
        key: GuideScreenShotKey,
        language: AppLanguage,
    ): GuideScreenshotAsset? {
        return runCatching {
            val metaFile = metaFileFor(context, key, language)
            if (!metaFile.exists()) return null
            val lines = metaFile.readLines()
            val imgName = lines.getOrNull(0)?.trim().orEmpty()
            val origName = lines.getOrNull(1)?.trim().orEmpty()
            if (imgName.isEmpty()) return null
            val imgFile = File(cacheDirFor(context), imgName)
            if (!imgFile.exists() || imgFile.length() !in 1L..MAX_IMAGE_BYTES.toLong()) return null
            val decoded = decodeBounded(imgFile.readBytes()) ?: return null
            GuideScreenshotAsset(
                bitmap = decoded,
                fromGithub = true,
                skipAutoArrows = isPreAnnotatedFileName(origName),
            )
        }.getOrNull()
    }

    private fun readSingleAsset(context: Context, path: String): ByteArray? {
        return runCatching {
            context.assets.open(path).use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (total < MAX_IMAGE_BYTES) {
                    val n = input.read(buf, 0, minOf(buf.size, MAX_IMAGE_BYTES - total))
                    if (n <= 0) break
                    out.write(buf, 0, n)
                    total += n
                }
                out.toByteArray().takeIf { it.isNotEmpty() }
            }
        }.getOrNull()
    }

    private fun downloadBounded(rawUrl: String): ByteArray? {
        if (!isSafeScreenshotDownloadUrl(rawUrl)) return null
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "GOAT-Android")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val declaredLength = connection.contentLengthLong
            if (declaredLength > MAX_IMAGE_BYTES) return null
            connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (total <= MAX_IMAGE_BYTES) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_IMAGE_BYTES) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray().takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun decodeBounded(bytes: ByteArray): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > MAX_DECODED_PX || bounds.outHeight / sampleSize > MAX_DECODED_PX) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }
}
