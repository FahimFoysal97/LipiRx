package com.snehonir.lipirx.presentation.results

import com.snehonir.lipirx.data.local.getPlatformEpochMillis
import com.snehonir.lipirx.domain.model.MedicineItem
import com.snehonir.lipirx.domain.session.PrescriptionSessionState
import com.snehonir.lipirx.domain.usecase.FormatMedicineSummaryUseCase
import com.snehonir.lipirx.domain.usecase.LaunchPipelineParams
import com.snehonir.lipirx.domain.usecase.LaunchPrescriptionPipelineUseCase
import com.snehonir.lipirx.domain.usecase.SaveScanSummaryParams
import com.snehonir.lipirx.domain.usecase.SaveScanSummaryUseCase
import com.snehonir.lipirx.presentation.common.LipiRxViewModel
import io.github.aakira.napier.Napier
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json

/**
 * ViewModel managing active prescription scan results, pharmacist reviews, and session state.
 *
 * @property sessionState Central session state flow provider.
 * @property saveScanSummaryUseCase Use case for saving approved scan summaries to local database.
 * @property formatMedicineSummaryUseCase Use case formatting extracted items into clipboard text.
 * @property launchPrescriptionPipelineUseCase Use case for initiating prescription scan pipelines.
 * @property jsonParser JSON serializer instance.
 */
class ScanResultsViewModel(
    private val sessionState: PrescriptionSessionState,
    private val saveScanSummaryUseCase: SaveScanSummaryUseCase,
    private val formatMedicineSummaryUseCase: FormatMedicineSummaryUseCase = FormatMedicineSummaryUseCase(),
    private val launchPrescriptionPipelineUseCase: LaunchPrescriptionPipelineUseCase,
    private val jsonParser: Json
) : LipiRxViewModel<ScanResultsUiState>(ScanResultsUiState()) {

    init {
        launchSafe {
            sessionState.session.collect { data ->
                updateState {
                    copy(
                        imageByteArray = data.imageByteArray,
                        medicines = data.medicines,
                        isSuspendedForApproval = data.isSuspendedForApproval,
                        approvalReason = data.approvalReason,
                        selectedHistoryItem = data.selectedHistoryItem,
                        isLoading = data.isLoading,
                        progress = data.progress,
                        errorMessage = data.errorMessage
                    )
                }
            }
        }
    }

    fun restartAnalysis(flow: String = "App -> $TAG.restartAnalysis") {
        val bytes = sessionState.session.value.imageByteArray
        if (bytes == null || bytes.isEmpty()) {
            Napier.w("[$flow] Cannot restart analysis: image bytes are empty.", tag = TAG)
            return
        }

        launchSafe {
            launchPrescriptionPipelineUseCase(
                LaunchPipelineParams(
                    imageByteArray = bytes,
                    flow = flow,
                    tag = TAG ?: "ScanResultsViewModel"
                )
            )
        }
    }

    fun onUpdateMedicineItem(
        index: Int,
        updatedItem: MedicineItem,
        flow: String = "App -> $TAG.onUpdateMedicineItem"
    ) {
        Napier.d("[$flow] Updating medicine item at index $index: '${updatedItem.medicineName}'", tag = TAG)
        val currentMedicines = currentState.medicines.toMutableList()
        if (index < 0 || index >= currentMedicines.size) return
        currentMedicines[index] = updatedItem
        sessionState.updateMedicineList(currentMedicines)

        launchSafe(Dispatchers.Default) {
            val updatedJsonSummary = runCatching { jsonParser.encodeToString(currentMedicines) }.getOrDefault("")
            if (updatedJsonSummary.isNotBlank()) {
                val historyRecord = currentState.selectedHistoryItem
                val timestamp = historyRecord?.scannedAt ?: getPlatformEpochMillis()
                saveScanSummaryUseCase(
                    SaveScanSummaryParams(
                        summaryText = updatedJsonSummary,
                        timestampMillis = timestamp,
                        flow = "$flow -> saveSummary"
                    )
                )
            }
        }
    }

    fun copyToClipboard(flow: String = "App -> $TAG.copyToClipboard"): String {
        val medicines = currentState.medicines
        val summary = formatMedicineSummaryUseCase(medicines)
        if (summary.isBlank()) return ""
        Napier.d("[$flow] Formatted summary for POS clipboard:\n$summary", tag = TAG)
        return summary
    }

    fun approveAndResumeAnalysis(flow: String = "App -> $TAG.approveAndResumeAnalysis") {
        Napier.d("[$flow] Pharmacist signed off prescription summary", tag = TAG)
        val currentMedicines = currentState.medicines
        sessionState.setResults(
            medicines = currentMedicines,
            isSuspended = false,
            approvalReason = null
        )
        launchSafe(Dispatchers.Default) {
            saveScanSummaryUseCase(
                SaveScanSummaryParams(
                    summaryText = "",
                    medicines = currentMedicines,
                    flow = "$flow -> saveDispensedHistory"
                )
            )
        }
    }

    /** Stops a running analysis. */
    fun stopAnalysis() {
        sessionState.cancelActiveAnalysis()
    }

    fun clearResults() {
        sessionState.resetSession()
    }

    fun clearSelectedHistoryRecord() {
        sessionState.clearHistoryRecord()
    }

    companion object {
        private val TAG = ScanResultsViewModel::class.simpleName
    }
}
