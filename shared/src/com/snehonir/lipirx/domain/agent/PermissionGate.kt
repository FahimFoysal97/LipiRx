package com.snehonir.lipirx.domain.agent

import com.snehonir.lipirx.common.AppConstants
import com.snehonir.lipirx.domain.model.ConfidenceLevel
import com.snehonir.lipirx.domain.model.MedicineItem

/**
 * Represents policy gate decisions evaluated prior to agent tool dispatches and pipeline completion.
 */
sealed interface PolicyDecision {
    /** Indicates execution is permitted to proceed without intervention. */
    data object Allow : PolicyDecision

    /**
     * Indicates execution must suspend for active pharmacist review and sign-off.
     *
     * @property reason Clinical or system policy rationale explaining why approval is required.
     */
    data class RequirePharmacistApproval(val reason: String) : PolicyDecision

    /**
     * Indicates execution is denied due to an invalid state or invariant violation.
     *
     * @property violationMessage Detailed explanation of the policy violation.
     */
    data class Deny(val violationMessage: String) : PolicyDecision
}

/**
 * Declarative permission engine evaluating execution safety bounds, retry caps,
 * turn limits, and clinical sign-off preconditions across the multi-agent pipeline.
 */
object PermissionGate {

    /**
     * Evaluates policy rules before dispatching a worker agent tool.
     *
     * @param agentType Target worker agent to execute.
     * @param items Current prescription items in workspace memory.
     * @param attemptCount Previous execution attempts performed by this agent type.
     * @param turnCount Current supervisor turn number.
     * @return [PolicyDecision] indicating whether execution is allowed or suspended for pharmacist sign-off.
     */
    fun evaluateToolExecution(
        agentType: RxAgentType,
        items: List<MedicineItem>,
        attemptCount: Int,
        turnCount: Int
    ): PolicyDecision {
        if (turnCount >= AppConstants.MAX_SUPERVISOR_TURNS) {
            return PolicyDecision.RequirePharmacistApproval("Supervisor turn limit reached (${AppConstants.MAX_SUPERVISOR_TURNS} turns).")
        }

        if (attemptCount >= SupervisorConstants.MAX_PER_AGENT_ATTEMPTS) {
            return PolicyDecision.RequirePharmacistApproval("Worker agent '${agentType.id}' reached max attempt cap ($attemptCount attempts).")
        }

        if (items.isNotEmpty()) {
            val highRiskCount = items.count { it.confidenceEnum == ConfidenceLevel.LOW || it.needsReview }
            if (highRiskCount > 0 && attemptCount >= 1) {
                return PolicyDecision.RequirePharmacistApproval("Multiple execution attempts (${attemptCount + 1}) on $highRiskCount high-risk item(s) require active pharmacist sign-off.")
            }
        }

        return PolicyDecision.Allow
    }

    /**
     * Evaluates policy rules prior to completing a scan session.
     *
     * @param items Final list of extracted medicine items in workspace memory.
     * @return [PolicyDecision] confirming completion ([PolicyDecision.Allow]), suspending for review ([PolicyDecision.RequirePharmacistApproval]), or denying completion ([PolicyDecision.Deny]).
     */
    fun evaluateFinishCondition(items: List<MedicineItem>): PolicyDecision {
        if (items.isEmpty()) {
            return PolicyDecision.Deny("Cannot finish scan session with zero extracted items.")
        }

        val lowConfidenceItems = items.filter {
            it.confidenceEnum == ConfidenceLevel.LOW || it.confidence == "low" || it.enrichmentConfidence == "low"
        }
        if (lowConfidenceItems.isNotEmpty()) {
            return PolicyDecision.RequirePharmacistApproval("Low extraction confidence detected for ${lowConfidenceItems.size} item(s). Pharmacist sign-off required.")
        }

        val unverifiedItems = items.filter { it.needsReview || it.possibleMisreading.isNotBlank() }
        if (unverifiedItems.isNotEmpty()) {
            return PolicyDecision.RequirePharmacistApproval("Clinical safety warnings or dosage misreadings flagged for ${unverifiedItems.size} item(s). Pharmacist sign-off required.")
        }

        return PolicyDecision.Allow
    }
}
