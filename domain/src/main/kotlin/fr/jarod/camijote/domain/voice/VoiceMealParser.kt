package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.Dish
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
        val meals = segment(tokenize(text), today).mapNotNull { it.toMeal(context) }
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
        val key = name.normalizedForSearch()
        val match =
            library
                .map { it to jaroWinkler(key, it.name.normalizedForSearch()) }
                .filter { (_, score) -> score >= MATCH_THRESHOLD }
                .maxByOrNull { (_, score) -> score }
                ?.first
        return ParsedDish(match?.name ?: name, match)
    }
}
