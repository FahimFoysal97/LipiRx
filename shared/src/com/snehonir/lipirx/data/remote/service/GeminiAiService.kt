package com.snehonir.lipirx.data.remote.service

import com.snehonir.lipirx.data.remote.prompt.SINGLE_CALL_PROMPT

import com.snehonir.lipirx.common.AppConstants
import com.snehonir.lipirx.data.remote.dto.*
import com.snehonir.lipirx.domain.agent.AiOutputFormatException
import com.snehonir.lipirx.domain.model.AiProvider
import com.snehonir.lipirx.domain.model.MedicineItem
import io.github.aakira.napier.Napier
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64

/**
 * Service implementation executing Google Gemini Vision REST API calls.
 *
 * @property httpClient Ktor HTTP client instance.
 * @property defaultApiKey Default fallback Gemini API key.
 * @property jsonParser JSON serializer instance.
 */
class GeminiAiService(
    private val httpClient: HttpClient,
    private val defaultApiKey: String = "",
    private val jsonParser: Json
) : LipiRxAiService {

    override val provider: AiProvider = AiProvider.Gemini

    override suspend fun fetchAvailableModels(
        providedApiKey: String,
        customUrl: String,
        flow: String
    ): Result<List<ModelInfoDto>> {
        return try {
            val targetApiKey = providedApiKey.ifBlank { defaultApiKey }.trim()
            if (targetApiKey.isBlank()) {
                throw IllegalStateException("API key is required for ${provider.displayName}. Please enter your API key in Model Settings.")
            }

            val endpoint = "${provider.defaultEndpoint}?key=$targetApiKey"
            Napier.d("[$flow] Dynamically fetching online models from Gemini server: $endpoint", tag = TAG)

            val responseText: String = httpClient.get(endpoint).body()
            Napier.d("[$flow -> Gemini Models RawResponse] Raw models response:\n$responseText", tag = TAG)

            val modelsResponse = jsonParser.decodeFromString<GeminiModelsResponse>(responseText)
            val modelsList = modelsResponse.models?.filter { model ->
                val cleanName = model.name.lowercase()
                val supportsGenerate = model.supportedGenerationMethods?.contains("generateContent") == true
                val isNonVisionType = cleanName.contains("tts") || cleanName.contains("lyria") || cleanName.contains("embedding") || cleanName.contains("aqa")
                supportsGenerate && !isNonVisionType
            } ?: emptyList()

            Napier.d("[$flow -> Result] Found ${modelsList.size} dynamic online Vision models from Gemini server: ${modelsList.map { it.name }}", tag = TAG)
            Result.success(modelsList)
        } catch (ex: Throwable) {
            val userFriendlyMessage = formatAiErrorMessage(ex, provider)
            Napier.e("[$flow -> Exception] $userFriendlyMessage", throwable = ex, tag = TAG)
            Result.failure(IllegalStateException(userFriendlyMessage, ex))
        }
    }

    override suspend fun processPrescriptionImage(
        imageByteArray: ByteArray,
        selectedModel: String,
        providedApiKey: String,
        customUrl: String,
        mimeType: String,
        flow: String,
        onProgress: (step: Int, statusText: String) -> Unit
    ): Result<List<MedicineItem>> {
        return try {
            val targetApiKey = providedApiKey.ifBlank { defaultApiKey }.trim()
            if (targetApiKey.isBlank()) {
                throw IllegalStateException("Gemini API key is missing. Please set your API key in Model Settings.")
            }
            val cleanModel = selectedModel.removePrefix(AppConstants.MODEL_PREFIX_GEMINI).ifBlank { provider.defaultModel }
            onProgress(0, "Encoding image & payload")
            Napier.d("[$flow] Starting processing: provider=${provider.id}, model=$cleanModel, size=${imageByteArray.size} bytes", tag = TAG)

            val base64Image = Base64.encode(imageByteArray)

            onProgress(1, "Reading handwriting")
            val requestPayload = GeminiRequest(
                systemInstruction = SystemInstruction(
                    parts = listOf(Part(text = SINGLE_CALL_PROMPT))
                ),
                contents = listOf(
                    Content(
                        role = "user",
                        parts = listOf(
                            Part(inlineData = InlineData(mimeType = mimeType, data = base64Image)),
                            Part(text = "Please analyze this prescription image and extract all medicine items.")
                        )
                    )
                ),
                generationConfig = GenerationConfig(
                    responseMimeType = AppConstants.MIME_TYPE_JSON,
                    temperature = 0.0,
                    maxOutputTokens = 16384
                )
            )

            val endpoint = "${AppConstants.GEMINI_DEFAULT_ENDPOINT}/$cleanModel:generateContent?key=$targetApiKey"
            var rawResponseText = executeGeminiPostCall(endpoint, requestPayload, flow)
            var parseResult = runCatching { parseTwoPassResponse(rawResponseText) }

            if (parseResult.isFailure) {
                Napier.w("[$flow -> Retry] Parsing failed on first attempt: ${parseResult.exceptionOrNull()?.message}. Retrying request once...", tag = TAG)
                onProgress(1, "Retrying Vision AI request...")
                rawResponseText = executeGeminiPostCall(endpoint, requestPayload, flow)
                parseResult = runCatching { parseTwoPassResponse(rawResponseText) }
            }

            val twoPassResponse = parseResult.getOrElse { ex ->
                throw AiOutputFormatException(rawOutput = rawResponseText, cause = ex)
            }
            onProgress(2, "Matching brand names")

            val items = merge(
                transcription = twoPassResponse.transcription ?: emptyList(),
                enrichment = twoPassResponse.enrichment ?: emptyList()
            )

            onProgress(3, "Finding similar brands")
            Napier.d("[$flow -> Result] Merged ${items.size} MedicineItem objects: $items", tag = TAG)
            Result.success(items)
        } catch (ex: Throwable) {
            val userFriendlyMessage = formatAiErrorMessage(ex, provider)
            Napier.e("[$flow -> Exception] $userFriendlyMessage", throwable = ex, tag = TAG)
            Result.failure(IllegalStateException(userFriendlyMessage, ex))
        }
    }

    override suspend fun processTextPrompt(
        promptText: String,
        selectedModel: String,
        providedApiKey: String,
        customUrl: String,
        flow: String
    ): Result<String> {
        return try {
            val targetApiKey = providedApiKey.ifBlank { defaultApiKey }.trim()
            if (targetApiKey.isBlank()) {
                throw IllegalStateException("Gemini API key is missing. Please set your API key in Model Settings.")
            }
            val cleanModel = selectedModel.removePrefix(AppConstants.MODEL_PREFIX_GEMINI).ifBlank { provider.defaultModel }
            val requestPayload = GeminiRequest(
                contents = listOf(
                    Content(
                        role = "user",
                        parts = listOf(Part(text = promptText))
                    )
                ),
                generationConfig = GenerationConfig(
                    responseMimeType = AppConstants.MIME_TYPE_JSON,
                    temperature = 0.1,
                    maxOutputTokens = 8192
                )
            )

            val endpoint = "${AppConstants.GEMINI_DEFAULT_ENDPOINT}/$cleanModel:generateContent?key=$targetApiKey"
            val rawResponseText = executeGeminiPostCall(endpoint, requestPayload, flow)
            val response = jsonParser.decodeFromString<GeminiResponse>(rawResponseText)
            if (response.error != null) {
                val errorMsg = response.error.message ?: "Unknown error"
                Napier.e("[$flow -> Error] Gemini API returned error: $errorMsg", tag = TAG)
                throw IllegalStateException("Gemini API Error: $errorMsg")
            }
            val candidateText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (candidateText.isNullOrBlank()) {
                throw IllegalStateException("No candidate text response received from Gemini API.")
            }
            val cleaned = cleanJsonResponse(candidateText)
            Result.success(cleaned)
        } catch (ex: Throwable) {
            val userFriendlyMessage = formatAiErrorMessage(ex, provider)
            Napier.e("[$flow -> Exception] $userFriendlyMessage", throwable = ex, tag = TAG)
            Result.failure(IllegalStateException(userFriendlyMessage, ex))
        }
    }

    override suspend fun streamContent(
        promptText: String,
        selectedModel: String,
        providedApiKey: String,
        customUrl: String,
        flow: String,
        onToken: (String) -> Unit
    ): Result<String> {
        return try {
            val targetApiKey = providedApiKey.ifBlank { defaultApiKey }.trim()
            val cleanModel = selectedModel.removePrefix(AppConstants.MODEL_PREFIX_GEMINI).ifBlank { provider.defaultModel }
            val endpoint = "${AppConstants.GEMINI_DEFAULT_ENDPOINT}/$cleanModel:streamGenerateContent?key=$targetApiKey"

            val requestPayload = GeminiRequest(
                contents = listOf(
                    Content(
                        role = "user",
                        parts = listOf(Part(text = promptText))
                    )
                )
            )

            val requestJson = jsonParser.encodeToString(requestPayload)
            val responseText: String = httpClient.post(endpoint) {
                contentType(ContentType.Application.Json)
                setBody(requestJson)
            }.body()

            onToken(responseText)
            Result.success(responseText)
        } catch (ex: Throwable) {
            Result.failure(ex)
        }
    }

    private suspend fun executeGeminiPostCall(
        endpoint: String,
        requestPayload: GeminiRequest,
        flow: String
    ): String {
        val requestJson = jsonParser.encodeToString(requestPayload)
        Napier.d("[$flow] Serialized request JSON (${requestJson.length} bytes). Sending POST to $endpoint", tag = TAG)

        val responseText: String = httpClient.post(endpoint) {
            contentType(ContentType.Application.Json)
            setBody(requestJson)
        }.body()

        Napier.d("[$flow -> RawResponse] Gemini REST API Raw Response:\n$responseText", tag = TAG)
        return responseText
    }

    private fun parseTwoPassResponse(responseText: String): GeminiTwoPassResponse {
        val response = jsonParser.decodeFromString<GeminiResponse>(responseText)

        if (response.error != null) {
            val errorMsg = response.error.message ?: "Unknown error"
            Napier.e("[parseTwoPassResponse -> Error] Gemini API returned error: $errorMsg", tag = TAG)
            throw IllegalStateException("Gemini API Error: $errorMsg")
        }

        val candidate = response.candidates?.firstOrNull()
            ?: throw IllegalStateException("No candidate response received from Gemini API.")

        if (candidate.finishReason == "MAX_TOKENS") {
            Napier.w("[parseTwoPassResponse -> Warning] Response reached MAX_TOKENS limit", tag = TAG)
        }

        val rawContent = candidate.content?.parts?.firstOrNull()?.text
            ?: throw IllegalStateException("No text response received from Gemini API.")

        val cleanedJson = cleanJsonResponse(rawContent)
        val start = cleanedJson.indexOf('{')
        val end = cleanedJson.lastIndexOf('}')
        val jsonToDecode = if (start != -1 && (end > start)) {
            cleanedJson.substring(start, end + 1)
        } else {
            cleanedJson
        }
        val sanitized = AiServiceUtils.sanitizeJsonString(jsonToDecode)
        return jsonParser.decodeFromString<GeminiTwoPassResponse>(sanitized)
    }

    internal fun merge(
        transcription: List<GeminiTranscriptionDto>,
        enrichment: List<GeminiEnrichmentDto>
    ): List<MedicineItem> = AiServiceUtils.mergeTranscriptionAndEnrichment(transcription, enrichment)

    private fun cleanJsonResponse(rawText: String): String = AiServiceUtils.cleanJsonResponse(rawText)

    companion object {
        private const val TAG = "GeminiAiService"
    }
}
