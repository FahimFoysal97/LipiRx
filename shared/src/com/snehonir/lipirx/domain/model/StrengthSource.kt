package com.snehonir.lipirx.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Indicates whether pharmaceutical strength was explicitly written or assumed.
 *
 * @property rawValue Serialized string representation ("written", "assumed", "").
 */
@Serializable
enum class StrengthSource(val rawValue: String) {
    @SerialName("written") WRITTEN("written"),
    @SerialName("assumed") ASSUMED("assumed"),
    @SerialName("") NONE("");

    companion object {
        /** Maps string value to [StrengthSource], defaulting to [NONE] if unstated. */
        fun fromValue(value: String): StrengthSource {
            val clean = value.trim().lowercase()
            return entries.firstOrNull { it.rawValue == clean } ?: NONE
        }
    }
}
