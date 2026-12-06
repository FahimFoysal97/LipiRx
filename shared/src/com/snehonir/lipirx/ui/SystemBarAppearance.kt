package com.snehonir.lipirx.ui

import androidx.compose.runtime.Composable

/** Platform-specific status bar and navigation bar icon contrast appearance controller composable (`expect`/`actual`). */
@Composable
expect fun SystemBarAppearance(darkTheme: Boolean)
