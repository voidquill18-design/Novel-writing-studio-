package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.ChapterEntity
import com.example.data.db.NovelEntity
import com.example.domain.CrossChapterReport
import com.example.domain.KnowledgeEngine
import com.example.domain.KnowledgeResult
import com.example.domain.LiteraryEngine
import com.example.domain.LiteraryReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class IntelligenceViewModel(private val container: AppContainer) : ViewModel() {
    val novels: StateFlow<List<NovelEntity>> = container.novelRepository.observeAllNovels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedNovelId = MutableStateFlow(0L)
    val selectedNovelId: StateFlow<Long> = _selectedNovelId.asStateFlow()

    val query = MutableStateFlow("")
    val filterType = MutableStateFlow("All")
    private val _selectedChapterId = MutableStateFlow(0L)
    val selectedChapterId: StateFlow<Long> = _selectedChapterId.asStateFlow()

    val chapters: StateFlow<List<ChapterEntity>> = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.novelRepository.observeChapters(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val characters = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeCharacters(it) }
    private val worldEntries = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeWorldEntries(it) }
    private val powerSystems = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observePowerSystems(it) }
    private val outlines = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeOutlines(it) }
    private val timeline = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeTimelineEvents(it) }
    private val relations = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.storyVaultRepository.observeRelationships(it) }

    private val vaultBundle = combine(characters, worldEntries, powerSystems, outlines, timeline) { c, w, p, o, t ->
        VaultBundle(c, w, p, o, t)
    }

    val knowledgeResults: StateFlow<List<KnowledgeResult>> = combine(
        query, filterType, chapters, vaultBundle, relations
    ) { q, f, chaps, vb, rels ->
        if (_selectedNovelId.value == 0L) emptyList()
        else KnowledgeEngine.search(
            query = q,
            filterType = f,
            chapters = chaps,
            characters = vb.characters,
            worldEntries = vb.worldEntries,
            powerSystems = vb.powerSystems,
            outlines = vb.outlines,
            timelineEvents = vb.timelineEvents,
            relationships = rels
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val literaryReport: StateFlow<LiteraryReport?> = combine(chapters, _selectedChapterId) { chaps, selId ->
        val chapter = chaps.firstOrNull { it.id == selId } ?: chaps.firstOrNull()
        chapter?.let { LiteraryEngine.analyzeChapter(it.title, it.content) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val crossChapterReport: StateFlow<CrossChapterReport> = combine(chapters, vaultBundle) { chaps, vb ->
        LiteraryEngine.analyzeAcrossChapters(
            chapters = chaps,
            characters = vb.characters,
            outlines = vb.outlines,
            timelineEvents = vb.timelineEvents
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CrossChapterReport(0, 0, 0, "—", "—", emptyList()))

    init {
        viewModelScope.launch {
            val prefs = container.preferences.settings.first()
            val all = container.novelRepository.observeAllNovels().first()
            _selectedNovelId.value = all.firstOrNull { it.id == prefs.activeNovelId }?.id ?: all.firstOrNull()?.id ?: 0L
        }
    }

    fun selectNovel(novelId: Long) {
        _selectedNovelId.value = novelId
        _selectedChapterId.value = 0L
    }

    fun selectChapter(chapterId: Long) {
        _selectedChapterId.value = chapterId
    }

    private data class VaultBundle(
        val characters: List<com.example.data.db.CharacterEntity>,
        val worldEntries: List<com.example.data.db.WorldEntryEntity>,
        val powerSystems: List<com.example.data.db.PowerSystemEntity>,
        val outlines: List<com.example.data.db.OutlineItemEntity>,
        val timelineEvents: List<com.example.data.db.TimelineEventEntity>
    )
}
