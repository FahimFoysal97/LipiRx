package com.snehonir.lipirx.data.remote.service

import com.snehonir.lipirx.common.AppConstants
import com.snehonir.lipirx.domain.model.AiProvider
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json

/**
 * Service implementation executing custom OpenAI-compatible REST API requests (local Ollama/vLLM endpoints).
 *
 * @property httpClient Ktor HTTP client instance.
 * @property defaultApiKey Default API key string.
 * @property jsonParser JSON serializer instance.
 */
class CustomAiService(
    httpClient: HttpClient,
    defaultApiKey: String = "",
    jsonParser: Json
) : OpenAiCompatibleAiService(httpClient, defaultApiKey, jsonParser) {

    override val provider: AiProvider = AiProvider.Custom
    override val modelsEndpoint: String = ""
    override val completionsEndpoint: String = AppConstants.OPENAI_CHAT_COMPLETIONS_ENDPOINT
}
