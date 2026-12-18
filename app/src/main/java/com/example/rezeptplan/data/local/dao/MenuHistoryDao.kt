package com.example.rezeptplan.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.rezeptplan.data.local.entity.MenuHistoryEntity

@Dao
interface MenuHistoryDao {

    @Insert
    suspend fun insert(entry: MenuHistoryEntity)

    /** Titel-Blöcke der jüngsten Generierungen, neueste zuerst. */
    @Query("SELECT titles FROM menu_history ORDER BY createdAtMillis DESC LIMIT :limit")
    suspend fun recentTitles(limit: Int): List<String>

    @Query(
        "DELETE FROM menu_history WHERE id NOT IN " +
            "(SELECT id FROM menu_history ORDER BY createdAtMillis DESC LIMIT :keep)",
    )
    suspend fun pruneTo(keep: Int)
}
