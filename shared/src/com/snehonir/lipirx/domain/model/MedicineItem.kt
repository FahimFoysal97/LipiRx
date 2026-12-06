package com.snehonir.lipirx.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * Immutable domain model representing a single extracted and enriched prescription medicine item.
 *
 * @property medicineName Brand name written on the prescription image.
 * @property prescribedBrandFull Full normalized brand name from enrichment.
 * @property genericName Active generic chemical composition.
 * @property dosageForm Pharmaceutical form (`tablet`, `capsule`, `syrup`, `drops`, etc.).
 * @property strengthValue Numerical strength value (e.g. "500").
 * @property strengthUnit Unit of strength (e.g. "mg").
 * @property strengthNote Supplementary note if strength was unstated or assumed.
 * @property doseAmount Single intake dose amount written.
 * @property doseUnit Unit of administration for single intake.
 * @property frequencyPerDay Frequency of administration per 24-hour period.
 * @property schedule Intake schedule string (e.g. "1 + 0 + 1 (ac)").
 * @property instructions Directions for administration.
 * @property duration Duration string written on prescription.
 * @property units Total count of dosage units (tablets, capsules, bottles).
 * @property unitType Package unit type (`pcs`, `tablets`, `capsules`, `bottle`).
 * @property totalVolumeNeededMl Calculated liquid volume requirement in ml.
 * @property patientAgeGroup Target age group (`infant`, `child`, `adult`).
 * @property confidence Extraction confidence string (`high`, `medium`, `low`).
 * @property similarBrands List of Bangladeshi brand substitutes.
 * @property brandRecognized True if prescribed brand was verified against DGDA database.
 * @property possibleStrengths Available market strength options for this brand.
 * @property assumedStrength Assumed market strength if unstated on paper.
 * @property strengthSource Source of strength value (`written`, `assumed`).
 * @property possibleMisreading Safety auditor warning text if spelling was ambiguous.
 * @property enrichmentConfidence Confidence of generic/substitute enrichment.
 * @property needsReview Flag indicating pharmacist review is required.
 */
@Serializable
@Immutable
data class MedicineItem(
    val medicineName: String,                    // Mapped from transcription medicine_name_written
    val prescribedBrandFull: String = "",        // Mapped from enrichment prescribed_brand_full
    val genericName: String = "",                // Mapped from enrichment generic_name or transcription generic_name_written
    val dosageForm: String = "",                 // From transcription dosage_form
    val strengthValue: String = "",              // From transcription strength_value
    val strengthUnit: String = "",               // From transcription strength_unit
    val strengthNote: String = "",               // "not stated" if strength_value is empty, else ""
    val doseAmount: String = "",                 // From transcription dose_amount
    val doseUnit: String = "",                   // From transcription dose_unit
    val frequencyPerDay: Int? = null,            // From transcription frequency_per_day
    val schedule: String = "",                   // From transcription schedule
    val instructions: String = "",               // From transcription instructions
    val duration: String = "",                   // From transcription duration
    val units: Int = 1,                          // From transcription units
    val unitType: String = "pcs",                // From transcription unit_type
    val totalVolumeNeededMl: Double? = null,     // From transcription total_volume_needed_ml
    val patientAgeGroup: String = "",            // From transcription patient_age_group
    val confidence: String = "high",             // From transcription confidence ("high", "medium", "low")
    val similarBrands: List<String> = emptyList(),// From enrichment similar_brands
    val brandRecognized: Boolean = false,        // From enrichment brand_recognized
    val possibleStrengths: List<String> = emptyList(), // From enrichment possible_strengths
    val assumedStrength: String = "",            // From enrichment assumed_strength
    val strengthSource: String = "",             // From enrichment strength_source ("written", "assumed", "")
    val possibleMisreading: String = "",         // From enrichment possible_misreading
    val enrichmentConfidence: String = "low",     // From enrichment enrichment_confidence ("high", "medium", "low")
    val needsReview: Boolean = false             // Computed review flag
) {
    // Type-safe enum getters
    val dosageFormEnum: DosageForm get() = DosageForm.fromValue(dosageForm)
    val doseUnitEnum: DoseUnit get() = DoseUnit.fromValue(doseUnit)
    val unitTypeEnum: UnitType get() = UnitType.fromValue(unitType)
    val confidenceEnum: ConfidenceLevel get() = ConfidenceLevel.fromValue(confidence)
    val patientAgeGroupEnum: PatientAgeGroup get() = PatientAgeGroup.fromValue(patientAgeGroup)
    val strengthSourceEnum: StrengthSource get() = StrengthSource.fromValue(strengthSource)
    val enrichmentConfidenceEnum: ConfidenceLevel get() = ConfidenceLevel.fromValue(enrichmentConfidence)

    // Backwards compatibility getters
    val totalTablets: Int get() = units
    val similarBrand: String get() = formattedSimilarBrands

    val formattedStrength: String
        get() = buildString {
            if (strengthValue.isNotBlank()) append(strengthValue)
            if (strengthUnit.isNotBlank()) {
                if (isNotEmpty()) append(" ")
                append(strengthUnit)
            }
        }

    val formattedFullName: String
        get() = prescribedBrandFull.ifBlank {
            buildString {
                append(medicineName)
                if (formattedStrength.isNotBlank()) {
                    append(" $formattedStrength")
                }
            }
        }

    val formattedQuantity: String
        get() = "$units $unitType"

    val formattedSimilarBrands: String
        get() = similarBrands.joinToString(", ")
}
