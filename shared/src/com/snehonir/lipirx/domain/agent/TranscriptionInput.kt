package com.snehonir.lipirx.domain.agent

import com.snehonir.lipirx.common.AppConstants
import com.snehonir.lipirx.domain.model.AiProvider
import com.snehonir.lipirx.domain.model.OnDeviceStrategy

/**
 * Data container representing prescription image payload and AI execution parameters for Vision OCR.
 *
 * @property imageByteArray Prescription camera or gallery image bytes.
 * @property selectedModel Selected primary AI model name.
 * @property provider Assigned primary AI provider.
 * @property providedApiKey Primary API authentication key.
 * @property customUrl Custom endpoint URL for local OpenAI-compatible instances (Ollama/vLLM).
 * @property mimeType Image MIME type string (`image/jpeg`, `image/png`).
 * @property strategy Active on-device execution strategy ([OnDeviceStrategy]).
 * @property fallbackProvider Assigned fallback AI provider.
 * @property fallbackModel Assigned fallback model name.
 * @property fallbackApiKey Fallback API authentication key.
 * @property onProgress Progress callback reporting step number and status message text.
 * @property sessionId Scan session telemetry identifier.
 */
data class TranscriptionInput(
    val imageByteArray: ByteArray,
    val selectedModel: String,
    val provider: AiProvider,
    val providedApiKey: String = "",
    val customUrl: String = "",
    val mimeType: String = AppConstants.MIME_TYPE_JPEG,
    val strategy: OnDeviceStrategy = OnDeviceStrategy.HYBRID_FALLBACK,
    val fallbackProvider: AiProvider? = null,
    val fallbackModel: String = "",
    val fallbackApiKey: String = "",
    val onProgress: (step: Int, statusText: String) -> Unit = { _, _ -> },
    val sessionId: String = ""
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        val otherInput = other as? TranscriptionInput ?: return false
        return imageByteArray.contentEquals(otherInput.imageByteArray) &&
                selectedModel == otherInput.selectedModel &&
                provider == otherInput.provider &&
                providedApiKey == otherInput.providedApiKey &&
                customUrl == otherInput.customUrl &&
                mimeType == otherInput.mimeType &&
                strategy == otherInput.strategy &&
                fallbackProvider == otherInput.fallbackProvider &&
                fallbackModel == otherInput.fallbackModel &&
                fallbackApiKey == otherInput.fallbackApiKey &&
                sessionId == otherInput.sessionId
    }

    override fun hashCode(): Int {
        var result = imageByteArray.contentHashCode()
        result = 31 * result + selectedModel.hashCode()
        result = 31 * result + provider.hashCode()
        result = 31 * result + providedApiKey.hashCode()
        result = 31 * result + customUrl.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + strategy.hashCode()
        result = 31 * result + (fallbackProvider?.hashCode() ?: 0)
        result = 31 * result + fallbackModel.hashCode()
        result = 31 * result + fallbackApiKey.hashCode()
        result = 31 * result + sessionId.hashCode()
        return result
    }
}
