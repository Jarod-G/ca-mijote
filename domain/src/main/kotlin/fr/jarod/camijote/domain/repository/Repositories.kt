package fr.jarod.camijote.domain.repository

import fr.jarod.camijote.domain.funmessage.FunMessageCatalog
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.model.Settings
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface SettingsRepository {
    val settings: Flow<Settings>
    val onboardingDone: Flow<Boolean>

    suspend fun update(transform: (Settings) -> Settings)

    suspend fun completeOnboarding()
}

interface DishRepository {
    fun observeAll(): Flow<List<Dish>>

    suspend fun findById(id: DishId): Dish?

    /** Inserts or updates [dish] and returns its identifier. */
    suspend fun save(dish: Dish): DishId

    suspend fun delete(id: DishId)
}

interface PlanningRepository {
    fun observe(
        from: LocalDate,
        toInclusive: LocalDate,
    ): Flow<List<PlannedMeal>>

    suspend fun get(
        from: LocalDate,
        toInclusive: LocalDate,
    ): List<PlannedMeal>

    suspend fun find(
        date: LocalDate,
        slot: MealSlot,
    ): PlannedMeal?

    suspend fun save(meal: PlannedMeal)

    suspend fun delete(
        date: LocalDate,
        slot: MealSlot,
    )

    /** Atomically replaces every meal between [from] and [toInclusive] by [meals]. */
    suspend fun replaceRange(
        from: LocalDate,
        toInclusive: LocalDate,
        meals: List<PlannedMeal>,
    )

    suspend fun deleteBefore(date: LocalDate)
}

interface FunMessageRepository {
    suspend fun catalog(): FunMessageCatalog

    /** Templates sent most recently, newest first. */
    suspend fun recentlySent(): List<String>

    suspend fun markSent(template: String)
}
