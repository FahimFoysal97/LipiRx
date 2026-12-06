package com.snehonir.lipirx.ui

import androidx.compose.runtime.Composable

/** Platform-specific back gesture/button event handler composable (`expect`/`actual`). */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)
