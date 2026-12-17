package com.example.rezeptplan.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.rezeptplan.domain.model.CourseType
import com.example.rezeptplan.domain.model.Ingredient

/** Ein Gang eines Tagesmenüs inkl. lokalem Bildpfad (context.filesDir). */
@Entity(
    tableName = "recipes",
    foreignKeys = [
        ForeignKey(
            entity = WeeklyPlanEntity::class,
            parentColumns = ["weekId"],
            childColumns = ["weekId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("weekId"), Index(value = ["weekId", "dayIndex", "courseType"], unique = true)],
)
data class RecipeEntity(
    @PrimaryKey val id: String,
    val weekId: String,
    val dayIndex: Int,
    val courseType: CourseType,
    val title: String,
    val description: String,
    val prepTimeMinutes: Int,
    @Embedded(prefix = "nutrition_") val nutrition: NutritionEmbedded,
    val ingredients: List<Ingredient>,
    val steps: List<String>,
    val imagePrompt: String,
    val localImagePath: String?,
)

/** Nährwerte als eingebettete Spalten. */
data class NutritionEmbedded(
    val caloriesKcal: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    /** Seit DB-Version 2. */
    @ColumnInfo(defaultValue = "0")
    val fiberGrams: Double = 0.0,
    /** Seit DB-Version 2; als JSON-Liste gespeichert. */
    @ColumnInfo(defaultValue = "[]")
    val micronutrientHighlights: List<String> = emptyList(),
)
