package de.towermapbw.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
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

    @Query("SELECT * FROM towers WHERE deletedAt IS NULL AND ABS(latitude - :latitude) < 0.0005 AND ABS(longitude - :longitude) < 0.0007")
    suspend fun nearby(latitude: Double, longitude: Double): List<Tower>

    @Upsert
    suspend fun upsert(tower: Tower): Long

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
}

@Database(entities = [Tower::class, TowerChange::class], version = 3, exportSchema = true)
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
    }
}