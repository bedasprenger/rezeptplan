package com.example.rezeptplan.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.rezeptplan.data.local.entity.DayMenuEntity
import com.example.rezeptplan.data.local.entity.RecipeEntity
import com.example.rezeptplan.data.local.entity.WeeklyPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyPlanDao {

    @Query("SELECT * FROM weekly_plans ORDER BY createdAtMillis DESC LIMIT 1")
    fun observeLatestPlan(): Flow<WeeklyPlanEntity?>

    @Query("SELECT * FROM weekly_plans ORDER BY createdAtMillis DESC")
    fun observeAllPlans(): Flow<List<WeeklyPlanEntity>>

    @Query("SELECT * FROM day_menus WHERE weekId = :weekId ORDER BY dayIndex")
    fun observeDays(weekId: String): Flow<List<DayMenuEntity>>

    @Query("SELECT * FROM recipes WHERE weekId = :weekId ORDER BY dayIndex, courseType")
    fun observeRecipes(weekId: String): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE weekId = :weekId ORDER BY dayIndex, courseType")
    suspend fun getRecipes(weekId: String): List<RecipeEntity>

    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun getRecipe(recipeId: String): RecipeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: WeeklyPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<DayMenuEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipes(recipes: List<RecipeEntity>)

    @Query("DELETE FROM weekly_plans WHERE weekId = :weekId")
    suspend fun deletePlan(weekId: String)

    @Query("SELECT weekId FROM weekly_plans ORDER BY createdAtMillis DESC LIMIT -1 OFFSET :keep")
    suspend fun getPlanIdsBeyond(keep: Int): List<String>

    @Query("UPDATE recipes SET localImagePath = :path WHERE id = :recipeId")
    suspend fun updateImagePath(recipeId: String, path: String?)

    /**
     * Ersetzt einen Wochenplan vollständig. Ein bestehender Plan derselben Woche wird zuerst
     * gelöscht; per CASCADE verschwinden dabei auch Tage, Rezepte und der Abhak-Status.
     */
    @Transaction
    suspend fun replacePlan(
        plan: WeeklyPlanEntity,
        days: List<DayMenuEntity>,
        recipes: List<RecipeEntity>,
    ) {
        deletePlan(plan.weekId)
        insertPlan(plan)
        insertDays(days)
        insertRecipes(recipes)
    }
}
