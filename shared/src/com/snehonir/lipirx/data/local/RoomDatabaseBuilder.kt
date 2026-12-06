package com.snehonir.lipirx.data.local

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * Builds and initializes [LipiRxRoomDatabase] instance using KMP bundled SQLite driver and IO dispatcher context.
 */
fun getRoomDatabase(builder: RoomDatabase.Builder<LipiRxRoomDatabase>): LipiRxRoomDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
