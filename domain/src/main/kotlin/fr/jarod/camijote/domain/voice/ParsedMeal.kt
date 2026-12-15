package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.MealSlot
import java.time.LocalDate

/** A dish heard by the parser: [match] is the library dish it was recognised as, `null` when it is new. */
data class ParsedDish(
    val name: String,
    val match: Dish?,
)

/**
 * A meal understood from speech. [dateAssumed] and [slotAssumed] tell that the user did not say the day or
 * the meal, so the screen can ask for confirmation.
 */
data class ParsedMeal(
    val date: LocalDate,
    val slot: MealSlot,
    val main: ParsedDish?,
    val dessert: ParsedDish?,
    val dateAssumed: Boolean,
    val slotAssumed: Boolean,
)

sealed interface VoiceParseError {
    /** Nothing usable was found in the text. */
    data object NothingUnderstood : VoiceParseError

    /** A meal was understood but its [date] is outside the editable weeks. */
    data class OutsideWindow(
        val date: LocalDate,
    ) : VoiceParseError
}

data class VoiceParseResult(
    val meals: List<ParsedMeal>,
    val errors: List<VoiceParseError>,
)
