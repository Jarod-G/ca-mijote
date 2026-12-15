package fr.jarod.camijote.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal interface DishDao {
    @Query("SELECT * FROM dishes ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<DishEntity>>

    @Query("SELECT * FROM dishes WHERE id = :id")
    suspend fun findById(id: Long): DishEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(dish: DishEntity): Long

    @Query("DELETE FROM dishes WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
internal interface PlanningDao {
    @Query("SELECT * FROM planned_meals WHERE date BETWEEN :from AND :to")
    fun observe(
        from: String,
        to: String,
    ): Flow<List<PlannedMealEntity>>

    @Query("SELECT * FROM planned_meals WHERE date BETWEEN :from AND :to")
    suspend fun get(
        from: String,
        to: String,
    ): List<PlannedMealEntity>

    @Query("SELECT * FROM planned_meals WHERE date = :date AND slot = :slot")
    suspend fun find(
        date: String,
        slot: String,
    ): PlannedMealEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meal: PlannedMealEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(meals: List<PlannedMealEntity>)

    @Query("DELETE FROM planned_meals WHERE date = :date AND slot = :slot")
    suspend fun delete(
        date: String,
        slot: String,
    )

    @Query("DELETE FROM planned_meals WHERE date BETWEEN :from AND :to")
    suspend fun deleteRange(
        from: String,
        to: String,
    )

    @Query("DELETE FROM planned_meals WHERE date < :date")
    suspend fun deleteBefore(date: String)

    @Transaction
    suspend fun replaceRange(
        from: String,
        to: String,
        meals: List<PlannedMealEntity>,
    ) {
        deleteRange(from, to)
        upsertAll(meals)
    }
}
