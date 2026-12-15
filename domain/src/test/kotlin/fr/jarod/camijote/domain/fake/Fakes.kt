package fr.jarod.camijote.domain.fake

import fr.jarod.camijote.domain.funmessage.FunMessageCatalog
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.repository.FunMessageRepository
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

fun fixedClock(dateTime: LocalDateTime): Clock = Clock.fixed(dateTime.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

fun meal(
    date: LocalDate,
    slot: MealSlot = MealSlot.LUNCH,
    main: String? = "Lasagnes",
    dessert: String? = null,
    note: String? = null,
): PlannedMeal =
    PlannedMeal(
        date = date,
        slot = slot,
        main = main?.let { DishRef(DishId(1), it) },
        dessert = dessert?.let { DishRef(DishId(2), it) },
        note = note,
    )

class FakePlanningRepository(
    initial: List<PlannedMeal> = emptyList(),
) : PlanningRepository {
    val meals = MutableStateFlow(initial)

    override fun observe(
        from: LocalDate,
        toInclusive: LocalDate,
    ): Flow<List<PlannedMeal>> = meals.map { list -> list.filter { it.date in from..toInclusive } }

    override suspend fun get(
        from: LocalDate,
        toInclusive: LocalDate,
    ): List<PlannedMeal> = meals.value.filter { it.date in from..toInclusive }

    override suspend fun find(
        date: LocalDate,
        slot: MealSlot,
    ): PlannedMeal? = meals.value.firstOrNull { it.date == date && it.slot == slot }

    override suspend fun save(meal: PlannedMeal) {
        meals.value = meals.value.filterNot { it.date == meal.date && it.slot == meal.slot } + meal
    }

    override suspend fun delete(
        date: LocalDate,
        slot: MealSlot,
    ) {
        meals.value = meals.value.filterNot { it.date == date && it.slot == slot }
    }

    override suspend fun replaceRange(
        from: LocalDate,
        toInclusive: LocalDate,
        meals: List<PlannedMeal>,
    ) {
        this.meals.value = this.meals.value.filterNot { it.date in from..toInclusive } + meals
    }

    override suspend fun deleteBefore(date: LocalDate) {
        meals.value = meals.value.filterNot { it.date < date }
    }
}

class FakeDishRepository(
    initial: List<Dish> = emptyList(),
) : DishRepository {
    private val dishes = MutableStateFlow(initial)

    override fun observeAll(): Flow<List<Dish>> = dishes

    override suspend fun findById(id: DishId): Dish? = dishes.value.firstOrNull { it.id == id }

    override suspend fun save(dish: Dish): DishId {
        val id = if (dish.id == DishId.UNSAVED) DishId(dishes.value.size + 1L) else dish.id
        dishes.value = dishes.value.filterNot { it.id == id } + dish.copy(id = id)
        return id
    }

    override suspend fun delete(id: DishId) {
        dishes.value = dishes.value.filterNot { it.id == id }
    }
}

class FakeSettingsRepository(
    initial: Settings = Settings.DEFAULT,
) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    private val onboarding = MutableStateFlow(false)
    override val settings: Flow<Settings> = state
    override val onboardingDone: Flow<Boolean> = onboarding

    override suspend fun update(transform: (Settings) -> Settings) {
        state.value = transform(state.value)
    }

    override suspend fun completeOnboarding() {
        onboarding.value = true
    }
}

class FakeFunMessageRepository(
    private val catalog: FunMessageCatalog,
    sent: List<String> = emptyList(),
) : FunMessageRepository {
    val sent = sent.toMutableList()

    override suspend fun catalog(): FunMessageCatalog = catalog

    override suspend fun recentlySent(): List<String> = sent.toList()

    override suspend fun markSent(template: String) {
        sent.add(0, template)
    }
}
