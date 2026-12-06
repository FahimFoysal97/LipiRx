package com.snehonir.lipirx.presentation.results.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.snehonir.lipirx.domain.model.MedicineItem

/**
 * What the card needs to know about its review state. When this is null (history, read-only call
 * sites) the card keeps its old look and has no review controls.
 *
 * @param checked the pharmacist has checked this medicine
 * @param flagOpen the safety agent flagged it and nobody has confirmed or changed it yet
 * @param duplicateWith names of other medicines with the same generic, empty once reviewed
 */
@Immutable
data class CardReview(
    val checked: Boolean,
    val flagOpen: Boolean,
    val duplicateWith: List<String> = emptyList(),
) {
    val needsAttention: Boolean get() = flagOpen || duplicateWith.isNotEmpty()
}

/** Enumeration of pharmacist review action types that can be undone. */
enum class UndoKind { CHECKED_ONE, CHECKED_MANY, CONFIRMED, REVIEWED, UPDATED }

/** One step that can be undone. Holds the review sets as they were before the step. */
@Immutable
data class UndoEntry(
    val id: Long,
    val kind: UndoKind,
    /** Medicine name, or the count for [UndoKind.CHECKED_MANY]. */
    val arg: String,
    val checked: Set<Int>,
    val flags: Set<Int>,
    val dups: Set<Int>,
    /** The item as it was before an edit, so undo can put it back. */
    val restoreItem: Pair<Int, MedicineItem>? = null,
)

/**
 * Review progress for one scan. Medicines are identified by their position, which never changes
 * while the screen is open (the numbers match the paper prescription).
 *
 * A medicine counts as checked only after someone acted on it: marked it, confirmed or changed its
 * flag, or reviewed its duplicate hint. Nothing is checked automatically.
 */
@Stable
class ReviewState(
    checked: Set<Int> = emptySet(),
    flags: Set<Int> = emptySet(),
    dups: Set<Int> = emptySet(),
) {
    var checked by mutableStateOf(checked)
        private set
    var flags by mutableStateOf(flags)
        private set
    var dups by mutableStateOf(dups)
        private set
    var undo by mutableStateOf<UndoEntry?>(null)
        private set

    private var nextId = 0L

    fun reset() {
        checked = emptySet()
        flags = emptySet()
        dups = emptySet()
        undo = null
    }

    private fun push(kind: UndoKind, arg: String, restoreItem: Pair<Int, MedicineItem>? = null) {
        undo = UndoEntry(++nextId, kind, arg, checked, flags, dups, restoreItem)
    }

    /** "It is correct" on a flagged value. Checks the medicine unless a duplicate hint is still open. */
    fun confirmFlag(index: Int, name: String, duplicateOpen: Boolean) {
        push(UndoKind.CONFIRMED, name)
        flags = flags + index
        if (!duplicateOpen) checked = checked + index
    }

    /** "I reviewed this" on a duplicate hint. Checks the medicine unless its flag is still open. */
    fun confirmDuplicate(index: Int, name: String, flagOpen: Boolean) {
        push(UndoKind.REVIEWED, name)
        dups = dups + index
        if (!flagOpen) checked = checked + index
    }

    fun markChecked(index: Int, name: String) {
        push(UndoKind.CHECKED_ONE, name)
        checked = checked + index
    }

    fun markAllChecked(indices: Collection<Int>) {
        if (indices.isEmpty()) return
        push(UndoKind.CHECKED_MANY, indices.size.toString())
        checked = checked + indices
    }

    /** The pharmacist changed the medicine in the edit dialog. */
    fun edited(index: Int, name: String, previous: MedicineItem, duplicateOpen: Boolean) {
        push(UndoKind.UPDATED, name, restoreItem = index to previous)
        flags = flags + index
        if (!duplicateOpen) checked = checked + index
    }

    /** Puts the review sets back and returns the item to restore, if the step was an edit. */
    fun consumeUndo(): Pair<Int, MedicineItem>? {
        val entry = undo ?: return null
        checked = entry.checked
        flags = entry.flags
        dups = entry.dups
        undo = null
        return entry.restoreItem
    }

    fun dismissUndo() {
        undo = null
    }
}

/** Saver implementation for persisting [ReviewState] across configuration changes and process death. */
private val ReviewStateSaver: Saver<ReviewState, List<List<Int>>> = Saver(
    save = { listOf(it.checked.toList(), it.flags.toList(), it.dups.toList()) },
    restore = { ReviewState(it[0].toSet(), it[1].toSet(), it[2].toSet()) },
)

@Composable
fun rememberReviewState(): ReviewState = rememberSaveable(saver = ReviewStateSaver) { ReviewState() }

private val NoGeneric = setOf("", "n/a", "na", "unknown", "none", "-", "nil", "not specified", "unparsed", "null", "not available")

private fun normalizeGeneric(name: String): String =
    name.lowercase().replace(Regex("""[^\w\s]"""), "").replace(Regex("""\s+"""), " ").trim()

/**
 * Medicines that share a generic name, keyed by position. The value lists the other medicines in the
 * group. A medicine with no generic name is never part of a group.
 */
fun findDuplicateGenerics(items: List<MedicineItem>): Map<Int, List<String>> {
    val groups = items.withIndex()
        .map { it.index to normalizeGeneric(it.value.genericName) }
        .filter { it.second !in NoGeneric }
        .groupBy({ it.second }, { it.first })
        .filterValues { it.size > 1 }
    val result = mutableMapOf<Int, List<String>>()
    groups.values.forEach { group ->
        group.forEach { i ->
            result[i] = group.filter { it != i }.map { items[it].medicineName.trim() }
        }
    }
    return result
}