package com.snehonir.lipirx.presentation.common

import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.aakira.napier.Napier

@Composable
actual fun rememberFolderPickerLauncher(onFolderSelected: (folderPath: String) -> Unit): () -> Unit {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val takeFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            }
            val resolvedPath = parseTreeUriToPath(uri)
            Napier.d("Selected folder Uri: $uri -> Resolved path: '$resolvedPath'", tag = "FolderPicker")
            onFolderSelected(uri.toString())
        }
    }

    return remember(launcher) {
        { launcher.launch(null) }
    }
}

private fun parseTreeUriToPath(uri: Uri): String {
    val docId = try {
        DocumentsContract.getTreeDocumentId(uri)
    } catch (e: Exception) {
        uri.path ?: ""
    }

    return when {
        docId.startsWith("primary:") -> {
            val relativePath = docId.substringAfter("primary:")
            @Suppress("DEPRECATION")
            val storageBase = Environment.getExternalStorageDirectory().absolutePath
            if (relativePath.isNotBlank()) "$storageBase/$relativePath" else storageBase
        }
        docId.contains(":") -> {
            val parts = docId.split(":")
            val volume = parts[0]
            val relativePath = parts.getOrNull(1) ?: ""
            if (volume.isNotBlank()) "/storage/$volume/$relativePath".removeSuffix("/") else docId
        }
        else -> docId
    }
}
