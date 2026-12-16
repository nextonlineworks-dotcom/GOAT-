package com.example.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.coroutineContext

sealed interface InAppUpdateDownloadState {
    data object Idle : InAppUpdateDownloadState

    data class Downloading(
        val version: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : InAppUpdateDownloadState {
        val progress: Float?
            get() = if (totalBytes > 0L) {
                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }

        val percent: Int?
            get() = progress?.let { (it * 100f).toInt().coerceIn(0, 100) }
    }

    data class ReadyToInstall(
        val version: String,
        val apkFilePath: String,
    ) : InAppUpdateDownloadState

    data class PermissionRequired(
        val version: String,
        val apkFilePath: String,
    ) : InAppUpdateDownloadState

    data class Error(
        val version: String,
        val message: String,
    ) : InAppUpdateDownloadState
}

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_PERMISSION,
    FILE_MISSING,
    SIGNATURE_MISMATCH,
    PACKAGE_MISMATCH,
    VERSION_DOWNGRADE,
    FAILED,
}

/**
 * Downloads verified HTTPS update APKs directly inside GOAT's private cache directory
 * and launches the Android Package Installer sheet over the app without redirecting
 * the user to an external browser.
 */
object InAppUpdateInstaller {
    private const val UPDATES_SUBDIR = "apk_updates"
    private const val MAX_APK_BYTES = 160L * 1024L * 1024L // 160 MB safety cap
    private const val MIN_APK_BYTES = 64L * 1024L          // Reject tiny HTML error pages
    private const val MAX_REDIRECTS = 5
    private const val BUFFER_SIZE = 16 * 1024
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun sanitizeVersionForFileName(version: String): String {
        val cleaned = version.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
        return cleaned.ifEmpty { "latest" }.take(32)
    }

    fun formatBytesMb(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun updatesDirectory(context: Context): File =
        File(context.cacheDir, UPDATES_SUBDIR)

    /**
     * Streams the APK directly into `cacheDir/apk_updates/` while reporting progress
     * inside the app. Validates every HTTPS redirect hop and verifies the ZIP/APK header.
     */
    suspend fun downloadUpdateApk(
        context: Context,
        version: String,
        downloadUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!AppUpdateChecker.isSafeUpdateUrl(downloadUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Unsupported update download URL."))
        }

        val dir = updatesDirectory(context)
        if (!dir.exists() && !dir.mkdirs()) {
            return@withContext Result.failure(IllegalStateException("Unable to prepare update cache folder."))
        }

        val safeVersion = sanitizeVersionForFileName(version)
        val finalApk = File(dir, "goat-update-$safeVersion.apk")
        val partFile = File(dir, "goat-update-$safeVersion.apk.part")

        // Reuse an already-downloaded valid APK for this exact version to save bandwidth
        if (finalApk.exists() && isValidApkFile(finalApk)) {
            onProgress(finalApk.length(), finalApk.length())
            return@withContext Result.success(finalApk)
        }

        // Remove stale files from earlier versions
        dir.listFiles()?.forEach { existing ->
            if (existing.name != partFile.name) {
                runCatching { existing.delete() }
            }
        }
        if (partFile.exists()) {
            runCatching { partFile.delete() }
        }

        var connection: HttpURLConnection? = null
        try {
            connection = openValidatedConnection(downloadUrl)
            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: -1L
            if (totalBytes > MAX_APK_BYTES) {
                return@withContext Result.failure(IllegalStateException("Update file exceeds safe size limit."))
            }

            onProgress(0L, totalBytes)

            var downloaded = 0L
            var lastReportAt = 0L
            val buffer = ByteArray(BUFFER_SIZE)

            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            throw IllegalStateException("Update download exceeded safe size limit.")
                        }
                        output.write(buffer, 0, read)

                        val now = System.currentTimeMillis()
                        if (now - lastReportAt >= 120L || (totalBytes > 0L && downloaded == totalBytes)) {
                            lastReportAt = now
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    output.fd.sync()
                }
            }

            if (!isValidApkFile(partFile)) {
                runCatching { partFile.delete() }
                return@withContext Result.failure(IllegalStateException("Downloaded update package is incomplete or invalid."))
            }

            if (finalApk.exists()) {
                runCatching { finalApk.delete() }
            }
            if (!partFile.renameTo(finalApk)) {
                partFile.copyTo(finalApk, overwrite = true)
                runCatching { partFile.delete() }
            }

            onProgress(finalApk.length(), finalApk.length())
            Result.success(finalApk)
        } catch (t: Throwable) {
            runCatching { partFile.delete() }
            if (t is kotlinx.coroutines.CancellationException) throw t
            Result.failure(t)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Checks package ID, versionCode, and signing certificate SHA-256 against the
     * currently installed GOAT app before invoking Android's Package Installer.
     */
    fun checkApkCompatibility(context: Context, apkFile: File): InstallLaunchResult? {
        val pm = context.packageManager
        val archiveInfo = readArchivePackageInfo(pm, apkFile.absolutePath) ?: return null
        val archivePackage = archiveInfo.packageName
        if (!archivePackage.isNullOrBlank() && archivePackage != context.packageName) {
            return InstallLaunchResult.PACKAGE_MISMATCH
        }

        val installedInfo = readInstalledPackageInfo(pm, context.packageName) ?: return null
        val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
        val installedVersionCode = PackageInfoCompat.getLongVersionCode(installedInfo)
        if (archiveVersionCode > 0L && installedVersionCode > 0L && archiveVersionCode < installedVersionCode) {
            return InstallLaunchResult.VERSION_DOWNGRADE
        }

        val archiveSigners = extractSignerSha256Set(archiveInfo)
        val installedSigners = extractSignerSha256Set(installedInfo)
        if (archiveSigners.isNotEmpty() && installedSigners.isNotEmpty()) {
            val sharesSigner = archiveSigners.any { it in installedSigners }
            if (!sharesSigner) {
                return InstallLaunchResult.SIGNATURE_MISMATCH
            }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun readArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return runCatching {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                pm.getPackageArchiveInfo(apkPath, flags)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun readInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
        return runCatching {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                pm.getPackageInfo(packageName, flags)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun extractSignerSha256Set(info: PackageInfo): Set<String> {
        val rawBytesList = mutableListOf<ByteArray>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            if (signingInfo != null) {
                val signers = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                signers?.forEach { sig -> rawBytesList += sig.toByteArray() }
            }
        }
        if (rawBytesList.isEmpty()) {
            info.signatures?.forEach { sig -> rawBytesList += sig.toByteArray() }
        }
        return rawBytesList.mapNotNull { certBytes ->
            runCatching { sha256Hex(certBytes) }.getOrNull()
        }.toSet()
    }

    internal fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(separator = "") { b -> "%02X".format(Locale.US, b) }
    }

    /**
     * Launches the Android system package installer directly over GOAT using FileProvider.
     */
    fun launchApkInstaller(context: Context, apkFilePath: String): InstallLaunchResult {
        val apkFile = File(apkFilePath)
        if (!apkFile.exists() || !isValidApkFile(apkFile)) {
            return InstallLaunchResult.FILE_MISSING
        }

        // Pre-verify package ID, versionCode, and signing certificate compatibility
        checkApkCompatibility(context, apkFile)?.let { incompatibility ->
            runCatching { apkFile.delete() }
            return incompatibility
        }

        if (!canRequestPackageInstalls(context)) {
            return InstallLaunchResult.NEEDS_PERMISSION
        }

        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.LAUNCHED
        } catch (_: ActivityNotFoundException) {
            InstallLaunchResult.FAILED
        } catch (_: SecurityException) {
            InstallLaunchResult.NEEDS_PERMISSION
        } catch (_: Throwable) {
            InstallLaunchResult.FAILED
        }
    }

    private fun openValidatedConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            if (!AppUpdateChecker.isSafeUpdateUrl(currentUrl)) {
                throw SecurityException("Blocked redirect to untrusted host.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "GOAT-Android-Updater")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")?.trim()
                conn.disconnect()
                if (location.isNullOrEmpty()) {
                    throw IllegalStateException("Update server returned empty redirect.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                continue
            }
            if (code != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                throw IllegalStateException("Update server returned HTTP $code.")
            }
            return conn
        }
        throw IllegalStateException("Too many redirects while downloading update.")
    }

    fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < MIN_APK_BYTES) return false
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(4)
                val read = raf.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // 'P'
                    header[1] == 0x4B.toByte() && // 'K'
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }
}
