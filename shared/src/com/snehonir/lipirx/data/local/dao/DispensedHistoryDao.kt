package com.snehonir.lipirx.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.snehonir.lipirx.data.local.entity.DispensedHistoryEntity

/**
 * Room DAO managing historical dispensed brand records for constructing generic episodic memory.
 */
@Dao
interface DispensedHistoryDao {
    /** Queries previously dispensed brand names for a specific generic composition. */
    @Query("SELECT dispensedBrand FROM DispensedHistory WHERE genericName LIKE '%' || :generic || '%' ORDER BY id DESC LIMIT 3")
    fun getMatchedBrands(generic: String): List<String>

    /** Inserts or replaces a dispensed history record. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertDispensedHistory(entity: DispensedHistoryEntity)
}
