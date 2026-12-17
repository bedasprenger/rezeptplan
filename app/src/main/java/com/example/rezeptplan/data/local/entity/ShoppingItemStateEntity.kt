package com.example.rezeptplan.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Abhak-Status eines konsolidierten Einkaufsartikels.
 * [itemKey] stammt aus [com.example.rezeptplan.domain.usecase.ShoppingListConsolidator.itemKey].
 */
@Entity(
    tableName = "shopping_item_states",
    primaryKeys = ["weekId", "itemKey"],
    foreignKeys = [
        ForeignKey(
            entity = WeeklyPlanEntity::class,
            parentColumns = ["weekId"],
            childColumns = ["weekId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("weekId")],
)
data class ShoppingItemStateEntity(
    val weekId: String,
    val itemKey: String,
    val isChecked: Boolean,
)
