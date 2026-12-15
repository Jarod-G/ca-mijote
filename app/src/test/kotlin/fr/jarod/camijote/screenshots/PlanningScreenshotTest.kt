package fr.jarod.camijote.screenshots

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.ui.planning.DayUi
import fr.jarod.camijote.ui.planning.MealEditorActions
import fr.jarod.camijote.ui.planning.NextMealUi
import fr.jarod.camijote.ui.planning.PlanningActions
import fr.jarod.camijote.ui.planning.PlanningScreen
import fr.jarod.camijote.ui.planning.PlanningUiState
import fr.jarod.camijote.ui.planning.SlotUi
import fr.jarod.camijote.ui.voice.VoiceActions
import fr.jarod.camijote.ui.voice.VoiceUiState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class PlanningScreenshotTest : ScreenshotTest() {
    private val noActions =
        PlanningActions(
            {},
            { _, _, _ -> },
            {},
            {},
            {},
            MealEditorActions({}, {}, { _: Dish -> }, { _: Dish -> }, {}, {}, {}, {}),
        )
    private val monday = LocalDate.of(2026, 12, 14)
    private val today = LocalDate.of(2026, 12, 16)

    private fun ref(
        id: Long,
        name: String,
    ) = DishRef(DishId(id), name)

    private fun meal(
        date: LocalDate,
        slot: MealSlot,
        main: String?,
        dessert: String? = null,
        note: String? = null,
    ) = PlannedMeal(date, slot, main?.let { ref(1, it) }, dessert?.let { ref(2, it) }, note)

    private val meals =
        listOf(
            meal(monday, MealSlot.LUNCH, "Salade de riz"),
            meal(monday, MealSlot.DINNER, "Pizza", "Glace"),
            meal(today, MealSlot.BREAKFAST, "Pancakes"),
            meal(today, MealSlot.LUNCH, "Poulet curry", "Yaourt", "Prendre du riz basmati"),
            meal(today.plusDays(1), MealSlot.DINNER, "Lasagnes", "Tiramisu"),
        )

    private val times =
        mapOf(
            MealSlot.BREAKFAST to LocalTime.of(7, 30),
            MealSlot.LUNCH to LocalTime.of(12, 30),
            MealSlot.DINNER to LocalTime.of(19, 30),
        )

    private fun days(planned: List<PlannedMeal>) =
        (0L..6L).map { offset ->
            val date = monday.plusDays(offset)
            DayUi(
                date,
                times.map { (slot, time) ->
                    SlotUi(
                        slot,
                        time,
                        planned.firstOrNull {
                            it.date == date &&
                                it.slot == slot
                        },
                    )
                },
            )
        }

    private fun show(
        name: String,
        state: PlanningUiState,
    ) = capture(name) {
        PlanningScreen(state, remember { SnackbarHostState() }, noActions, VoiceUiState(), VoiceActions.None)
    }

    @Test
    fun planning() =
        show(
            "planning",
            PlanningUiState(
                days = days(meals),
                today = today,
                nextMeal = NextMealUi(meals[3], LocalTime.of(12, 30), 135),
            ),
        )

    @Test
    fun planningEmpty() = show("planning_empty", PlanningUiState(days = days(emptyList()), today = today))

    @Test
    fun planningNoSlots() = show("planning_no_slots", PlanningUiState(hasEnabledSlots = false, today = today))
}
