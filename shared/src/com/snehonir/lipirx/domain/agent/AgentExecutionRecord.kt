package com.snehonir.lipirx.domain.agent

/**
 * Record tracing a single worker agent tool execution turn during pipeline orchestration.
 *
 * @property agentType Agent tool type ([RxAgentType]).
 * @property reasoning Rationale text provided by the supervisor or worker tool.
 * @property feedbackPrompt Self-healing or supervisor feedback prompt text.
 * @property itemCount Number of medicine items processed or returned in this turn.
 * @property executionTimeMs Wall-clock duration in milliseconds.
 * @property failureReason Optional failure reason if execution encountered an exception.
 */
data class AgentExecutionRecord(
    val agentType: RxAgentType,
    val reasoning: String,
    val feedbackPrompt: String,
    val itemCount: Int,
    val executionTimeMs: Long = 0L,
    val failureReason: PipelineFailureReason? = null
)
