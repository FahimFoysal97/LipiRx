package com.snehonir.lipirx.presentation.home

/**
 * Immutable UI state snapshot for home prescription capture screen.
 *
 * @property historyCount Count of saved prescription scan records.
 */
data class HomeUiState(
    val historyCount: Int = 0
)
