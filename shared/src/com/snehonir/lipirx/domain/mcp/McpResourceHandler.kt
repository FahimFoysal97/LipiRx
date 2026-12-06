package com.snehonir.lipirx.domain.mcp

import com.snehonir.lipirx.common.AppConstants
import com.snehonir.lipirx.domain.repository.PrescriptionRepository
import io.github.aakira.napier.Napier
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Data transfer object for prescription scan history MCP resource items.
 */
@Serializable
data class McpScanHistoryItemDto(
    val id: Long,
    val scannedAt: Long,
    val dateTime: String,
    val summary: String
)

/**
 * Data transfer object for AI provider configuration MCP resource items.
 */
@Serializable
data class McpProviderConfigItemDto(
    val providerType: String,
    val customUrl: String,
    val hasApiKey: Boolean,
    val modelName: String
)

/**
 * Handler serving Model Context Protocol (MCP) resources from local Room storage.
 *
 * @property repository Prescription repository instance.
 * @property jsonParser JSON serializer for resource payloads.
 */
class McpResourceHandler(
    private val repository: PrescriptionRepository,
    private val jsonParser: Json = Json { ignoreUnknownKeys = true; prettyPrint = true }
) {
    /**
     * Lists available MCP resources exposed by the application.
     */
    fun listResources(): List<McpResource> {
        return listOf(
            McpResource(
                uri = URI_SCAN_HISTORY,
                name = "Prescription Scan History",
                description = "Room database records of past scanned prescriptions and extracted items",
                mimeType = AppConstants.MIME_TYPE_JSON
            ),
            McpResource(
                uri = URI_PROVIDER_CONFIG,
                name = "AI Provider Configuration",
                description = "Active AI provider configurations and assigned models",
                mimeType = AppConstants.MIME_TYPE_JSON
            ),
            McpResource(
                uri = URI_AGENT_TRACES,
                name = "AgentOps Forensic Execution Traces",
                description = "Room/SQLite forensic execution traces for supervisor reasoning steps and tool calls",
                mimeType = AppConstants.MIME_TYPE_JSON
            )
        )
    }

    suspend fun readResource(uri: String): Result<McpResourceContents> {
        Napier.d("[McpResourceHandler] Reading MCP Resource: $uri", tag = TAG)
        return runCatching {
            val contentJson = when (uri.trim()) {
                URI_SCAN_HISTORY -> readScanHistory()
                URI_PROVIDER_CONFIG -> readProviderConfig()
                URI_AGENT_TRACES -> readAgentTraces()
                else -> throw IllegalArgumentException("Unknown MCP Resource URI: '$uri'")
            }

            McpResourceContents(
                uri = uri,
                mimeType = AppConstants.MIME_TYPE_JSON,
                text = contentJson
            )
        }.onFailure { ex ->
            Napier.e("[McpResourceHandler -> Error] Failed to read resource '$uri': ${ex.message}", throwable = ex, tag = TAG)
        }
    }

    private suspend fun readScanHistory(): String {
        val history = repository.getHistory("MCP -> readResource")
        val dtos = history.map { entity ->
            McpScanHistoryItemDto(
                id = entity.id,
                scannedAt = entity.scannedAt,
                dateTime = entity.formattedDateTime,
                summary = entity.medicineSummary
            )
        }
        return jsonParser.encodeToString(dtos)
    }

    private suspend fun readProviderConfig(): String {
        val config = repository.getProviderConfig()
        val dto = McpProviderConfigItemDto(
            providerType = config.providerType,
            customUrl = config.customUrl,
            hasApiKey = config.apiKey.isNotBlank(),
            modelName = config.modelName
        )
        return jsonParser.encodeToString(dto)
    }

    private suspend fun readAgentTraces(): String {
        val traces = repository.getAgentTraces(limit = 100, flow = "MCP -> readAgentTraces")
        return jsonParser.encodeToString(traces)
    }

    companion object {
        private const val TAG = "McpResourceHandler"
        const val URI_SCAN_HISTORY = "lipirx://history/scans"
        const val URI_PROVIDER_CONFIG = "lipirx://config/providers"
        const val URI_AGENT_TRACES = "lipirx://history/traces"
    }
}