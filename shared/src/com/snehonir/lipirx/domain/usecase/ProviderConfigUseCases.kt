package com.snehonir.lipirx.domain.usecase

import com.snehonir.lipirx.data.local.entity.ProviderConfigEntity
import com.snehonir.lipirx.data.local.scanInstalledOnDeviceModels
import com.snehonir.lipirx.domain.agent.AgentConfig
import com.snehonir.lipirx.domain.agent.RxAgentType
import com.snehonir.lipirx.domain.common.LipiRxNoParams
import com.snehonir.lipirx.domain.common.LipiRxSuspendUseCase
import com.snehonir.lipirx.domain.mcp.McpServerController
import com.snehonir.lipirx.domain.model.AiProvider
import com.snehonir.lipirx.domain.model.OnDeviceStrategy
import com.snehonir.lipirx.domain.repository.PrescriptionRepository

// ── Read Provider Configuration ──────────────────────────────────────────────
/**
 * Use case retrieving global AI provider settings and theme configuration from local database.
 *
 * @property repository Prescription repository interface.
 */
class GetProviderConfigUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<LipiRxNoParams, ProviderConfigEntity> {

    override suspend fun invoke(params: LipiRxNoParams): Result<ProviderConfigEntity> {
        val flow = GetProviderConfigUseCase::class.simpleName ?: ""
        return repository.safeDbCall(flow) {
            repository.getProviderConfig(flow)
        }
    }
}

/**
 * Parameters for saving global AI provider and theme configurations.
 *
 * @property providerType Active AI provider identifier string.
 * @property customUrl Custom endpoint URL for local OpenAI-compatible API instances.
 * @property apiKey Encrypted or raw API authentication key.
 * @property modelName Active AI model name.
 * @property themeMode Application visual theme mode (`system`, `light`, `dark`).
 * @property flow Diagnostic telemetry flow tag.
 */
data class SaveProviderConfigParams(
    val providerType: String = "",
    val customUrl: String = "",
    val apiKey: String = "",
    val modelName: String = "",
    val themeMode: String = "system",
    val flow: String = ""
)

/**
 * Use case persisting global AI provider settings to local storage.
 *
 * @property repository Prescription repository interface.
 */
class SaveProviderConfigUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<SaveProviderConfigParams, Unit> {

    override suspend fun invoke(params: SaveProviderConfigParams): Result<Unit> {
        return repository.safeDbCall(params.flow) {
            repository.saveProviderConfig(
                providerType = params.providerType,
                customUrl = params.customUrl,
                apiKey = params.apiKey,
                modelName = params.modelName,
                themeMode = params.themeMode,
                flow = params.flow
            )
        }
    }
}

/**
 * Parameters for saving per-agent tool AI assignments.
 *
 * @property agentType Specialized worker agent role.
 * @property provider Primary AI provider.
 * @property selectedModel Selected primary model name.
 * @property modelName Alias for selected primary model name.
 * @property fallbackProvider Assigned secondary/fallback AI provider.
 * @property fallbackModel Assigned fallback model name.
 * @property flow Diagnostic telemetry flow tag.
 */
data class SaveAgentConfigParams(
    val agentType: RxAgentType,
    val provider: AiProvider,
    val selectedModel: String = "",
    val modelName: String = selectedModel,
    val fallbackProvider: AiProvider? = null,
    val fallbackModel: String = "",
    val flow: String = ""
) {
    val effectiveModel: String get() = modelName.ifBlank { selectedModel }
}

/**
 * Use case persisting per-agent primary and fallback AI provider configurations.
 *
 * @property repository Prescription repository interface.
 */
class SaveAgentConfigUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<SaveAgentConfigParams, Unit> {

    override suspend fun invoke(params: SaveAgentConfigParams): Result<Unit> {
        return repository.safeDbCall(params.flow) {
            repository.saveAgentConfig(
                agentType = params.agentType,
                provider = params.provider,
                modelName = params.effectiveModel,
                fallbackProvider = params.fallbackProvider,
                fallbackModel = params.fallbackModel,
                flow = params.flow
            )
        }
    }
}

/**
 * Use case retrieving per-agent AI assignment matrix across all worker tools.
 *
 * @property repository Prescription repository interface.
 */
class GetAgentConfigsUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<LipiRxNoParams, Map<RxAgentType, AgentConfig>> {

    override suspend fun invoke(params: LipiRxNoParams): Result<Map<RxAgentType, AgentConfig>> {
        val flow = GetAgentConfigsUseCase::class.simpleName ?: ""
        return repository.safeDbCall(flow) {
            RxAgentType.entries.associateWith { agentType ->
                repository.getAgentConfig(agentType)
            }
        }
    }
}

// ── Manage On-Device Strategies & SLM Folder ──────────────────────────────────
data class StrategyParams(
    val strategy: OnDeviceStrategy? = null,
    val slmDirectoryPath: String? = null,
    val flow: String = ""
)

class ManageOnDeviceStrategyUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<StrategyParams, Unit> {

    override suspend fun invoke(params: StrategyParams): Result<Unit> {
        return repository.safeDbCall(params.flow) {
            val strategy = params.strategy
            if (strategy != null) {
                repository.saveOnDeviceStrategy(strategy, params.flow)

                val savedSlmPath = repository.getSlmModelDirectory()
                val installedSlms = scanInstalledOnDeviceModels(savedSlmPath)
                val defaultSlmModel = repository.getLastSelectedModel(AiProvider.OnDevice, flow = params.flow)
                    .ifBlank { installedSlms.firstOrNull()?.name.orEmpty() }

                when (strategy) {
                    OnDeviceStrategy.ON_DEVICE_ONLY, OnDeviceStrategy.ON_DEVICE_FIRST -> {
                        RxAgentType.entries.forEach { agentType ->
                            val currentConfig = repository.getAgentConfig(agentType)
                            val fallbackProv = if (strategy == OnDeviceStrategy.ON_DEVICE_FIRST) {
                                if (currentConfig.fallbackProvider != null && currentConfig.fallbackProvider != AiProvider.OnDevice) {
                                    currentConfig.fallbackProvider
                                } else {
                                    AiProvider.Gemini
                                }
                            } else {
                                currentConfig.fallbackProvider
                            }
                            val fallbackModel = if (fallbackProv != null) {
                                repository.getLastSelectedModel(fallbackProv, flow = params.flow).ifBlank { fallbackProv.defaultModel }
                            } else {
                                ""
                            }
                            repository.saveAgentConfig(
                                agentType = agentType,
                                provider = AiProvider.OnDevice,
                                modelName = defaultSlmModel,
                                fallbackProvider = fallbackProv,
                                fallbackModel = fallbackModel,
                                flow = params.flow
                            )
                        }
                    }
                    OnDeviceStrategy.CLOUD_ONLY -> {
                        RxAgentType.entries.forEach { agentType ->
                            val currentConfig = repository.getAgentConfig(agentType)
                            val targetProvider = if (currentConfig.provider == AiProvider.OnDevice) {
                                if (agentType.defaultProvider != AiProvider.OnDevice) agentType.defaultProvider else AiProvider.Gemini
                            } else {
                                currentConfig.provider
                            }
                            val cloudModel = repository.getLastSelectedModel(targetProvider, flow = params.flow)
                                .ifBlank { targetProvider.defaultModel }
                            repository.saveAgentConfig(
                                agentType = agentType,
                                provider = targetProvider,
                                modelName = cloudModel,
                                fallbackProvider = currentConfig.fallbackProvider,
                                fallbackModel = currentConfig.fallbackModel,
                                flow = params.flow
                            )
                        }
                    }
                    OnDeviceStrategy.HYBRID_FALLBACK -> {
                        RxAgentType.entries.forEach { agentType ->
                            val currentConfig = repository.getAgentConfig(agentType)
                            val targetPrimary = if (currentConfig.provider == AiProvider.OnDevice) {
                                if (agentType.defaultProvider != AiProvider.OnDevice) agentType.defaultProvider else AiProvider.Gemini
                            } else {
                                currentConfig.provider
                            }
                            val primaryModel = repository.getLastSelectedModel(targetPrimary, flow = params.flow)
                                .ifBlank { targetPrimary.defaultModel }
                            repository.saveAgentConfig(
                                agentType = agentType,
                                provider = targetPrimary,
                                modelName = primaryModel,
                                fallbackProvider = AiProvider.OnDevice,
                                fallbackModel = defaultSlmModel,
                                flow = params.flow
                            )
                        }
                    }
                }
            }
            if (params.slmDirectoryPath != null) {
                repository.saveSlmModelDirectory(params.slmDirectoryPath, params.flow)
            }
        }
    }
}

// ── Manage Embedded MCP HTTP Listener ─────────────────────────────────────────
data class McpServerParams(
    val enabled: Boolean,
    val flow: String = ""
)

class ManageMcpServerUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<McpServerParams, Unit> {

    override suspend fun invoke(params: McpServerParams): Result<Unit> {
        return repository.safeDbCall(params.flow) {
            repository.saveMcpServerEnabled(params.enabled, params.flow)
            McpServerController.setEnabled(params.enabled)
        }
    }
}
