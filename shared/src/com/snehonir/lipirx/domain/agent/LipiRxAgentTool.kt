package com.snehonir.lipirx.domain.agent

import com.snehonir.lipirx.domain.agent.koog.dto.ToolExecutionParams

/**
 * Interface contract for specialized Koog worker agent tools.
 *
 * @param Input Input payload type.
 * @param Output Result output payload type.
 */
interface LipiRxAgentTool<in Input, Output> {
    /** Worker agent type designation. */
    val agentType: RxAgentType

    /** Display name of the agent tool. */
    val agentName: String get() = agentType.id

    /** Description of the agent tool. */
    val description: String get() = agentType.id

    /**
     * Executes tool processing given input data and execution parameters.
     *
     * @param input Input payload data.
     * @param params Execution parameters including provider credentials and memory context.
     * @return [Result] containing tool output or execution error.
     */
    suspend fun execute(input: Input, params: ToolExecutionParams): Result<Output>
}