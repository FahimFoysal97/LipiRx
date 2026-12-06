package com.snehonir.lipirx.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Data transfer object representing AI model metadata returned by provider listing endpoints.
 */
@Serializable
data class ModelInfoDto(
    val name: String,
    val displayName: String? = null,
    val description: String? = null,
    val supportedGenerationMethods: List<String>? = null
)
