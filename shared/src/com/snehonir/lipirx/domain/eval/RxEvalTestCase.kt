package com.snehonir.lipirx.domain.eval

import com.snehonir.lipirx.domain.agent.AgentConfig
import com.snehonir.lipirx.domain.agent.RxAgentType
import com.snehonir.lipirx.domain.agent.TranscriptionInput
import com.snehonir.lipirx.domain.model.MedicineItem
import kotlinx.serialization.Serializable

/**
 * Target expected medicine payload for evaluation matching.
 *
 * @property brandName Expected prescription brand name.
 * @property expectedStrength Expected strength string, if applicable.
 * @property expectedGeneric Expected active generic composition, if applicable.
 */
@Serializable
data class ExpectedMedicine(
    val brandName: String,
    val expectedStrength: String = "",
    val expectedGeneric: String = ""
)

/**
 * Benchmark test case model for evaluating multi-agent pipeline extraction accuracy.
 *
 * @property id Unique benchmark test case identifier.
 * @property description Test case description and prescription scenario.
 * @property input Input prescription image and provider configuration.
 * @property initialItems Pre-populated workspace items, if testing intermediate turns.
 * @property agentConfigs Per-agent AI provider/model configurations.
 * @property expectedItemsCount Total expected extracted items count.
 * @property expectedMedicines List of expected target medicine objects.
 * @property maxAllowedTurns Maximum supervisor execution turns permitted for pass status.
 * @property allowPharmacistSuspension Whether suspension at the Pharmacist Approval Gate is allowed for pass status.
 */
data class RxEvalTestCase(
    val id: String,
    val description: String,
    val input: TranscriptionInput,
    val initialItems: List<MedicineItem> = emptyList(),
    val agentConfigs: Map<RxAgentType, AgentConfig> = emptyMap(),
    val expectedItemsCount: Int,
    val expectedMedicines: List<ExpectedMedicine>,
    val maxAllowedTurns: Int = 6,
    val allowPharmacistSuspension: Boolean = true
)
