package com.snehonir.lipirx.domain.agent

import com.snehonir.lipirx.domain.model.MedicineItem

/**
 * Execution finite state machine states for worker agent tools.
 */
enum class AgentFsmState {
    /** Agent is idle and awaiting dispatch. */
    IDLE,
    /** Agent execution has been requested by the supervisor. */
    REQUESTED,
    /** Agent tool is actively executing on worker scope. */
    EXECUTING,
    /** Agent completed execution and is queued for state merging. */
    WAITING_FOR_MERGE,
    /** Agent results have been merged into master workspace memory. */
    MERGED,
    /** Agent tool execution failed due to an exception or network error. */
    FAILED
}

/**
 * Isolated mailbox snapshot encapsulating worker tool execution state and outputs.
 *
 * @property taskId Unique identifier for this task fork.
 * @property agentType Specialized worker agent type.
 * @property state Current finite state machine state.
 * @property isolatedItemsSnapshot Read-only snapshot of workspace items at task dispatch time.
 * @property resultItems Items produced or enriched by the worker agent tool.
 * @property error Exception encountered during execution, if any.
 */
data class TaskForkMailbox(
    val taskId: String,
    val agentType: RxAgentType,
    val state: AgentFsmState = AgentFsmState.IDLE,
    val isolatedItemsSnapshot: List<MedicineItem> = emptyList(),
    val resultItems: List<MedicineItem> = emptyList(),
    val error: Throwable? = null
) {
    /** True if task results have been successfully merged. */
    val isCompleted: Boolean get() = state == AgentFsmState.MERGED

    /** True if task execution failed or produced an unhandled exception. */
    val hasFailed: Boolean get() = state == AgentFsmState.FAILED || error != null

    /** True if task is currently queued or executing. */
    val isExecuting: Boolean get() = state == AgentFsmState.EXECUTING || state == AgentFsmState.REQUESTED
}

/**
 * Merges parallel or isolated worker tool outputs into master workspace memory.
 *
 * Preserves core dosage, quantity, frequency, and unit properties from base/transcription
 * items while incorporating enriched generic compositions, brand substitutes, and safety audit flags.
 */
object TaskForkMerger {

    /**
     * Merges a map of worker agent outputs into the base list of workspace medicine items.
     *
     * @param baseItems Current master list of prescription medicine items.
     * @param workerResultsMap Map of worker agent types to their respective extracted/enriched item outputs.
     * @return Consolidated list of [MedicineItem] instances.
     */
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

    /**
     * Convenience overload for merging parallel Generic Substitutes and Safety Auditor worker results.
     *
     * @param baseItems Current list of workspace medicine items.
     * @param substitutesResult Output items from [RxAgentType.GENERIC_SUBSTITUTE].
     * @param safetyResult Output items from [RxAgentType.SAFETY_AUDITOR].
     * @return Consolidated list of [MedicineItem] instances.
     */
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
