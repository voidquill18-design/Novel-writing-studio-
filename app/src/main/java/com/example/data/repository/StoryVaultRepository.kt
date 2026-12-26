package com.example.data.repository

import com.example.data.db.CharacterEntity
import com.example.data.db.OutlineItemEntity
import com.example.data.db.PowerSystemEntity
import com.example.data.db.StoryRelationshipEntity
import com.example.data.db.StoryVaultDao
import com.example.data.db.TimelineEventEntity
import com.example.data.db.WorldEntryEntity
import kotlinx.coroutines.flow.Flow

class StoryVaultRepository(private val dao: StoryVaultDao) {
    fun observeCharacters(novelId: Long): Flow<List<CharacterEntity>> = dao.observeCharacters(novelId)
    fun observeWorldEntries(novelId: Long): Flow<List<WorldEntryEntity>> = dao.observeWorldEntries(novelId)
    fun observePowerSystems(novelId: Long): Flow<List<PowerSystemEntity>> = dao.observePowerSystems(novelId)
    fun observeOutlines(novelId: Long): Flow<List<OutlineItemEntity>> = dao.observeOutlines(novelId)
    fun observePendingOutlines(limit: Int = 6): Flow<List<OutlineItemEntity>> = dao.observePendingOutlines(limit)
    fun observeTimelineEvents(novelId: Long): Flow<List<TimelineEventEntity>> = dao.observeTimelineEvents(novelId)
    fun observeRelationships(novelId: Long): Flow<List<StoryRelationshipEntity>> = dao.observeRelationships(novelId)

    suspend fun saveCharacter(character: CharacterEntity): Long =
        dao.upsertCharacter(character.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteCharacter(id: Long) = dao.deleteCharacterById(id)

    suspend fun saveWorldEntry(entry: WorldEntryEntity): Long =
        dao.upsertWorldEntry(entry.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteWorldEntry(id: Long) = dao.deleteWorldEntryById(id)

    suspend fun savePowerSystem(system: PowerSystemEntity): Long =
        dao.upsertPowerSystem(system.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deletePowerSystem(id: Long) = dao.deletePowerSystemById(id)

    suspend fun saveOutline(item: OutlineItemEntity): Long =
        dao.upsertOutline(item.copy(updatedAt = System.currentTimeMillis()))

    suspend fun toggleOutlineResolved(id: Long, resolved: Boolean) =
        dao.setOutlineResolved(id, resolved)

    suspend fun deleteOutline(id: Long) = dao.deleteOutlineById(id)

    suspend fun saveTimelineEvent(event: TimelineEventEntity): Long =
        dao.upsertTimelineEvent(event.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteTimelineEvent(id: Long) = dao.deleteTimelineEventById(id)

    suspend fun saveRelationship(relationship: StoryRelationshipEntity): Long =
        dao.upsertRelationship(relationship.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteRelationship(id: Long) = dao.deleteRelationshipById(id)
}
