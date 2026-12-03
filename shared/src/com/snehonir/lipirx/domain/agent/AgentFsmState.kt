package com.snehonir.lipirx.domain.agent

import com.snehonir.lipirx.domain.model.MedicineItem

enum class AgentFsmState {
    IDLE,
    REQUESTED,
    EXECUTING,
    WAITING_FOR_MERGE,
    MERGED,
    FAILED
}

data class TaskForkMailbox(
    val taskId: String,
    val agentType: RxAgentType,
    val state: AgentFsmState = AgentFsmState.IDLE,
    val isolatedItemsSnapshot: List<MedicineItem> = emptyList(),
    val resultItems: List<MedicineItem> = emptyList(),
    val error: Throwable? = null
) {
    val isCompleted: Boolean get() = state == AgentFsmState.MERGED
    val hasFailed: Boolean get() = state == AgentFsmState.FAILED || error != null
    val isExecuting: Boolean get() = state == AgentFsmState.EXECUTING || state == AgentFsmState.REQUESTED
}

object TaskForkMerger {

    fun mergeWorkerForks(
        baseItems: List<MedicineItem>,
        workerResultsMap: Map<RxAgentType, List<MedicineItem>>
    ): List<MedicineItem> {
        if (workerResultsMap.isEmpty()) return baseItems

        val substitutesResult = workerResultsMap[RxAgentType.GENERIC_SUBSTITUTE]
        val safetyResult = workerResultsMap[RxAgentType.SAFETY_AUDITOR]

        val mergedBase = baseItems.map { baseItem ->
            val subMatch = substitutesResult?.find { it.medicineName.equals(baseItem.medicineName, ignoreCase = true) }
            val safetyMatch = safetyResult?.find { it.medicineName.equals(baseItem.medicineName, ignoreCase = true) }

            val generalMatch = workerResultsMap.entries
                .filter { it.key != RxAgentType.GENERIC_SUBSTITUTE && it.key != RxAgentType.SAFETY_AUDITOR }
                .firstNotNullOfOrNull { (_, items) ->
                    items.find { it.medicineName.equals(baseItem.medicineName, ignoreCase = true) }
                }

            val effectiveSubMatch = subMatch ?: generalMatch

            baseItem.copy(
                prescribedBrandFull = effectiveSubMatch?.prescribedBrandFull?.ifBlank { baseItem.prescribedBrandFull } ?: baseItem.prescribedBrandFull,
                genericName = effectiveSubMatch?.genericName?.ifBlank { baseItem.genericName } ?: baseItem.genericName,
                dosageForm = generalMatch?.dosageForm?.ifBlank { baseItem.dosageForm } ?: baseItem.dosageForm,
                strengthValue = generalMatch?.strengthValue?.ifBlank { baseItem.strengthValue } ?: baseItem.strengthValue,
                strengthUnit = generalMatch?.strengthUnit?.ifBlank { baseItem.strengthUnit } ?: baseItem.strengthUnit,
                strengthNote = generalMatch?.strengthNote?.ifBlank { baseItem.strengthNote } ?: baseItem.strengthNote,
                doseAmount = generalMatch?.doseAmount?.ifBlank { baseItem.doseAmount } ?: baseItem.doseAmount,
                doseUnit = generalMatch?.doseUnit?.ifBlank { baseItem.doseUnit } ?: baseItem.doseUnit,
                frequencyPerDay = generalMatch?.frequencyPerDay ?: baseItem.frequencyPerDay,
                schedule = generalMatch?.schedule?.ifBlank { baseItem.schedule } ?: baseItem.schedule,
                instructions = generalMatch?.instructions?.ifBlank { baseItem.instructions } ?: baseItem.instructions,
                duration = generalMatch?.duration?.ifBlank { baseItem.duration } ?: baseItem.duration,
                units = generalMatch?.units ?: baseItem.units,
                unitType = generalMatch?.unitType?.ifBlank { baseItem.unitType } ?: baseItem.unitType,
                totalVolumeNeededMl = generalMatch?.totalVolumeNeededMl ?: baseItem.totalVolumeNeededMl,
                patientAgeGroup = generalMatch?.patientAgeGroup?.ifBlank { baseItem.patientAgeGroup } ?: baseItem.patientAgeGroup,
                confidence = safetyMatch?.confidence?.ifBlank { baseItem.confidence } ?: baseItem.confidence,
                similarBrands = effectiveSubMatch?.similarBrands?.ifEmpty { baseItem.similarBrands } ?: baseItem.similarBrands,
                brandRecognized = baseItem.brandRecognized || (effectiveSubMatch?.brandRecognized ?: false),
                possibleStrengths = effectiveSubMatch?.possibleStrengths?.ifEmpty { baseItem.possibleStrengths } ?: baseItem.possibleStrengths,
                assumedStrength = effectiveSubMatch?.assumedStrength?.ifBlank { baseItem.assumedStrength } ?: baseItem.assumedStrength,
                strengthSource = effectiveSubMatch?.strengthSource?.ifBlank { baseItem.strengthSource } ?: baseItem.strengthSource,
                possibleMisreading = safetyMatch?.possibleMisreading?.ifBlank { baseItem.possibleMisreading } ?: baseItem.possibleMisreading,
                enrichmentConfidence = effectiveSubMatch?.enrichmentConfidence?.ifBlank { baseItem.enrichmentConfidence } ?: baseItem.enrichmentConfidence,
                needsReview = baseItem.needsReview || (safetyMatch?.needsReview ?: false) || (subMatch?.needsReview ?: false) || (generalMatch?.needsReview ?: false)
            )
        }

        val matchedNames = baseItems.map { it.medicineName.lowercase().trim() }.toSet()
        val extraItems = workerResultsMap.values.flatten()
            .filter { item -> item.medicineName.isNotBlank() && !matchedNames.contains(item.medicineName.lowercase().trim()) }
            .distinctBy { it.medicineName.lowercase().trim() }

        return mergedBase + extraItems
    }

    fun mergeWorkerForks(
        baseItems: List<MedicineItem>,
        substitutesResult: List<MedicineItem>?,
        safetyResult: List<MedicineItem>?
    ): List<MedicineItem> {
        val workerMap = buildMap {
            substitutesResult?.let { put(RxAgentType.GENERIC_SUBSTITUTE, it) }
            safetyResult?.let { put(RxAgentType.SAFETY_AUDITOR, it) }
        }
        return mergeWorkerForks(baseItems, workerMap)
    }
}
