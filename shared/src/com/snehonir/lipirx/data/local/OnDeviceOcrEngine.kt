package com.snehonir.lipirx.data.local

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect class OnDeviceOcrEngine() {
    suspend fun recognizeText(imageBytes: ByteArray): Result<String>
}
