package com.snehonir.lipirx.domain.agent.koog.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * Execution parameters passed to worker agent tools during supervisor orchestration turns.
 */
@Serializable
data class ToolExecutionParams(
    val provider: String = "gemini",
    val model: String = "",
    val apiKey: String = "",
    val customUrl: String = "",
    val feedbackPrompt: String = "",
    val memoryContext: String = "",
    val strategy: String = "hybrid_fallback",
    val fallbackProvider: String = "",
    val fallbackModel: String = "",
    @Transient val onProgress: ((percent: Int) -> Unit)? = null
)
