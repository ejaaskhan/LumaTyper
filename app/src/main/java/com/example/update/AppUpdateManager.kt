package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(
        val currentVersion: String,
        val release: GitHubReleaseInfo
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkVerificationResult {
    data class Valid(val apkFile: File, val targetVersionName: String) : ApkVerificationResult
    data class Failed(val reason: String) : ApkVerificationResult
}

/**
 * Real GitHub Releases update checker, streaming APK downloader, cryptographic APK verifier,
 * and official Android package installer launcher for LumaTyper.
 *
 * Security & Integrity guarantees:
 * - Queries only the official GitHub Releases API for `ejaaskhan/LumaTyper`.
 * - Downloads strictly over HTTPS from trusted GitHub release asset hosts.
 * - Verifies ZIP/APK structure, exact package ID match, non-downgrade versionCode, and
 *   SHA-256 signing certificate compatibility against the installed app before launching
 *   Android's official package installer via scoped [FileProvider].
 * - Never bypasses Android's "Install unknown apps" permission or system confirmation prompt.
 */
class AppUpdateManager(private val context: Context) {

    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { if (!exists()) mkdirs() }

    fun installedVersionName(): String = BuildConfig.VERSION_NAME

    fun installedVersionCode(): Long = BuildConfig.VERSION_CODE.toLong()

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Queries GitHub Releases API for the latest official release and compares versions semantically.
     */
    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext UpdateCheckResult.Error(
                "No internet connection. Connect to Wi-Fi or mobile data and try again."
            )
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL(VersionComparator.LATEST_RELEASE_API_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "LumaTyper-Android/${BuildConfig.VERSION_NAME}")
            }

            val code = conn.responseCode
            when {
                code == HttpURLConnection.HTTP_OK -> {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val release = VersionComparator.parseLatestReleaseJson(body)
                        ?: return@withContext UpdateCheckResult.Error(
                            "Latest GitHub release does not contain a valid installable APK asset."
                        )

                    val current = installedVersionName()
                    if (VersionComparator.isUpdateAvailable(current, release.normalizedVersion)) {
                        UpdateCheckResult.UpdateAvailable(currentVersion = current, release = release)
                    } else {
                        UpdateCheckResult.UpToDate(currentVersion = current)
                    }
                }
                code == HttpURLConnection.HTTP_NOT_FOUND -> {
                    // No published release exists yet on GitHub
                    UpdateCheckResult.UpToDate(currentVersion = installedVersionName())
                }
                code == HttpURLConnection.HTTP_FORBIDDEN || code == 429 -> {
                    UpdateCheckResult.Error(
                        "GitHub API rate limit reached. Please wait a few minutes and try again."
                    )
                }
                else -> {
                    UpdateCheckResult.Error(
                        "Could not check GitHub Releases (HTTP $code). Please try again later."
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            UpdateCheckResult.Error(
                "Unable to reach GitHub Releases. Check your connection and try again."
            )
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Streams the official release APK to app-private cache storage with live progress reporting,
     * pre-flight storage space checks, and clean cancellation handling.
     */
    suspend fun downloadReleaseApk(
        release: GitHubReleaseInfo,
        onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!VersionComparator.isTrustedGithubApkUrl(release.apkDownloadUrl)) {
            return@withContext Result.failure(
                IllegalStateException("Blocked untrusted download URL.")
            )
        }
        if (!isNetworkAvailable()) {
            return@withContext Result.failure(
                IllegalStateException("No internet connection. Download could not start.")
            )
        }

        // Check available device storage before starting download (APK size + 25 MB safety headroom)
        val requiredBytes = (if (release.apkSizeBytes > 0L) release.apkSizeBytes else 25L * 1024 * 1024) +
            (25L * 1024 * 1024)
        val availableBytes = availableCacheBytes()
        if (availableBytes in 1 until requiredBytes) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Not enough free storage (${VersionComparator.formatByteSize(availableBytes)} available). Free up space and retry."
                )
            )
        }

        // Clean up any stale cached APK files before writing the new one
        cleanupOldApks()

        val safeVersion = release.normalizedVersion.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val partFile = File(updatesDir, "LumaTyper-$safeVersion.apk.part")
        val finalFile = File(updatesDir, "LumaTyper-$safeVersion.apk")

        var conn: HttpURLConnection? = null
        try {
            conn = openFollowingHttpsRedirects(release.apkDownloadUrl)
            val responseCode = conn.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(
                    IllegalStateException("APK download failed (HTTP $responseCode). Please retry.")
                )
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            var lastReported = 0L
            onProgress(0L, totalBytes)

            BufferedInputStream(conn.inputStream, 32 * 1024).use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastReported >= 64 * 1024 || downloaded == totalBytes) {
                            lastReported = downloaded
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded == 0L) {
                partFile.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded APK file is empty."))
            }
            if (release.apkSizeBytes > 0L && downloaded != release.apkSizeBytes) {
                partFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("Download was incomplete. Please try downloading again.")
                )
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            onProgress(downloaded, if (totalBytes > 0L) totalBytes else downloaded)
            Result.success(finalFile)
        } catch (ce: CancellationException) {
            partFile.delete()
            throw ce
        } catch (e: Exception) {
            partFile.delete()
            Result.failure(
                IllegalStateException(
                    e.message ?: "Download interrupted. Check your connection and try again."
                )
            )
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Verifies APK integrity, exact package ID, versionCode compatibility, and signing certificate
     * match against the currently installed LumaTyper app before launching Android's installer.
     */
    suspend fun verifyDownloadedApk(apkFile: File): ApkVerificationResult = withContext(Dispatchers.IO) {
        if (!apkFile.exists() || apkFile.length() < 1024L) {
            return@withContext ApkVerificationResult.Failed("Downloaded APK is missing or corrupted.")
        }

        // 1. Validate ZIP/APK magic bytes ("PK\x03\x04")
        val header = ByteArray(4)
        val headerRead = apkFile.inputStream().use { it.read(header) }
        if (headerRead < 4 || header[0] != 0x50.toByte() || header[1] != 0x4B.toByte() ||
            header[2] != 0x03.toByte() || header[3] != 0x04.toByte()
        ) {
            apkFile.delete()
            return@withContext ApkVerificationResult.Failed("Downloaded file is not a valid Android APK.")
        }

        val pm = context.packageManager
        val archiveInfo = readPackageArchiveInfo(pm, apkFile.absolutePath)
            ?: run {
                apkFile.delete()
                return@withContext ApkVerificationResult.Failed(
                    "Could not parse downloaded APK. The file may be corrupted."
                )
            }

        // 2. Verify exact applicationId / package name match
        if (archiveInfo.packageName != context.packageName) {
            apkFile.delete()
            return@withContext ApkVerificationResult.Failed(
                "Update package ID (${archiveInfo.packageName}) does not match LumaTyper (${context.packageName})."
            )
        }

        // 3. Verify versionCode is not a downgrade
        val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }
        if (archiveVersionCode < installedVersionCode()) {
            return@withContext ApkVerificationResult.Failed(
                "Downloaded APK has an older versionCode ($archiveVersionCode) than the installed app (${installedVersionCode()})."
            )
        }

        // 4. Verify signing certificate SHA-256 matches the installed app so in-place update succeeds
        val installedCerts = readInstalledCertSha256Set(pm, context.packageName)
        val archiveCerts = extractCertSha256Set(archiveInfo)
        if (installedCerts.isNotEmpty() && archiveCerts.isNotEmpty() &&
            installedCerts.intersect(archiveCerts).isEmpty()
        ) {
            return@withContext ApkVerificationResult.Failed(
                "This APK was signed with a different certificate than the installed app. " +
                    "Install the release signed with the same permanent signing key to update in place."
            )
        }

        ApkVerificationResult.Valid(
            apkFile = apkFile,
            targetVersionName = archiveInfo.versionName ?: "new version"
        )
    }

    fun canRequestPackageInstalls(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun createUnknownSourcesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun createInstallApkIntent(apkFile: File): Intent {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            putExtra(Intent.EXTRA_RETURN_RESULT, true)
        }
    }

    fun cleanupOldApks() {
        updatesDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".apk") || file.name.endsWith(".part")) {
                file.delete()
            }
        }
    }

    private fun openFollowingHttpsRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(5) {
            if (!VersionComparator.isTrustedGithubApkUrl(currentUrl)) {
                throw SecurityException("Redirect blocked: untrusted host.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "LumaTyper-Android/${BuildConfig.VERSION_NAME}")
            }
            val status = conn.responseCode
            if (status in listOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308
                )
            ) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) {
                    throw IllegalStateException("Empty redirect location while downloading APK.")
                }
                currentUrl = next
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while downloading update.")
    }

    private fun availableCacheBytes(): Long {
        return try {
            val stat = StatFs(updatesDir.absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            Long.MAX_VALUE
        }
    }

    @Suppress("DEPRECATION")
    private fun readPackageArchiveInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun readInstalledCertSha256Set(pm: PackageManager, pkg: String): Set<String> {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    pkg,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            }
            extractCertSha256Set(info)
        } catch (_: Exception) {
            emptySet()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractCertSha256Set(info: PackageInfo): Set<String> {
        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            when {
                signingInfo == null -> emptyList()
                signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners.toList()
                else -> signingInfo.signingCertificateHistory.toList()
            }
        } else {
            info.signatures?.toList().orEmpty()
        }
        val digest = MessageDigest.getInstance("SHA-256")
        return rawSignatures.map { sig ->
            digest.digest(sig.toByteArray()).joinToString(":") { b -> "%02X".format(b) }
        }.toSet()
    }
}
