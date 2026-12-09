package de.towermapbw.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONException
import org.json.JSONObject

class TowerRepository(
    private val dao: TowerDao,
    private val osmSource: OsmTowerSource = OsmTowerSource()
) {
    fun observeTowers(): Flow<List<Tower>> = dao.observeActive()
    fun observeTrash(): Flow<List<Tower>> = dao.observeTrash()
    fun observeCount(): Flow<Int> = dao.observeActiveCount()
    fun observeObjectTypes(): Flow<List<ObjectTypeDefinition>> = dao.observeObjectTypes()
    suspend fun getAll(): List<Tower> = dao.getAll()
    suspend fun getObjectTypes(): List<ObjectTypeDefinition> = dao.getObjectTypes()
    suspend fun mergeAccountBackup(
        towers: List<Tower>,
        definitions: List<ObjectTypeDefinition>
    ): Boolean {
        val existingTowers = dao.getAll()
        var changed = false
        towers.forEach { incoming ->
            val existing = existingTowers.firstOrNull { isSameMapObject(it, incoming) }
            val restored = when {
                existing == null -> incoming.copy(id = 0L)
                incoming.updatedAt >= existing.updatedAt -> incoming.copy(id = existing.id)
                existing.photoUris.isBlank() && incoming.photoUris.isNotBlank() ->
                    existing.copy(photoUris = incoming.photoUris)
                else -> existing
            }
            if (existing != restored) {
                dao.upsert(restored)
                changed = true
            }
        }
        definitions.forEach { incoming ->
            if (dao.getObjectType(incoming.name) != incoming) {
                dao.upsertObjectType(incoming)
                changed = true
            }
        }
        return changed
    }

    suspend fun replaceSharedMap(towers: List<Tower>, definitions: List<ObjectTypeDefinition>) {
        val existing = dao.getAll()
        towers.forEach { incoming ->
            if (existing.any { it.mapScope == MAP_SCOPE_PERSONAL && isSameMapObject(it, incoming) }) {
                return@forEach
            }
            val previous = existing.firstOrNull {
                it.mapScope != MAP_SCOPE_PERSONAL && isSameMapObject(it, incoming)
            }
            dao.upsert(incoming.copy(id = previous?.id ?: 0L, mapScope = MAP_SCOPE_SHARED))
        }
        existing.filter {
            it.mapScope != MAP_SCOPE_PERSONAL &&
                (it.mapScope == MAP_SCOPE_SHARED || it.source == PREINSTALLED_MAP_SOURCE) &&
                towers.none { incoming -> isSameMapObject(it, incoming) }
        }.forEach { tower ->
            dao.deleteChangesFor(tower.id)
            dao.permanentlyDelete(tower.id)
        }
        definitions.forEach { dao.upsertObjectType(it) }
    }

    suspend fun updateSource(towerId: Long, source: String) {
        dao.updateSource(towerId, source, System.currentTimeMillis())
    }

    suspend fun saveObjectType(
        definition: ObjectTypeDefinition,
        renamedFields: Map<String, String> = emptyMap()
    ) {
        if (renamedFields.isNotEmpty()) {
            dao.getByObjectType(definition.name).forEach { tower ->
                if (tower.customInfo.isBlank()) return@forEach
                val info = try {
                    JSONObject(tower.customInfo)
                } catch (error: JSONException) {
                    android.util.Log.w("SidequestMap", "Stored custom object information is invalid", error)
                    return@forEach
                }
                val valuesToRename = renamedFields.mapNotNull { (oldName, newName) ->
                    if (info.has(oldName)) oldName to (newName to info.get(oldName)) else null
                }
                valuesToRename.forEach { (oldName, _) -> info.remove(oldName) }
                valuesToRename.forEach { (_, renamedValue) ->
                    val (newName, value) = renamedValue
                    if (!info.has(newName)) info.put(newName, value)
                }
                if (valuesToRename.isNotEmpty()) dao.upsert(tower.copy(customInfo = info.toString()))
            }
        }
        dao.upsertObjectType(definition)
    }

    suspend fun permanentlyDeleteObjectType(name: String) = dao.permanentlyDeleteObjectType(name)

    suspend fun save(tower: Tower): Long {
        restoreDeletedObjectType(tower.objectType)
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
        restoreDeletedObjectType(tower.objectType)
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
        val deletedTypes = dao.getDeletedObjectTypeNames().toSet()
        incoming.forEach { fresh ->
            if (fresh.objectType in deletedTypes) return@forEach
            val existing = dao.getByOsmId(fresh.osmId ?: return@forEach)
            dao.upsert(
                if (existing == null) fresh else fresh.copy(
                    id = existing.id,
                    syncId = existing.syncId,
                    favorite = existing.favorite,
                    visited = existing.visited,
                    interesting = existing.interesting,
                    category = existing.category,
                    customColor = existing.customColor,
                    notes = existing.notes,
                    customInfo = existing.customInfo,
                    deletedAt = existing.deletedAt
                )
            )
        }
        return incoming.size
    }

    private suspend fun restoreDeletedObjectType(name: String) {
        dao.getObjectType(name)
            ?.takeIf { it.isDeleted }
            ?.let { dao.upsertObjectType(it.copy(isDeleted = false)) }
    }

    private fun isSameMapObject(first: Tower, second: Tower): Boolean {
        if (first.syncId == second.syncId) return true
        if (first.osmId != null || second.osmId != null) {
            return first.osmId != null && first.osmId == second.osmId
        }
        return (first.syncId.startsWith("legacy:") || second.syncId.startsWith("legacy:")) &&
            first.latitude == second.latitude && first.longitude == second.longitude
    }
}