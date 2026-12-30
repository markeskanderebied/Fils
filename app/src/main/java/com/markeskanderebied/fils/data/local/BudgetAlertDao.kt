package com.markeskanderebied.fils.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BudgetAlertDao {

    @Query(
        "SELECT COUNT(*) FROM budget_alerts " +
            "WHERE category = :category AND monthStartMillis = :monthStartMillis"
    )
    suspend fun countFor(category: String, monthStartMillis: Long): Int

    /** A second alert for the same category and month is ignored, never doubled. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: BudgetAlertEntity)
}
