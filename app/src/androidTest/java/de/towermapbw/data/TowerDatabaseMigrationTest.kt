package de.towermapbw.data

import android.database.Cursor
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TowerDatabaseMigrationTest {
    @Test
    fun migrationKeepsSavedPlacesAndChangeHistory() {
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            TowerDatabase::class.java,
            emptyList(),
            FrameworkSQLiteOpenHelperFactory()
        )

        helper.createDatabase(TEST_DATABASE, 1).apply {
            execSQL(
                """INSERT INTO towers (
                    id, osmId, name, heightMeters, constructionYear, structure, material, operator,
                    latitude, longitude, county, municipality, photoUris, source, sourceUrl, isCustom,
                    favorite, visited, interesting, category, customColor, notes, updatedAt, deletedAt
                ) VALUES (
                    7, NULL, 'Mein Aussichtspunkt', 18.5, 1998, 'Aussichtsturm', 'Stahl', '',
                    48.123, 9.456, 'Beispielkreis', 'Beispielort', 'content://photo/1', 'Eigener Eintrag', '',
                    1, 1, 1, 0, 'Natur', NULL, 'Gespeicherte Notiz', 123456789, NULL
                )"""
            )
            execSQL("INSERT INTO tower_changes (id, towerId, changedAt, action, summary) VALUES (3, 7, 123456789, 'Erstellt', 'Mein Aussichtspunkt')")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            TEST_DATABASE,
                3,
            true,
                TowerDatabase.MIGRATION_1_2,
                TowerDatabase.MIGRATION_2_3
        )
            migrated.query("SELECT id, name, objectType, markerEmoji, heightMeters, latitude, longitude, favorite, visited, category, notes FROM towers").use { cursor: Cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(7L, cursor.getLong(0))
            assertEquals("Mein Aussichtspunkt", cursor.getString(1))
            assertEquals("Turm", cursor.getString(2))
                assertEquals("", cursor.getString(3))
                assertEquals(18.5, cursor.getDouble(4), 0.0)
                assertEquals(48.123, cursor.getDouble(5), 0.0)
                assertEquals(9.456, cursor.getDouble(6), 0.0)
                assertEquals(1, cursor.getInt(7))
                assertEquals(1, cursor.getInt(8))
                assertEquals("Natur", cursor.getString(9))
                assertEquals("Gespeicherte Notiz", cursor.getString(10))
            assertTrue(!cursor.moveToNext())
        }
        migrated.query("SELECT COUNT(*) FROM tower_changes WHERE towerId = 7").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        migrated.close()
    }

    private companion object {
        const val TEST_DATABASE = "tower-migration-test"
    }
}