package fr.jarod.camijote.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import fr.jarod.camijote.data.db.CaMijoteDatabase
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
abstract class DatabaseTest {
    internal lateinit var database: CaMijoteDatabase

    @Before
    fun openDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CaMijoteDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }
}
