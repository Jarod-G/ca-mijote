package fr.jarod.camijote.ui.voice

import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import java.time.LocalDate

enum class VoicePhase { IDLE, LISTENING, REVIEW }

enum class DishField { MAIN, DESSERT }

/** One meal heard by the app, editable before it is saved. */
data class ReviewRow(
    val id: Int,
    val date: LocalDate,
    val slot: MealSlot,
    val mainText: String,
    val mainRef: DishRef?,
    val dessertText: String,
    val dessertRef: DishRef?,
    val dateAssumed: Boolean,
    val slotAssumed: Boolean,
)

data class VoiceUiState(
    val phase: VoicePhase = VoicePhase.IDLE,
    val partialText: String = "",
    val level: Float = 0f,
    val showRationale: Boolean = false,
    val rows: List<ReviewRow> = emptyList(),
    val dayChoices: List<LocalDate> = emptyList(),
)

/** One-off messages for the screen. */
sealed interface VoiceEvent {
    data object UseSystemRecognizer : VoiceEvent

    data object NothingUnderstood : VoiceEvent

    data object OutsideWindow : VoiceEvent

    data object PermissionDenied : VoiceEvent

    data object NetworkFailure : VoiceEvent

    data object RecognitionFailed : VoiceEvent

    data class Saved(
        val count: Int,
    ) : VoiceEvent
}
