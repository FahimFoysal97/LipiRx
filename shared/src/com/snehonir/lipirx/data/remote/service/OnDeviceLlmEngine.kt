package com.snehonir.lipirx.data.remote.service

/**
 * Platform-specific LiteRT-LM engine running local `.litertlm` SLM model inference.
 */
expect class OnDeviceLlmEngine() {
    /** Returns true if a valid local .litertlm model file is detected. */
    fun isModelInstalled(): Boolean

    /** Returns absolute file path of installed local .litertlm model, or null. */
    fun getInstalledModelPath(): String?

    /** Executes local SLM text prompt inference. */
    suspend fun runTextPrompt(promptText: String, modelName: String): Result<String>

    /** Executes local SLM vision OCR inference on image bytes. */
    suspend fun runVisionOcr(imageByteArray: ByteArray, modelName: String): Result<String>
}
