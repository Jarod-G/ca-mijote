package fr.jarod.camijote.scheduling

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.reminder.ReminderEvent
import fr.jarod.camijote.domain.reminder.ReminderKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class ReminderIntentsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val event =
        ReminderEvent(
            LocalDateTime.of(2026, 12, 16, 11, 30),
            ReminderKind.FUN,
            LocalDate.of(2026, 12, 16),
            MealSlot.LUNCH,
        )

    @Test
    fun `an event survives the trip through an intent`() {
        assertEquals(event, ReminderIntents.eventOf(ReminderIntents.fireIntent(context, event)))
    }

    @Test
    fun `an intent without extras carries no event`() {
        assertNull(ReminderIntents.eventOf(Intent(ReminderIntents.ACTION_FIRE)))
    }

    @Test
    fun `an intent with unreadable extras carries no event`() {
        val intent = ReminderIntents.fireIntent(context, event).putExtra("slot", "BRUNCH")
        assertNull(ReminderIntents.eventOf(intent))
    }
}
