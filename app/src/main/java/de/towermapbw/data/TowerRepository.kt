package de.towermapbw.data

import kotlinx.coroutines.flow.Flow

class TowerRepository(
    private val dao: TowerDao,
    private val osmSource: OsmTowerSource = OsmTowerSource()
) {
    fun observeTowers(): Flow<List<Tower>> = dao.observeActive()
    fun observeTrash(): Flow<List<Tower>> = dao.observeTrash()
    fun observeCount(): Flow<Int> = dao.observeActiveCount()
    suspend fun getAll(): List<Tower> = dao.getAll()

    suspend fun save(tower: Tower): Long {
        val savedId = dao.upsert(tower.copy(updatedAt = System.currentTimeMillis()))
        dao.addChange(
            TowerChange(
                towerId = if (tower.id == 0L) savedId else tower.id,
                action = if (tower.id == 0L) "Erstellt" else "Bearbeitet",
                summary = tower.name
            )
        )
        return if (tower.id == 0L) savedId else tower.id
    }

    suspend fun saveImported(tower: Tower): Long {
        val existing = tower.osmId?.let { dao.getByOsmId(it) }
        val imported = if (existing == null) tower else tower.copy(id = existing.id, deletedAt = existing.deletedAt)
        val savedId = dao.upsert(imported)
        val id = if (imported.id == 0L) savedId else imported.id
        dao.addChange(TowerChange(towerId = id, action = "Importiert", summary = imported.name))
        return id
    }

    suspend fun delete(tower: Tower) {
        dao.upsert(tower.copy(deletedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
        dao.addChange(TowerChange(towerId = tower.id, action = "Gelöscht", summary = tower.name))
    }

    suspend fun restore(tower: Tower) {
        dao.upsert(tower.copy(deletedAt = null, updatedAt = System.currentTimeMillis()))
        dao.addChange(TowerChange(towerId = tower.id, action = "Wiederhergestellt", summary = tower.name))
    }

    suspend fun permanentlyDelete(tower: Tower) {
        dao.deleteChangesFor(tower.id)
        dao.permanentlyDelete(tower.id)
    }

    suspend fun nearby(latitude: Double, longitude: Double): List<Tower> = dao.nearby(latitude, longitude)
    suspend fun history(towerId: Long): List<TowerChange> = dao.changesFor(towerId)

    suspend fun syncOpenStreetMap(): Int {
        val incoming = osmSource.fetchBadenWuerttemberg()
        incoming.forEach { fresh ->
            val existing = dao.getByOsmId(fresh.osmId ?: return@forEach)
            dao.upsert(
                if (existing == null) fresh else fresh.copy(
                    id = existing.id,
                    favorite = existing.favorite,
                    visited = existing.visited,
                    interesting = existing.interesting,
                    category = existing.category,
                    customColor = existing.customColor,
                    notes = existing.notes,
                    deletedAt = existing.deletedAt
                )
            )
        }
        return incoming.size
    }
}