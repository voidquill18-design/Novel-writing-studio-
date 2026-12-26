package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.db.ChapterDao
import com.example.data.db.ChapterEntity
import com.example.data.db.ChapterSnapshotEntity
import com.example.data.db.ChapterStatus
import com.example.data.db.DeletedItemEntity
import com.example.data.db.GrandmasterDatabase
import com.example.data.db.NovelDao
import com.example.data.db.NovelEntity
import com.example.data.db.NovelStatus
import com.example.data.db.NovelWithStats
import com.example.domain.TextMetrics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONObject

class NovelRepository(
    private val db: GrandmasterDatabase,
    private val novelDao: NovelDao = db.novelDao(),
    private val chapterDao: ChapterDao = db.chapterDao()
) {
    val allNovelsWithStats: Flow<List<NovelWithStats>> = combine(
        novelDao.observeAllNovels(),
        chapterDao.observeAllChaptersByRecent()
    ) { novels, chapters ->
        val byNovel = chapters.groupBy { it.novelId }
        novels.map { novel ->
            val novelChapters = byNovel[novel.id].orEmpty()
            NovelWithStats(
                novel = novel,
                chapterCount = novelChapters.size,
                totalWords = novelChapters.sumOf { it.wordCount },
                completedChapters = novelChapters.count {
                    it.status == ChapterStatus.COMPLETED || it.status == ChapterStatus.APPROVED
                }
            )
        }
    }

    fun observeAllNovels(): Flow<List<NovelEntity>> = novelDao.observeAllNovels()
    fun observeNovel(novelId: Long): Flow<NovelEntity?> = novelDao.observeNovel(novelId)
    fun observeChapters(novelId: Long): Flow<List<ChapterEntity>> = chapterDao.observeChaptersForNovel(novelId)
    fun observeChapter(chapterId: Long): Flow<ChapterEntity?> = chapterDao.observeChapter(chapterId)
    fun observeRecentChapters(limit: Int = 5): Flow<List<ChapterEntity>> = chapterDao.observeRecentChapters(limit)
    fun observeSnapshots(chapterId: Long): Flow<List<ChapterSnapshotEntity>> = chapterDao.observeSnapshots(chapterId)
    fun observeDeletedItems(): Flow<List<DeletedItemEntity>> = chapterDao.observeDeletedItems()

    suspend fun getNovelOnce(novelId: Long): NovelEntity? = novelDao.getNovelOnce(novelId)
    suspend fun getChapterOnce(chapterId: Long): ChapterEntity? = chapterDao.getChapterOnce(chapterId)
    suspend fun getChaptersOnce(novelId: Long): List<ChapterEntity> = chapterDao.getChaptersForNovelOnce(novelId)

    suspend fun createNovel(
        title: String,
        subtitle: String = "",
        genre: String = "Fantasy",
        synopsis: String = "",
        targetWordCount: Int = 80000,
        coverUri: String = "",
        tags: String = "",
        authorNotes: String = ""
    ): Long {
        val now = System.currentTimeMillis()
        return novelDao.insertNovel(
            NovelEntity(
                title = title.trim().ifBlank { "Untitled Novel" },
                subtitle = subtitle.trim(),
                genre = genre.trim().ifBlank { "Fiction" },
                status = NovelStatus.ACTIVE,
                synopsis = synopsis.trim(),
                targetWordCount = targetWordCount.coerceAtLeast(1000),
                coverUri = coverUri,
                tags = tags.trim(),
                authorNotes = authorNotes.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateNovel(novel: NovelEntity) {
        novelDao.updateNovel(novel.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun setNovelArchived(novelId: Long, archived: Boolean) {
        novelDao.updateNovelStatus(novelId, if (archived) NovelStatus.ARCHIVED else NovelStatus.ACTIVE)
    }

    suspend fun deleteNovel(novelId: Long) {
        novelDao.deleteNovelById(novelId)
    }

    suspend fun createChapter(
        novelId: Long,
        title: String,
        content: String = "",
        summary: String = "",
        status: String = ChapterStatus.DRAFT
    ): Long = db.withTransaction {
        val nextOrder = chapterDao.getMaxSortOrder(novelId) + 1
        val now = System.currentTimeMillis()
        val words = TextMetrics.countWords(content)
        val id = chapterDao.insertChapter(
            ChapterEntity(
                novelId = novelId,
                title = title.trim().ifBlank { "Chapter ${nextOrder + 1}" },
                content = content,
                summary = summary.trim(),
                status = status,
                sortOrder = nextOrder,
                wordCount = words,
                charCount = content.length,
                createdAt = now,
                updatedAt = now
            )
        )
        novelDao.touchNovel(novelId, now)
        id
    }

    suspend fun saveChapterContent(
        chapterId: Long,
        content: String,
        createSnapshot: Boolean = false,
        snapshotReason: String = "AUTOSAVE"
    ): Int = db.withTransaction {
        val existing = chapterDao.getChapterOnce(chapterId) ?: return@withTransaction 0
        val now = System.currentTimeMillis()
        val words = TextMetrics.countWords(content)
        chapterDao.updateChapterContent(chapterId, content, words, content.length, now)
        novelDao.touchNovel(existing.novelId, now)
        if (createSnapshot && content.isNotBlank()) {
            chapterDao.insertSnapshot(
                ChapterSnapshotEntity(
                    novelId = existing.novelId,
                    chapterId = chapterId,
                    title = existing.title,
                    content = content,
                    wordCount = words,
                    reason = snapshotReason,
                    createdAt = now
                )
            )
            chapterDao.pruneSnapshots(chapterId)
        }
        words
    }

    suspend fun updateChapterMeta(
        chapterId: Long,
        title: String,
        summary: String,
        status: String,
        notes: String = ""
    ) = db.withTransaction {
        val existing = chapterDao.getChapterOnce(chapterId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        chapterDao.updateChapter(
            existing.copy(
                title = title.trim().ifBlank { existing.title },
                summary = summary.trim(),
                status = status,
                notes = notes.trim(),
                updatedAt = now
            )
        )
        novelDao.touchNovel(existing.novelId, now)
    }

    suspend fun updateReadingProgress(chapterId: Long, progress: Float) {
        val existing = chapterDao.getChapterOnce(chapterId) ?: return
        chapterDao.updateChapter(existing.copy(readingProgress = progress.coerceIn(0f, 1f)))
    }

    suspend fun reorderChapters(novelId: Long, orderedIds: List<Long>) = db.withTransaction {
        orderedIds.forEachIndexed { index, chapterId ->
            chapterDao.updateSortOrder(chapterId, index)
        }
        novelDao.touchNovel(novelId, System.currentTimeMillis())
    }

    suspend fun restoreSnapshot(snapshot: ChapterSnapshotEntity) = db.withTransaction {
        val existing = chapterDao.getChapterOnce(snapshot.chapterId) ?: return@withTransaction
        // Save current version before restoring so nothing is ever silently lost
        if (existing.content.isNotBlank()) {
            chapterDao.insertSnapshot(
                ChapterSnapshotEntity(
                    novelId = existing.novelId,
                    chapterId = existing.id,
                    title = existing.title,
                    content = existing.content,
                    wordCount = existing.wordCount,
                    reason = "PRE_RESTORE",
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        val words = TextMetrics.countWords(snapshot.content)
        chapterDao.updateChapterContent(
            chapterId = existing.id,
            content = snapshot.content,
            wordCount = words,
            charCount = snapshot.content.length,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteChapterWithRecovery(chapterId: Long) = db.withTransaction {
        val existing = chapterDao.getChapterOnce(chapterId) ?: return@withTransaction
        val payload = JSONObject().apply {
            put("novelId", existing.novelId)
            put("title", existing.title)
            put("content", existing.content)
            put("summary", existing.summary)
            put("status", existing.status)
            put("notes", existing.notes)
            put("wordCount", existing.wordCount)
        }.toString()
        chapterDao.insertDeletedItem(
            DeletedItemEntity(
                novelId = existing.novelId,
                entityType = "CHAPTER",
                title = existing.title,
                payloadJson = payload,
                wordCount = existing.wordCount
            )
        )
        chapterDao.deleteChapterById(chapterId)
        novelDao.touchNovel(existing.novelId, System.currentTimeMillis())
    }

    suspend fun restoreDeletedChapter(deletedItem: DeletedItemEntity): Long? = db.withTransaction {
        if (deletedItem.entityType != "CHAPTER") return@withTransaction null
        val json = runCatching { JSONObject(deletedItem.payloadJson) }.getOrNull() ?: return@withTransaction null
        val novelId = json.optLong("novelId", deletedItem.novelId)
        if (novelDao.getNovelOnce(novelId) == null) return@withTransaction null
        val id = createChapter(
            novelId = novelId,
            title = json.optString("title", deletedItem.title),
            content = json.optString("content", ""),
            summary = json.optString("summary", ""),
            status = json.optString("status", ChapterStatus.DRAFT)
        )
        chapterDao.deleteRecoveryItem(deletedItem.id)
        id
    }

    suspend fun permanentlyDiscardRecoveryItem(id: Long) {
        chapterDao.deleteRecoveryItem(id)
    }
}
