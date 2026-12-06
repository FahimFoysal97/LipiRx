package com.snehonir.lipirx.presentation.common

import androidx.compose.runtime.Composable

/** Remembers folder picker launcher for acquiring Storage Access Framework directory tree permissions. */
@Composable
expect fun rememberFolderPickerLauncher(onFolderSelected: (folderPath: String) -> Unit): () -> Unit
