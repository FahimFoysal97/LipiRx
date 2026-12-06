package com.snehonir.lipirx.presentation.results

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.snehonir.lipirx.data.local.entity.PrescriptionHistoryEntity
import com.snehonir.lipirx.domain.agent.AgentStatus
import com.snehonir.lipirx.domain.agent.PipelineProgress
import com.snehonir.lipirx.domain.agent.RxAgentType
import com.snehonir.lipirx.domain.model.MedicineItem
import com.snehonir.lipirx.presentation.common.HistoryChip
import com.snehonir.lipirx.presentation.common.LipiRxScaffold
import com.snehonir.lipirx.presentation.common.PrimaryButton
import com.snehonir.lipirx.presentation.common.SecondaryButton
import com.snehonir.lipirx.presentation.results.components.AnalysisHeader
import com.snehonir.lipirx.presentation.results.components.CardReview
import com.snehonir.lipirx.presentation.results.components.MedicineItemCard
import com.snehonir.lipirx.presentation.results.components.UndoKind
import com.snehonir.lipirx.presentation.results.components.findDuplicateGenerics
import com.snehonir.lipirx.presentation.results.components.rememberReviewState
import com.snehonir.lipirx.presentation.results.components.toCardProgress
import com.snehonir.lipirx.resources.Res
import com.snehonir.lipirx.resources.btn_cancel
import com.snehonir.lipirx.resources.btn_check_all_clear
import com.snehonir.lipirx.resources.btn_copied
import com.snehonir.lipirx.resources.btn_copy_summary
import com.snehonir.lipirx.resources.btn_done
import com.snehonir.lipirx.resources.btn_keep_waiting
import com.snehonir.lipirx.resources.btn_scan_again
import com.snehonir.lipirx.resources.btn_sign_off_finish
import com.snehonir.lipirx.resources.btn_stop
import com.snehonir.lipirx.resources.btn_stop_analysis
import com.snehonir.lipirx.resources.btn_undo
import com.snehonir.lipirx.resources.cd_back_to_history
import com.snehonir.lipirx.resources.content_desc_prescription
import com.snehonir.lipirx.resources.dialog_leave_body
import com.snehonir.lipirx.resources.dialog_leave_confirm
import com.snehonir.lipirx.resources.dialog_leave_title
import com.snehonir.lipirx.resources.dialog_signoff_body
import com.snehonir.lipirx.resources.dialog_signoff_confirm
import com.snehonir.lipirx.resources.dialog_signoff_title
import com.snehonir.lipirx.resources.dialog_stay
import com.snehonir.lipirx.resources.dialog_stop_message
import com.snehonir.lipirx.resources.dialog_stop_title
import com.snehonir.lipirx.resources.disclaimer_text
import com.snehonir.lipirx.resources.error_n_still_to_check
import com.snehonir.lipirx.resources.error_read_failed_title
import com.snehonir.lipirx.resources.field_reading_pending
import com.snehonir.lipirx.resources.filter_all_count
import com.snehonir.lipirx.resources.filter_to_check_count
import com.snehonir.lipirx.resources.label_all_checked
import com.snehonir.lipirx.resources.label_medicines_found
import com.snehonir.lipirx.resources.label_n_to_check_before_sign_off
import com.snehonir.lipirx.resources.label_one_medicine_found
import com.snehonir.lipirx.resources.label_pharmacist_verified
import com.snehonir.lipirx.resources.no_medicines_subtitle
import com.snehonir.lipirx.resources.no_medicines_title
import com.snehonir.lipirx.resources.prescription_scanned
import com.snehonir.lipirx.resources.results_title
import com.snehonir.lipirx.resources.saved_prescription_record
import com.snehonir.lipirx.resources.tap_to_zoom
import com.snehonir.lipirx.resources.undo_checked_many
import com.snehonir.lipirx.resources.undo_checked_one
import com.snehonir.lipirx.resources.undo_confirmed
import com.snehonir.lipirx.resources.undo_reviewed
import com.snehonir.lipirx.resources.undo_updated
import com.snehonir.lipirx.resources.view_compact
import com.snehonir.lipirx.resources.view_detailed
import com.snehonir.lipirx.ui.BackHandler
import com.snehonir.lipirx.ui.rememberReduceMotion
import com.snehonir.lipirx.ui.theme.Lipi
import com.snehonir.lipirx.ui.theme.icons.AgentIcon
import com.snehonir.lipirx.ui.theme.icons.CopyVectorIcon
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.material3.TextButton as StopTextButton

/** How long the Copy button shows "Copied" before going back to normal. */
private const val COPIED_FEEDBACK_MS = 2_000L

/** How long the undo bar stays after a review step. */
private const val UNDO_VISIBLE_MS = 6_000L

/**
 * View composable rendering interactive medicine cards, compact/detailed filters, duplicate generic detection,
 * live execution ticker, and pharmacist review sign-off controls.
 *
 * @param imageByteArray Prescription scan image bytes.
 * @param medicines Extracted prescription medicine items.
 * @param isSuspendedForApproval True if pipeline is suspended at the Pharmacist Approval Gate.
 * @param approvalReason Rationale for pharmacist approval gate suspension.
 * @param selectedHistoryItem Selected prescription history record if viewing historical scan.
 * @param isLoading True if pipeline analysis is actively executing.
 * @param progress Live pipeline progress state snapshot.
 * @param errorMessage Optional error message string.
 * @param onStopAnalysis Callback stopping running pipeline analysis.
 * @param onZoom Callback opening fullscreen image preview dialog.
 * @param onCopySummary Callback copying prescription summary to clipboard.
 * @param onDone Callback completing scan session and clearing state.
 * @param onRescan Callback re-triggering prescription analysis.
 * @param onApproveAndConfirm Callback resuming execution after pharmacist sign-off.
 * @param onUpdateMedicineItem Callback saving edited medicine item changes.
 * @param onHistoryClick Callback navigating to scan history screen.
 * @param onBackFromHistory Callback returning from history detail view.
 */
@Composable
fun MedicineListView(
    imageByteArray: ByteArray?,
    medicines: List<MedicineItem>,
    isSuspendedForApproval: Boolean = false,
    approvalReason: String? = null,
    selectedHistoryItem: PrescriptionHistoryEntity? = null,
    onZoom: () -> Unit,
    onCopySummary: () -> Unit,
    onDone: () -> Unit = {},
    onRescan: () -> Unit = {},
    onApproveAndConfirm: () -> Unit = {},
    onUpdateMedicineItem: ((index: Int, updatedItem: MedicineItem) -> Unit)? = null,
    onHistoryClick: (() -> Unit)? = null,
    onBackFromHistory: (() -> Unit)? = null,
    isLoading: Boolean = false,
    progress: PipelineProgress = PipelineProgress(),
    errorMessage: String? = null,
    onStopAnalysis: () -> Unit = {},
) {
    val isHistory = selectedHistoryItem != null
    val reduceMotion = rememberReduceMotion()

    // ── Review state ─────────────────────────────────────────────────────────
    // Review only exists for a finished live scan. History is read-only.
    val review = rememberReviewState()
    var signedOff by rememberSaveable { mutableStateOf(false) }
    var signOffError by remember { mutableStateOf(false) }
    val reviewActive = !isLoading && !isHistory && medicines.isNotEmpty()

    // A new run or prescription record starts from a clean slate.
    LaunchedEffect(isLoading, imageByteArray, selectedHistoryItem) {
        if (isLoading || selectedHistoryItem != null) {
            review.reset()
            signedOff = false
            signOffError = false
        }
    }

    // Flags and duplicates are only trustworthy once the agents have finished.
    val duplicates = remember(medicines, isLoading) {
        if (isLoading) emptyMap() else findDuplicateGenerics(medicines)
    }
    fun flagOpen(i: Int) = medicines.getOrNull(i)?.needsReview == true && i !in review.flags
    fun duplicateOpen(i: Int) = duplicates[i] != null && i !in review.dups

    val pendingCount = if (reviewActive) medicines.indices.count { it !in review.checked } else 0
    val clearIndices = if (reviewActive && !signedOff) {
        medicines.indices.filter { it !in review.checked && !flagOpen(it) && !duplicateOpen(it) }
    } else {
        emptyList()
    }
    LaunchedEffect(pendingCount) { if (pendingCount == 0) signOffError = false }

    val cardProgress = remember(progress, isLoading) { progress.toCardProgress(isLoading) }
    var confirmStop by remember { mutableStateOf(false) }
    var compactView by rememberSaveable { mutableStateOf(false) }

    var showOnlyPending by rememberSaveable { mutableStateOf(false) }
    val filterActive = showOnlyPending && pendingCount > 0

    // Order never changes (numbers keep matching the paper prescription and cards do not jump
    // while agents work). The "To check" filter is how open items are surfaced.
    val visibleItems = remember(medicines, filterActive, review.checked) {
        medicines.withIndex().filter { !filterActive || it.index !in review.checked }.toList()
    }

    val canEdit = selectedHistoryItem == null && onUpdateMedicineItem != null

    // ── Dialog state ─────────────────────────────────────────────────────────
    var showSignOffConfirm by remember { mutableStateOf(false) }
    var pendingExit by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Only guard when leaving a live scan that has not been signed off yet.
    val guardedExit: (() -> Unit) -> (() -> Unit) = { action ->
        {
            if (reviewActive && !signedOff) pendingExit = action else action()
        }
    }

    // ── Copy feedback ────────────────────────────────────────────────────────
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_FEEDBACK_MS.milliseconds)
            copied = false
        }
    }

    val handleBackNavigation: () -> Unit = {
        when {
            isHistory -> onBackFromHistory?.invoke()
            isLoading -> confirmStop = true
            else -> guardedExit(onDone).invoke()
        }
    }

    BackHandler(enabled = true) {
        handleBackNavigation()
    }

    LipiRxScaffold(
        title = selectedHistoryItem?.formattedDateTime ?: stringResource(Res.string.results_title),
        subtitle = if (selectedHistoryItem != null) stringResource(Res.string.saved_prescription_record) else null,
        onBack = handleBackNavigation,
        backContentDescription = if (selectedHistoryItem != null) stringResource(Res.string.cd_back_to_history) else "",
        topBarActions = {
            if (selectedHistoryItem == null && onHistoryClick != null) {
                HistoryChip(onClick = onHistoryClick)
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = 190.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // No header for a failed or canceled run: the error card below says what happened.
                if (!isHistory && (isLoading || medicines.isNotEmpty())) {
                    item {
                        AnalysisHeader(
                            progress = progress,
                            imageByteArray = imageByteArray,
                            isRunning = isLoading,
                            isSuspended = !isLoading && isSuspendedForApproval && !signedOff,
                            onZoom = onZoom,
                            reduceMotion = reduceMotion,
                            medicineCount = medicines.size,
                            openCount = pendingCount,
                            signedOff = signedOff,
                        )
                    }
                }

                if (isHistory) {
                    item {
                        SummaryCard(
                            medicineCount = medicines.size,
                            imageByteArray = imageByteArray,
                            onZoom = onZoom
                        )
                    }
                }

                if (!isLoading && medicines.size > 1) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (pendingCount > 0) {
                                FilterPill(
                                    text = stringResource(Res.string.filter_all_count, medicines.size),
                                    selected = !filterActive,
                                    accent = Lipi.Primary,
                                    onClick = { showOnlyPending = false }
                                )
                                FilterPill(
                                    text = stringResource(
                                        Res.string.filter_to_check_count,
                                        pendingCount
                                    ),
                                    selected = filterActive,
                                    accent = Lipi.OnAmber,
                                    icon = Icons.Default.Warning,
                                    onClick = { showOnlyPending = true }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            // Compact collapses every finished card to one line; open ones keep their amber note.
                            FilterPill(
                                text = stringResource(if (compactView) Res.string.view_detailed else Res.string.view_compact),
                                selected = compactView,
                                accent = Lipi.Primary,
                                onClick = { compactView = !compactView }
                            )
                        }
                    }
                }

                // One tap for every medicine with nothing open. Flagged and duplicate ones stay for a human.
                if (clearIndices.size >= 2) {
                    item {
                        SecondaryButton(
                            text = stringResource(Res.string.btn_check_all_clear, clearIndices.size),
                            icon = Icons.Default.Check,
                            onClick = { review.markAllChecked(clearIndices) },
                            modifier = Modifier.fillMaxWidth(),
                            height = 48.dp,
                            fontSize = 14,
                        )
                    }
                }

                if (medicines.isEmpty() && isLoading) {
                    item {
                        ReadingPlaceholderCard(
                            running = progress.worker(RxAgentType.TRANSCRIPTION).status == AgentStatus.RUNNING,
                            reduceMotion = reduceMotion,
                        )
                    }
                }

                if (medicines.isEmpty() && !isLoading) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = Lipi.Surface,
                            border = BorderStroke(1.dp, Lipi.CardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (errorMessage != null) Res.string.error_read_failed_title
                                        else Res.string.no_medicines_title
                                    ),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Lipi.Ink
                                )
                                Text(
                                    text = errorMessage ?: stringResource(Res.string.no_medicines_subtitle),
                                    fontSize = 12.5.sp,
                                    color = Lipi.Muted,
                                    textAlign = TextAlign.Center
                                )
                                // Give the empty state a way forward.
                                if (selectedHistoryItem == null) {
                                    Spacer(modifier = Modifier.size(4.dp))
                                    PrimaryButton(
                                        text = stringResource(Res.string.btn_scan_again),
                                        icon = Icons.Default.Refresh,
                                        onClick = onRescan,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                items(visibleItems, key = { it.index }) { (originalIndex, item) ->
                    val cardReview = if (reviewActive) {
                        CardReview(
                            checked = originalIndex in review.checked,
                            flagOpen = flagOpen(originalIndex),
                            duplicateWith = if (duplicateOpen(originalIndex)) {
                                duplicates[originalIndex].orEmpty()
                            } else {
                                emptyList()
                            },
                        )
                    } else {
                        null
                    }
                    MedicineItemCard(
                        index = originalIndex + 1,
                        item = item,
                        progress = cardProgress,
                        isEditable = canEdit && !isLoading,
                        compact = compactView && !isLoading,
                        reduceMotion = reduceMotion,
                        review = cardReview,
                        animateAssign = isLoading,
                        onConfirmFlag = {
                            review.confirmFlag(originalIndex, item.medicineName, duplicateOpen(originalIndex))
                        },
                        onConfirmDuplicate = {
                            review.confirmDuplicate(originalIndex, item.medicineName, flagOpen(originalIndex))
                        },
                        onMarkChecked = { review.markChecked(originalIndex, item.medicineName) },
                        // The zoom preview is the existing way to compare a value with the paper.
                        onShowSource = if (reviewActive && imageByteArray != null) onZoom else null,
                        onUpdateItem = { updated ->
                            if (reviewActive) {
                                review.edited(originalIndex, item.medicineName, item, duplicateOpen(originalIndex))
                            }
                            onUpdateMedicineItem?.invoke(originalIndex, updated)
                        },
                        modifier = Modifier.animateItem()
                    )
                }

                item {
                    Text(
                        text = stringResource(Res.string.disclaimer_text),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        fontSize = 11.sp,
                        color = Lipi.Muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Every review step can be undone for a few seconds.
                review.undo?.let { entry ->
                    LaunchedEffect(entry.id) {
                        delay(UNDO_VISIBLE_MS.milliseconds)
                        review.dismissUndo()
                    }
                    val message = when (entry.kind) {
                        UndoKind.CHECKED_ONE -> stringResource(Res.string.undo_checked_one, entry.arg)
                        UndoKind.CHECKED_MANY -> stringResource(Res.string.undo_checked_many, entry.arg)
                        UndoKind.CONFIRMED -> stringResource(Res.string.undo_confirmed, entry.arg)
                        UndoKind.REVIEWED -> stringResource(Res.string.undo_reviewed, entry.arg)
                        UndoKind.UPDATED -> stringResource(Res.string.undo_updated, entry.arg)
                    }
                    UndoSnackbar(
                        message = message,
                        onUndo = {
                            review.consumeUndo()?.let { (index, previous) ->
                                onUpdateMedicineItem?.invoke(index, previous)
                            }
                        },
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Lipi.Surface,
                    shadowElevation = 16.dp,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(1.dp, Lipi.CardBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when {
                            isLoading -> {
                                StopTextButton(
                                    onClick = { confirmStop = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.btn_stop_analysis),
                                        color = Lipi.Error,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }

                            // Review: the button is always there, and says what is missing when it is pressed too early.
                            reviewActive && !signedOff -> {
                                Text(
                                    text = if (pendingCount > 0) {
                                        stringResource(Res.string.label_n_to_check_before_sign_off, pendingCount)
                                    } else {
                                        stringResource(Res.string.label_all_checked, medicines.size)
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Lipi.Ink,
                                )
                                if (isSuspendedForApproval && !approvalReason.isNullOrBlank()) {
                                    Text(
                                        text = approvalReason,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = Lipi.Muted,
                                    )
                                }
                                if (signOffError && pendingCount > 0) {
                                    Text(
                                        text = stringResource(Res.string.error_n_still_to_check, pendingCount),
                                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                        fontSize = 13.sp,
                                        color = Lipi.Error,
                                    )
                                }
                                PrimaryButton(
                                    text = stringResource(Res.string.btn_sign_off_finish),
                                    icon = Icons.Default.Check,
                                    onClick = {
                                        // One tap should not verify a prescription: confirm first.
                                        if (pendingCount > 0) signOffError = true else showSignOffConfirm = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            else -> {
                                if (reviewActive && signedOff) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Lipi.Primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = stringResource(Res.string.label_pharmacist_verified),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Lipi.OnPrimaryContainer,
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // Nothing to copy when there are no medicines.
                                    if (medicines.isNotEmpty()) {
                                        SecondaryButton(
                                            text = stringResource(if (copied) Res.string.btn_copied else Res.string.btn_copy_summary),
                                            icon = if (copied) Icons.Default.Check else CopyVectorIcon,
                                            onClick = {
                                                onCopySummary()
                                                copied = true
                                            },
                                            modifier = Modifier.weight(1f),
                                            height = 52.dp
                                        )
                                    }

                                    val handleDoneAction: () -> Unit =
                                        if (selectedHistoryItem != null && onBackFromHistory != null) {
                                            onBackFromHistory
                                        } else {
                                            guardedExit(onDone)
                                        }

                                    PrimaryButton(
                                        text = stringResource(Res.string.btn_done),
                                        icon = Icons.Default.Check,
                                        onClick = handleDoneAction,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Stop confirmation (button, top-bar back, system Back) ────────────────
    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text(stringResource(Res.string.dialog_stop_title)) },
            text = { Text(stringResource(Res.string.dialog_stop_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmStop = false
                    onStopAnalysis()
                }) { Text(stringResource(Res.string.btn_stop), color = Lipi.Error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) {
                    Text(stringResource(Res.string.btn_keep_waiting))
                }
            },
            containerColor = Lipi.Surface
        )
    }

    // ── Sign-off confirmation ────────────────────────────────────────────────
    if (showSignOffConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOffConfirm = false },
            title = { Text(stringResource(Res.string.dialog_signoff_title)) },
            text = { Text(stringResource(Res.string.dialog_signoff_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showSignOffConfirm = false
                    signedOff = true
                    onApproveAndConfirm()
                }) {
                    Text(stringResource(Res.string.dialog_signoff_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOffConfirm = false }) {
                    Text(stringResource(Res.string.btn_cancel))
                }
            },
            containerColor = Lipi.Surface
        )
    }

    // ── Leaving with unverified items ────────────────────────────────────────
    pendingExit?.let { exit ->
        AlertDialog(
            onDismissRequest = { pendingExit = null },
            title = { Text(stringResource(Res.string.dialog_leave_title)) },
            text = { Text(stringResource(Res.string.dialog_leave_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingExit = null
                    exit()
                }) {
                    Text(stringResource(Res.string.dialog_leave_confirm), color = Lipi.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExit = null }) {
                    Text(stringResource(Res.string.dialog_stay))
                }
            },
            containerColor = Lipi.Surface
        )
    }
}

/** Dark bar with one action. Appears above the bottom bar after a review step. */
@Composable
private fun UndoSnackbar(message: String, onUndo: () -> Unit) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(14.dp),
        color = Lipi.Ink,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                fontSize = 13.sp,
                color = Lipi.Surface,
            )
            TextButton(onClick = onUndo) {
                Text(
                    text = stringResource(Res.string.btn_undo),
                    color = Lipi.Surface,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    medicineCount: Int,
    imageByteArray: ByteArray?,
    onZoom: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = imageByteArray != null, role = Role.Button, onClick = onZoom),
        shape = shape,
        color = Lipi.Surface,
        border = BorderStroke(1.dp, Lipi.CardBorder),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (imageByteArray != null) {
                // Bigger thumbnail: this is what people compare the results against.
                AsyncImage(
                    model = imageByteArray,
                    contentDescription = stringResource(Res.string.content_desc_prescription),
                    modifier = Modifier
                        .size(64.dp, 80.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Lipi.ImageWell),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (medicineCount == 1) stringResource(Res.string.label_one_medicine_found) else stringResource(
                        Res.string.label_medicines_found,
                        medicineCount
                    ),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Lipi.Ink
                )
                if (imageByteArray != null) {
                    Text(
                        text = stringResource(Res.string.prescription_scanned),
                        fontSize = 12.sp,
                        color = Lipi.Muted
                    )
                }
            }
            if (imageByteArray != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Lipi.Primary
                    )
                    Text(
                        text = stringResource(Res.string.tap_to_zoom),
                        fontSize = 11.sp,
                        color = Lipi.Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 40.dp),
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.15f) else Lipi.Surface,
        border = BorderStroke(1.dp, if (selected) accent else Lipi.Outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = accent
                )
            }
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) accent else Lipi.Muted
            )
        }
    }
}

/** Shown before the first medicine is found, so the screen is never empty while reading. */
@Composable
private fun ReadingPlaceholderCard(running: Boolean, reduceMotion: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Lipi.Surface,
        border = BorderStroke(1.dp, Lipi.CardBorder),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AgentIcon(
                agent = RxAgentType.TRANSCRIPTION,
                status = if (running) AgentStatus.RUNNING else AgentStatus.WAITING,
                size = 32.dp,
                showDoneBadge = false,
                reduceMotion = reduceMotion,
            )
            Text(
                text = stringResource(Res.string.field_reading_pending),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Lipi.Muted,
            )
        }
    }
}