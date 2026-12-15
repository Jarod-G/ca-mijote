package fr.jarod.camijote.notification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ReminderTextsTest {
    private val texts = ReminderTexts(ApplicationProvider.getApplicationContext<Context>())
    private val date = LocalDate.of(2026, 12, 16)

    @Test
    fun `lead time is formatted in minutes, hours or both`() {
        assertEquals("30 min", texts.formatLead(30))
        assertEquals("1h", texts.formatLead(60))
        assertEquals("1h30", texts.formatLead(90))
    }

    @Test
    fun `menu title names the meal and the lead time`() {
        assertEquals("🍝 Déj dans 1h", texts.menuTitle(MealSlot.LUNCH, 60))
    }

    @Test
    fun `menu text joins main and dessert`() {
        val meal =
            PlannedMeal(date, MealSlot.LUNCH, DishRef(DishId(1), "Lasagnes"), DishRef(DishId(2), "Tiramisu"), null)
        assertEquals("Lasagnes + Tiramisu", texts.menuText(meal))
    }

    @Test
    fun `menu text shows a lone dessert`() {
        val meal = PlannedMeal(date, MealSlot.LUNCH, null, DishRef(DishId(2), "Tiramisu"), null)
        assertEquals("Tiramisu", texts.menuText(meal))
    }
}
