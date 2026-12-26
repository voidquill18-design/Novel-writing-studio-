package com.example.data.repository

import com.example.data.db.AuthorDao
import com.example.data.db.AuthorProfileEntity
import com.example.data.db.BackupHistoryEntity
import com.example.data.db.ReferenceEntryEntity
import com.example.data.db.ResearchEntryEntity
import com.example.data.db.WritingSampleEntity
import com.example.data.db.WritingSessionEntity
import com.example.domain.TextMetrics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyOutputPoint(
    val dateKey: String,
    val dayLabel: String,
    val words: Int
)

data class ProductivitySummary(
    val todayWords: Int,
    val weekWords: Int,
    val monthWords: Int,
    val totalWordsLogged: Int,
    val totalSessions: Int,
    val totalDurationMinutes: Long,
    val currentStreakDays: Int,
    val averageDailyWords: Int,
    val last7Days: List<DailyOutputPoint>,
    val milestonesUnlocked: List<String>
)

class AuthorRepository(private val authorDao: AuthorDao) {
    val profile: Flow<AuthorProfileEntity?> = authorDao.observeProfile()
    val writingSamples: Flow<List<WritingSampleEntity>> = authorDao.observeWritingSamples()
    val references: Flow<List<ReferenceEntryEntity>> = authorDao.observeReferences()
    val research: Flow<List<ResearchEntryEntity>> = authorDao.observeResearch()
    val backupHistory: Flow<List<BackupHistoryEntity>> = authorDao.observeBackupHistory()
    val recentBackups: Flow<List<BackupHistoryEntity>> = authorDao.observeRecentBackups()

    val productivitySummary: Flow<ProductivitySummary> = authorDao.observeSessions().map { sessions ->
        computeSummary(sessions)
    }

    fun observeTodayWords(): Flow<Int> = authorDao.observeWordsForDate(TextMetrics.todayKey())

    suspend fun saveProfile(profile: AuthorProfileEntity) {
        authorDao.upsertProfile(profile.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveWritingSample(sample: WritingSampleEntity): Long {
        return authorDao.upsertWritingSample(sample.copy(wordCount = TextMetrics.countWords(sample.excerpt)))
    }

    suspend fun deleteWritingSample(sample: WritingSampleEntity) = authorDao.deleteWritingSample(sample)

    suspend fun saveReference(entry: ReferenceEntryEntity): Long {
        return authorDao.upsertReference(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun setReferenceBookmarked(id: Long, bookmarked: Boolean) {
        authorDao.setReferenceBookmarked(id, bookmarked)
    }

    suspend fun deleteReference(id: Long) = authorDao.deleteReferenceById(id)

    suspend fun saveResearch(entry: ResearchEntryEntity): Long {
        return authorDao.upsertResearch(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteResearch(id: Long) = authorDao.deleteResearchById(id)

    suspend fun logWritingSession(novelId: Long, chapterId: Long, wordsAdded: Int, durationSeconds: Long) {
        if (wordsAdded <= 0 && durationSeconds < 10L) return
        authorDao.insertSession(
            WritingSessionEntity(
                novelId = novelId,
                chapterId = chapterId,
                dateKey = TextMetrics.todayKey(),
                wordsAdded = maxOf(0, wordsAdded),
                durationSeconds = maxOf(0L, durationSeconds)
            )
        )
    }

    private fun computeSummary(sessions: List<WritingSessionEntity>): ProductivitySummary {
        val byDate = sessions.groupBy { it.dateKey }.mapValues { entry -> entry.value.sumOf { it.wordsAdded } }
        val today = TextMetrics.todayKey()
        val last7Keys = (6 downTo 0).map { TextMetrics.dateKeyDaysAgo(it) }
        val last30Keys = (29 downTo 0).map { TextMetrics.dateKeyDaysAgo(it) }.toSet()

        val parseFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.US)

        val last7 = last7Keys.map { key ->
            val label = runCatching {
                val date = parseFmt.parse(key) ?: Date()
                dayFmt.format(date).take(3)
            }.getOrDefault(key.takeLast(2))
            DailyOutputPoint(key, label, byDate[key] ?: 0)
        }

        val todayWords = byDate[today] ?: 0
        val weekWords = last7.sumOf { it.words }
        val monthWords = byDate.filterKeys { it in last30Keys }.values.sum()
        val totalWords = sessions.sumOf { it.wordsAdded }
        val totalSeconds = sessions.sumOf { it.durationSeconds }

        // Streak calculation from today or yesterday backwards
        var streak = 0
        val startOffset = if ((byDate[today] ?: 0) > 0) 0 else 1
        for (offset in startOffset..365) {
            val k = TextMetrics.dateKeyDaysAgo(offset)
            if ((byDate[k] ?: 0) > 0) streak++ else break
        }

        val activeDays = byDate.count { it.value > 0 }.coerceAtLeast(1)
        val avgDaily = totalWords / activeDays

        val milestones = buildList {
            if (totalWords >= 100) add("First 100 Words")
            if (totalWords >= 1_000) add("Thousand-Word Mark")
            if (totalWords >= 5_000) add("Short Story Craft")
            if (totalWords >= 10_000) add("Novella Threshold")
            if (totalWords >= 50_000) add("First-Draft Marathon")
            if (streak >= 3) add("3-Day Writing Rhythm")
            if (streak >= 7) add("7-Day Forged Habit")
            if (sessions.size >= 10) add("10 Dedicated Sessions")
        }

        return ProductivitySummary(
            todayWords = todayWords,
            weekWords = weekWords,
            monthWords = monthWords,
            totalWordsLogged = totalWords,
            totalSessions = sessions.size,
            totalDurationMinutes = totalSeconds / 60L,
            currentStreakDays = streak,
            averageDailyWords = avgDaily,
            last7Days = last7,
            milestonesUnlocked = milestones
        )
    }
}
