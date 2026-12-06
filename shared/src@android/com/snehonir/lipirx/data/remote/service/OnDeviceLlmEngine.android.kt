package com.snehonir.lipirx.data.remote.service

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.snehonir.lipirx.data.local.scanInstalledOnDeviceModels
import com.snehonir.lipirx.data.remote.prompt.SINGLE_CALL_PROMPT
import io.github.aakira.napier.Napier
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import androidx.core.net.toUri

import org.koin.core.context.GlobalContext

/** Helper retrieving Android application context from Global Koin DI context. */
fun getAndroidApplicationContext(): Context? {
    return runCatching {
        GlobalContext.get().get<Context>()
    }.getOrNull()
}

/** Android actual implementation of [OnDeviceLlmEngine] running LiteRT-LM `.litertlm` model inference with NPU/GPU/CPU hardware fallback. */
actual class OnDeviceLlmEngine actual constructor() {
    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()

    private var currentEngine: Engine? = null

    actual fun isModelInstalled(): Boolean {
        return getInstalledModelPath() != null
    }

    actual fun getInstalledModelPath(): String? {
        val models = scanInstalledOnDeviceModels()
        return models.firstOrNull()?.name
    }

    actual suspend fun runTextPrompt(
        promptText: String,
        modelName: String
    ): Result<String> = withContext(dispatcher) {
        runCatching {
            val engine = getOrInitEngine(modelName)
            val conversation = engine.createConversation()
            val response = conversation.sendMessage(promptText)
            response.toString()
        }.onFailure { ex ->
            if (ex.message?.contains("not initialized", ignoreCase = true) == true) {
                currentEngine = null
            }
        }
    }

    actual suspend fun runVisionOcr(
        imageByteArray: ByteArray,
        modelName: String
    ): Result<String> = withContext(dispatcher) {
        runCatching {
            val engine = getOrInitEngine(modelName)
            val conversation = engine.createConversation()
            val response = conversation.sendMessage(SINGLE_CALL_PROMPT)
            response.toString()
        }.onFailure { ex ->
            if (ex.message?.contains("not initialized", ignoreCase = true) == true) {
                currentEngine = null
            }
        }
    }

    private fun resolveModelPathToPhysicalFile(pathOrUri: String): String {
        if (pathOrUri.isBlank()) return getInstalledModelPath() ?: ""
        if (File(pathOrUri).exists()) return pathOrUri

        val ctx = getAndroidApplicationContext()
        if (pathOrUri.startsWith("content://") && ctx != null) {
            val uri = pathOrUri.toUri()
            val fileName = runCatching {
                val doc = androidx.documentfile.provider.DocumentFile.fromSingleUri(ctx, uri)
                doc?.name
            }.getOrNull().orEmpty().ifBlank {
                uri.lastPathSegment?.substringAfterLast("/")?.substringAfterLast(":")?.ifBlank { "model.litertlm" } ?: "model.litertlm"
            }

            val cacheFile = File(ctx.cacheDir, fileName)
            if (cacheFile.exists() && cacheFile.length() > 0) {
                return cacheFile.absolutePath
            }

            runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    cacheFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            if (cacheFile.exists() && cacheFile.length() > 0) {
                return cacheFile.absolutePath
            }
        }

        return pathOrUri
    }

    private fun getOrInitEngine(modelName: String): Engine {
        val existing = currentEngine
        if (existing != null) return existing

        val rawPath = resolveModelPathToPhysicalFile(modelName)
        val modelPath = if (rawPath.isNotBlank() && File(rawPath).exists()) {
            rawPath
        } else {
            getInstalledModelPath() ?: throw IllegalStateException("No installed local SLM model file found on device storage.")
        }

        val backendsToTry = listOf(
            Backend.NPU() to "NPU",
            Backend.GPU() to "GPU",
            Backend.CPU() to "CPU"
        )

        var lastException: Throwable? = null
        for ((backend, backendName) in backendsToTry) {
            try {
                Napier.i("[$TAG] Attempting LiteRT engine initialization with hardware backend '$backendName' on '$modelPath'...", tag = TAG)
                val engine = Engine(
                    EngineConfig(
                        modelPath = modelPath,
                        backend = backend
                    )
                )
                engine.initialize()
                val testConversation = engine.createConversation()
                testConversation.close()

                currentEngine = engine
                Napier.i("[$TAG -> Success] Successfully initialized LiteRT engine with hardware backend '$backendName'", tag = TAG)
                return engine
            } catch (ex: Throwable) {
                Napier.w("[$TAG -> Warning] LiteRT backend '$backendName' initialization test failed (${ex.message}). Trying fallback backend...", tag = TAG)
                lastException = ex
            }
        }

        throw IllegalStateException("Failed to initialize LiteRT engine on any hardware backend", lastException)
    }

    companion object {
        private const val TAG = "OnDeviceLlmEngine"
    }
}
