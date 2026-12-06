package com.snehonir.lipirx.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * SQLite database entity storing key-value application settings.
 */
@Entity(tableName = "AppConfig")
data class AppConfigEntity(
    @PrimaryKey val configKey: String,
    val configValue: String
)
