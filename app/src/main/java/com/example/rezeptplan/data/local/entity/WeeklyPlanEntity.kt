package com.example.rezeptplan.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Kopf eines gespeicherten Wochenplans. */
@Entity(tableName = "weekly_plans")
data class WeeklyPlanEntity(
    @PrimaryKey val weekId: String,
    val title: String,
    /** Zeitpunkt der Generierung (Epoch-Millis); der neueste Plan wird angezeigt. */
    val createdAtMillis: Long,
)
