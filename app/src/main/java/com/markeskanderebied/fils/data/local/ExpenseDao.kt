package com.markeskanderebied.fils.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    /** The rows inside one half-open window, newest first. The screen asks for a month. */
    @Query(
        "SELECT * FROM expenses " +
            "WHERE dateMillis >= :startMillis AND dateMillis < :endMillisExclusive " +
            "ORDER BY dateMillis DESC, id DESC"
    )
    fun observeBetween(startMillis: Long, endMillisExclusive: Long): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT COALESCE(SUM(amountMinor), 0) FROM expenses " +
            "WHERE dateMillis >= :startMillis AND dateMillis < :endMillisExclusive"
    )
    fun observeTotalBetween(startMillis: Long, endMillisExclusive: Long): Flow<Long>

    /** One total per category in the window, biggest first. SQLite does the grouping. */
    @Query(
        "SELECT category, SUM(amountMinor) AS totalMinor FROM expenses " +
            "WHERE dateMillis >= :startMillis AND dateMillis < :endMillisExclusive " +
            "GROUP BY category ORDER BY totalMinor DESC"
    )
    fun observeTotalsByCategory(
        startMillis: Long,
        endMillisExclusive: Long
    ): Flow<List<CategoryTotalRow>>

    /** Everything, oldest first, for a full export. */
    @Query("SELECT * FROM expenses ORDER BY dateMillis ASC, id ASC")
    suspend fun all(): List<ExpenseEntity>

    @Insert
    suspend fun insert(entity: ExpenseEntity): Long

    /** One transaction for a whole import. */
    @Insert
    suspend fun insertAll(entities: List<ExpenseEntity>): List<Long>

    @Update
    suspend fun update(entity: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)
}
