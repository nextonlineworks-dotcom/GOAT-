package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads bank & payment channel logos uploaded through GitHub into the repository's
 * `bank-logos/` directory (`medrockonlineworks-cyber/GOAT`).
 *
 * Resolution order:
 * 1. In-memory cache (instant, zero flicker)
 * 2. Local disk cache (`cacheDir/bank_logos/<providerId>.img`)
 * 3. Bundled APK assets (`assets/bank-logos/...`, packaged automatically by GitHub Actions)
 * 4. Live HTTPS sync from GitHub (`api.github.com/repos/.../contents/bank-logos` directory index
 *    with case-insensitive + alias matching, plus direct `raw.githubusercontent.com` fallback).
 */
object BankLogoLoader {
    private const val REPO_SLUG = "medrockonlineworks-cyber/GOAT"
    private const val GITHUB_CONTENTS_API_URL =
        "https://api.github.com/repos/$REPO_SLUG/contents/bank-logos"
    private const val MAX_IMAGE_BYTES = 3 * 1024 * 1024 // 3 MB safety cap for uploaded PNG/JPG/WebP logos
    private const val MAX_DECODED_PX = 256
    private const val INDEX_TTL_MS = 5 * 60 * 1000L
    private const val RETRY_COOLDOWN_MS = 15_000L

    private val VALID_ID_REGEX = Regex("^[a-z0-9_]+$")
    private val EXTENSIONS = listOf("png", "jpg", "jpeg", "webp")
    private val CASE_EXTENSIONS = listOf("png", "jpg", "jpeg", "webp", "PNG", "JPG", "JPEG", "WEBP")
    private val BRANCHES = listOf("main", "master")

    private val PROVIDER_ALIASES: Map<String, Set<String>> = mapOf(
        "cbe" to setOf("cbe", "cbebank", "commercialbank", "commercialbankofethiopia"),
        "telebirr" to setOf("telebirr", "tb", "ethiotelecomtelebirr"),
        "dashen" to setOf("dashen", "dashenbank", "dsh"),
        "coop" to setOf("coop", "coopbank", "coopbankoromia", "cooperativebank", "cooperativebankoforomia", "cbo"),
        "awash" to setOf("awash", "awashbank", "awb"),
        "boa" to setOf("boa", "abyssinia", "abyssiniabank", "bankofabyssinia"),
        "cbebirr" to setOf("cbebirr", "cbebir"),
        "mpesa_et" to setOf("mpesaet", "mpesa", "mpesaethiopia"),
        "amole" to setOf("amole", "amolewallet"),
        "chapa" to setOf("chapa", "chapapay"),
        "wegagen" to setOf("wegagen", "wegagenbank", "wgb"),
        "hibret" to setOf("hibret", "hibretbank", "hbt"),
        "zemen" to setOf("zemen", "zemenbank", "zmn"),
        "nib" to setOf("nib", "nibbank", "nibinternationalbank"),
        "abay" to setOf("abay", "abaybank", "aby"),
        "visa_mc" to setOf("visamc", "visa", "mastercard", "visamastercard", "card"),
        "paypal" to setOf("paypal", "pp"),
        "wise" to setOf("wise", "transferwise", "wse"),
        "payoneer" to setOf("payoneer", "pyn"),
        "skrill" to setOf("skrill", "skrillwallet", "skr"),
        "google_apple_pay" to setOf("googleapplepay", "googlepay", "applepay", "gpay"),
        "binance_pay" to setOf("binancepay", "binance", "bnb"),
        "usdt" to setOf("usdt", "tether", "trc20", "usdttrc20"),
        "swift_wire" to setOf("swiftwire", "swift", "wire", "swft"),
    )

    private val memoryCache = ConcurrentHashMap<String, ImageBitmap>()
    private val successfullySynced = ConcurrentHashMap.newKeySet<String>()
    private val lastFailedAttemptMs = ConcurrentHashMap<String, Long>()

    private val indexMutex = Mutex()

    @Volatile
    private var cachedRemoteIndex: Map<String, String> = emptyMap()

    @Volatile
    private var cachedRemoteIndexTimeMs: Long = 0L

    @Volatile
    private var cachedAssetFiles: List<String>? = null

    fun isValidProviderId(providerId: String?): Boolean =
        !providerId.isNullOrBlank() && VALID_ID_REGEX.matches(providerId)

    fun buildRemoteLogoUrl(
        providerId: String,
        branch: String = "main",
        extension: String = "png",
    ): String = "https://raw.githubusercontent.com/$REPO_SLUG/$branch/bank-logos/$providerId.$extension"

    internal fun isSafeLogoDownloadUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        if (scheme != "https") return false
        return host == "raw.githubusercontent.com" ||
            host == "github.com" ||
            host == "objects.githubusercontent.com"
    }

    /**
     * Normalizes an uploaded filename stem (case-insensitive, stripping spaces/hyphens/underscores
     * and common trailing words like "logo" or "icon") and checks if it matches [providerId].
     */
    internal fun fileNameMatchesProvider(fileName: String, providerId: String): Boolean {
        if (!isValidProviderId(providerId)) return false
        val dotIndex = fileName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex >= fileName.length - 1) return false
        val ext = fileName.substring(dotIndex + 1).lowercase(Locale.US)
        if (ext !in EXTENSIONS) return false

        val rawStem = fileName.substring(0, dotIndex).trim().lowercase(Locale.US)
        if (rawStem == providerId) return true

        val compact = normalizeStem(rawStem)
        val normalizedProvider = normalizeStem(providerId)
        if (compact == normalizedProvider) return true

        val strippedLogo = compact
            .removeSuffix("logo")
            .removeSuffix("icon")
            .ifEmpty { compact }
        if (strippedLogo == normalizedProvider) return true

        val aliases = PROVIDER_ALIASES[providerId].orEmpty()
        return compact in aliases || strippedLogo in aliases
    }

    private fun normalizeStem(raw: String): String =
        raw.lowercase(Locale.US).filter { it.isLetterOrDigit() }

    fun getCached(providerId: String?): ImageBitmap? {
        if (!isValidProviderId(providerId)) return null
        return memoryCache[providerId]
    }

    /**
     * Loads the best locally available logo immediately (memory -> disk cache -> bundled APK asset).
     */
    suspend fun loadLocalOrCached(context: Context, providerId: String): ImageBitmap? {
        if (!isValidProviderId(providerId)) return null
        memoryCache[providerId]?.let { return it }

        return withContext(Dispatchers.IO) {
            val diskFile = cacheFileFor(context, providerId)
            if (diskFile.exists() && diskFile.length() in 1L..MAX_IMAGE_BYTES.toLong()) {
                val decoded = decodeBounded(diskFile.readBytes())
                if (decoded != null) {
                    val img = decoded.asImageBitmap()
                    memoryCache[providerId] = img
                    return@withContext img
                }
            }

            // Try bundled APK assets (populated from bank-logos/ during GitHub Actions build)
            val assetBytes = readBundledAssetBytes(context, providerId)
            if (assetBytes != null) {
                val decoded = decodeBounded(assetBytes)
                if (decoded != null) {
                    val img = decoded.asImageBitmap()
                    memoryCache[providerId] = img
                    return@withContext img
                }
            }

            null
        }
    }

    /**
     * Checks the GitHub repository's `bank-logos/` folder so any logo uploaded through GitHub
     * appears live inside the app without requiring an immediate APK rebuild.
     */
    suspend fun syncFromRemoteIfNeeded(context: Context, providerId: String): ImageBitmap? {
        if (!isValidProviderId(providerId)) return null
        if (providerId in successfullySynced) {
            return memoryCache[providerId]
        }
        val now = System.currentTimeMillis()
        val lastFail = lastFailedAttemptMs[providerId]
        if (lastFail != null && now - lastFail < RETRY_COOLDOWN_MS) {
            return memoryCache[providerId]
        }

        return withContext(Dispatchers.IO) {
            val remoteIndex = fetchOrReuseGithubDirectoryIndex()
            val indexedUrl = findMatchingUrlInIndex(remoteIndex, providerId)
            val bytes = when {
                indexedUrl != null -> downloadBounded(indexedUrl)
                remoteIndex.isEmpty() -> fetchRemoteLogoBytesFallback(providerId)
                else -> null
            }

            if (bytes == null) {
                lastFailedAttemptMs[providerId] = System.currentTimeMillis()
                return@withContext memoryCache[providerId]
            }

            val decoded = decodeBounded(bytes)
            if (decoded == null) {
                lastFailedAttemptMs[providerId] = System.currentTimeMillis()
                return@withContext memoryCache[providerId]
            }

            runCatching {
                val diskFile = cacheFileFor(context, providerId)
                diskFile.parentFile?.mkdirs()
                diskFile.writeBytes(bytes)
            }

            val img = decoded.asImageBitmap()
            memoryCache[providerId] = img
            successfullySynced.add(providerId)
            lastFailedAttemptMs.remove(providerId)
            img
        }
    }

    private suspend fun fetchOrReuseGithubDirectoryIndex(): Map<String, String> {
        val now = System.currentTimeMillis()
        if (cachedRemoteIndex.isNotEmpty() && now - cachedRemoteIndexTimeMs < INDEX_TTL_MS) {
            return cachedRemoteIndex
        }
        return indexMutex.withLock {
            val lockedNow = System.currentTimeMillis()
            if (cachedRemoteIndex.isNotEmpty() && lockedNow - cachedRemoteIndexTimeMs < INDEX_TTL_MS) {
                return@withLock cachedRemoteIndex
            }
            val fetched = queryGithubContentsApi()
            if (fetched.isNotEmpty()) {
                cachedRemoteIndex = fetched
                cachedRemoteIndexTimeMs = System.currentTimeMillis()
            }
            fetched
        }
    }

    private fun queryGithubContentsApi(): Map<String, String> {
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
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return emptyMap()
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(body)
            val result = LinkedHashMap<String, String>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.optJSONObject(i) ?: continue
                if (item.optString("type") != "file") continue
                val name = item.optString("name").trim()
                val downloadUrl = item.optString("download_url").trim()
                if (name.isNotEmpty() && downloadUrl.isNotEmpty() && isSafeLogoDownloadUrl(downloadUrl)) {
                    result[name] = downloadUrl
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        } finally {
            connection?.disconnect()
        }
    }

    private fun findMatchingUrlInIndex(index: Map<String, String>, providerId: String): String? {
        if (index.isEmpty()) return null
        // Prefer exact `<providerId>.<ext>` matches first before broader alias matches
        for (ext in EXTENSIONS) {
            val exact = index.entries.firstOrNull { (name, _) ->
                name.equals("$providerId.$ext", ignoreCase = true)
            }
            if (exact != null) return exact.value
        }
        return index.entries.firstOrNull { (name, _) ->
            fileNameMatchesProvider(name, providerId)
        }?.value
    }

    private fun cacheFileFor(context: Context, providerId: String): File =
        File(File(context.cacheDir, "bank_logos"), "$providerId.img")

    private fun readBundledAssetBytes(context: Context, providerId: String): ByteArray? {
        val assetList = cachedAssetFiles ?: runCatching {
            context.assets.list("bank-logos")?.toList().orEmpty()
        }.getOrDefault(emptyList()).also { cachedAssetFiles = it }

        val matchedFileName = assetList.firstOrNull { fileName ->
            EXTENSIONS.any { ext -> fileName.equals("$providerId.$ext", ignoreCase = true) }
        } ?: assetList.firstOrNull { fileName ->
            fileNameMatchesProvider(fileName, providerId)
        }

        if (matchedFileName != null) {
            val bytes = readSingleAsset(context, "bank-logos/$matchedFileName")
            if (bytes != null && bytes.isNotEmpty()) return bytes
        }

        // Direct fallback for standard lowercase asset names
        for (ext in EXTENSIONS) {
            val bytes = readSingleAsset(context, "bank-logos/$providerId.$ext")
            if (bytes != null && bytes.isNotEmpty()) return bytes
        }
        return null
    }

    private fun readSingleAsset(context: Context, path: String): ByteArray? {
        return runCatching {
            context.assets.open(path).use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (total < MAX_IMAGE_BYTES) {
                    val n = input.read(buf, 0, minOf(buf.size, MAX_IMAGE_BYTES - total))
                    if (n <= 0) break
                    out.write(buf, 0, n)
                    total += n
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    private fun fetchRemoteLogoBytesFallback(providerId: String): ByteArray? {
        for (branch in BRANCHES) {
            for (ext in CASE_EXTENSIONS) {
                val candidateUrl = buildRemoteLogoUrl(providerId, branch, ext)
                val downloaded = downloadBounded(candidateUrl)
                if (downloaded != null) return downloaded
            }
        }
        return null
    }

    private fun downloadBounded(rawUrl: String): ByteArray? {
        if (!isSafeLogoDownloadUrl(rawUrl)) return null
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "GOAT-Android")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return null
            }
            val declaredLength = connection.contentLengthLong
            if (declaredLength > MAX_IMAGE_BYTES) {
                return null
            }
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
