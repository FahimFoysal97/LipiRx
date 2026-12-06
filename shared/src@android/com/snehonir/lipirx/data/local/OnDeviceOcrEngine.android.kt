package com.snehonir.lipirx.data.local

import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Android actual implementation of [OnDeviceOcrEngine] using Google ML Kit Text Recognition. */
@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class OnDeviceOcrEngine actual constructor() {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    actual suspend fun recognizeText(imageBytes: ByteArray): Result<String> {
        if (imageBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Image bytes cannot be empty"))
        }

        return try {
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                ?: throw IllegalArgumentException("Failed to decode image bytes into Android Bitmap")
            val inputImage = InputImage.fromBitmap(bitmap, 0)

            val text = suspendCancellableCoroutine { continuation ->
                recognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        val extractedText = visionText.text
                        Napier.d("[$TAG] ML Kit On-Device OCR extracted ${extractedText.length} characters", tag = TAG)
                        if (continuation.isActive) {
                            continuation.resume(extractedText)
                        }
                    }
                    .addOnFailureListener { ex ->
                        Napier.e("[$TAG] ML Kit On-Device OCR failed: ${ex.message}", throwable = ex, tag = TAG)
                        if (continuation.isActive) {
                            continuation.resumeWithException(ex)
                        }
                    }
            }
            Result.success(text)
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Throwable) {
            Result.failure(ex)
        }
    }

    companion object {
        private const val TAG = "OnDeviceOcrEngine"
    }
}
