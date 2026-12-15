package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.MealSlot
import java.time.LocalDate

/** The words and markers of one meal before they are interpreted. */
internal data class RawSegment(
    val date: LocalDate? = null,
    val slot: MealSlot? = null,
    val main: List<Token> = emptyList(),
    val dessert: List<Token> = emptyList(),
    val inDessert: Boolean = false,
    val wordsAfterMarker: Boolean = false,
) {
    private val hasMarkers: Boolean get() = date != null || slot != null

    fun withWord(token: Token): RawSegment {
        val flagged = copy(wordsAfterMarker = wordsAfterMarker || hasMarkers)
        return if (inDessert) flagged.copy(dessert = dessert + token) else flagged.copy(main = main + token)
    }

    fun withMarker(marker: Marker): RawSegment =
        when (marker) {
            is Marker.Day -> copy(date = marker.date)
            is Marker.Slot -> copy(slot = marker.slot)
            is Marker.DayAndSlot -> copy(date = marker.date, slot = marker.slot)
            Marker.Dessert -> copy(inDessert = true)
        }
}

/**
 * Splits [tokens] into one segment per meal. A day or meal marker closes the current segment once words
 * followed its markers; words said before the first marker ("des lasagnes jeudi soir") join that segment.
 */
internal fun segment(
    tokens: List<Token>,
    today: LocalDate,
): List<RawSegment> {
    val phrases = markerPhrases(today)
    val done = mutableListOf<RawSegment>()
    var current = RawSegment()
    var index = 0
    while (index < tokens.size) {
        val found = phrases.firstOrNull { (words, _) -> tokens.matchesAt(index, words) }
        if (found == null) {
            current = current.withWord(tokens[index])
            index++
            continue
        }
        val (words, marker) = found
        if (marker !is Marker.Dessert && current.wordsAfterMarker) {
            done += current
            current = RawSegment()
        }
        current = current.withMarker(marker)
        index += words.size
    }
    return done + current
}

private fun List<Token>.matchesAt(
    start: Int,
    words: List<String>,
): Boolean = start + words.size <= size && words.indices.all { this[start + it].key == words[it] }
