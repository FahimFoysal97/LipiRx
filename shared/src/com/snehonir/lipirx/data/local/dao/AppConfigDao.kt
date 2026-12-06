package com.snehonir.lipirx.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.snehonir.lipirx.data.local.entity.AppConfigEntity

/**
 * Room DAO managing application configuration key-value pairs in SQLite.
 */
@Dao
interface AppConfigDao {
    /** Reads a configuration string value by key name. */
    @Query("SELECT configValue FROM AppConfig WHERE configKey = :key LIMIT 1")
    fun getConfigValue(key: String): String?

    /** Inserts or replaces a configuration key-value entity. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveConfigValue(entity: AppConfigEntity)
}
