package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.BackupHistoryEntity
import com.example.data.db.ChapterEntity
import com.example.data.db.NovelStatus
import com.example.data.db.NovelWithStats
import com.example.data.db.OutlineItemEntity
import com.example.data.prefs.StudioSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val activeNovel: NovelWithStats? = null,
    val totalNovels: Int = 0,
    val totalWords: Int = 0,
    val todayWords: Int = 0,
    val dailyGoal: Int = 1000,
    val recentChapters: List<ChapterEntity> = emptyList(),
    val pendingOutlines: List<OutlineItemEntity> = emptyList(),
    val recentBackups: List<BackupHistoryEntity> = emptyList(),
    val cloudAiEnabled: Boolean = false,
    val darkTheme: Boolean = true,
    val penName: String = ""
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val groupA = combine(
        container.novelRepository.allNovelsWithStats,
        container.novelRepository.observeRecentChapters(5),
        container.storyVaultRepository.observePendingOutlines(5),
        container.authorRepository.observeTodayWords()
    ) { novels, recent, outlines, todayWords ->
        Quad(novels, recent, outlines, todayWords)
    }

    private val groupB = combine(
        container.authorRepository.recentBackups,
        container.preferences.settings,
        container.authorRepository.profile
    ) { backups, settings, profile ->
        Triple(backups, settings, profile)
    }

    val uiState: StateFlow<HomeUiState> = combine(groupA, groupB) { a, b ->
        val (novels, recent, outlines, todayWords) = a
        val (backups, settings, profile) = b
        val nonArchived = novels.filter { it.novel.status != NovelStatus.ARCHIVED }
        val active = nonArchived.firstOrNull { it.novel.id == settings.activeNovelId }
            ?: nonArchived.firstOrNull()
        HomeUiState(
            activeNovel = active,
            totalNovels = nonArchived.size,
            totalWords = novels.sumOf { it.totalWords },
            todayWords = todayWords,
            dailyGoal = profile?.dailyWordTarget ?: settings.dailyWordGoal,
            recentChapters = recent,
            pendingOutlines = outlines,
            recentBackups = backups,
            cloudAiEnabled = settings.cloudAiEnabled,
            darkTheme = settings.darkTheme,
            penName = profile?.penName.orEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    val settings: StateFlow<StudioSettings> = container.preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    fun toggleTheme() {
        viewModelScope.launch {
            container.preferences.setDarkTheme(!settings.value.darkTheme)
        }
    }

    fun openWorkspace(novelId: Long, chapterId: Long = 0L) {
        viewModelScope.launch {
            container.preferences.setActiveWorkspace(novelId, chapterId)
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
