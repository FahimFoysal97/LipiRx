package com.snehonir.lipirx.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Normalized patient age group categories (`infant`, `child`, `adult`).
 *
 * @property rawValue Serialized string representation.
 */
@Serializable
enum class PatientAgeGroup(val rawValue: String) {
    @SerialName("infant") INFANT("infant"),
    @SerialName("child") CHILD("child"),
    @SerialName("adult") ADULT("adult"),
    @SerialName("") UNKNOWN("");

    companion object {
        /** Maps string value to [PatientAgeGroup], defaulting to [UNKNOWN] if unstated. */
        fun fromValue(value: String): PatientAgeGroup {
            val clean = value.trim().lowercase()
            return entries.firstOrNull { it.rawValue == clean } ?: UNKNOWN
        }
    }
}
