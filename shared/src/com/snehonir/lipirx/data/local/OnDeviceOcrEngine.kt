package com.snehonir.lipirx.data.local

/**
 * Platform-specific on-device text recognition engine (Google ML Kit Text Recognition on Android).
 */
@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect class OnDeviceOcrEngine() {
    /**
     * Executes local handwriting OCR text recognition on prescription image bytes.
     *
     * @param imageBytes Prescription image bytes.
     * @return [Result] containing extracted text string on success.
     */
    suspend fun recognizeText(imageBytes: ByteArray): Result<String>
}
