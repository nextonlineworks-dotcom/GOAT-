package com.example.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

sealed interface AppUpdateStatus {
    data object Idle : AppUpdateStatus
    data object Checking : AppUpdateStatus
    data class NotAvailable(
        val currentVersion: String,
    ) : AppUpdateStatus

    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseName: String,
        val releaseNotes: String,
        val downloadUrl: String,
    ) : AppUpdateStatus

    data object NetworkUnavailable : AppUpdateStatus
}

object AppUpdateChecker {
    // Internal release feed identifier (never exposed in end-user UI)
    private const val INTERNAL_RELEASE_FEED = "medrockonlineworks-cyber/GOAT"
    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )
    private const val MAX_RESPONSE_CHARS = 262_144

    fun isSafeUpdateUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val parsed = runCatching { URL(trimmed) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val host = parsed.host?.lowercase() ?: return false
        return host in ALLOWED_DOWNLOAD_HOSTS || host.endsWith(".githubusercontent.com")
    }

    /**
     * Compares two version strings like "v1.2.0" vs "1.0".
     * Returns > 0 if [remoteVersion] is newer than [localVersion].
     */
    fun compareVersions(remoteVersion: String, localVersion: String): Int {
        val remoteParts = parseNumericSegments(remoteVersion)
        val localParts = parseNumericSegments(localVersion)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    private fun parseNumericSegments(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return cleaned.split('.')
            .mapNotNull { part -> part.filter { it.isDigit() }.toIntOrNull() }
            .ifEmpty { listOf(0) }
    }

    suspend fun checkLatestRelease(
        currentVersion: String,
    ): AppUpdateStatus = withContext(Dispatchers.IO) {
        val apiUrl = URL("https://api.github.com/repos/$INTERNAL_RELEASE_FEED/releases/latest")
        var connection: HttpURLConnection? = null
        try {
            connection = (apiUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "GOAT-Android/$currentVersion")
            }

            when (connection.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val body = readBoundedResponse(connection)
                    parseReleaseJson(
                        jsonBody = body,
                        currentVersion = currentVersion,
                    )
                }
                else -> {
                    AppUpdateStatus.NotAvailable(currentVersion = currentVersion)
                }
            }
        } catch (_: Exception) {
            AppUpdateStatus.NetworkUnavailable
        } finally {
            connection?.disconnect()
        }
    }

    private fun readBoundedResponse(connection: HttpURLConnection): String {
        val builder = StringBuilder()
        BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
            val buffer = CharArray(4096)
            var total = 0
            while (total < MAX_RESPONSE_CHARS) {
                val read = reader.read(buffer, 0, minOf(buffer.size, MAX_RESPONSE_CHARS - total))
                if (read <= 0) break
                builder.append(buffer, 0, read)
                total += read
            }
        }
        return builder.toString()
    }

    private fun sanitizeReleaseNotes(raw: String): String {
        val trimmed = raw.trim().take(360)
        val lower = trimmed.lowercase()
        val containsInternalTerms = lower.contains("github") ||
            lower.contains("repository") ||
            lower.contains("workflow") ||
            lower.contains("http://") ||
            lower.contains("https://")
        return if (containsInternalTerms) "" else trimmed
    }

    private fun parseReleaseJson(
        jsonBody: String,
        currentVersion: String,
    ): AppUpdateStatus {
        val json = JSONObject(jsonBody)
        val tagName = json.optString("tag_name", "").trim()
        val latestClean = tagName.removePrefix("v").removePrefix("V").ifEmpty { currentVersion }
        val releaseName = "GOAT v$latestClean"
        val releaseNotes = sanitizeReleaseNotes(json.optString("body", ""))

        var apkDownloadUrl: String? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                val assetUrl = asset.optString("browser_download_url", "").trim()
                if (assetName.endsWith(".apk", ignoreCase = true) && isSafeUpdateUrl(assetUrl)) {
                    apkDownloadUrl = assetUrl
                    break
                }
            }
        }

        val isNewer = compareVersions(latestClean, currentVersion) > 0
        val downloadTarget = apkDownloadUrl
        return if (isNewer && downloadTarget != null) {
            AppUpdateStatus.UpdateAvailable(
                currentVersion = currentVersion,
                latestVersion = latestClean,
                releaseName = releaseName,
                releaseNotes = releaseNotes,
                downloadUrl = downloadTarget,
            )
        } else {
            AppUpdateStatus.NotAvailable(currentVersion = currentVersion)
        }
    }
}
