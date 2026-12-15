package fr.jarod.camijote.ui.voice

import fr.jarod.camijote.domain.model.MealSlot
import java.time.LocalDate

data class VoiceActions(
    val onMicClick: () -> Unit,
    val onStop: () -> Unit,
    val onCancel: () -> Unit,
    val onRationaleConfirm: () -> Unit,
    val onRationaleDismiss: () -> Unit,
    val onConfirm: () -> Unit,
    val rows: ReviewRowActions,
) {
    companion object {
        val None =
            VoiceActions(
                {},
                {},
                {},
                {},
                {},
                {},
                ReviewRowActions({ _, _ -> }, { _, _ -> }, { _, _, _ -> }, {}),
            )
    }
}

data class ReviewRowActions(
    val onDayChange: (Int, LocalDate) -> Unit,
    val onSlotChange: (Int, MealSlot) -> Unit,
    val onDishChange: (Int, DishField, String) -> Unit,
    val onDelete: (Int) -> Unit,
)
