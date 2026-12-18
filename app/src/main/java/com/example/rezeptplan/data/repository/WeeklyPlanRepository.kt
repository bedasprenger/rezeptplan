package com.example.rezeptplan.data.repository

import com.example.rezeptplan.data.image.RecipeImageService
import com.example.rezeptplan.data.local.AppDatabase
import com.example.rezeptplan.data.local.assembleWeeklyPlan
import com.example.rezeptplan.data.local.entity.MenuHistoryEntity
import com.example.rezeptplan.data.local.entity.ShoppingItemStateEntity
import com.example.rezeptplan.data.local.toDomain
import com.example.rezeptplan.data.local.toEntities
import com.example.rezeptplan.data.remote.GeminiRecipeService
import com.example.rezeptplan.data.remote.WeeklyPlanDtoMapper
import com.example.rezeptplan.data.remote.WeeklyPlanValidator
import com.example.rezeptplan.domain.model.WeeklyPlan
import com.example.rezeptplan.domain.usecase.ShoppingListConsolidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.atomic.AtomicInteger

/**
 * Zentrale Datenquelle: Room ist die einzige Wahrheit (offline-fähig),
 * Gemini füllt sie bei Bedarf.
 */
class WeeklyPlanRepository(
    database: AppDatabase,
    private val recipeService: GeminiRecipeService,
    private val imageService: RecipeImageService,
    private val consolidator: ShoppingListConsolidator = ShoppingListConsolidator(),
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val planDao = database.weeklyPlanDao()
    private val shoppingDao = database.shoppingListDao()
    private val historyDao = database.menuHistoryDao()
    private val mapper = WeeklyPlanDtoMapper(consolidator)
    private val imageMutex = Mutex()

    /** Aktueller (zuletzt generierter) Wochenplan inkl. Einkaufsliste mit Abhak-Status. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCurrentPlan(): Flow<WeeklyPlan?> =
        planDao.observeLatestPlan()
            .distinctUntilChanged()
            .flatMapLatest { plan ->
                if (plan == null) {
                    flowOf(null)
                } else {
                    combine(
                        planDao.observeDays(plan.weekId),
                        planDao.observeRecipes(plan.weekId),
                        shoppingDao.observeCheckedKeys(plan.weekId),
                    ) { days, recipes, checkedKeys ->
                        val recipesByDay = recipes.groupBy { it.dayIndex }
                        val dayMenusForList = days.sortedBy { it.dayIndex }.flatMap { day ->
                            recipesByDay[day.dayIndex].orEmpty().map { it.toDomain() }
                        }
                        val shoppingList = consolidator.consolidate(dayMenusForList, checkedKeys.toSet())
                        assembleWeeklyPlan(plan, days, recipes, shoppingList)
                    }
                }
            }

    /**
     * Generiert einen neuen Wochenplan (Mo–So der kommenden Woche), speichert ihn in Room
     * und gibt ihn zurück. Bilder werden separat über [generateMissingImages] erzeugt.
     */
    suspend fun generateWeek(
        preferences: String? = null,
        onProgress: (GenerationProgress) -> Unit = {},
    ): WeeklyPlan {
        val weekStart = upcomingWeekStart()
        val weekId = weekIdFor(weekStart)

        val previousTitles = previousDishTitles()
        val dto = recipeService.generateWeeklyPlan(weekStart, preferences, previousTitles) { attempt, max ->
            onProgress(GenerationProgress.GeneratingRecipes(attempt, max))
        }

        onProgress(GenerationProgress.SavingPlan)
        val generationId = java.lang.Long.toString(clock.millis(), 36)
        val plan = mapper.toDomain(dto, weekId, generationId)
        val (planEntity, dayEntities, recipeEntities) = plan.toEntities(createdAtMillis = clock.millis())
        planDao.replacePlan(planEntity, dayEntities, recipeEntities)
        historyDao.insert(
            MenuHistoryEntity(
                weekId = weekId,
                createdAtMillis = clock.millis(),
                titles = plan.days.flatMap { listOfNotNull(it.breakfast, it.starter, it.mainCourse, it.dessert) }.joinToString("\n") { it.title },
            ),
        )
        historyDao.pruneTo(KEEP_HISTORY)
        pruneOldPlans()
        return plan
    }

    /**
     * Erzeugt alle fehlenden Rezeptbilder einer Woche (max. [IMAGE_PARALLELISM] gleichzeitig)
     * und speichert die lokalen Pfade in Room. Einzelne Fehler brechen den Vorgang nicht ab.
     */
    suspend fun generateMissingImages(
        weekId: String,
        onProgress: (GenerationProgress.GeneratingImages) -> Unit = {},
    ): ImageGenerationResult = imageMutex.withLock {
        val recipes = planDao.getRecipes(weekId).map { it.toDomain() }
        val total = recipes.size
        val completed = AtomicInteger(0)
        val failed = AtomicInteger(0)
        val cached = AtomicInteger(0)
        var firstError: Throwable? = null
        val semaphore = Semaphore(IMAGE_PARALLELISM)

        onProgress(GenerationProgress.GeneratingImages(0, total, 0))

        coroutineScope {
            recipes.map { recipe ->
                async {
                    semaphore.withPermit {
                        val hadImage = recipe.localImagePath?.let { java.io.File(it).isFile } == true
                        try {
                            val path = imageService.getOrCreateImage(recipe)
                            if (hadImage) cached.incrementAndGet()
                            if (path != recipe.localImagePath) planDao.updateImagePath(recipe.id, path)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            failed.incrementAndGet()
                            synchronized(this@WeeklyPlanRepository) { if (firstError == null) firstError = e }
                        }
                        onProgress(
                            GenerationProgress.GeneratingImages(completed.incrementAndGet(), total, failed.get()),
                        )
                    }
                }
            }.awaitAll()
        }

        ImageGenerationResult(
            generated = total - failed.get() - cached.get(),
            alreadyCached = cached.get(),
            failed = failed.get(),
            firstError = firstError,
        )
    }

    /** Speichert den Abhak-Status eines Einkaufsartikels dauerhaft in Room. */
    suspend fun setShoppingItemChecked(weekId: String, name: String, unit: String, checked: Boolean) {
        shoppingDao.upsert(
            ShoppingItemStateEntity(
                weekId = weekId,
                itemKey = ShoppingListConsolidator.itemKey(name, unit),
                isChecked = checked,
            ),
        )
    }

    /** Setzt alle Häkchen der Einkaufsliste zurück. */
    suspend fun resetShoppingList(weekId: String) = shoppingDao.uncheckAll(weekId)

    /**
     * Gerichte der letzten [HISTORY_WEEKS_IN_PROMPT] Generierungen plus aller noch gespeicherten Pläne
     * (deckt auch Pläne ab, die vor Einführung des Verlaufs erstellt wurden).
     */
    private suspend fun previousDishTitles(): List<String> {
        val fromHistory = historyDao.recentTitles(HISTORY_WEEKS_IN_PROMPT).flatMap { it.split('\n') }
        val fromStoredPlans = planDao.getPlanIdsBeyond(0).flatMap { planDao.getRecipes(it) }.map { it.title }
        return (fromHistory + fromStoredPlans)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { WeeklyPlanValidator.normalizeTitle(it) }
            .take(MAX_TITLES_IN_PROMPT)
    }

    private suspend fun pruneOldPlans() {
        planDao.getPlanIdsBeyond(KEEP_PLANS).forEach { planDao.deletePlan(it) }
        val remaining = planDao.getPlanIdsBeyond(0).flatMap { weekId -> planDao.getRecipes(weekId) }
        imageService.deleteImagesExcept(remaining.map { it.id }.toSet())
    }

    /** Montag der kommenden Woche (bzw. heute, wenn heute Montag ist). */
    private fun upcomingWeekStart(): LocalDate =
        LocalDate.now(clock).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))

    companion object {
        /** Rate-Limit-sicher: max. 5 Bildanfragen gleichzeitig (429/503 werden wiederholt). */
        private const val IMAGE_PARALLELISM = 5
        private const val KEEP_PLANS = 4

        /** Verlauf: 26 Generierungen (ca. ein halbes Jahr) à ca. 1 KB. */
        private const val KEEP_HISTORY = 26

        /** So viele frühere Generierungen erhält Gemini als «nicht wiederholen»-Liste. */
        private const val HISTORY_WEEKS_IN_PROMPT = 8

        /** Obergrenze, damit der Prompt kurz bleibt (ca. 2'000 Tokens, < 0.01 $). */
        private const val MAX_TITLES_IN_PROMPT = 200

        /** ISO-Wochen-ID, z. B. `2026-W52`. */
        fun weekIdFor(weekStart: LocalDate): String =
            "%d-W%02d".format(
                weekStart.get(IsoFields.WEEK_BASED_YEAR),
                weekStart.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
            )
    }
}
