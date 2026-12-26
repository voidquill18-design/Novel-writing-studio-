package com.example

import android.content.Context
import com.example.ai.AiRepository
import com.example.ai.FirebaseAiLogicProvider
import com.example.data.db.GrandmasterDatabase
import com.example.data.prefs.StudioPreferences
import com.example.data.repository.AuthorRepository
import com.example.data.repository.BackupRepository
import com.example.data.repository.NovelRepository
import com.example.data.repository.StoryVaultRepository
import com.example.tts.StudioTtsManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: GrandmasterDatabase by lazy { GrandmasterDatabase.getInstance(appContext) }
    val preferences: StudioPreferences by lazy { StudioPreferences(appContext) }

    val novelRepository: NovelRepository by lazy { NovelRepository(database) }
    val storyVaultRepository: StoryVaultRepository by lazy { StoryVaultRepository(database.storyVaultDao()) }
    val authorRepository: AuthorRepository by lazy { AuthorRepository(database.authorDao()) }
    val backupRepository: BackupRepository by lazy { BackupRepository(appContext, database) }

    val aiRepository: AiRepository by lazy {
        AiRepository(
            preferences = preferences,
            gateway = FirebaseAiLogicProvider()
        )
    }

    val ttsManager: StudioTtsManager by lazy { StudioTtsManager(appContext) }
}
