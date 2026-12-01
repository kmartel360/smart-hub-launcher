package com.smarthub.launcher.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.BuildConfig
import com.smarthub.launcher.data.model.AppUpdateState
import com.smarthub.launcher.data.model.GitHubReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

private val Context.appUpdateStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_app_update")

/**
 * Pure-Kotlin helpers for GitHub Releases JSON parsing, Semantic Versioning comparison,
 * and repo slug normalization.
 */
object AppUpdateProtocol {
    private val SEMVER_REGEX = Regex("""(\d+)\.(\d+)(?:\.(\d+))?""")

    fun normalizeRepoSlug(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        return trimmed.ifBlank { AppUpdateState.DEFAULT_REPO_SLUG }
    }

    fun parseSemVerTriple(version: String): Triple<Int, Int, Int>? {
        val match = SEMVER_REGEX.find(version) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: 0
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        return Triple(major, minor, patch)
    }

    /**
     * Returns true when [remoteTag] represents a strictly newer SemVer than [currentVersion].
     */
    fun isRemoteNewer(currentVersion: String, remoteTag: String): Boolean {
        val cur = parseSemVerTriple(currentVersion) ?: return false
        val rem = parseSemVerTriple(remoteTag) ?: return false
        if (rem.first != cur.first) return rem.first > cur.first
        if (rem.second != cur.second) return rem.second > cur.second
        return rem.third > cur.third
    }

    fun parseReleaseJson(jsonString: String): GitHubReleaseInfo? {
        if (jsonString.isBlank()) return null
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return null
        val tag = root.optString("tag_name").trim()
        if (tag.isEmpty()) return null

        val assets = root.optJSONArray("assets")
        var apkAsset: JSONObject? = null
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkAsset = asset
                    break
                }
            }
        }
        val chosen = apkAsset ?: return null

        return GitHubReleaseInfo(
            tagName = tag,
            releaseName = root.optString("name").trim().ifBlank { tag },
            bodyNotes = root.optString("body").trim(),
            publishedAtIso = root.optString("published_at").trim(),
            htmlUrl = root.optString("html_url").trim(),
            apkAssetName = chosen.optString("name").trim(),
            apkAssetApiUrl = chosen.optString("url").trim(),
            apkBrowserDownloadUrl = chosen.optString("browser_download_url").trim(),
            apkSizeBytes = chosen.optLong("size", 0L).coerceAtLeast(0L),
        )
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}

/**
 * Self-updating OTA manager backed by GitHub Releases.
 * Supports both public repos (no token) and private repos (fine-grained PAT with Contents: Read-only).
 */
class AppUpdateRepository(private val context: Context) {

    private object Keys {
        val REPO_SLUG = stringPreferencesKey("github_repo_slug")
        val GITHUB_TOKEN = stringPreferencesKey("github_pat_token")
    }

    private val _state = MutableStateFlow(
        AppUpdateState(
            currentVersionName = BuildConfig.VERSION_NAME,
            currentVersionCode = BuildConfig.VERSION_CODE,
        ),
    )
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    suspend fun initialize() {
        val prefs = context.appUpdateStore.data.first()
        val slug = AppUpdateProtocol.normalizeRepoSlug(prefs[Keys.REPO_SLUG].orEmpty())
        val token = prefs[Keys.GITHUB_TOKEN].orEmpty().trim()
        _state.update {
            it.copy(
                repoSlug = slug,
                githubToken = token,
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE,
            )
        }
    }

    suspend fun saveConfig(repoSlug: String, githubToken: String) {
        val cleanSlug = AppUpdateProtocol.normalizeRepoSlug(repoSlug)
        val cleanToken = githubToken.trim()
        context.appUpdateStore.edit { prefs ->
            prefs[Keys.REPO_SLUG] = cleanSlug
            prefs[Keys.GITHUB_TOKEN] = cleanToken
        }
        _state.update {
            it.copy(
                repoSlug = cleanSlug,
                githubToken = cleanToken,
                errorMessage = null,
            )
        }
    }

    suspend fun checkForUpdates(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val cfg = _state.value
        val slug = AppUpdateProtocol.normalizeRepoSlug(cfg.repoSlug)
        val token = cfg.githubToken.trim()

        _state.update {
            it.copy(
                isChecking = true,
                errorMessage = null,
                statusMessage = "Checking GitHub Releases ($slug)...",
            )
        }

        val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
        val (code, body) = runCatching {
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "SmartHubLauncher/${BuildConfig.VERSION_NAME}")
                if (token.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
            val respCode = conn.responseCode
            val stream = if (respCode in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            conn.disconnect()
            respCode to text
        }.getOrDefault(0 to "")

        if (code == 404) {
            val msg = if (token.isBlank()) {
                "Repo is private or has no release yet — add a GitHub Read-Only Token below."
            } else {
                "No published GitHub Release found for $slug (or token lacks Contents: Read access)."
            }
            _state.update {
                it.copy(
                    isChecking = false,
                    errorMessage = msg,
                    statusMessage = null,
                    lastCheckedAtMillis = System.currentTimeMillis(),
                )
            }
            return@withContext false to msg
        }

        if (code == 401 || code == 403) {
            val msg = "GitHub rejected the token (HTTP $code) — check your PAT permissions."
            _state.update {
                it.copy(
                    isChecking = false,
                    errorMessage = msg,
                    statusMessage = null,
                    lastCheckedAtMillis = System.currentTimeMillis(),
                )
            }
            return@withContext false to msg
        }

        if (code !in 200..299) {
            val msg = if (code == 0) "Network unreachable — check tablet Wi-Fi." else "GitHub returned HTTP $code."
            _state.update {
                it.copy(
                    isChecking = false,
                    errorMessage = msg,
                    statusMessage = null,
                    lastCheckedAtMillis = System.currentTimeMillis(),
                )
            }
            return@withContext false to msg
        }

        val release = AppUpdateProtocol.parseReleaseJson(body)
        if (release == null) {
            val msg = "Latest GitHub Release has no .apk asset attached."
            _state.update {
                it.copy(
                    isChecking = false,
                    errorMessage = msg,
                    statusMessage = null,
                    lastCheckedAtMillis = System.currentTimeMillis(),
                )
            }
            return@withContext false to msg
        }

        val newer = AppUpdateProtocol.isRemoteNewer(BuildConfig.VERSION_NAME, release.tagName)
        val statusMsg = if (newer) {
            "Update available: ${release.tagName} (${AppUpdateProtocol.formatBytes(release.apkSizeBytes)})"
        } else {
            "Up to date (${release.tagName} matches installed v${BuildConfig.VERSION_NAME})"
        }

        _state.update {
            it.copy(
                isChecking = false,
                latestRelease = release,
                isUpdateAvailable = newer,
                statusMessage = statusMsg,
                errorMessage = null,
                lastCheckedAtMillis = System.currentTimeMillis(),
            )
        }
        true to statusMsg
    }

    /**
     * Downloads the APK asset from GitHub Releases into app cache/updates/, properly handling
     * private-repo `Accept: application/octet-stream` + `302` redirect to unsigned CDN without
     * forwarding the GitHub Authorization header to S3.
     */
    suspend fun downloadLatestApk(): Pair<File?, String> = withContext(Dispatchers.IO) {
        val current = _state.value
        val release = current.latestRelease
            ?: return@withContext null to "Check for updates first"
        val token = current.githubToken.trim()

        _state.update {
            it.copy(
                isDownloading = true,
                downloadProgress = 0f,
                errorMessage = null,
                statusMessage = "Downloading ${release.apkAssetName}...",
            )
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Remove older cached APKs to keep storage tidy
        updatesDir.listFiles()?.forEach { old -> old.delete() }
        val targetFile = File(updatesDir, release.apkAssetName.ifBlank { "smart-hub-launcher-update.apk" })

        val result = runCatching {
            val initialUrl = if (token.isNotBlank() && release.apkAssetApiUrl.isNotBlank()) {
                release.apkAssetApiUrl
            } else {
                release.apkBrowserDownloadUrl.ifBlank { release.apkAssetApiUrl }
            }

            // Step 1: Request asset URL with redirect handling off so we don't leak GitHub PAT to S3
            var activeUrl = initialUrl
            var sendAuth = token.isNotBlank() && initialUrl.contains("api.github.com")
            var conn: HttpURLConnection? = null

            repeat(4) {
                val c = (URL(activeUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "SmartHubLauncher/${BuildConfig.VERSION_NAME}")
                    if (sendAuth) {
                        setRequestProperty("Accept", "application/octet-stream")
                        setRequestProperty("Authorization", "Bearer $token")
                    }
                }
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location").orEmpty()
                    c.disconnect()
                    if (loc.isBlank()) throw IllegalStateException("Empty redirect location from GitHub")
                    activeUrl = loc
                    // Drop Authorization header once redirected off api.github.com (e.g., AWS S3 CDN)
                    sendAuth = loc.contains("api.github.com")
                } else {
                    conn = c
                    return@repeat
                }
            }

            val finalConn = conn ?: throw IllegalStateException("Too many redirects downloading APK")
            val finalCode = finalConn.responseCode
            if (finalCode !in 200..299) {
                finalConn.disconnect()
                throw IllegalStateException("Download failed with HTTP $finalCode")
            }

            val totalBytes = finalConn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            BufferedInputStream(finalConn.inputStream).use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var lastReport = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (totalBytes > 0L && now - lastReport >= 120L) {
                            lastReport = now
                            val frac = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            _state.update { it.copy(downloadProgress = frac) }
                        }
                    }
                    output.flush()
                }
            }
            finalConn.disconnect()
            targetFile
        }

        result.fold(
            onSuccess = { file ->
                _state.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        downloadedApkPath = file.absolutePath,
                        statusMessage = "Downloaded ${release.tagName} — ready to install",
                        errorMessage = null,
                    )
                }
                file to "Downloaded ${release.tagName}"
            },
            onFailure = { err ->
                targetFile.delete()
                val msg = err.message ?: "APK download failed"
                _state.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f,
                        errorMessage = msg,
                        statusMessage = null,
                    )
                }
                null to msg
            },
        )
    }

    fun canRequestPackageInstalls(): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun createUnknownAppSourcesIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
