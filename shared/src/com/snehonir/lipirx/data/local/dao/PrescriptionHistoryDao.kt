package com.snehonir.lipirx.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.snehonir.lipirx.data.local.entity.PrescriptionHistoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for saved prescription scan history entities.
 */
@Dao
interface PrescriptionHistoryDao {
    /** Reads all saved prescription scan history records. */
    @Query("SELECT * FROM PrescriptionHistory ORDER BY id DESC")
    fun getAllHistory(): List<PrescriptionHistoryEntity>

    /** Observes reactive updates to prescription scan history records. */
    @Query("SELECT * FROM PrescriptionHistory ORDER BY id DESC")
    fun getAllHistoryFlow(): Flow<List<PrescriptionHistoryEntity>>

    /** Inserts or replaces a prescription history entity. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertHistory(entity: PrescriptionHistoryEntity)

    /** Deletes a specific prescription history record by ID. */
    @Query("DELETE FROM PrescriptionHistory WHERE id = :id")
    fun deleteHistoryRecord(id: Long)

    /** Clears all prescription history records. */
    @Query("DELETE FROM PrescriptionHistory")
    fun clearAllHistory()
}
