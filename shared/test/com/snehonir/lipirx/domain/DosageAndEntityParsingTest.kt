package com.snehonir.lipirx.domain

import com.snehonir.lipirx.data.remote.dto.GeminiEnrichmentDto
import com.snehonir.lipirx.data.remote.dto.GeminiTranscriptionDto
import com.snehonir.lipirx.data.remote.dto.GeminiTwoPassResponse
import com.snehonir.lipirx.data.remote.service.AiServiceUtils
import com.snehonir.lipirx.data.remote.service.CompositeAiService
import com.snehonir.lipirx.domain.agent.koog.RxAgentTools
import com.snehonir.lipirx.domain.model.DosageForm
import com.snehonir.lipirx.domain.model.MedicineItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DosageAndEntityParsingTest {

    private val tools = RxAgentTools(aiService = CompositeAiService(emptyMap()))

    @Test
    fun testPrefixStrippingInEntityNormalization() {
        val items = listOf(
            MedicineItem(medicineName = "Tab. Napa Extra", strengthValue = "500mg"),
            MedicineItem(medicineName = "Cap. Seclo 20", strengthValue = "20mg"),
            MedicineItem(medicineName = "Syr. Basok", strengthValue = "100ml"),
            MedicineItem(medicineName = "Eye Drops Refresh Tears", strengthValue = "10ml")
        )

        val normalized = tools.applyLocalEntityNormalizations(items)
        assertEquals("Napa Extra", normalized[0].medicineName)
        assertEquals("Seclo 20", normalized[1].medicineName)
        assertEquals("Basok", normalized[2].medicineName)
        assertEquals("Refresh Tears", normalized[3].medicineName)
    }

    @Test
    fun testBlankStrengthValueGetsNotStatedNote() {
        val itemWithBlankStrength = listOf(
            MedicineItem(medicineName = "Paracetamol", strengthValue = "")
        )
        val normalized = tools.applyLocalEntityNormalizations(itemWithBlankStrength)
        assertEquals("not stated", normalized[0].strengthNote)
    }

    @Test
    fun testMissingUnitsDefaultsToOneAndTriggersNeedsReview() {
        val missingUnitsItem = listOf(
            MedicineItem(medicineName = "Napa", strengthValue = "500mg", units = 0)
        )
        val normalized = tools.applyLocalEntityNormalizations(missingUnitsItem)
        assertEquals(1, normalized[0].units, "Missing/zero units must default to 1")
        assertTrue(normalized[0].needsReview, "Missing units must trigger pharmacist review")
    }

    @Test
    fun testFormattedStrengthAndQuantity() {
        val item = MedicineItem(
            medicineName = "Amoxicillin",
            strengthValue = "500",
            strengthUnit = "mg",
            units = 21,
            unitType = "capsules"
        )

        assertEquals("500 mg", item.formattedStrength)
        assertEquals("Amoxicillin 500 mg", item.formattedFullName)
        assertEquals("21 capsules", item.formattedQuantity)
    }

    @Test
    fun testMergeTranscriptionAndEnrichmentDosageFields() {
        val transcription = listOf(
            GeminiTranscriptionDto(
                id = 1,
                medicineNameWritten = "Tab Napa",
                genericNameWritten = "Paracetamol",
                dosageForm = "Tablet",
                strengthValue = "500",
                strengthUnit = "mg",
                doseAmount = "1 tablet",
                doseUnit = "tablet",
                frequencyPerDay = 3,
                schedule = "1+1+1",
                instructions = "After meals",
                duration = "7 days",
                units = 21,
                unitType = "tablets",
                totalVolumeNeededMl = null,
                patientAgeGroup = "Adult",
                confidence = "high"
            )
        )

        val enrichment = listOf(
            GeminiEnrichmentDto(
                id = 1,
                brandRecognized = true,
                prescribedBrandFull = "Napa 500mg Tablet",
                genericName = "Paracetamol",
                similarBrands = listOf("Ace", "Fast", "Renova"),
                possibleStrengths = listOf("500mg", "665mg"),
                enrichmentConfidence = "high"
            )
        )

        val merged = AiServiceUtils.mergeTranscriptionAndEnrichment(transcription, enrichment)
        assertEquals(1, merged.size)
        val item = merged[0]

        assertEquals("Tab Napa", item.medicineName)
        assertEquals("Napa 500mg Tablet", item.formattedFullName)
        assertEquals("Paracetamol", item.genericName)
        assertEquals("500", item.strengthValue)
        assertEquals("mg", item.strengthUnit)
        assertEquals("1+1+1", item.schedule)
        assertEquals("After meals", item.instructions)
        assertEquals(21, item.units)
        assertEquals("tablets", item.unitType)
        assertEquals(3, item.frequencyPerDay)
        assertEquals("7 days", item.duration)
        assertEquals(DosageForm.TABLET, item.dosageFormEnum)
        assertTrue(item.brandRecognized)
        assertFalse(item.needsReview)
    }

    @Test
    fun testTwoPassJsonResponseParsing() {
        val rawJson = """
            ```json
            {
              "transcription": [
                {
                  "id": 1,
                  "medicine_name_written": "Tab Napa",
                  "generic_name_written": "Paracetamol",
                  "dosage_form": "tablet",
                  "strength_value": "500",
                  "strength_unit": "mg",
                  "dose_amount": "1",
                  "dose_unit": "tablet",
                  "frequency_per_day": 3,
                  "schedule": "1+1+1",
                  "instructions": "After meal",
                  "duration": "5 days",
                  "units": 15,
                  "unit_type": "tablets",
                  "confidence": "high"
                }
              ],
              "enrichment": [
                {
                  "id": 1,
                  "brand_recognized": true,
                  "generic_name": "Paracetamol",
                  "prescribed_brand_full": "Napa (Beximco) - 500mg",
                  "similar_brands": ["Ace (Square) - 500mg"],
                  "possible_strengths": ["500mg"],
                  "assumed_strength": "500mg",
                  "strength_source": "written",
                  "enrichment_confidence": "high"
                }
              ]
            }
            ```
        """.trimIndent()

        val cleaned = AiServiceUtils.cleanJsonResponse(rawJson)
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        assertTrue(start != -1 && end > start)
        val jsonToDecode = cleaned.substring(start, end + 1)
        val sanitized = AiServiceUtils.sanitizeJsonString(jsonToDecode)

        val jsonParser = kotlinx.serialization.json.Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        val twoPass = jsonParser.decodeFromString<GeminiTwoPassResponse>(sanitized)
        val items = AiServiceUtils.mergeTranscriptionAndEnrichment(
            transcription = twoPass.transcription ?: emptyList(),
            enrichment = twoPass.enrichment ?: emptyList()
        )

        assertEquals(1, items.size)
        assertEquals("Tab Napa", items[0].medicineName)
        assertEquals("Paracetamol", items[0].genericName)
        assertEquals("500", items[0].strengthValue)
        assertEquals("mg", items[0].strengthUnit)
        assertTrue(items[0].brandRecognized)
    }
}
