package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.domain.planning.PlanningWindow
import fr.jarod.camijote.domain.text.normalizedForSearch
import java.time.LocalDate
import java.time.LocalTime

private const val MATCH_THRESHOLD = 0.8

/** Turns a dictated sentence into planned meals; pure Kotlin so it can be tested without a device. */
class VoiceMealParser {
    /**
     * Understands every meal of [text]. Missing days default to [today] and missing meals to the next enabled
     * slot after [now]. Dishes close enough to one of [library] are matched to it.
     */
    fun parse(
        text: String,
        today: LocalDate,
        now: LocalTime,
        settings: Settings,
        library: List<Dish>,
    ): VoiceParseResult {
        val context = ParseContext(today, now, settings, library)
        val meals =
            segment(
                tokenize(text),
                today,
            ).map { it.withImplicitDessert(library) }.mapNotNull { it.toMeal(context) }
        if (meals.isEmpty()) return VoiceParseResult(emptyList(), listOf(VoiceParseError.NothingUnderstood))
        val window = PlanningWindow.of(today)
        val (inside, outside) = meals.partition { it.date in window }
        return VoiceParseResult(inside, outside.map { VoiceParseError.OutsideWindow(it.date) })
    }

    private class ParseContext(
        val today: LocalDate,
        val now: LocalTime,
        val settings: Settings,
        val library: List<Dish>,
    )

    private fun RawSegment.toMeal(context: ParseContext): ParsedMeal? {
        val mainName = dishName(main)
        val dessertName = dishName(dessert)
        if (mainName == null && dessertName == null) return null
        val day = date ?: context.today
        return ParsedMeal(
            date = day,
            slot = slot ?: defaultSlot(context, day),
            main = mainName?.let { parsedDish(it, context.library) },
            dessert = dessertName?.let { parsedDish(it, context.library) },
            dateAssumed = date == null,
            slotAssumed = slot == null,
        )
    }

    private fun defaultSlot(
        context: ParseContext,
        date: LocalDate,
    ): MealSlot {
        val enabled =
            context.settings.schedules
                .filter { it.enabled }
                .sortedBy { it.slot }
        val upcoming =
            if (date == context.today) enabled.firstOrNull { it.timeOn(date) > context.now } else enabled.firstOrNull()
        return (upcoming ?: enabled.lastOrNull())?.slot ?: MealSlot.DINNER
    }

    private fun parsedDish(
        name: String,
        library: List<Dish>,
    ): ParsedDish {
        val match = bestMatch(name, library)
        return ParsedDish(match?.name ?: name, match)
    }
}

private const val AND_KEY = "et"

private fun bestMatch(
    name: String,
    library: List<Dish>,
): Dish? {
    val key = name.normalizedForSearch()
    return library
        .map { it to jaroWinkler(key, it.name.normalizedForSearch()) }
        .filter { (_, score) -> score >= MATCH_THRESHOLD }
        .maxByOrNull { (_, score) -> score }
        ?.first
}

/**
 * Without a spoken dessert marker, "X et Y" gets Y as dessert when Y looks like one: a known dessert term
 * or a dessert of the [library]. Otherwise everything stays in the main dish.
 */
private fun RawSegment.withImplicitDessert(library: List<Dish>): RawSegment {
    val cut = main.indexOfLast { it.key == AND_KEY }
    if (dessert.isNotEmpty() || cut <= 0) return this
    val head = main.subList(0, cut)
    val tail = main.subList(cut + 1, main.size)
    val tailName = dishName(tail)
    val isDessert = tailName != null && dishName(head) != null && looksLikeDessert(tailName, library)
    return if (isDessert) copy(main = head, dessert = tail) else this
}

private fun looksLikeDessert(
    name: String,
    library: List<Dish>,
): Boolean = FoodLexicon.isDessert(name) || bestMatch(name, library)?.category == DishCategory.DESSERT
