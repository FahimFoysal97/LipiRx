package com.snehonir.lipirx.domain.repository

import com.snehonir.lipirx.data.local.entity.AgentExecutionTraceEntity
import com.snehonir.lipirx.data.local.entity.PrescriptionHistoryEntity
import com.snehonir.lipirx.data.local.entity.ProviderConfigEntity
import com.snehonir.lipirx.domain.agent.AgentConfig
import com.snehonir.lipirx.domain.agent.RxAgentType
import com.snehonir.lipirx.domain.model.AiProvider
import com.snehonir.lipirx.domain.model.MedicineItem
import com.snehonir.lipirx.domain.model.OnDeviceStrategy

import com.snehonir.lipirx.data.common.LipiRxRepository
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface defining local persistence, AgentOps execution trace logging,
 * scan history observation, and AI provider/model configuration management.
 */
interface PrescriptionRepository : LipiRxRepository {
    /** Persists a scan summary JSON payload to local database. */
    suspend fun saveSummary(summaryText: String, timestampMillis: Long = 0L, flow: String = "")

    /** Persists dispensed medicine items to local database. */
    suspend fun saveDispensedHistory(medicines: List<MedicineItem>, flow: String = "")

    /** Queries past scan history to construct episodic memory context for matching generics. */
    suspend fun getEpisodicMemoryContext(generics: List<String>, flow: String = ""): String

    /** Reads saved prescription scan history records. */
    suspend fun getHistory(flow: String = ""): List<PrescriptionHistoryEntity>

    /** Observes real-time reactive updates to prescription scan history. */
    fun getHistoryFlow(flow: String = ""): Flow<List<PrescriptionHistoryEntity>>

    /** Deletes a specific scan history record by ID. */
    suspend fun deleteHistoryRecord(id: Long, flow: String = "")

    /** Clears all prescription scan history records. */
    suspend fun clearAllHistory(flow: String = "")

    /** Persists active on-device AI execution strategy ([OnDeviceStrategy]). */
    suspend fun saveOnDeviceStrategy(strategy: OnDeviceStrategy, flow: String = "")

    /** Reads active on-device AI execution strategy. */
    suspend fun getOnDeviceStrategy(): OnDeviceStrategy

    /** Persists embedded MCP HTTP/WebSocket server enabled flag. */
    suspend fun saveMcpServerEnabled(enabled: Boolean, flow: String = "")

    /** Returns whether embedded MCP server is enabled. */
    suspend fun isMcpServerEnabled(): Boolean

    /** Persists dismissed application release update version. */
    suspend fun saveDismissedUpdateVersion(version: String, flow: String = "")

    /** Reads dismissed application release update version. */
    suspend fun getDismissedUpdateVersion(): String

    /** Persists local SLM model directory file path. */
    suspend fun saveSlmModelDirectory(path: String, flow: String = "")

    /** Reads local SLM model directory file path. */
    suspend fun getSlmModelDirectory(): String

    /** Persists selected model for a specific AI provider. */
    suspend fun saveSelectedModel(modelName: String, provider: AiProvider = AiProvider.Gemini, flow: String = "")

    /** Reads last selected model for a specific AI provider. */
    suspend fun getLastSelectedModel(provider: AiProvider = AiProvider.Gemini, flow: String = ""): String

    /** Persists primary API key. */
    suspend fun saveApiKey(apiKey: String, flow: String = "")

    /** Reads primary API key. */
    suspend fun getApiKey(flow: String = ""): String

    /** Persists global provider configuration settings. */
    suspend fun saveProviderConfig(providerType: String, customUrl: String, apiKey: String, modelName: String, themeMode: String = "system", flow: String = "")

    /** Reads API key for a specific AI provider type. */
    suspend fun getApiKeyForProvider(providerType: String): String

    /** Reads global provider configuration entity. */
    suspend fun getProviderConfig(flow: String = ""): ProviderConfigEntity

    /** Persists per-agent AI assignment configuration. */
    suspend fun saveAgentConfig(agentType: RxAgentType, provider: AiProvider, modelName: String = "", fallbackProvider: AiProvider? = null, fallbackModel: String = "", flow: String = "")

    /** Reads per-agent AI assignment configuration for a specific worker agent. */
    suspend fun getAgentConfig(agentType: RxAgentType): AgentConfig

    /** Reads per-agent AI assignment map across all worker agent roles. */
    suspend fun getAllAgentConfigs(): Map<RxAgentType, AgentConfig>

    /** Persists cached model list for a specific AI provider. */
    suspend fun saveProviderModels(providerType: String, models: List<String>, flow: String = "")

    /** Reads cached model list for a specific AI provider. */
    suspend fun getProviderModels(providerType: String): List<String>

    /** Reads map of cached model lists across all AI providers. */
    suspend fun getAllProviderModelsMap(): Map<String, List<String>>

    /** Persists an AgentOps forensic execution trace record. */
    suspend fun saveAgentTrace(turnNumber: Int, agentType: String, provider: String, modelName: String, reasoning: String, feedbackPrompt: String = "", itemCount: Int, executionTimeMs: Long, isSuccess: Boolean, errorMessage: String = "", flow: String = "", sessionId: String = "")

    /** Reads recent AgentOps forensic execution traces. */
    suspend fun getAgentTraces(limit: Int = 100, flow: String = ""): List<AgentExecutionTraceEntity>

    /** Observes real-time reactive updates to AgentOps execution traces. */
    fun getAgentTracesFlow(limit: Int = 100, flow: String = ""): Flow<List<AgentExecutionTraceEntity>>

    /** Deletes specific AgentOps execution trace records by ID. */
    suspend fun deleteAgentTraces(traceIds: List<Long>, flow: String = "")

    /** Clears all AgentOps execution trace records. */
    suspend fun clearAgentTraces(flow: String = "")
}