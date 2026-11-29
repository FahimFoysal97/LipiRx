package com.snehonir.lipirx.data.local

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class OnDeviceOcrEngine actual constructor() {
    actual suspend fun recognizeText(imageBytes: ByteArray): Result<String> {
        return Result.failure(UnsupportedOperationException("On-device ML Kit OCR is only available on Android"))
    }
}
