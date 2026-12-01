package com.smarthub.launcher.data.model

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val bodyNotes: String,
    val publishedAtIso: String,
    val htmlUrl: String,
    val apkAssetName: String,
    val apkAssetApiUrl: String,
    val apkBrowserDownloadUrl: String,
    val apkSizeBytes: Long,
)

data class AppUpdateState(
    val repoSlug: String = DEFAULT_REPO_SLUG,
    val githubToken: String = "",
    val currentVersionName: String = "",
    val currentVersionCode: Int = 0,
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val latestRelease: GitHubReleaseInfo? = null,
    val isUpdateAvailable: Boolean = false,
    val downloadedApkPath: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastCheckedAtMillis: Long = 0L,
) {
    companion object {
        const val DEFAULT_REPO_SLUG = "kmartel360/smart-hub-launcher"
    }
}
