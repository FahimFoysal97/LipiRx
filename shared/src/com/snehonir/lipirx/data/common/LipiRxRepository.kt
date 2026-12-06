package com.snehonir.lipirx.data.common

/**
 * Base repository interface providing safe database transaction execution wrapper.
 */
interface LipiRxRepository {
    /** Executes a database suspend action safely, wrapping database exceptions in [Result]. */
    suspend fun <T> safeDbCall(
        flow: String = "",
        block: suspend () -> T
    ): Result<T>
}
