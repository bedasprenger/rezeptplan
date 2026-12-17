package com.example.rezeptplan.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.rezeptplan.data.local.entity.ShoppingItemStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingListDao {

    @Query("SELECT itemKey FROM shopping_item_states WHERE weekId = :weekId AND isChecked = 1")
    fun observeCheckedKeys(weekId: String): Flow<List<String>>

    @Upsert
    suspend fun upsert(state: ShoppingItemStateEntity)

    @Query("UPDATE shopping_item_states SET isChecked = 0 WHERE weekId = :weekId")
    suspend fun uncheckAll(weekId: String)
}
