package fr.jarod.camijote.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MealSlotTest {
    @Test
    fun `slots are declared in chronological order`() {
        assertEquals(
            listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.SNACK, MealSlot.DINNER),
            MealSlot.entries,
        )
    }
}
