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

    /**
     * The window narrowed by a category and a search pattern, newest first. Both
     * filters live in the WHERE clause, so the rows and the total below can never
     * disagree about what is on screen. A null category and the pattern "%" mean no
     * narrowing, and [pattern] is built by `SearchPattern`, which escapes the user's
     * own wildcards.
     */
    @Query(
        "SELECT * FROM expenses " +
            "WHERE dateMillis >= :startMillis AND dateMillis < :endMillisExclusive " +
            "AND (:category IS NULL OR category = :category) " +
            "AND (title LIKE :pattern ESCAPE '\\' OR note LIKE :pattern ESCAPE '\\') " +
            "ORDER BY dateMillis DESC, id DESC"
    )
    fun observeFiltered(
        startMillis: Long,
        endMillisExclusive: Long,
        category: String?,
        pattern: String
    ): Flow<List<ExpenseEntity>>

    /** The total of exactly the rows [observeFiltered] returns. */
    @Query(
        "SELECT COALESCE(SUM(amountMinor), 0) FROM expenses " +
            "WHERE dateMillis >= :startMillis AND dateMillis < :endMillisExclusive " +
            "AND (:category IS NULL OR category = :category) " +
            "AND (title LIKE :pattern ESCAPE '\\' OR note LIKE :pattern ESCAPE '\\')"
    )
    fun observeFilteredTotal(
        startMillis: Long,
        endMillisExclusive: Long,
        category: String?,
        pattern: String
    ): Flow<Long>

    /** The expenses that repeat monthly, oldest first: the templates to carry forward. */
    @Query("SELECT * FROM expenses WHERE repeatMonthly = 1 ORDER BY dateMillis ASC, id ASC")
    suspend fun recurring(): List<ExpenseEntity>

    @Query("UPDATE expenses SET repeatMonthly = :repeating WHERE id = :id")
    suspend fun setRepeating(id: Long, repeating: Boolean)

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
