package com.snehonir.lipirx.domain.agent.koog.dto

import kotlinx.serialization.Serializable

/** Internal DTO for deserializing Generic Substitute Search worker tool outputs. */
@Serializable
internal data class GenericSubstituteDto(
    val id: Int? = null,
    val genericName: String? = null,
    val similarBrands: List<String>? = null
)
