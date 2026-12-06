package com.snehonir.lipirx.domain.agent

import com.snehonir.lipirx.domain.model.MedicineItem

/**
 * Result snapshot returned upon completing or suspending multi-agent prescription orchestration.
 *
 * @property items Final list of extracted and enriched medicine items.
 * @property safetyAudited True if Safety Auditor Agent executed successfully.
 * @property entityParsed True if Entity Parser Agent executed successfully.
 * @property isSuspendedForApproval True if pipeline suspended at the Pharmacist Approval Gate.
 * @property approvalReason Rationale for pharmacist sign-off requirement.
 * @property executionHistory List of [AgentExecutionRecord] records tracing supervisor and worker decisions.
 */
data class OrchestrationResult(
    val items: List<MedicineItem>,
    val safetyAudited: Boolean = true,
    val entityParsed: Boolean = true,
    val isSuspendedForApproval: Boolean = false,
    val approvalReason: String = "",
    val executionHistory: List<AgentExecutionRecord> = emptyList()
)
