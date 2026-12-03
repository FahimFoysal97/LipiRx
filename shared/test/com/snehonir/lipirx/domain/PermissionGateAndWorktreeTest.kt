package com.snehonir.lipirx.domain

import com.snehonir.lipirx.common.AppConstants
import com.snehonir.lipirx.domain.agent.PermissionGate
import com.snehonir.lipirx.domain.agent.PolicyDecision
import com.snehonir.lipirx.domain.agent.RxAgentType
import com.snehonir.lipirx.domain.agent.SupervisorConstants
import com.snehonir.lipirx.domain.agent.TaskForkMerger
import com.snehonir.lipirx.domain.model.MedicineItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PermissionGateAndWorktreeTest {

    @Test
    fun testToolExecutionTurnLimitPolicy() {
        val decision = PermissionGate.evaluateToolExecution(
            agentType = RxAgentType.ENTITY_PARSER,
            items = emptyList(),
            attemptCount = 1,
            turnCount = AppConstants.MAX_SUPERVISOR_TURNS
        )
        assertTrue(decision is PolicyDecision.RequirePharmacistApproval)
    }

    @Test
    fun testToolExecutionAttemptCapPolicy() {
        val decision = PermissionGate.evaluateToolExecution(
            agentType = RxAgentType.ENTITY_PARSER,
            items = emptyList(),
            attemptCount = SupervisorConstants.MAX_PER_AGENT_ATTEMPTS,
            turnCount = 1
        )
        assertTrue(decision is PolicyDecision.RequirePharmacistApproval)
    }

    @Test
    fun testFinishConditionEmptyWorkspace() {
        val decision = PermissionGate.evaluateFinishCondition(emptyList())
        assertTrue(decision is PolicyDecision.Deny)
    }

    @Test
    fun testFinishConditionLowConfidenceRequiresApproval() {
        val items = listOf(
            MedicineItem(medicineName = "Test Med", confidence = "low")
        )
        val decision = PermissionGate.evaluateFinishCondition(items)
        assertTrue(decision is PolicyDecision.RequirePharmacistApproval)
    }

    @Test
    fun testTaskForkMergerCombinesParallelResultsWithoutClobbering() {
        val baseItems = listOf(
            MedicineItem(medicineName = "Napa 500mg", dosageForm = "tablet")
        )
        val substitutes = listOf(
            MedicineItem(medicineName = "Napa 500mg", genericName = "Paracetamol", similarBrands = listOf("Ace (Square)"))
        )
        val safety = listOf(
            MedicineItem(medicineName = "Napa 500mg", needsReview = true, possibleMisreading = "Check dose")
        )

        val merged = TaskForkMerger.mergeWorkerForks(baseItems, substitutes, safety)

        assertEquals(1, merged.size)
        assertEquals("Paracetamol", merged[0].genericName)
        assertEquals(listOf("Ace (Square)"), merged[0].similarBrands)
        assertTrue(merged[0].needsReview)
        assertEquals("Check dose", merged[0].possibleMisreading)
    }

    @Test
    fun testTaskForkMergerPreventsUnsafePositionalIndexFallbackOnReorderedNames() {
        val baseItems = listOf(
            MedicineItem(medicineName = "Napa 500mg"),
            MedicineItem(medicineName = "Sergel 20mg")
        )
        val substitutes = listOf(
            MedicineItem(medicineName = "Sergel 20mg", genericName = "Esomeprazole")
        )

        val merged = TaskForkMerger.mergeWorkerForks(baseItems, substitutes, null)

        assertEquals(2, merged.size)
        assertEquals("", merged[0].genericName, "Napa must not inherit Sergel's generic composition via positional index fallback")
        assertEquals("Esomeprazole", merged[1].genericName)
    }

    @Test
    fun testTaskForkMergerPreservesAllClinicalEnrichmentMetadata() {
        val baseItems = listOf(
            MedicineItem(medicineName = "Napa 500mg")
        )
        val substitutes = listOf(
            MedicineItem(
                medicineName = "Napa 500mg",
                genericName = "Paracetamol",
                prescribedBrandFull = "Napa 500mg Tablet",
                brandRecognized = true,
                possibleStrengths = listOf("500mg", "665mg"),
                assumedStrength = "500mg",
                enrichmentConfidence = "high"
            )
        )

        val merged = TaskForkMerger.mergeWorkerForks(baseItems, substitutes, null)

        assertEquals(1, merged.size)
        assertEquals("Napa 500mg Tablet", merged[0].prescribedBrandFull)
        assertTrue(merged[0].brandRecognized)
        assertEquals(listOf("500mg", "665mg"), merged[0].possibleStrengths)
        assertEquals("500mg", merged[0].assumedStrength)
        assertEquals("high", merged[0].enrichmentConfidence)
    }

    @Test
    fun testToolExecutionHighRiskReattemptRequiresApproval() {
        val items = listOf(
            MedicineItem(medicineName = "Aspirin", needsReview = true)
        )
        val decision = PermissionGate.evaluateToolExecution(
            agentType = RxAgentType.ENTITY_PARSER,
            items = items,
            attemptCount = 2,
            turnCount = 1
        )
        assertTrue(decision is PolicyDecision.RequirePharmacistApproval)
    }

    @Test
    fun testTaskForkMergerRetainsCoreMedicineItemProperties() {
        val baseItems = listOf(
            MedicineItem(medicineName = "Napa 500mg")
        )
        val entityResult = listOf(
            MedicineItem(
                medicineName = "Napa 500mg",
                frequencyPerDay = 3,
                units = 10,
                unitType = "tablets",
                totalVolumeNeededMl = 100.0,
                patientAgeGroup = "adult"
            )
        )
        val workerMap = mapOf(RxAgentType.ENTITY_PARSER to entityResult)
        val merged = TaskForkMerger.mergeWorkerForks(baseItems, workerMap)

        assertEquals(1, merged.size)
        assertEquals(3, merged[0].frequencyPerDay)
        assertEquals(10, merged[0].units)
        assertEquals("tablets", merged[0].unitType)
        assertEquals(100.0, merged[0].totalVolumeNeededMl)
        assertEquals("adult", merged[0].patientAgeGroup)
    }

    @Test
    fun testTaskForkMergerAppendsNewlyExtractedItems() {
        val baseItems = listOf(
            MedicineItem(medicineName = "Napa 500mg")
        )
        val extraResult = listOf(
            MedicineItem(medicineName = "Napa 500mg"),
            MedicineItem(medicineName = "Omeprazole 20mg", genericName = "Omeprazole")
        )
        val workerMap = mapOf(RxAgentType.ENTITY_PARSER to extraResult)
        val merged = TaskForkMerger.mergeWorkerForks(baseItems, workerMap)

        assertEquals(2, merged.size)
        assertEquals("Napa 500mg", merged[0].medicineName)
        assertEquals("Omeprazole 20mg", merged[1].medicineName)
        assertEquals("Omeprazole", merged[1].genericName)
    }

    @Test
    fun testTaskForkMergerSupportsGenericWorkerResultsMap() {
        val baseItems = listOf(
            MedicineItem(medicineName = "Ace 500mg")
        )
        val customWorkerResults = mapOf(
            RxAgentType.ENTITY_PARSER to listOf(
                MedicineItem(medicineName = "Ace 500mg", genericName = "Paracetamol", instructions = "Take after meal")
            )
        )

        val merged = TaskForkMerger.mergeWorkerForks(baseItems, customWorkerResults)

        assertEquals(1, merged.size)
        assertEquals("Paracetamol", merged[0].genericName)
        assertEquals("Take after meal", merged[0].instructions)
    }

    @Test
    fun testTaskForkMergerPreservesBaseItemUnitsAndUnitTypeWhenEnrichedBySubstitutes() {
        val baseItems = listOf(
            MedicineItem(
                medicineName = "Sergel 20mg",
                dosageForm = "capsule",
                units = 30,
                unitType = "capsules",
                frequencyPerDay = 2
            )
        )
        val substituteResult = listOf(
            MedicineItem(
                medicineName = "Sergel 20mg",
                genericName = "Esomeprazole",
                similarBrands = listOf("Nexum (Square)")
            )
        )

        val merged = TaskForkMerger.mergeWorkerForks(baseItems, substituteResult, null)

        assertEquals(1, merged.size)
        assertEquals("Esomeprazole", merged[0].genericName)
        assertEquals("capsule", merged[0].dosageForm)
        assertEquals(30, merged[0].units, "TaskForkMerger must preserve parsed units when enriched by generic substitutes")
        assertEquals("capsules", merged[0].unitType, "TaskForkMerger must preserve parsed unitType when enriched by generic substitutes")
        assertEquals(2, merged[0].frequencyPerDay, "TaskForkMerger must preserve parsed frequencyPerDay when enriched by generic substitutes")
    }
}
