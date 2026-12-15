package fr.jarod.camijote.data

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import fr.jarod.camijote.data.db.CaMijoteDatabase
import fr.jarod.camijote.data.db.Migrations
import fr.jarod.camijote.data.repository.DataStoreFunMessageRepository
import fr.jarod.camijote.data.repository.DataStoreSettingsRepository
import fr.jarod.camijote.data.repository.RoomDishRepository
import fr.jarod.camijote.data.repository.RoomPlanningRepository
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.repository.FunMessageRepository
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository

private val Context.preferences by preferencesDataStore(name = "camijote")

private const val DATABASE_NAME = "camijote.db"
private const val FUN_MESSAGES_ASSET = "fun_messages.json"

/** Entry point of the data layer: builds the repositories without exposing Room or DataStore types. */
class CaMijoteData(
    context: Context,
) {
    private val appContext = context.applicationContext

    @Suppress("SpreadOperator") // runs once at startup on a tiny array
    private val database =
        Room
            .databaseBuilder(appContext, CaMijoteDatabase::class.java, DATABASE_NAME)
            .addMigrations(*Migrations.ALL)
            .build()

    val settings: SettingsRepository = DataStoreSettingsRepository(appContext.preferences)

    val dishes: DishRepository = RoomDishRepository(database.dishDao())

    val planning: PlanningRepository = RoomPlanningRepository(database.planningDao())

    val funMessages: FunMessageRepository =
        DataStoreFunMessageRepository(appContext.preferences, readCatalogJson = {
            appContext.assets
                .open(FUN_MESSAGES_ASSET)
                .bufferedReader()
                .use { it.readText() }
        })
}
