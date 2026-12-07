package com.example.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.model.DEFAULT_GITHUB_REPO
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val publishedAt: String
)

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val progressPercent: Int,
        val indeterminate: Boolean,
        val downloadId: Long
    ) : ApkDownloadState

    data class NeedsInstallPermission(
        val filePath: String,
        val contentUri: Uri
    ) : ApkDownloadState

    data class ReadyToInstall(
        val filePath: String,
        val contentUri: Uri
    ) : ApkDownloadState

    data class Error(val message: String) : ApkDownloadState
}

data class DownloadPollSnapshot(
    val status: Int,
    val progressPercent: Int,
    val indeterminate: Boolean,
    val reason: Int
)

object GitHubUpdateManager {

    private val NON_DIGIT_REGEX = Regex("[^0-9.]")

    fun isPlaceholderRepo(repoSlug: String): Boolean {
        val clean = repoSlug.trim()
        return clean.isBlank() ||
            clean.contains("NOMBRE_DE_TU_REPO", ignoreCase = true) ||
            !clean.contains('/')
    }

    fun normalizeVersionSegments(version: String): List<Int> {
        val cleaned = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .replace(NON_DIGIT_REGEX, "")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.')
            .filter { it.isNotBlank() }
            .map { it.toIntOrNull() ?: 0 }
    }

    fun compareVersions(first: String, second: String): Int {
        val a = normalizeVersionSegments(first)
        val b = normalizeVersionSegments(second)
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun effectiveInstalledVersion(
        currentVersionName: String,
        savedInstalledVersion: String
    ): String {
        if (savedInstalledVersion.isBlank()) return currentVersionName
        return if (compareVersions(savedInstalledVersion, currentVersionName) >= 0) {
            savedInstalledVersion
        } else {
            currentVersionName
        }
    }

    fun isNewerThanInstalled(
        remoteTag: String,
        currentVersionName: String,
        savedInstalledVersion: String
    ): Boolean {
        if (normalizeVersionSegments(remoteTag).isEmpty()) return false
        val newerThanBuild = compareVersions(remoteTag, currentVersionName) > 0
        val newerThanSaved = if (savedInstalledVersion.isBlank()) {
            true
        } else {
            compareVersions(remoteTag, savedInstalledVersion) > 0
        }
        return newerThanBuild && newerThanSaved
    }

    fun parseLatestReleaseJson(json: String): GitHubReleaseInfo? {
        return runCatching {
            val root = JSONObject(json)
            val tagName = root.optString("tag_name", "").trim()
            if (tagName.isBlank()) return null

            val assets = root.optJSONArray("assets")
            var chosenUrl = ""
            var chosenName = "app-debug.apk"
            var chosenSize = 0L

            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    val size = asset.optLong("size", 0L)
                    if (name.equals("app-debug.apk", ignoreCase = true) && url.isNotBlank()) {
                        chosenName = name
                        chosenUrl = url
                        chosenSize = size
                        break
                    }
                    if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank() && chosenUrl.isBlank()) {
                        chosenName = name
                        chosenUrl = url
                        chosenSize = size
                    }
                }
            }

            if (chosenUrl.isBlank()) return null

            val rawTitle = root.optString("name", "").trim().ifBlank { "EndoCare $tagName" }
            val rawNotes = root.optString("body", "").trim()
                .ifBlank { "Mejoras de estabilidad, diseño y cuidado continuo para tu bienestar." }
            val publishedAt = root.optString("published_at", "").take(10)

            GitHubReleaseInfo(
                tagName = tagName,
                title = rawTitle,
                notes = rawNotes,
                apkDownloadUrl = chosenUrl,
                apkFileName = chosenName,
                apkSizeBytes = chosenSize,
                publishedAt = publishedAt
            )
        }.getOrNull()
    }

    fun fetchLatestRelease(repoSlug: String = DEFAULT_GITHUB_REPO): Result<GitHubReleaseInfo> {
        val cleanSlug = repoSlug.trim().removePrefix("https://github.com/").trim('/')
        if (isPlaceholderRepo(cleanSlug)) {
            return Result.failure(
                IllegalStateException(
                    "Configura el nombre real de tu repositorio en GitHub (reemplaza NOMBRE_DE_TU_REPO)."
                )
            )
        }
        val parts = cleanSlug.split('/').filter { it.isNotBlank() }
        if (parts.size != 2) {
            return Result.failure(
                IllegalArgumentException("Usa el formato usuario/repositorio en GitHub.")
            )
        }

        val apiUrl = "https://api.github.com/repos/${parts[0]}/${parts[1]}/releases/latest"
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "EndoCare-Android")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_OK) {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val parsed = parseLatestReleaseJson(body)
                if (parsed != null) {
                    Result.success(parsed)
                } else {
                    Result.failure(
                        IllegalStateException("El último release no contiene un archivo APK adjunto.")
                    )
                }
            } else if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                Result.failure(
                    IllegalStateException("No se encontró el repositorio o aún no tiene Releases publicados.")
                )
            } else {
                Result.failure(
                    IllegalStateException("GitHub respondió con código $code al buscar actualizaciones.")
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "No se pudo conectar con GitHub. Verifica tu conexión."
                )
            )
        } finally {
            connection?.disconnect()
        }
    }

    fun targetApkFile(context: Context, release: GitHubReleaseInfo): File {
        val safeTag = release.tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "EndoCare-$safeTag.apk")
    }

    fun downloadApkDirectFast(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (percent: Int, indeterminate: Boolean) -> Unit
    ): Result<File> {
        val targetFile = targetApkFile(context, release)
        if (targetFile.exists() &&
            targetFile.length() > 100_000L &&
            (release.apkSizeBytes <= 0L || targetFile.length() == release.apkSizeBytes)
        ) {
            onProgress(100, false)
            return Result.success(targetFile)
        }

        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
        if (tempFile.exists()) tempFile.delete()

        var currentUrl = release.apkDownloadUrl
        var redirects = 0
        var connection: HttpURLConnection? = null

        return try {
            while (true) {
                connection?.disconnect()
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 8_000
                    readTimeout = 18_000
                    setRequestProperty("User-Agent", "EndoCare-Android")
                    setRequestProperty("Accept", "application/octet-stream, */*")
                }
                val status = connection.responseCode
                if (status in listOf(
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308
                    )
                ) {
                    val location = connection.getHeaderField("Location")
                        ?: error("Redirección sin destino al descargar el APK.")
                    if (++redirects > 6) error("Demasiadas redirecciones al descargar el APK.")
                    currentUrl = URL(URL(currentUrl), location).toString()
                    continue
                }
                if (status != HttpURLConnection.HTTP_OK) {
                    error("Error HTTP $status al descargar el instalador.")
                }
                break
            }

            val totalBytes = connection!!.contentLengthLong.takeIf { it > 0L }
                ?: release.apkSizeBytes.takeIf { it > 0L }
                ?: -1L
            val indeterminate = totalBytes <= 0L
            onProgress(0, indeterminate)

            val buffer = ByteArray(64 * 1024)
            var downloaded = 0L
            var lastPercent = -1
            var lastEmitMs = 0L

            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    while (true) {
                        if (Thread.currentThread().isInterrupted) {
                            error("Descarga interrumpida.")
                        }
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        val percent = if (totalBytes > 0L) {
                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else 0
                        if (percent != lastPercent || now - lastEmitMs >= 120L) {
                            lastPercent = percent
                            lastEmitMs = now
                            onProgress(percent, indeterminate)
                        }
                    }
                    output.flush()
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(100, false)
            Result.success(targetFile)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "No se pudo descargar el instalador APK."
                )
            )
        } finally {
            connection?.disconnect()
        }
    }

    fun enqueueApkDownload(context: Context, release: GitHubReleaseInfo): Long {
        val targetFile = targetApkFile(context, release)
        if (targetFile.exists()) {
            targetFile.delete()
        }

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(release.apkDownloadUrl)).apply {
            setTitle("EndoCare ${release.tagName}")
            setDescription("Descargando actualización de EndoCare...")
            setMimeType("application/vnd.android.package-archive")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
            setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                targetFile.name
            )
        }
        return dm.enqueue(request)
    }

    fun queryDownloadSnapshot(context: Context, downloadId: Long): DownloadPollSnapshot? {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterById(downloadId)
        dm.query(query)?.use { cursor ->
            if (!cursor.moveToFirst()) return null
            val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val bytesIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)

            val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_FAILED
            val downloaded = if (bytesIdx >= 0) cursor.getLong(bytesIdx) else 0L
            val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
            val reason = if (reasonIdx >= 0) cursor.getInt(reasonIdx) else 0

            val indeterminate = total <= 0L
            val percent = if (total > 0L) {
                ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
            } else 0

            return DownloadPollSnapshot(
                status = status,
                progressPercent = percent,
                indeterminate = indeterminate,
                reason = reason
            )
        }
        return null
    }

    fun getFileProviderUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallApkIntent(apkUri: Uri): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
