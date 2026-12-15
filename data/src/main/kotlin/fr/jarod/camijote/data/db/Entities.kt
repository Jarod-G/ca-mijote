package fr.jarod.camijote.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dishes")
internal data class DishEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val category: String,
)

@Entity(tableName = "planned_meals", primaryKeys = ["date", "slot"])
internal data class PlannedMealEntity(
    val date: String,
    val slot: String,
    val mainId: Long?,
    val mainName: String?,
    val dessertId: Long?,
    val dessertName: String?,
    val note: String?,
)
