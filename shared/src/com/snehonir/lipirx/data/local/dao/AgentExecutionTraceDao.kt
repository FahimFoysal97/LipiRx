package com.snehonir.lipirx.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.snehonir.lipirx.data.local.entity.AgentExecutionTraceEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for AgentOps forensic execution trace entities.
 */
@Dao
interface AgentExecutionTraceDao {
    /** Reads recent AgentOps execution traces up to [limit]. */
    @Query("SELECT * FROM AgentExecutionTrace ORDER BY id DESC LIMIT :limit")
    fun getAgentTraces(limit: Int): List<AgentExecutionTraceEntity>

    /** Observes reactive updates to AgentOps execution traces up to [limit]. */
    @Query("SELECT * FROM AgentExecutionTrace ORDER BY id DESC LIMIT :limit")
    fun getAgentTracesFlow(limit: Int): Flow<List<AgentExecutionTraceEntity>>

    /** Inserts or replaces an AgentOps trace entity. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertTrace(entity: AgentExecutionTraceEntity)

    /** Deletes specific AgentOps execution trace entities by ID. */
    @Query("DELETE FROM AgentExecutionTrace WHERE id IN (:traceIds)")
    fun deleteAgentTraces(traceIds: List<Long>)

    /** Clears all AgentOps execution trace entities. */
    @Query("DELETE FROM AgentExecutionTrace")
    fun clearAgentTraces()
}
