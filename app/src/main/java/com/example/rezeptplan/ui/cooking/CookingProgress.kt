package com.example.rezeptplan.ui.cooking

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateMap
import com.example.rezeptplan.domain.model.Recipe

/**
 * Abhak-Status der Zutaten und Schritte im Kochmodus.
 * Übersteht Rotation und Prozesstod (rememberSaveable), gilt aber nur für die laufende Kochsession.
 */
class CookingProgress internal constructor(initiallyChecked: Collection<String> = emptyList()) {

    private val checked: SnapshotStateMap<String, Boolean> =
        mutableStateMapOf<String, Boolean>().apply { initiallyChecked.forEach { put(it, true) } }

    fun isIngredientChecked(recipe: Recipe, index: Int) = checked[key(recipe, INGREDIENT, index)] == true

    fun isStepDone(recipe: Recipe, index: Int) = checked[key(recipe, STEP, index)] == true

    fun toggleIngredient(recipe: Recipe, index: Int) = toggle(key(recipe, INGREDIENT, index))

    fun toggleStep(recipe: Recipe, index: Int) = toggle(key(recipe, STEP, index))

    /** Index des ersten noch offenen Schritts oder `null`, wenn alle erledigt sind. */
    fun currentStepIndex(recipe: Recipe): Int? = recipe.steps.indices.firstOrNull { !isStepDone(recipe, it) }

    fun doneSteps(recipe: Recipe): Int = recipe.steps.indices.count { isStepDone(recipe, it) }

    fun isRecipeDone(recipe: Recipe): Boolean =
        recipe.steps.isNotEmpty() && recipe.steps.indices.all { isStepDone(recipe, it) }

    private fun toggle(key: String) {
        if (checked[key] == true) checked.remove(key) else checked[key] = true
    }

    private fun key(recipe: Recipe, kind: String, index: Int) = "${recipe.id}|$kind|$index"

    companion object {
        private const val INGREDIENT = "i"
        private const val STEP = "s"

        val Saver: Saver<CookingProgress, ArrayList<String>> = Saver(
            save = { progress -> ArrayList(progress.checked.filterValues { it }.keys) },
            restore = { CookingProgress(it) },
        )
    }
}

@Composable
fun rememberCookingProgress(dayKey: String): CookingProgress =
    rememberSaveable(dayKey, saver = CookingProgress.Saver) { CookingProgress() }
