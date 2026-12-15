package fr.jarod.camijote.data.db

import androidx.room.migration.Migration

/**
 * Every schema change must add an explicit [Migration] here, export the new schema JSON in `data/schemas`
 * and get a `MigrationTestHelper` test. Destructive fallbacks are forbidden.
 */
internal object Migrations {
    val ALL: Array<Migration> = emptyArray()
}
