package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object NovelStatus {
    const val ACTIVE = "ACTIVE"
    const val PLANNING = "PLANNING"
    const val ON_HOLD = "ON_HOLD"
    const val COMPLETED = "COMPLETED"
    const val ARCHIVED = "ARCHIVED"
    val all = listOf(ACTIVE, PLANNING, ON_HOLD, COMPLETED, ARCHIVED)
}

object ChapterStatus {
    const val DRAFT = "DRAFT"
    const val COMPLETED = "COMPLETED"
    const val APPROVED = "APPROVED"
    const val SCHEDULED = "SCHEDULED"
    val all = listOf(DRAFT, COMPLETED, APPROVED, SCHEDULED)
}

object CanonStatus {
    const val CONFIRMED_CANON = "CONFIRMED_CANON"
    const val AUTHOR_NOTES = "AUTHOR_NOTES"
    const val DRAFT_IDEA = "DRAFT_IDEA"
    const val UNVERIFIED = "UNVERIFIED"
    const val CONTRADICTION = "CONTRADICTION"
    val all = listOf(CONFIRMED_CANON, AUTHOR_NOTES, DRAFT_IDEA, UNVERIFIED, CONTRADICTION)
}

@Entity(
    tableName = "novels",
    indices = [Index("status"), Index("genre"), Index("updatedAt")]
)
data class NovelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val subtitle: String = "",
    val genre: String = "Fantasy",
    val status: String = NovelStatus.ACTIVE,
    val synopsis: String = "",
    val targetWordCount: Int = 80000,
    val coverUri: String = "",
    val tags: String = "",
    val authorNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId"), Index("sortOrder"), Index("updatedAt")]
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val title: String,
    val content: String = "",
    val summary: String = "",
    val status: String = ChapterStatus.DRAFT,
    val sortOrder: Int = 0,
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val readingProgress: Float = 0f,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chapter_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("chapterId"), Index("novelId"), Index("createdAt")]
)
data class ChapterSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val chapterId: Long,
    val title: String,
    val content: String,
    val wordCount: Int,
    val reason: String = "AUTOSAVE", // AUTOSAVE, MANUAL, EMERGENCY, PRE_RESTORE
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "deleted_items",
    indices = [Index("novelId"), Index("deletedAt")]
)
data class DeletedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val entityType: String, // CHAPTER, CHARACTER, WORLD, OUTLINE
    val title: String,
    val payloadJson: String,
    val wordCount: Int = 0,
    val deletedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "characters",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId"), Index("name")]
)
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val name: String,
    val aliases: String = "",
    val role: String = "Protagonist",
    val description: String = "",
    val appearance: String = "",
    val personality: String = "",
    val motivation: String = "",
    val background: String = "",
    val abilities: String = "",
    val strengths: String = "",
    val weaknesses: String = "",
    val developmentArc: String = "",
    val firstAppearance: String = "",
    val importantEvents: String = "",
    val notes: String = "",
    val canonStatus: String = CanonStatus.CONFIRMED_CANON,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "world_entries",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId"), Index("category"), Index("name")]
)
data class WorldEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val name: String,
    val category: String = "Location", // World, Universe, Dimension, Realm, Location, Civilization, Organization, Faction, Culture, History, Geography, Law
    val summary: String = "",
    val details: String = "",
    val lawsAndCustoms: String = "",
    val history: String = "",
    val geography: String = "",
    val notes: String = "",
    val canonStatus: String = CanonStatus.CONFIRMED_CANON,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "power_systems",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId"), Index("name")]
)
data class PowerSystemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val name: String,
    val systemType: String = "Custom", // Cultivation, Magic, Tech, Psionic, Contract, Custom
    val overview: String = "",
    val tiersAndRealms: String = "",
    val abilitiesAndTechniques: String = "",
    val restrictions: String = "",
    val advancementRequirements: String = "",
    val notes: String = "",
    val canonStatus: String = CanonStatus.CONFIRMED_CANON,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "outlines",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId"), Index("category"), Index("isResolved"), Index("sortOrder")]
)
data class OutlineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val title: String,
    val category: String = "Main Plot", // Main Plot, Subplot, Arc, Event, Foreshadowing, Mystery, Revelation, Payoff, Question
    val description: String = "",
    val linkedChapterHint: String = "",
    val payoffTarget: String = "",
    val isResolved: Boolean = false,
    val sortOrder: Int = 0,
    val canonStatus: String = CanonStatus.CONFIRMED_CANON,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "timeline_events",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId"), Index("sequenceIndex")]
)
data class TimelineEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val title: String,
    val storyDateLabel: String = "",
    val description: String = "",
    val chapterReference: String = "",
    val sequenceIndex: Int = 0,
    val participants: String = "",
    val location: String = "",
    val canonStatus: String = CanonStatus.CONFIRMED_CANON,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "story_relationships",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId"), Index("sourceType", "sourceId"), Index("targetType", "targetId")]
)
data class StoryRelationshipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long,
    val sourceType: String, // Character, Location, Organization, Event, Object, Chapter, Plotline
    val sourceId: Long = 0L,
    val sourceName: String,
    val relationLabel: String,
    val targetType: String,
    val targetId: Long = 0L,
    val targetName: String,
    val description: String = "",
    val canonStatus: String = CanonStatus.CONFIRMED_CANON,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "author_profile")
data class AuthorProfileEntity(
    @PrimaryKey val id: Int = 1,
    val penName: String = "",
    val bio: String = "",
    val preferredGenres: String = "",
    val writingGoals: String = "",
    val prosePreferences: String = "Atmospheric prose, Suspense, Strategic storytelling, Readability",
    val craftNotes: String = "",
    val dailyWordTarget: Int = 1000,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "writing_samples", indices = [Index("createdAt")])
data class WritingSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val excerpt: String,
    val observation: String = "",
    val styleTags: String = "",
    val wordCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reference_entries", indices = [Index("category"), Index("isBookmarked")])
data class ReferenceEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String, // Prose, Narration, Dialogue, Characterization, Worldbuilding, Plot Construction, Pacing, Suspense, Foreshadowing, Mystery, Emotional Payoff, Editing
    val content: String,
    val examplePrinciple: String = "",
    val personalNotes: String = "",
    val isBookmarked: Boolean = false,
    val isCustom: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "research_entries", indices = [Index("novelId"), Index("collection")])
data class ResearchEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long = 0L, // 0 = global across author's library
    val collection: String = "General",
    val title: String,
    val sourceUrl: String = "",
    val summary: String = "",
    val tags: String = "",
    val notes: String = "",
    val snapshotText: String = "",
    val isVerified: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "writing_sessions", indices = [Index("dateKey"), Index("novelId")])
data class WritingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val novelId: Long = 0L,
    val chapterId: Long = 0L,
    val dateKey: String, // yyyy-MM-dd
    val wordsAdded: Int,
    val durationSeconds: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "backup_history", indices = [Index("createdAt")])
data class BackupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fileName: String,
    val scope: String, // FULL, SELECTIVE
    val includedNovels: String = "All",
    val sizeBytes: Long = 0L,
    val sha256Checksum: String,
    val itemCount: Int = 0,
    val direction: String = "EXPORT", // EXPORT, RESTORE
    val status: String = "VERIFIED",
    val createdAt: Long = System.currentTimeMillis()
)

data class NovelWithStats(
    val novel: NovelEntity,
    val chapterCount: Int,
    val totalWords: Int,
    val completedChapters: Int
)
