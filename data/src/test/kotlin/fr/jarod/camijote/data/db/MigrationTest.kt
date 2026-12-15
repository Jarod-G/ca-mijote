package fr.jarod.camijote.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * Add one test per [Migrations.ALL] entry: create the old version with [MigrationTestHelper.createDatabase],
 * insert rows, then `runMigrationsAndValidate` and check the data survived.
 */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val databaseFile =
        File("build/tmp/migration-test.db").apply {
            parentFile?.mkdirs()
            delete()
        }

    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation = InstrumentationRegistry.getInstrumentation(),
            file = databaseFile,
            driver = AndroidSQLiteDriver(),
            databaseClass = CaMijoteDatabase::class,
        )

    @Test
    fun `version 1 schema is exported and creates a valid database`() {
        helper.createDatabase(1).use { it.execSQL("INSERT INTO dishes (name, category) VALUES ('Lasagnes', 'PASTA')") }
        helper.runMigrationsAndValidate(1, Migrations.ALL.toList()).use { connection ->
            connection.prepare("SELECT COUNT(*) FROM dishes").use { statement ->
                statement.step()
                assertEquals(1L, statement.getLong(0))
            }
        }
    }

    @Test
    fun `every exported schema version is reachable through a migration`() {
        val exported = File("schemas/fr.jarod.camijote.data.db.CaMijoteDatabase").listFiles().orEmpty()
        assertEquals(exported.size, Migrations.ALL.size + 1)
    }
}
