package com.snehonir.lipirx.data.local

import com.snehonir.lipirx.data.remote.dto.ModelInfoDto
import java.io.File
import androidx.core.net.toUri
import androidx.core.graphics.scale
import com.snehonir.lipirx.data.remote.service.getAndroidApplicationContext
import io.github.aakira.napier.Napier

actual fun getPlatformEpochMillis(): Long = System.currentTimeMillis()

actual fun formatEpochMillisToDateTime(epochMillis: Long): String {
    val formatter = java.text.SimpleDateFormat("MMM dd, yyyy, hh:mm:ss a", java.util.Locale.US)
    return formatter.format(java.util.Date(epochMillis))
}

actual fun scanInstalledOnDeviceModels(customDirectoryPath: String?): List<ModelInfoDto> {
    val models = mutableListOf<ModelInfoDto>()
    val extensions = listOf(".litertlm", ".tflite", ".bin", ".gguf", ".task", ".model", ".onnx")
    val ctx = getAndroidApplicationContext()

    val safUris = mutableListOf<android.net.Uri>()
    val externalPath = android.os.Environment.getExternalStorageDirectory().absolutePath
    if (!customDirectoryPath.isNullOrBlank()) {
        if (customDirectoryPath.startsWith("content://")) {
            safUris.add(customDirectoryPath.toUri())
        } else {
            val rel = customDirectoryPath.removePrefix("/storage/emulated/0/").removePrefix(externalPath).removePrefix("/sdcard/").trim('/')
            if (rel.isNotBlank()) {
                safUris.add(
                    android.provider.DocumentsContract.buildTreeDocumentUri(
                        "com.android.externalstorage.documents",
                        "primary:$rel"
                    )
                )
            }
        }
    }

    safUris.add(
        android.provider.DocumentsContract.buildTreeDocumentUri(
            "com.android.externalstorage.documents",
            "primary:Models"
        )
    )

    if (ctx != null) {
        safUris.distinct().forEach { treeUri ->
            runCatching {
                val docId = try {
                    android.provider.DocumentsContract.getTreeDocumentId(treeUri)
                } catch (_: Exception) {
                    treeUri.lastPathSegment ?: ""
                }

                if (docId.isNotBlank()) {
                    val childrenUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(
                        treeUri,
                        docId
                    )

                    ctx.contentResolver.query(
                        childrenUri,
                        arrayOf(
                            android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE
                        ),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        val nameIndex = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val idIndex = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        while (cursor.moveToNext()) {
                            val displayName = if (nameIndex >= 0) cursor.getString(nameIndex) ?: "" else ""
                            val childDocId = if (idIndex >= 0) cursor.getString(idIndex) ?: "" else ""

                            Napier.d("SAF ContentResolver found file: displayName='$displayName', docId='$childDocId'", tag = "PlatformUtils")

                            if (displayName.isNotBlank() && extensions.any { displayName.endsWith(it, ignoreCase = true) }) {
                                val fileUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, childDocId)
                                models.add(
                                    ModelInfoDto(
                                        name = fileUri.toString(),
                                        displayName = displayName
                                    )
                                )
                            }
                        }
                    }
                }
            }.onFailure { ex ->
                Napier.w("SAF ContentResolver query failed for $treeUri: ${ex.message}", tag = "PlatformUtils")
            }

            runCatching {
                val docTree = androidx.documentfile.provider.DocumentFile.fromTreeUri(ctx, treeUri)
                docTree?.listFiles()?.forEach { doc ->
                    val name = doc.name.orEmpty()
                    if (doc.isFile && extensions.any { name.endsWith(it, ignoreCase = true) }) {
                        models.add(
                            ModelInfoDto(
                                name = doc.uri.toString(),
                                displayName = name
                            )
                        )
                    }
                }
            }
        }
    }

    val pathsToSearch = mutableListOf<File>()
    if (!customDirectoryPath.isNullOrBlank() && !customDirectoryPath.startsWith("content://")) {
        val customDir = File(customDirectoryPath)
        if (customDir.exists() && customDir.isDirectory) pathsToSearch.add(customDir)
    }

    listOf(
        File("/storage/emulated/0/Models"),
        File("/sdcard/Models"),
        File("/storage/emulated/0/Download"),
        File("/sdcard/Download")
    ).forEach { dir ->
        if (dir.exists() && dir.isDirectory) pathsToSearch.add(dir)
    }

    pathsToSearch.distinctBy { it.absolutePath }.forEach { dir ->
        runCatching {
            dir.walkTopDown().maxDepth(2).forEach { file ->
                if (file.isFile && extensions.any { file.name.endsWith(it, ignoreCase = true) }) {
                    models.add(
                        ModelInfoDto(
                            name = file.absolutePath,
                            displayName = file.name
                        )
                    )
                }
            }
        }
    }

    return models.distinctBy { it.displayName }
}

actual fun compressAndScalePrescriptionImage(
    imageBytes: ByteArray,
    maxDimensionPx: Int,
    quality: Int
): ByteArray {
    if (imageBytes.isEmpty()) return imageBytes
    return runCatching {
        val options = android.graphics.BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)

        val width = options.outWidth
        val height = options.outHeight

        if (width <= 0 || height <= 0) return imageBytes
        if (width <= maxDimensionPx && height <= maxDimensionPx) return imageBytes

        val maxDim = maxOf(width, height)
        val scaleRatio = maxDim.toFloat() / maxDimensionPx.toFloat()

        val decodeOptions = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = scaleRatio.toInt().coerceAtLeast(1)
        }

        val originalBitmap = android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOptions)
            ?: return imageBytes

        val currentWidth = originalBitmap.width
        val currentHeight = originalBitmap.height
        val finalRatio = maxOf(currentWidth, currentHeight).toFloat() / maxDimensionPx.toFloat()

        val scaledBitmap = if (finalRatio > 1.0f) {
            val targetWidth = (currentWidth / finalRatio).toInt().coerceAtLeast(1)
            val targetHeight = (currentHeight / finalRatio).toInt().coerceAtLeast(1)
            originalBitmap.scale(targetWidth, targetHeight)
        } else {
            originalBitmap
        }

        val outputStream = java.io.ByteArrayOutputStream()
        val format = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            android.graphics.Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            android.graphics.Bitmap.CompressFormat.WEBP
        }
        scaledBitmap.compress(format, quality, outputStream)
        val compressed = outputStream.toByteArray()

        if (scaledBitmap != originalBitmap) {
            scaledBitmap.recycle()
        }
        originalBitmap.recycle()

        compressed
    }.getOrDefault(imageBytes)
}
