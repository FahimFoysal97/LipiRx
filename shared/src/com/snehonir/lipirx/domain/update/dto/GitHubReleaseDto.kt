package com.snehonir.lipirx.domain.update.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Data transfer object for parsing GitHub Releases API payloads. */
@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String? = null,
    val name: String? = null,
    val body: String? = null,
    val assets: List<GitHubAssetDto>? = null
)

/** Data transfer object for GitHub release assets. */
@Serializable
data class GitHubAssetDto(
    val name: String? = null,
    @SerialName("browser_download_url") val browserDownloadUrl: String? = null
)
