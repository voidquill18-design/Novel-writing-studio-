package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.CharacterEntity
import com.example.data.db.NovelEntity
import com.example.data.db.OutlineItemEntity
import com.example.data.db.PowerSystemEntity
import com.example.data.db.StoryRelationshipEntity
import com.example.data.db.TimelineEventEntity
import com.example.data.db.WorldEntryEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StoryVaultViewModel(private val container: AppContainer) : ViewModel() {
    val novels: StateFlow<List<NovelEntity>> = container.novelRepository.observeAllNovels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedNovelId = MutableStateFlow(0L)
    val selectedNovelId: StateFlow<Long> = _selectedNovelId.asStateFlow()

    val characters: StateFlow<List<CharacterEntity>> = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeCharacters(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val worldEntries: StateFlow<List<WorldEntryEntity>> = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeWorldEntries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val powerSystems: StateFlow<List<PowerSystemEntity>> = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observePowerSystems(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val outlines: StateFlow<List<OutlineItemEntity>> = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeOutlines(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timelineEvents: StateFlow<List<TimelineEventEntity>> = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeTimelineEvents(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val relationships: StateFlow<List<StoryRelationshipEntity>> = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeRelationships(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val prefs = container.preferences.settings.first()
            val all = container.novelRepository.observeAllNovels().first()
            _selectedNovelId.value = when {
                prefs.activeNovelId != 0L && all.any { it.id == prefs.activeNovelId } -> prefs.activeNovelId
                else -> all.firstOrNull()?.id ?: 0L
            }
        }
    }

    fun selectNovel(novelId: Long) {
        _selectedNovelId.value = novelId
        viewModelScope.launch { container.preferences.setActiveNovel(novelId) }
    }

    fun saveCharacter(c: CharacterEntity) {
        viewModelScope.launch { container.storyVaultRepository.saveCharacter(c) }
    }

    fun deleteCharacter(id: Long) {
        viewModelScope.launch { container.storyVaultRepository.deleteCharacter(id) }
    }

    fun saveWorldEntry(entry: WorldEntryEntity) {
        viewModelScope.launch { container.storyVaultRepository.saveWorldEntry(entry) }
    }

    fun deleteWorldEntry(id: Long) {
        viewModelScope.launch { container.storyVaultRepository.deleteWorldEntry(id) }
    }

    fun savePowerSystem(system: PowerSystemEntity) {
        viewModelScope.launch { container.storyVaultRepository.savePowerSystem(system) }
    }

    fun deletePowerSystem(id: Long) {
        viewModelScope.launch { container.storyVaultRepository.deletePowerSystem(id) }
    }

    fun saveOutline(item: OutlineItemEntity) {
        viewModelScope.launch { container.storyVaultRepository.saveOutline(item) }
    }

    fun toggleOutlineResolved(id: Long, resolved: Boolean) {
        viewModelScope.launch { container.storyVaultRepository.toggleOutlineResolved(id, resolved) }
    }

    fun deleteOutline(id: Long) {
        viewModelScope.launch { container.storyVaultRepository.deleteOutline(id) }
    }

    fun saveTimelineEvent(event: TimelineEventEntity) {
        viewModelScope.launch { container.storyVaultRepository.saveTimelineEvent(event) }
    }

    fun deleteTimelineEvent(id: Long) {
        viewModelScope.launch { container.storyVaultRepository.deleteTimelineEvent(id) }
    }

    fun saveRelationship(relationship: StoryRelationshipEntity) {
        viewModelScope.launch { container.storyVaultRepository.saveRelationship(relationship) }
    }

    fun deleteRelationship(id: Long) {
        viewModelScope.launch { container.storyVaultRepository.deleteRelationship(id) }
    }
}
