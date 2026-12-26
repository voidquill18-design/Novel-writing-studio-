package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.AuthorProfileEntity
import com.example.data.db.NovelEntity
import com.example.data.db.ReferenceEntryEntity
import com.example.data.db.ResearchEntryEntity
import com.example.data.db.WritingSampleEntity
import com.example.data.prefs.StudioSettings
import com.example.data.repository.ProductivitySummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthorViewModel(private val container: AppContainer) : ViewModel() {
    val profile: StateFlow<AuthorProfileEntity?> = container.authorRepository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val writingSamples: StateFlow<List<WritingSampleEntity>> = container.authorRepository.writingSamples
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val references: StateFlow<List<ReferenceEntryEntity>> = container.authorRepository.references
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val research: StateFlow<List<ResearchEntryEntity>> = container.authorRepository.research
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val novels: StateFlow<List<NovelEntity>> = container.novelRepository.observeAllNovels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productivity: StateFlow<ProductivitySummary> = container.authorRepository.productivitySummary
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ProductivitySummary(0, 0, 0, 0, 0, 0L, 0, 0, emptyList(), emptyList())
        )

    val settings: StateFlow<StudioSettings> = container.preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    // Live focus timer
    private val _timerRunning = MutableStateFlow(false)
    val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()

    private val _timerSeconds = MutableStateFlow(0L)
    val timerSeconds: StateFlow<Long> = _timerSeconds.asStateFlow()

    private var timerJob: Job? = null

    fun saveProfile(profile: AuthorProfileEntity) {
        viewModelScope.launch {
            container.authorRepository.saveProfile(profile)
            container.preferences.setDailyWordGoal(profile.dailyWordTarget)
        }
    }

    fun toggleDarkTheme(dark: Boolean) {
        viewModelScope.launch { container.preferences.setDarkTheme(dark) }
    }

    fun saveSample(title: String, excerpt: String, observation: String, tags: String) {
        viewModelScope.launch {
            container.authorRepository.saveWritingSample(
                WritingSampleEntity(
                    title = title.trim().ifBlank { "Untitled Sample" },
                    excerpt = excerpt.trim(),
                    observation = observation.trim(),
                    styleTags = tags.trim()
                )
            )
        }
    }

    fun deleteSample(sample: WritingSampleEntity) {
        viewModelScope.launch { container.authorRepository.deleteWritingSample(sample) }
    }

    fun toggleBookmark(entry: ReferenceEntryEntity) {
        viewModelScope.launch {
            container.authorRepository.setReferenceBookmarked(entry.id, !entry.isBookmarked)
        }
    }

    fun saveReference(entry: ReferenceEntryEntity) {
        viewModelScope.launch { container.authorRepository.saveReference(entry) }
    }

    fun deleteReference(id: Long) {
        viewModelScope.launch { container.authorRepository.deleteReference(id) }
    }

    fun saveResearch(entry: ResearchEntryEntity) {
        viewModelScope.launch { container.authorRepository.saveResearch(entry) }
    }

    fun deleteResearch(id: Long) {
        viewModelScope.launch { container.authorRepository.deleteResearch(id) }
    }

    fun startStopTimer() {
        if (_timerRunning.value) {
            _timerRunning.value = false
            timerJob?.cancel()
        } else {
            _timerRunning.value = true
            timerJob = viewModelScope.launch {
                while (_timerRunning.value) {
                    delay(1000L)
                    _timerSeconds.value += 1L
                }
            }
        }
    }

    fun resetAndLogTimer(wordsWritten: Int) {
        val elapsed = _timerSeconds.value
        _timerRunning.value = false
        timerJob?.cancel()
        _timerSeconds.value = 0L
        if (elapsed >= 10L || wordsWritten > 0) {
            viewModelScope.launch {
                container.authorRepository.logWritingSession(
                    novelId = settings.value.activeNovelId,
                    chapterId = settings.value.activeChapterId,
                    wordsAdded = wordsWritten,
                    durationSeconds = elapsed
                )
            }
        }
    }
}
