package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "grandmaster_studio_prefs")

data class StudioSettings(
    val darkTheme: Boolean = true,
    val editorFontSizeSp: Float = 17f,
    val editorLineSpacing: Float = 1.6f,
    val editorThemePreset: String = "STUDIO",
    val dailyWordGoal: Int = 1000,
    val cloudAiEnabled: Boolean = false, // Privacy-first: ALWAYS OFF by default
    val cloudAiNoticeAcknowledged: Boolean = false,
    val activeNovelId: Long = 0L,
    val activeChapterId: Long = 0L,
    val ttsSpeechRate: Float = 1.0f,
    val useReadingSerif: Boolean = true
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val EDITOR_FONT_SIZE = floatPreferencesKey("editor_font_size")
        val EDITOR_LINE_SPACING = floatPreferencesKey("editor_line_spacing")
        val EDITOR_THEME = stringPreferencesKey("editor_theme")
        val DAILY_WORD_GOAL = intPreferencesKey("daily_word_goal")
        val CLOUD_AI_ENABLED = booleanPreferencesKey("cloud_ai_enabled")
        val CLOUD_AI_ACK = booleanPreferencesKey("cloud_ai_ack")
        val ACTIVE_NOVEL_ID = longPreferencesKey("active_novel_id")
        val ACTIVE_CHAPTER_ID = longPreferencesKey("active_chapter_id")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val USE_SERIF = booleanPreferencesKey("use_serif")
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            editorFontSizeSp = prefs[Keys.EDITOR_FONT_SIZE] ?: 17f,
            editorLineSpacing = prefs[Keys.EDITOR_LINE_SPACING] ?: 1.6f,
            editorThemePreset = prefs[Keys.EDITOR_THEME] ?: "STUDIO",
            dailyWordGoal = prefs[Keys.DAILY_WORD_GOAL] ?: 1000,
            cloudAiEnabled = prefs[Keys.CLOUD_AI_ENABLED] ?: false,
            cloudAiNoticeAcknowledged = prefs[Keys.CLOUD_AI_ACK] ?: false,
            activeNovelId = prefs[Keys.ACTIVE_NOVEL_ID] ?: 0L,
            activeChapterId = prefs[Keys.ACTIVE_CHAPTER_ID] ?: 0L,
            ttsSpeechRate = prefs[Keys.TTS_RATE] ?: 1.0f,
            useReadingSerif = prefs[Keys.USE_SERIF] ?: true
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setEditorFontSize(sizeSp: Float) {
        context.studioDataStore.edit { it[Keys.EDITOR_FONT_SIZE] = sizeSp.coerceIn(13f, 26f) }
    }

    suspend fun setEditorLineSpacing(spacing: Float) {
        context.studioDataStore.edit { it[Keys.EDITOR_LINE_SPACING] = spacing.coerceIn(1.2f, 2.2f) }
    }

    suspend fun setEditorThemePreset(preset: String) {
        context.studioDataStore.edit { it[Keys.EDITOR_THEME] = preset }
    }

    suspend fun setUseReadingSerif(useSerif: Boolean) {
        context.studioDataStore.edit { it[Keys.USE_SERIF] = useSerif }
    }

    suspend fun setDailyWordGoal(goal: Int) {
        context.studioDataStore.edit { it[Keys.DAILY_WORD_GOAL] = goal.coerceAtLeast(100) }
    }

    suspend fun setCloudAiEnabled(enabled: Boolean) {
        context.studioDataStore.edit {
            it[Keys.CLOUD_AI_ENABLED] = enabled
            if (enabled) it[Keys.CLOUD_AI_ACK] = true
        }
    }

    suspend fun setActiveNovel(novelId: Long) {
        context.studioDataStore.edit {
            it[Keys.ACTIVE_NOVEL_ID] = novelId
            if (it[Keys.ACTIVE_CHAPTER_ID] != 0L) {
                it[Keys.ACTIVE_CHAPTER_ID] = 0L
            }
        }
    }

    suspend fun setActiveWorkspace(novelId: Long, chapterId: Long) {
        context.studioDataStore.edit {
            it[Keys.ACTIVE_NOVEL_ID] = novelId
            it[Keys.ACTIVE_CHAPTER_ID] = chapterId
        }
    }

    suspend fun setTtsRate(rate: Float) {
        context.studioDataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.6f, 2.0f) }
    }
}
