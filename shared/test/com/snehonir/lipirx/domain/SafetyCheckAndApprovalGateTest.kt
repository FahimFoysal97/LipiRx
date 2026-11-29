package com.snehonir.lipirx.domain

import com.snehonir.lipirx.data.remote.service.CompositeAiService
import com.snehonir.lipirx.domain.agent.AgentExecutionRecord
import com.snehonir.lipirx.domain.agent.PipelineFailureReason
import com.snehonir.lipirx.domain.agent.RxAgentType
import com.snehonir.lipirx.domain.agent.RxSupervisorAgent
import com.snehonir.lipirx.domain.agent.SupervisorState
import com.snehonir.lipirx.domain.agent.TranscriptionInput
import com.snehonir.lipirx.domain.agent.koog.RxAgentTools
import com.snehonir.lipirx.domain.model.AiProvider
import com.snehonir.lipirx.domain.model.ClinicalApprovalReasons
import com.snehonir.lipirx.domain.model.MedicineItem
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SafetyCheckAndApprovalGateTest {

    private val tools = RxAgentTools(aiService = CompositeAiService(emptyMap()))
    private val supervisorAgent = RxSupervisorAgent(aiService = null)

    @Test
    fun testSafetyRulesPreserveNeedsReviewFlag() {
        val auditedItems = listOf(
            MedicineItem(
                medicineName = "Napa Extra",
                confidence = "high",
                enrichmentConfidence = "high",
                needsReview = true // Flagged by AI Safety Auditor (e.g. contraindication)
            )
        )

        val processed = tools.applyLocalSafetyRules(auditedItems)
        assertTrue(processed[0].needsReview, "Auditor's needsReview=true must never be silently overwritten or downgraded")
    }

    @Test
    fun testLowConfidenceTriggersNeedsReview() {
        val lowConfItem = listOf(
            MedicineItem(medicineName = "Unclear Name", confidence = "low", needsReview = false)
        )
        val processed = tools.applyLocalSafetyRules(lowConfItem)
        assertTrue(processed[0].needsReview, "Low confidence item must trigger needsReview")
    }

    @Test
    fun testPossibleMisreadingTriggersNeedsReview() {
        val misreadingItem = listOf(
            MedicineItem(medicineName = "Ambiguous Brand", possibleMisreading = "Possible misreading of dosage", needsReview = false)
        )
        val processed = tools.applyLocalSafetyRules(misreadingItem)
        assertTrue(processed[0].needsReview, "Possible misreading must trigger needsReview")
    }

    @Test
    fun testHighVolumeUnitsTriggersNeedsReview() {
        val highVolumeItem = listOf(
            MedicineItem(medicineName = "Paracetamol", units = 250, needsReview = false)
        )
        val processed = tools.applyLocalSafetyRules(highVolumeItem)
        assertTrue(processed[0].needsReview, "High volume (>200 units) must trigger needsReview for safety verification")
    }

    @Test
    fun testSafeItemDoesNotTriggerNeedsReview() {
        val safeItem = listOf(
            MedicineItem(
                medicineName = "Seclo 20",
                strengthValue = "20",
                strengthUnit = "mg",
                units = 14,
                confidence = "high",
                enrichmentConfidence = "high",
                needsReview = false
            )
        )
        val processed = tools.applyLocalSafetyRules(safeItem)
        assertFalse(processed[0].needsReview, "Normal safe item should not trigger review")
    }

    @Test
    fun testMergeParallelResultsPreservesNeedsReview() {
        val baseItems = listOf(
            MedicineItem(medicineName = "Napa Extra", needsReview = false)
        )
        val genericResult = Result.success(listOf(
            MedicineItem(medicineName = "Napa Extra", genericName = "Paracetamol + Caffeine", needsReview = false)
        ))
        val safetyResult = Result.success(listOf(
            MedicineItem(medicineName = "Napa Extra", needsReview = true)
        ))

        val merged = tools.mergeParallelResults(baseItems, listOf(genericResult, safetyResult))
        assertEquals(1, merged.size)
        assertEquals("Paracetamol + Caffeine", merged[0].genericName)
        assertTrue(merged[0].needsReview, "Merged item must preserve needsReview from parallel safety auditor")
    }

    @Test
    fun testSupervisorEnforcesPharmacistApprovalGateWhenNeedsReview() = runBlocking {
        val state = SupervisorState(
            input = TranscriptionInput(
                imageByteArray = byteArrayOf(1),
                selectedModel = "gemini-2.0-flash",
                provider = AiProvider.Gemini
            ),
            items = listOf(
                MedicineItem(medicineName = "Flagged Drug", needsReview = true)
            ),
            history = listOf(
                AgentExecutionRecord(agentType = RxAgentType.TRANSCRIPTION, reasoning = "OCR done", feedbackPrompt = "", itemCount = 1),
                AgentExecutionRecord(agentType = RxAgentType.ENTITY_PARSER, reasoning = "Entities parsed", feedbackPrompt = "", itemCount = 1),
                AgentExecutionRecord(agentType = RxAgentType.GENERIC_SUBSTITUTE, reasoning = "Substitutes found", feedbackPrompt = "", itemCount = 1),
                AgentExecutionRecord(agentType = RxAgentType.SAFETY_AUDITOR, reasoning = "Audit done", feedbackPrompt = "", itemCount = 1)
            ),
            safetyAudited = true,
            entityParsed = true
        )

        val decision = supervisorAgent.decideNextStep(state)
        assertTrue(decision.isSuspendedForApproval, "Supervisor must suspend for pharmacist approval when items need review")
        assertEquals(ClinicalApprovalReasons.FLAGGED_ITEMS_VERIFICATION, decision.approvalReason)
        assertFalse(decision.isFinished, "Suspended prescription cannot be marked finished")
    }

    @Test
    fun testSupervisorEnforcesPharmacistApprovalGateWhenWorkerFailsMaxAttempts() = runBlocking {
        val state = SupervisorState(
            input = TranscriptionInput(
                imageByteArray = byteArrayOf(1),
                selectedModel = "gemini-2.0-flash",
                provider = AiProvider.Gemini
            ),
            items = listOf(MedicineItem(medicineName = "Napa Extra")),
            history = listOf(
                AgentExecutionRecord(agentType = RxAgentType.SAFETY_AUDITOR, reasoning = "Fail 1", feedbackPrompt = "", itemCount = 1, failureReason = PipelineFailureReason.NetworkTimeout("Timeout")),
                AgentExecutionRecord(agentType = RxAgentType.SAFETY_AUDITOR, reasoning = "Fail 2", feedbackPrompt = "", itemCount = 1, failureReason = PipelineFailureReason.NetworkTimeout("Timeout")),
                AgentExecutionRecord(agentType = RxAgentType.SAFETY_AUDITOR, reasoning = "Fail 3", feedbackPrompt = "", itemCount = 1, failureReason = PipelineFailureReason.NetworkTimeout("Timeout"))
            )
        )

        val decision = supervisorAgent.decideNextStep(state)
        assertTrue(decision.isSuspendedForApproval, "Supervisor must suspend for pharmacist review when worker agent exceeds max attempts")
        assertNotNull(decision.approvalReason)
    }
}
