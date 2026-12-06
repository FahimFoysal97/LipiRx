package com.snehonir.lipirx.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Extraction and safety audit confidence levels for parsed medicine entities.
 *
 * @property rawValue Serialized string representation ("high", "medium", "low").
 */
@Serializable
enum class ConfidenceLevel(val rawValue: String) {
    /** High extraction confidence; no discrepancies detected. */
    @SerialName("high") HIGH("high"),

    /** Medium extraction confidence; minor ambiguity in handwriting or strength. */
    @SerialName("medium") MEDIUM("medium"),

    /** Low extraction confidence; requires mandatory pharmacist review. */
    @SerialName("low") LOW("low");

    /** True if extraction confidence is high. */
    val isHigh: Boolean get() = this == HIGH

    /** True if extraction confidence is low. */
    val isLow: Boolean get() = this == LOW

    companion object {
        /** Maps string value to [ConfidenceLevel], defaulting to [LOW] if unknown. */
        fun fromValue(value: String): ConfidenceLevel {
            val clean = value.trim().lowercase()
            return entries.firstOrNull { it.rawValue == clean } ?: LOW
        }
    }
}
