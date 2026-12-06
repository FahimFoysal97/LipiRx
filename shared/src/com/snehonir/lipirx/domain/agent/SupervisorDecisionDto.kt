package com.snehonir.lipirx.domain.agent

import kotlinx.serialization.Serializable

/** Internal data transfer object for deserializing LLM supervisor decision outputs. */
@Serializable
internal data class SupervisorDecisionDto(
    val nextAgent: String? = null,
    val parallelAgents: List<String>? = null,
    val reasoning: String? = null,
    val feedbackPrompt: String? = null,
    val isSuspendedForApproval: Boolean? = null,
    val approvalReason: String? = null
)
