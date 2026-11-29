package com.snehonir.lipirx.data.local

import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.github.aakira.napier.Napier
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class OnDeviceOcrEngine actual constructor() {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    actual suspend fun recognizeText(imageBytes: ByteArray): Result<String> {
        if (imageBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Image bytes cannot be empty"))
        }

        return runCatching {
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                ?: throw IllegalArgumentException("Failed to decode image bytes into Android Bitmap")
            val inputImage = InputImage.fromBitmap(bitmap, 0)

            suspendCancellableCoroutine { continuation ->
                recognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        val text = visionText.text
                        Napier.d("[$TAG] ML Kit On-Device OCR extracted ${text.length} characters", tag = TAG)
                        if (continuation.isActive) {
                            continuation.resume(Result.success(text))
                        }
                    }
                    .addOnFailureListener { ex ->
                        Napier.e("[$TAG] ML Kit On-Device OCR failed: ${ex.message}", throwable = ex, tag = TAG)
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(ex))
                        }
                    }
            }.getOrThrow()
        }
    }

    companion object {
        private const val TAG = "OnDeviceOcrEngine"
    }
}
