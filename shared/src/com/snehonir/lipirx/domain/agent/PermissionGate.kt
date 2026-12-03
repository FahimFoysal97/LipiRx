package com.snehonir.lipirx.domain.agent

import com.snehonir.lipirx.common.AppConstants
import com.snehonir.lipirx.domain.model.ConfidenceLevel
import com.snehonir.lipirx.domain.model.MedicineItem

sealed interface PolicyDecision {
    data object Allow : PolicyDecision
    data class RequirePharmacistApproval(val reason: String) : PolicyDecision
    data class Deny(val violationMessage: String) : PolicyDecision
}

object PermissionGate {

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
