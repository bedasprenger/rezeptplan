package com.example.rezeptplan.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.rezeptplan.data.local.dao.MenuHistoryDao
import com.example.rezeptplan.data.local.dao.ShoppingListDao
import com.example.rezeptplan.data.local.dao.WeeklyPlanDao
import com.example.rezeptplan.data.local.entity.DayMenuEntity
import com.example.rezeptplan.data.local.entity.MenuHistoryEntity
import com.example.rezeptplan.data.local.entity.RecipeEntity
import com.example.rezeptplan.data.local.entity.ShoppingItemStateEntity
import com.example.rezeptplan.data.local.entity.WeeklyPlanEntity

@Database(
    entities = [
        WeeklyPlanEntity::class,
        DayMenuEntity::class,
        RecipeEntity::class,
        ShoppingItemStateEntity::class,
        MenuHistoryEntity::class,
    ],
    version = 3,
    exportSchema = true,
    autoMigrations = [
        // v2: Ballaststoffe und Mikronährstoff-Highlights; Frühstück nutzt CourseType.BREAKFAST.
        AutoMigration(from = 1, to = 2),
        // v3: kompakter Menü-Verlauf gegen Wiederholungen.
        AutoMigration(from = 2, to = 3),
    ],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun weeklyPlanDao(): WeeklyPlanDao
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun menuHistoryDao(): MenuHistoryDao

    companion object {
        private const val DATABASE_NAME = "rezeptplan.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
    }
}
