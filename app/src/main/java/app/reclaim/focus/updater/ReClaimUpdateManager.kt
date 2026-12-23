package app.reclaim.focus.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReClaimUpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val htmlUrl: String,
    val isNewer: Boolean
)

/**
 * Clean zero-dependency GitHub Releases updater modeled after Graphite's AppUpdateManager.
 * Checks https://github.com/ayushmanchakraborty254-create/Reclaim/releases/latest
 */
object ReClaimUpdateManager {
    const val GITHUB_REPO = "ayushmanchakraborty254-create/Reclaim"
    private const val API_LATEST_URL = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"
    private const val RAW_VERSION_URL = "https://raw.githubusercontent.com/$GITHUB_REPO/main/version.json"

    suspend fun checkForUpdates(context: Context): Result<ReClaimUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val currentCode = getCurrentVersionCode(context)
            val currentName = getCurrentVersionName(context)

            // 1. Try version.json first (fast), fall back to GitHub Releases API
            val versionJson = runCatching { fetchText(RAW_VERSION_URL) }.getOrNull()
            if (versionJson != null) {
                val o = JSONObject(versionJson)
                val latestName = o.optString("versionName", currentName)
                val latestCode = o.optInt("versionCode", currentCode)
                val notes = o.optString("releaseNotes", "Bug fixes and improvements.")
                val apkUrl = o.optString(
                    "apkUrl",
                    "https://raw.githubusercontent.com/$GITHUB_REPO/main/releases/ReClaim.apk"
                )
                return@runCatching ReClaimUpdateInfo(
                    versionName = latestName,
                    versionCode = latestCode,
                    releaseNotes = notes,
                    apkDownloadUrl = apkUrl,
                    htmlUrl = "https://github.com/$GITHUB_REPO/releases/latest",
                    isNewer = latestCode > currentCode || isSemverNewer(latestName, currentName)
                )
            }

            // 2. Fallback: GitHub Releases API
            val raw = fetchText(API_LATEST_URL)
            val release = JSONObject(raw)
            val tag = release.optString("tag_name", "").removePrefix("v")
            val body = release.optString("body", "Latest ReClaim release.")
            val htmlUrl = release.optString("html_url", "https://github.com/$GITHUB_REPO/releases")
            val assets = release.optJSONArray("assets")
            var apkUrl = htmlUrl
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name", "").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", htmlUrl)
                        break
                    }
                }
            }
            ReClaimUpdateInfo(
                versionName = tag.ifBlank { currentName },
                versionCode = 0,
                releaseNotes = body,
                apkDownloadUrl = apkUrl,
                htmlUrl = htmlUrl,
                isNewer = tag.isNotBlank() && isSemverNewer(tag, currentName)
            )
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(dir, "ReClaim-latest.apk")
            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 120_000
                setRequestProperty("Accept", "application/octet-stream")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) {
                error("Download failed (HTTP ${conn.responseCode})")
            }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var read: Int
                    var downloaded = 0L
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress(((downloaded * 100L) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
            withContext(Dispatchers.Main) {
                installApk(context, outFile)
            }
            outFile
        }
    }

    private fun installApk(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun fetchText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ReClaim-Android-Updater")
        }
        try {
            if (conn.responseCode !in 200..299) {
                error("HTTP ${conn.responseCode}")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun getCurrentVersionCode(context: Context): Int {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode.toInt() else @Suppress("DEPRECATION") info.versionCode
    }

    private fun getCurrentVersionName(context: Context): String {
        return context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0"
    }

    private fun isSemverNewer(latest: String, current: String): Boolean {
        val a = latest.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val b = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }
}
