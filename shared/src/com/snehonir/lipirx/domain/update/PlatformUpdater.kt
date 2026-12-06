package com.snehonir.lipirx.domain.update

/** Platform-specific in-app update installer and APK downloader contract. */
interface PlatformUpdater {
    /** Returns current application version name string. */
    fun getAppVersionName(): String

    /** Downloads APK release asset file with progress reporting. */
    suspend fun downloadApk(
        downloadUrl: String,
        targetFileName: String,
        onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): Result<String>

    /** Calculates SHA-256 hash checksum of downloaded file. */
    suspend fun calculateSha256(filePath: String): String?

    /** Checks whether application has package install permission. */
    fun canRequestPackageInstalls(): Boolean

    /** Opens system package install settings screen. */
    fun openInstallPermissionSettings()

    /** Triggers native package installer for downloaded APK. */
    fun installApk(filePath: String): Result<Unit>

    /** Clears cached update installer files. */
    fun clearUpdateCache()

    /** Returns absolute file path of cached APK, or null. */
    fun getCachedApkPath(fileName: String): String?
}
