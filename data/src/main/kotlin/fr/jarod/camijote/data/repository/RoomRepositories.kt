package fr.jarod.camijote.data.repository

import fr.jarod.camijote.data.db.DishDao
import fr.jarod.camijote.data.db.PlanningDao
import fr.jarod.camijote.data.mapper.toDomain
import fr.jarod.camijote.data.mapper.toEntity
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.repository.PlanningRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

internal class RoomDishRepository(
    private val dao: DishDao,
) : DishRepository {
    override fun observeAll(): Flow<List<Dish>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun findById(id: DishId): Dish? = dao.findById(id.value)?.toDomain()

    override suspend fun save(dish: Dish): DishId = DishId(dao.upsert(dish.toEntity()))

    override suspend fun delete(id: DishId) = dao.delete(id.value)
}

internal class RoomPlanningRepository(
    private val dao: PlanningDao,
) : PlanningRepository {
    override fun observe(
        from: LocalDate,
        toInclusive: LocalDate,
    ): Flow<List<PlannedMeal>> =
        dao.observe(from.toString(), toInclusive.toString()).map { list -> list.map { it.toDomain() } }

    override suspend fun get(
        from: LocalDate,
        toInclusive: LocalDate,
    ): List<PlannedMeal> = dao.get(from.toString(), toInclusive.toString()).map { it.toDomain() }

    override suspend fun find(
        date: LocalDate,
        slot: MealSlot,
    ): PlannedMeal? = dao.find(date.toString(), slot.name)?.toDomain()

    override suspend fun save(meal: PlannedMeal) = dao.upsert(meal.toEntity())

    override suspend fun delete(
        date: LocalDate,
        slot: MealSlot,
    ) = dao.delete(date.toString(), slot.name)

    override suspend fun replaceRange(
        from: LocalDate,
        toInclusive: LocalDate,
        meals: List<PlannedMeal>,
    ) = dao.replaceRange(from.toString(), toInclusive.toString(), meals.map { it.toEntity() })

    override suspend fun deleteBefore(date: LocalDate) = dao.deleteBefore(date.toString())
}
