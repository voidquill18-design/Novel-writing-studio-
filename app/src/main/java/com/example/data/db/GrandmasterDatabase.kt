package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        NovelEntity::class,
        ChapterEntity::class,
        ChapterSnapshotEntity::class,
        DeletedItemEntity::class,
        CharacterEntity::class,
        WorldEntryEntity::class,
        PowerSystemEntity::class,
        OutlineItemEntity::class,
        TimelineEventEntity::class,
        StoryRelationshipEntity::class,
        AuthorProfileEntity::class,
        WritingSampleEntity::class,
        ReferenceEntryEntity::class,
        ResearchEntryEntity::class,
        WritingSessionEntity::class,
        BackupHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GrandmasterDatabase : RoomDatabase() {
    abstract fun novelDao(): NovelDao
    abstract fun chapterDao(): ChapterDao
    abstract fun storyVaultDao(): StoryVaultDao
    abstract fun authorDao(): AuthorDao

    companion object {
        const val DATABASE_NAME = "grandmaster_studio.db"

        @Volatile
        private var INSTANCE: GrandmasterDatabase? = null

        fun getInstance(context: Context): GrandmasterDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): GrandmasterDatabase {
            lateinit var db: GrandmasterDatabase
            db = Room.databaseBuilder(
                context,
                GrandmasterDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(sqLiteDatabase: SupportSQLiteDatabase) {
                        super.onCreate(sqLiteDatabase)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaults(db)
                        }
                    }
                })
                .build()
            return db
        }

        suspend fun seedDefaults(db: GrandmasterDatabase) {
            val authorDao = db.authorDao()
            if (authorDao.getProfileOnce() == null) {
                authorDao.upsertProfile(AuthorProfileEntity())
            }
            if (authorDao.countReferences() == 0) {
                authorDao.insertReferences(SeedData.initialCraftReferences())
            }
        }
    }
}
