package fr.jarod.camijote.domain.reminder

import fr.jarod.camijote.domain.fake.FakeDishRepository
import fr.jarod.camijote.domain.fake.FakeFunMessageRepository
import fr.jarod.camijote.domain.fake.FakePlanningRepository
import fr.jarod.camijote.domain.fake.FakeSettingsRepository
import fr.jarod.camijote.domain.fake.fixedClock
import fr.jarod.camijote.domain.fake.meal
import fr.jarod.camijote.domain.funmessage.FunMessageCatalog
import fr.jarod.camijote.domain.funmessage.FunMessagePicker
import fr.jarod.camijote.domain.funmessage.ToneMessages
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSlot
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderUseCasesTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val clock = fixedClock(LocalDateTime.of(2026, 12, 16, 8, 0))
    private val catalog =
        FunMessageCatalog(mapOf(FunTone.DROLE to ToneMessages(listOf("Vite, {plat} !"), emptyMap())))

    @Test
    fun `next reminder is the earliest upcoming event`() =
        runTest {
            val planning = FakePlanningRepository(listOf(meal(today, MealSlot.DINNER), meal(today, MealSlot.LUNCH)))
            val next = GetNextReminder(FakeSettingsRepository(), planning, clock)()
            assertEquals(LocalDateTime.of(2026, 12, 16, 11, 30), next?.triggerAt)
        }

    @Test
    fun `next reminder is null with an empty planning`() =
        runTest {
            assertNull(GetNextReminder(FakeSettingsRepository(), FakePlanningRepository(), clock)())
        }

    private fun prepare(planning: FakePlanningRepository) =
        PrepareReminder(
            planning,
            FakeDishRepository(),
            FakeSettingsRepository(),
            FakeFunMessageRepository(catalog),
            FunMessagePicker(),
        )

    private fun event(kind: ReminderKind) =
        ReminderEvent(LocalDateTime.of(2026, 12, 16, 11, 30), kind, today, MealSlot.LUNCH)

    @Test
    fun `menu reminder carries the meal and no fun text`() =
        runTest {
            val payload = prepare(FakePlanningRepository(listOf(meal(today))))(event(ReminderKind.MENU), "déj")
            assertEquals("Lasagnes", payload?.meal?.main?.name)
            assertNull(payload?.funText)
        }

    @Test
    fun `fun reminder carries a phrase and records it in the history`() =
        runTest {
            val funRepo = FakeFunMessageRepository(catalog)
            val useCase =
                PrepareReminder(
                    FakePlanningRepository(listOf(meal(today))),
                    FakeDishRepository(),
                    FakeSettingsRepository(),
                    funRepo,
                    FunMessagePicker(),
                )
            val payload = useCase(event(ReminderKind.FUN), "déj")
            assertEquals("Vite, Lasagnes !", payload?.funText)
            assertEquals(listOf("Vite, {plat} !"), funRepo.sent)
        }

    @Test
    fun `reminder is dropped when the meal was emptied meanwhile`() =
        runTest {
            assertNull(prepare(FakePlanningRepository())(event(ReminderKind.MENU), "déj"))
        }
}
