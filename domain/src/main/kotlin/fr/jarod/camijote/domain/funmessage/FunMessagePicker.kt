package fr.jarod.camijote.domain.funmessage

import fr.jarod.camijote.domain.model.PlannedMeal
import kotlin.random.Random

/** Picks a fun phrase for a meal without repeating one of the last [HISTORY_SIZE] sent. */
class FunMessagePicker(
    private val random: Random = Random.Default,
) {
    /**
     * Returns a phrase fitting [request], or `null` when no unused phrase can be filled in.
     * [recent] lists the templates already sent, newest first.
     */
    fun pick(
        catalog: FunMessageCatalog,
        request: FunMessageRequest,
        recent: List<String>,
    ): FunMessage? {
        val messages = catalog.byTone[request.tone] ?: return null
        val used = recent.take(HISTORY_SIZE).toSet()
        val candidates =
            (messages.byCategory[request.mainCategory].orEmpty() + messages.any)
                .filter { it !in used && canFill(it, request.meal) }
        val template = candidates.randomOrNull(random) ?: return null
        return FunMessage(template, fill(template, request))
    }

    private fun canFill(
        template: String,
        meal: PlannedMeal,
    ): Boolean =
        (PLATE !in template || meal.main != null) &&
            (DESSERT !in template || meal.dessert != null)

    private fun fill(
        template: String,
        request: FunMessageRequest,
    ): String =
        template
            .replace(
                PLATE,
                request.meal.main
                    ?.name
                    .orEmpty(),
            ).replace(
                DESSERT,
                request.meal.dessert
                    ?.name
                    .orEmpty(),
            ).replace(MEAL, request.mealLabel)

    companion object {
        const val HISTORY_SIZE = 10
        private const val PLATE = "{plat}"
        private const val DESSERT = "{dessert}"
        private const val MEAL = "{repas}"
    }
}
