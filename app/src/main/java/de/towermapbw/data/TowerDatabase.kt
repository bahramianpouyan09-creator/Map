package de.towermapbw.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface TowerDao {
    @Query("SELECT * FROM towers WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    fun observeActive(): Flow<List<Tower>>

    @Query("SELECT * FROM towers WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<Tower>>

    @Query("SELECT * FROM towers ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<Tower>

    @Query("SELECT * FROM towers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Tower?

    @Query("SELECT * FROM towers WHERE osmId = :osmId LIMIT 1")
    suspend fun getByOsmId(osmId: Long): Tower?

    @Query("SELECT * FROM towers WHERE objectType = :objectType")
    suspend fun getByObjectType(objectType: String): List<Tower>

    @Query("SELECT * FROM towers WHERE deletedAt IS NULL AND ABS(latitude - :latitude) < 0.0005 AND ABS(longitude - :longitude) < 0.0007")
    suspend fun nearby(latitude: Double, longitude: Double): List<Tower>

    @Upsert
    suspend fun upsert(tower: Tower): Long

    @Query("UPDATE towers SET source = :source, updatedAt = :updatedAt WHERE id = :towerId")
    suspend fun updateSource(towerId: Long, source: String, updatedAt: Long)

    @Query("DELETE FROM towers WHERE id = :id")
    suspend fun permanentlyDelete(id: Long)

    @Query("DELETE FROM tower_changes WHERE towerId = :id")
    suspend fun deleteChangesFor(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addChange(change: TowerChange)

    @Query("SELECT * FROM tower_changes WHERE towerId = :towerId ORDER BY changedAt DESC")
    suspend fun changesFor(towerId: Long): List<TowerChange>

    @Query("SELECT COUNT(*) FROM towers WHERE deletedAt IS NULL")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT * FROM object_type_definitions ORDER BY name COLLATE NOCASE")
    fun observeObjectTypes(): Flow<List<ObjectTypeDefinition>>

    @Query("SELECT * FROM object_type_definitions ORDER BY name COLLATE NOCASE")
    suspend fun getObjectTypes(): List<ObjectTypeDefinition>

    @Query("SELECT * FROM object_type_definitions WHERE name = :name LIMIT 1")
    suspend fun getObjectType(name: String): ObjectTypeDefinition?

    @Query("SELECT name FROM object_type_definitions WHERE isDeleted = 1")
    suspend fun getDeletedObjectTypeNames(): List<String>

    @Upsert
    suspend fun upsertObjectType(definition: ObjectTypeDefinition)

    @Transaction
    suspend fun permanentlyDeleteObjectType(name: String) {
        getByObjectType(name).forEach { tower ->
            deleteChangesFor(tower.id)
            permanentlyDelete(tower.id)
        }
        val definition = getObjectType(name) ?: ObjectTypeDefinition(name)
        upsertObjectType(definition.copy(isDeleted = true))
    }
}

@Database(entities = [Tower::class, TowerChange::class, ObjectTypeDefinition::class], version = 8, exportSchema = true)
abstract class TowerDatabase : RoomDatabase() {
    abstract fun towerDao(): TowerDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE towers ADD COLUMN objectType TEXT NOT NULL DEFAULT 'Turm'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE towers ADD COLUMN markerEmoji TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE towers ADD COLUMN customInfo TEXT NOT NULL DEFAULT ''")
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS object_type_definitions (
                        name TEXT NOT NULL,
                        heightEnabled INTEGER NOT NULL,
                        customFieldNames TEXT NOT NULL,
                        PRIMARY KEY(name)
                    )"""
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE object_type_definitions ADD COLUMN visibleInfoFields TEXT NOT NULL DEFAULT '$DEFAULT_VISIBLE_OBJECT_TYPE_INFO_FIELDS'"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE object_type_definitions ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE towers ADD COLUMN mapScope INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE towers ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
                database.execSQL("UPDATE towers SET syncId = 'legacy:' || id WHERE syncId = ''")
            }
        }
    }
}