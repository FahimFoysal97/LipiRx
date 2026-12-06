package com.snehonir.lipirx.presentation.history

import com.snehonir.lipirx.data.local.entity.PrescriptionHistoryEntity
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Immutable UI state snapshot for prescription scan history screen.
 *
 * @property historyList List of prescription history entities.
 * @property isLoading True if history list is loading from database.
 */
data class HistoryUiState(
    val historyList: ImmutableList<PrescriptionHistoryEntity> = persistentListOf(),
    val isLoading: Boolean = false
)
