package com.example.rezeptplan.data

import android.content.Context
import com.example.rezeptplan.BuildConfig
import com.example.rezeptplan.data.image.RecipeImageService
import com.example.rezeptplan.data.local.AppDatabase
import com.example.rezeptplan.data.remote.GeminiClientProvider
import com.example.rezeptplan.data.remote.GeminiRecipeService
import com.example.rezeptplan.data.repository.WeeklyPlanRepository
import com.example.rezeptplan.domain.usecase.ShoppingListConsolidator

/** Einfache manuelle Dependency Injection; wird von der Application-Klasse gehalten. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val geminiClientProvider = GeminiClientProvider(BuildConfig.GEMINI_API_KEY)

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val shoppingListConsolidator = ShoppingListConsolidator()

    val recipeService: GeminiRecipeService by lazy { GeminiRecipeService(geminiClientProvider) }

    val imageService: RecipeImageService by lazy { RecipeImageService(appContext, geminiClientProvider) }

    val weeklyPlanRepository: WeeklyPlanRepository by lazy {
        WeeklyPlanRepository(
            database = database,
            recipeService = recipeService,
            imageService = imageService,
            consolidator = shoppingListConsolidator,
        )
    }
}
