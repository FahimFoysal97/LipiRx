package com.snehonir.lipirx.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Data transfer object for OpenAI model listing responses. */
@Serializable
internal data class OpenAiModelsListResponse(
    val data: List<OpenAiModelDto>? = null
)

/** Data transfer object for individual OpenAI models. */
@Serializable
internal data class OpenAiModelDto(
    val id: String,
    @SerialName("input_modalities") val inputModalities: List<String>? = null
)
