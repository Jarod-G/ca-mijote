package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.text.normalizedForSearch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** A word of the dictated text: [text] keeps the accents, [key] is the form used for comparisons. */
internal data class Token(
    val text: String,
    val key: String,
)

/** What a spoken phrase means for the meal being described. */
internal sealed interface Marker {
    data class Day(
        val date: LocalDate,
    ) : Marker

    data class Slot(
        val slot: MealSlot,
    ) : Marker

    data class DayAndSlot(
        val date: LocalDate,
        val slot: MealSlot,
    ) : Marker

    data object Dessert : Marker
}

private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")

/** Words that carry no information about the dish and are dropped wherever they appear. */
private val FILLERS = setOf("je", "pense", "qu", "on", "mange", "manger", "genre", "euh", "hum", "ben", "bah", "alors")

/** Articles and links removed at both ends of a dish name only, so "salade de la mer" stays whole. */
private val EDGE_STOP_WORDS =
    setOf(
        "un",
        "une",
        "des",
        "du",
        "de",
        "la",
        "le",
        "les",
        "l",
        "d",
        "et",
        "au",
        "aux",
        "en",
        "pour",
        "ce",
        "cette",
        "mon",
        "ma",
        "mes",
        "ton",
        "ta",
        "tes",
        "son",
        "sa",
        "ses",
    )

private val WEEKDAYS =
    mapOf(
        "lundi" to DayOfWeek.MONDAY,
        "mardi" to DayOfWeek.TUESDAY,
        "mercredi" to DayOfWeek.WEDNESDAY,
        "jeudi" to DayOfWeek.THURSDAY,
        "vendredi" to DayOfWeek.FRIDAY,
        "samedi" to DayOfWeek.SATURDAY,
        "dimanche" to DayOfWeek.SUNDAY,
    )

private val SLOT_WORDS =
    listOf(
        "petit dejeuner" to MealSlot.BREAKFAST,
        "petit dej" to MealSlot.BREAKFAST,
        "matin" to MealSlot.BREAKFAST,
        "dejeuner" to MealSlot.LUNCH,
        "dej" to MealSlot.LUNCH,
        "midi" to MealSlot.LUNCH,
        "gouter" to MealSlot.SNACK,
        "quatre heures" to MealSlot.SNACK,
        "diner" to MealSlot.DINNER,
        "souper" to MealSlot.DINNER,
        "soir" to MealSlot.DINNER,
    )

private val DESSERT_PHRASES = listOf("en dessert", "dessert", "et apres", "puis")

internal fun tokenize(text: String): List<Token> =
    text
        .lowercase(Locale.ROOT)
        .split(NON_WORD)
        .filter { it.isNotEmpty() }
        .map { Token(it, it.normalizedForSearch()) }
        .filterNot { it.key in FILLERS }

/** Phrases (as lists of keys) the parser reacts to, longest first so "après demain" wins over "demain". */
internal fun markerPhrases(today: LocalDate): List<Pair<List<String>, Marker>> {
    val days = dayPhrases(today)
    val slots = SLOT_WORDS.map { (words, slot) -> words to Marker.Slot(slot) }
    val thisSlots =
        SLOT_WORDS
            .filter { (words, _) -> words in setOf("matin", "midi", "soir") }
            .map { (words, slot) -> "ce $words" to Marker.DayAndSlot(today, slot) }
    val desserts = DESSERT_PHRASES.map { it to Marker.Dessert }
    return (days + slots + thisSlots + desserts)
        .map { (phrase, marker) -> phrase.split(' ') to marker }
        .sortedByDescending { it.first.size }
}

private fun dayPhrases(today: LocalDate): List<Pair<String, Marker>> =
    WEEKDAYS.map { (name, day) -> name to Marker.Day(today.with(TemporalAdjusters.nextOrSame(day))) } +
        listOf(
            "aujourd hui" to Marker.Day(today),
            "demain" to Marker.Day(today.plusDays(1)),
            "apres demain" to Marker.Day(today.plusDays(2)),
            "hier" to Marker.Day(today.minusDays(1)),
        )

/** Readable dish name built from [tokens], or `null` when only articles remain. */
internal fun dishName(tokens: List<Token>): String? {
    val words = tokens.dropWhile { it.key in EDGE_STOP_WORDS }.dropLastWhile { it.key in EDGE_STOP_WORDS }
    return words
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" ") { it.text }
        ?.replaceFirstChar { it.titlecase(Locale.ROOT) }
}
