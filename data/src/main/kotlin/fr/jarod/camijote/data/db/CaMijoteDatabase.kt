package fr.jarod.camijote.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [DishEntity::class, PlannedMealEntity::class], version = 1, exportSchema = true)
internal abstract class CaMijoteDatabase : RoomDatabase() {
    abstract fun dishDao(): DishDao

    abstract fun planningDao(): PlanningDao
}
