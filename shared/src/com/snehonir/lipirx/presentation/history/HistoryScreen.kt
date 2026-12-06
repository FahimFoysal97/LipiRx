package com.snehonir.lipirx.presentation.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.snehonir.lipirx.data.local.entity.PrescriptionHistoryEntity
import org.koin.compose.viewmodel.koinViewModel

/**
 * Screen composable displaying prescription scan history, detail opening, and record deletion.
 *
 * @param viewModel History ViewModel instance managing SQLite history flows.
 * @param onClose Callback closing history view.
 * @param onSelectRecord Callback when a historical prescription record is selected.
 */
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = koinViewModel(),
    onClose: () -> Unit,
    onSelectRecord: (PrescriptionHistoryEntity) -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.loadHistoryList()
    }

    val uiState by viewModel.uiState.collectAsState()

    HistoryView(
        historyList = uiState.historyList,
        onClose = onClose,
        onSelectRecord = { record ->
            viewModel.openRecord(record)
            onSelectRecord(record)
        },
        onDeleteRecord = { id ->
            viewModel.deleteRecord(id)
        },
        onClearAllHistory = {
            viewModel.clearAllHistory()
        }
    )
}
