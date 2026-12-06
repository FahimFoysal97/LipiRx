package com.snehonir.lipirx.domain.usecase

import com.snehonir.lipirx.data.local.entity.PrescriptionHistoryEntity
import com.snehonir.lipirx.domain.common.LipiRxSuspendUseCase
import com.snehonir.lipirx.domain.common.LipiRxUseCase
import com.snehonir.lipirx.domain.model.MedicineItem
import com.snehonir.lipirx.domain.repository.PrescriptionRepository
import kotlinx.coroutines.flow.Flow

// ── Query Scan History ────────────────────────────────────────────────────────
/**
 * Parameters for querying scan history records.
 *
 * @property flow Diagnostic telemetry flow tag.
 */
data class GetHistoryParams(val flow: String = "")

/**
 * Use case for querying or observing saved prescription scan history from local SQLite storage.
 *
 * @property repository Prescription repository interface.
 */
class GetScanHistoryUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<GetHistoryParams, List<PrescriptionHistoryEntity>> {

    override suspend fun invoke(params: GetHistoryParams): Result<List<PrescriptionHistoryEntity>> {
        return repository.safeDbCall(params.flow) {
            repository.getHistory(params.flow)
        }
    }

    /**
     * Observes real-time updates to prescription scan history.
     *
     * @param flow Diagnostic telemetry flow tag.
     * @return [Flow] emitting updated lists of [PrescriptionHistoryEntity].
     */
    fun observe(flow: String = ""): Flow<List<PrescriptionHistoryEntity>> {
        return repository.getHistoryFlow(flow)
    }
}

/**
 * Parameters for persisting scan summaries and dispensed medicine records.
 *
 * @property summaryText Serialized prescription JSON or summary text.
 * @property timestampMillis Epoch timestamp in milliseconds.
 * @property medicines Extracted list of medicine items.
 * @property flow Diagnostic telemetry flow tag.
 */
data class SaveScanSummaryParams(
    val summaryText: String,
    val timestampMillis: Long = 0L,
    val medicines: List<MedicineItem> = emptyList(),
    val flow: String = ""
)

/**
 * Use case for saving prescription scan summaries and medicine records to local SQLite storage.
 *
 * @property repository Prescription repository interface.
 */
class SaveScanSummaryUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<SaveScanSummaryParams, Unit> {

    override suspend fun invoke(params: SaveScanSummaryParams): Result<Unit> {
        return repository.safeDbCall(params.flow) {
            if (params.summaryText.isNotBlank()) {
                repository.saveSummary(params.summaryText, params.timestampMillis, params.flow)
            }
            if (params.medicines.isNotEmpty()) {
                repository.saveDispensedHistory(params.medicines, params.flow)
            }
        }
    }
}

/**
 * Parameters for deleting individual scan records or clearing history.
 *
 * @property recordId Specific ID of the record to delete, if applicable.
 * @property clearAll Whether to delete all scan history records.
 * @property flow Diagnostic telemetry flow tag.
 */
data class DeleteHistoryParams(
    val recordId: Long? = null,
    val clearAll: Boolean = false,
    val flow: String = ""
)

/**
 * Use case for deleting scan history records from local SQLite database.
 *
 * @property repository Prescription repository interface.
 */
class DeleteScanHistoryUseCase(
    private val repository: PrescriptionRepository
) : LipiRxSuspendUseCase<DeleteHistoryParams, Unit> {

    override suspend fun invoke(params: DeleteHistoryParams): Result<Unit> {
        return repository.safeDbCall(params.flow) {
            if (params.clearAll) {
                repository.clearAllHistory(params.flow)
            } else if (params.recordId != null) {
                repository.deleteHistoryRecord(params.recordId, params.flow)
            }
        }
    }
}

/**
 * Pure use case formatting a list of [MedicineItem] instances into a copyable plain text clipboard summary.
 */
class FormatMedicineSummaryUseCase : LipiRxUseCase<List<MedicineItem>, String> {
    override fun invoke(params: List<MedicineItem>): String {
        if (params.isEmpty()) return ""
        return params.joinToString(separator = "\n") { item ->
            val genericPart = if (item.genericName.isNotBlank()) " (${item.genericName})" else ""
            val schedulePart = if (item.schedule.isNotBlank()) " - ${item.schedule}" else ""
            "• ${item.formattedFullName}$genericPart$schedulePart | Qty: ${item.formattedQuantity}"
        }
    }
}
