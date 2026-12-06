package com.snehonir.lipirx.domain.update

import kotlinx.serialization.Serializable

/**
 * Data container representing GitHub Release update details and APK asset URLs.
 *
 * @property versionName Remote release version string.
 * @property releaseNotes Release changelog notes text.
 * @property apkDownloadUrl Download URL for APK release asset.
 * @property sha256DownloadUrl Download URL for SHA-256 checksum file, if available.
 * @property apkFileName Target APK filename.
 */
@Serializable
data class UpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val sha256DownloadUrl: String? = null,
    val apkFileName: String = "LipiRx-v$versionName.apk"
)

/**
 * State representation for in-app self-updater workflows.
 */
sealed interface UpdateState {
    /** Update state is idle. */
    data object Idle : UpdateState

    /** Actively querying GitHub Releases API. */
    data object Checking : UpdateState

    /** Application is up to date. */
    data object UpToDate : UpdateState

    /** New application release version is available. */
    data class Available(val updateInfo: UpdateInfo) : UpdateState

    /** Actively downloading APK release binary. */
    data class Downloading(
        val updateInfo: UpdateInfo,
        val progress: Float,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : UpdateState

    /** APK downloaded but requires package install settings permission. */
    data class NeedsInstallPermission(val updateInfo: UpdateInfo, val apkPath: String) : UpdateState

    /** APK downloaded and ready for package installer launch. */
    data class ReadyToInstall(val updateInfo: UpdateInfo, val apkPath: String) : UpdateState

    /** Update check or download failed. */
    data class Error(val message: String) : UpdateState
}
