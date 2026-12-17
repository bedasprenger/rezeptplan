package com.example.rezeptplan.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Ein Tag (0 = Montag … 6 = Sonntag) eines Wochenplans. */
@Entity(
    tableName = "day_menus",
    primaryKeys = ["weekId", "dayIndex"],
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
data class DayMenuEntity(
    val weekId: String,
    val dayIndex: Int,
    val dayOfWeek: String,
    val totalPrepTimeMinutes: Int,
)
