package fr.jarod.camijote.domain.funmessage

import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.PlannedMeal

/** Phrases usable by one tone: generic ones ([any]) and ones tied to the main dish category. */
data class ToneMessages(
    val any: List<String>,
    val byCategory: Map<DishCategory, List<String>>,
)

/** All fun phrase templates, with placeholders `{plat}`, `{dessert}` and `{repas}`. */
data class FunMessageCatalog(
    val byTone: Map<FunTone, ToneMessages>,
)

/** A phrase chosen for a meal: [template] is what gets recorded in the history, [text] what is displayed. */
data class FunMessage(
    val template: String,
    val text: String,
)

/** What a phrase has to fit: the [tone], the [meal], the category of its main dish and the label of the slot. */
data class FunMessageRequest(
    val tone: FunTone,
    val meal: PlannedMeal,
    val mainCategory: DishCategory?,
    val mealLabel: String,
)
