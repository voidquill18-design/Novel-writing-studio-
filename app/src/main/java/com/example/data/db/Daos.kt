package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NovelDao {
    @Query("SELECT * FROM novels ORDER BY updatedAt DESC")
    fun observeAllNovels(): Flow<List<NovelEntity>>

    @Query("SELECT * FROM novels ORDER BY updatedAt DESC")
    suspend fun getAllNovelsOnce(): List<NovelEntity>

    @Query("SELECT * FROM novels WHERE id = :novelId")
    fun observeNovel(novelId: Long): Flow<NovelEntity?>

    @Query("SELECT * FROM novels WHERE id = :novelId")
    suspend fun getNovelOnce(novelId: Long): NovelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNovel(novel: NovelEntity): Long

    @Update
    suspend fun updateNovel(novel: NovelEntity)

    @Query("DELETE FROM novels WHERE id = :novelId")
    suspend fun deleteNovelById(novelId: Long)

    @Query("UPDATE novels SET status = :status, updatedAt = :updatedAt WHERE id = :novelId")
    suspend fun updateNovelStatus(novelId: Long, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE novels SET updatedAt = :updatedAt WHERE id = :novelId")
    suspend fun touchNovel(novelId: Long, updatedAt: Long = System.currentTimeMillis())
}

@Dao
interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE novelId = :novelId ORDER BY sortOrder ASC, id ASC")
    fun observeChaptersForNovel(novelId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE novelId = :novelId ORDER BY sortOrder ASC, id ASC")
    suspend fun getChaptersForNovelOnce(novelId: Long): List<ChapterEntity>

    @Query("SELECT * FROM chapters ORDER BY updatedAt DESC")
    fun observeAllChaptersByRecent(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecentChapters(limit: Int): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters ORDER BY novelId ASC, sortOrder ASC")
    suspend fun getAllChaptersOnce(): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE id = :chapterId")
    fun observeChapter(chapterId: Long): Flow<ChapterEntity?>

    @Query("SELECT * FROM chapters WHERE id = :chapterId")
    suspend fun getChapterOnce(chapterId: Long): ChapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: ChapterEntity): Long

    @Update
    suspend fun updateChapter(chapter: ChapterEntity)

    @Query("UPDATE chapters SET content = :content, wordCount = :wordCount, charCount = :charCount, updatedAt = :updatedAt WHERE id = :chapterId")
    suspend fun updateChapterContent(chapterId: Long, content: String, wordCount: Int, charCount: Int, updatedAt: Long)

    @Query("UPDATE chapters SET sortOrder = :sortOrder WHERE id = :chapterId")
    suspend fun updateSortOrder(chapterId: Long, sortOrder: Int)

    @Query("DELETE FROM chapters WHERE id = :chapterId")
    suspend fun deleteChapterById(chapterId: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM chapters WHERE novelId = :novelId")
    suspend fun getMaxSortOrder(novelId: Long): Int

    @Insert
    suspend fun insertSnapshot(snapshot: ChapterSnapshotEntity): Long

    @Query("SELECT * FROM chapter_snapshots WHERE chapterId = :chapterId ORDER BY createdAt DESC LIMIT 20")
    fun observeSnapshots(chapterId: Long): Flow<List<ChapterSnapshotEntity>>

    @Query("SELECT * FROM chapter_snapshots WHERE novelId = :novelId ORDER BY createdAt DESC")
    suspend fun getSnapshotsForNovelOnce(novelId: Long): List<ChapterSnapshotEntity>

    @Query("DELETE FROM chapter_snapshots WHERE chapterId = :chapterId AND id NOT IN (SELECT id FROM chapter_snapshots WHERE chapterId = :chapterId ORDER BY createdAt DESC LIMIT 20)")
    suspend fun pruneSnapshots(chapterId: Long)

    @Insert
    suspend fun insertDeletedItem(item: DeletedItemEntity): Long

    @Query("SELECT * FROM deleted_items ORDER BY deletedAt DESC LIMIT 30")
    fun observeDeletedItems(): Flow<List<DeletedItemEntity>>

    @Query("DELETE FROM deleted_items WHERE id = :id")
    suspend fun deleteRecoveryItem(id: Long)
}

@Dao
interface StoryVaultDao {
    // Characters
    @Query("SELECT * FROM characters WHERE novelId = :novelId ORDER BY name ASC")
    fun observeCharacters(novelId: Long): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters WHERE novelId = :novelId ORDER BY name ASC")
    suspend fun getCharactersOnce(novelId: Long): List<CharacterEntity>

    @Query("SELECT * FROM characters")
    suspend fun getAllCharactersOnce(): List<CharacterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacter(character: CharacterEntity): Long

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun deleteCharacterById(id: Long)

    // World Entries
    @Query("SELECT * FROM world_entries WHERE novelId = :novelId ORDER BY category ASC, name ASC")
    fun observeWorldEntries(novelId: Long): Flow<List<WorldEntryEntity>>

    @Query("SELECT * FROM world_entries WHERE novelId = :novelId ORDER BY category ASC, name ASC")
    suspend fun getWorldEntriesOnce(novelId: Long): List<WorldEntryEntity>

    @Query("SELECT * FROM world_entries")
    suspend fun getAllWorldEntriesOnce(): List<WorldEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorldEntry(entry: WorldEntryEntity): Long

    @Query("DELETE FROM world_entries WHERE id = :id")
    suspend fun deleteWorldEntryById(id: Long)

    // Power Systems
    @Query("SELECT * FROM power_systems WHERE novelId = :novelId ORDER BY name ASC")
    fun observePowerSystems(novelId: Long): Flow<List<PowerSystemEntity>>

    @Query("SELECT * FROM power_systems WHERE novelId = :novelId ORDER BY name ASC")
    suspend fun getPowerSystemsOnce(novelId: Long): List<PowerSystemEntity>

    @Query("SELECT * FROM power_systems")
    suspend fun getAllPowerSystemsOnce(): List<PowerSystemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPowerSystem(system: PowerSystemEntity): Long

    @Query("DELETE FROM power_systems WHERE id = :id")
    suspend fun deletePowerSystemById(id: Long)

    // Outlines
    @Query("SELECT * FROM outlines WHERE novelId = :novelId ORDER BY isResolved ASC, sortOrder ASC, updatedAt DESC")
    fun observeOutlines(novelId: Long): Flow<List<OutlineItemEntity>>

    @Query("SELECT * FROM outlines WHERE isResolved = 0 ORDER BY updatedAt DESC LIMIT :limit")
    fun observePendingOutlines(limit: Int): Flow<List<OutlineItemEntity>>

    @Query("SELECT * FROM outlines WHERE novelId = :novelId ORDER BY sortOrder ASC, id ASC")
    suspend fun getOutlinesOnce(novelId: Long): List<OutlineItemEntity>

    @Query("SELECT * FROM outlines")
    suspend fun getAllOutlinesOnce(): List<OutlineItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOutline(item: OutlineItemEntity): Long

    @Query("UPDATE outlines SET isResolved = :resolved, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setOutlineResolved(id: Long, resolved: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM outlines WHERE id = :id")
    suspend fun deleteOutlineById(id: Long)

    // Timeline Events
    @Query("SELECT * FROM timeline_events WHERE novelId = :novelId ORDER BY sequenceIndex ASC, id ASC")
    fun observeTimelineEvents(novelId: Long): Flow<List<TimelineEventEntity>>

    @Query("SELECT * FROM timeline_events WHERE novelId = :novelId ORDER BY sequenceIndex ASC, id ASC")
    suspend fun getTimelineEventsOnce(novelId: Long): List<TimelineEventEntity>

    @Query("SELECT * FROM timeline_events")
    suspend fun getAllTimelineEventsOnce(): List<TimelineEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimelineEvent(event: TimelineEventEntity): Long

    @Query("DELETE FROM timeline_events WHERE id = :id")
    suspend fun deleteTimelineEventById(id: Long)

    // Relationships
    @Query("SELECT * FROM story_relationships WHERE novelId = :novelId ORDER BY sourceName ASC")
    fun observeRelationships(novelId: Long): Flow<List<StoryRelationshipEntity>>

    @Query("SELECT * FROM story_relationships WHERE novelId = :novelId ORDER BY sourceName ASC")
    suspend fun getRelationshipsOnce(novelId: Long): List<StoryRelationshipEntity>

    @Query("SELECT * FROM story_relationships")
    suspend fun getAllRelationshipsOnce(): List<StoryRelationshipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRelationship(relationship: StoryRelationshipEntity): Long

    @Query("DELETE FROM story_relationships WHERE id = :id")
    suspend fun deleteRelationshipById(id: Long)
}

@Dao
interface AuthorDao {
    @Query("SELECT * FROM author_profile WHERE id = 1")
    fun observeProfile(): Flow<AuthorProfileEntity?>

    @Query("SELECT * FROM author_profile WHERE id = 1")
    suspend fun getProfileOnce(): AuthorProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: AuthorProfileEntity)

    @Query("SELECT * FROM writing_samples ORDER BY createdAt DESC")
    fun observeWritingSamples(): Flow<List<WritingSampleEntity>>

    @Query("SELECT * FROM writing_samples")
    suspend fun getAllWritingSamplesOnce(): List<WritingSampleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWritingSample(sample: WritingSampleEntity): Long

    @Delete
    suspend fun deleteWritingSample(sample: WritingSampleEntity)

    // Reference Library
    @Query("SELECT * FROM reference_entries ORDER BY isBookmarked DESC, category ASC, title ASC")
    fun observeReferences(): Flow<List<ReferenceEntryEntity>>

    @Query("SELECT * FROM reference_entries")
    suspend fun getAllReferencesOnce(): List<ReferenceEntryEntity>

    @Query("SELECT COUNT(*) FROM reference_entries")
    suspend fun countReferences(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReference(entry: ReferenceEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReferences(entries: List<ReferenceEntryEntity>)

    @Query("UPDATE reference_entries SET isBookmarked = :bookmarked, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setReferenceBookmarked(id: Long, bookmarked: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM reference_entries WHERE id = :id")
    suspend fun deleteReferenceById(id: Long)

    // Research Library
    @Query("SELECT * FROM research_entries ORDER BY updatedAt DESC")
    fun observeResearch(): Flow<List<ResearchEntryEntity>>

    @Query("SELECT * FROM research_entries")
    suspend fun getAllResearchOnce(): List<ResearchEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResearch(entry: ResearchEntryEntity): Long

    @Query("DELETE FROM research_entries WHERE id = :id")
    suspend fun deleteResearchById(id: Long)

    // Productivity Sessions
    @Query("SELECT * FROM writing_sessions ORDER BY createdAt DESC")
    fun observeSessions(): Flow<List<WritingSessionEntity>>

    @Query("SELECT * FROM writing_sessions")
    suspend fun getAllSessionsOnce(): List<WritingSessionEntity>

    @Query("SELECT COALESCE(SUM(wordsAdded), 0) FROM writing_sessions WHERE dateKey = :dateKey")
    fun observeWordsForDate(dateKey: String): Flow<Int>

    @Insert
    suspend fun insertSession(session: WritingSessionEntity): Long

    // Backup History
    @Query("SELECT * FROM backup_history ORDER BY createdAt DESC LIMIT 50")
    fun observeBackupHistory(): Flow<List<BackupHistoryEntity>>

    @Query("SELECT * FROM backup_history ORDER BY createdAt DESC LIMIT 5")
    fun observeRecentBackups(): Flow<List<BackupHistoryEntity>>

    @Insert
    suspend fun insertBackupHistory(record: BackupHistoryEntity): Long
}
