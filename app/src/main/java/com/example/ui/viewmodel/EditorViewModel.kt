package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.ChapterEntity
import com.example.data.db.ChapterSnapshotEntity
import com.example.data.db.NovelEntity
import com.example.data.prefs.StudioSettings
import com.example.domain.TextMetrics
import com.example.domain.TextStats
import com.example.tts.TtsState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
class EditorViewModel(private val container: AppContainer) : ViewModel() {
    val novels: StateFlow<List<NovelEntity>> = container.novelRepository.observeAllNovels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<StudioSettings> = container.preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    private val _activeNovelId = MutableStateFlow(0L)
    val activeNovelId: StateFlow<Long> = _activeNovelId.asStateFlow()

    private val _activeChapterId = MutableStateFlow(0L)
    val activeChapterId: StateFlow<Long> = _activeChapterId.asStateFlow()

    val chapters: StateFlow<List<ChapterEntity>> = _activeNovelId
        .flatMapLatest { id ->
            if (id == 0L) flowOf(emptyList()) else container.novelRepository.observeChapters(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val snapshots: StateFlow<List<ChapterSnapshotEntity>> = _activeChapterId
        .flatMapLatest { id ->
            if (id == 0L) flowOf(emptyList()) else container.novelRepository.observeSnapshots(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ttsState: StateFlow<TtsState> = container.ttsManager.state

    private val _chapterTitle = MutableStateFlow("")
    val chapterTitle: StateFlow<String> = _chapterTitle.asStateFlow()

    private val _draftText = MutableStateFlow("")
    val draftText: StateFlow<String> = _draftText.asStateFlow()

    private val _metrics = MutableStateFlow(TextMetrics.analyze(""))
    val metrics: StateFlow<TextStats> = _metrics.asStateFlow()

    private val _saveStatus = MutableStateFlow("Saved")
    val saveStatus: StateFlow<String> = _saveStatus.asStateFlow()

    private val _focusMode = MutableStateFlow(false)
    val focusMode: StateFlow<Boolean> = _focusMode.asStateFlow()

    private val _readingMode = MutableStateFlow(false)
    val readingMode: StateFlow<Boolean> = _readingMode.asStateFlow()

    private val _undoCount = MutableStateFlow(0)
    val undoCount: StateFlow<Int> = _undoCount.asStateFlow()

    private val _redoCount = MutableStateFlow(0)
    val redoCount: StateFlow<Int> = _redoCount.asStateFlow()

    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()

    private var autosaveJob: Job? = null
    private var lastSavedWords = 0
    private var sessionStartTime = System.currentTimeMillis()
    private var sessionWordsDelta = 0
    private var lastSnapshotTime = 0L

    init {
        viewModelScope.launch {
            val prefs = container.preferences.settings.first()
            val allNovels = container.novelRepository.observeAllNovels().first()
            val targetNovelId = when {
                prefs.activeNovelId != 0L && allNovels.any { it.id == prefs.activeNovelId } -> prefs.activeNovelId
                else -> allNovels.firstOrNull()?.id ?: 0L
            }
            if (targetNovelId != 0L) {
                loadNovel(targetNovelId, prefs.activeChapterId)
            }
        }
    }

    fun syncWithPreferences() {
        viewModelScope.launch {
            val prefs = container.preferences.settings.first()
            if (prefs.activeNovelId != 0L && (prefs.activeNovelId != _activeNovelId.value || (prefs.activeChapterId != 0L && prefs.activeChapterId != _activeChapterId.value))) {
                flushPendingSave()
                loadNovel(prefs.activeNovelId, prefs.activeChapterId)
            } else if (_activeNovelId.value == 0L) {
                val firstNovel = container.novelRepository.observeAllNovels().first().firstOrNull()
                if (firstNovel != null) loadNovel(firstNovel.id, 0L)
            }
        }
    }

    fun loadNovel(novelId: Long, preferredChapterId: Long = 0L) {
        viewModelScope.launch {
            flushPendingSave()
            _activeNovelId.value = novelId
            val chapterList = container.novelRepository.getChaptersOnce(novelId)
            val chosen = chapterList.firstOrNull { it.id == preferredChapterId } ?: chapterList.firstOrNull()
            if (chosen != null) {
                loadChapterInternal(chosen)
                container.preferences.setActiveWorkspace(novelId, chosen.id)
            } else {
                _activeChapterId.value = 0L
                _chapterTitle.value = ""
                _draftText.value = ""
                _metrics.value = TextMetrics.analyze("")
                container.preferences.setActiveNovel(novelId)
            }
        }
    }

    fun selectChapter(chapterId: Long) {
        viewModelScope.launch {
            flushPendingSave()
            val chapter = container.novelRepository.getChapterOnce(chapterId) ?: return@launch
            loadChapterInternal(chapter)
            container.preferences.setActiveWorkspace(chapter.novelId, chapter.id)
        }
    }

    fun createAndOpenChapter(title: String) {
        val novelId = _activeNovelId.value
        if (novelId == 0L) return
        viewModelScope.launch {
            flushPendingSave()
            val newId = container.novelRepository.createChapter(novelId, title)
            container.novelRepository.getChapterOnce(newId)?.let {
                loadChapterInternal(it)
                container.preferences.setActiveWorkspace(novelId, newId)
            }
        }
    }

    private fun loadChapterInternal(chapter: ChapterEntity) {
        _activeChapterId.value = chapter.id
        _chapterTitle.value = chapter.title
        _draftText.value = chapter.content
        _metrics.value = TextMetrics.analyze(chapter.content)
        lastSavedWords = _metrics.value.words
        sessionStartTime = System.currentTimeMillis()
        sessionWordsDelta = 0
        undoStack.clear()
        redoStack.clear()
        _undoCount.value = 0
        _redoCount.value = 0
        _saveStatus.value = "Saved"
    }

    fun onTextChanged(newText: String) {
        val previous = _draftText.value
        if (newText == previous) return

        // Push to bounded undo stack (max 40 entries) for low-RAM phones
        if (undoStack.isEmpty() || kotlin.math.abs(newText.length - previous.length) > 1 || newText.endsWith(" ") || newText.endsWith("\n")) {
            undoStack.addLast(previous)
            if (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
            _undoCount.value = undoStack.size
            _redoCount.value = 0
        }

        _draftText.value = newText
        _metrics.value = TextMetrics.analyze(newText)
        _saveStatus.value = "Unsaved…"

        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(850L)
            persistCurrentDraft(createSnapshot = false, reason = "AUTOSAVE")
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _draftText.value
        redoStack.addLast(current)
        val prev = undoStack.removeLast()
        _draftText.value = prev
        _metrics.value = TextMetrics.analyze(prev)
        _undoCount.value = undoStack.size
        _redoCount.value = redoStack.size
        scheduleAutosave()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _draftText.value
        undoStack.addLast(current)
        val next = redoStack.removeLast()
        _draftText.value = next
        _metrics.value = TextMetrics.analyze(next)
        _undoCount.value = undoStack.size
        _redoCount.value = redoStack.size
        scheduleAutosave()
    }

    private fun scheduleAutosave() {
        _saveStatus.value = "Unsaved…"
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(700L)
            persistCurrentDraft(false, "AUTOSAVE")
        }
    }

    fun saveManually() {
        autosaveJob?.cancel()
        viewModelScope.launch {
            persistCurrentDraft(createSnapshot = true, reason = "MANUAL")
        }
    }

    fun flushPendingSave() {
        val chapterId = _activeChapterId.value
        if (chapterId == 0L) return
        val text = _draftText.value
        autosaveJob?.cancel()
        viewModelScope.launch {
            val savedWords = container.novelRepository.saveChapterContent(chapterId, text, createSnapshot = false, snapshotReason = "EMERGENCY")
            recordSessionDelta(savedWords)
            _saveStatus.value = "Saved"
        }
    }

    private suspend fun persistCurrentDraft(createSnapshot: Boolean, reason: String) {
        val chapterId = _activeChapterId.value
        if (chapterId == 0L) return
        val now = System.currentTimeMillis()
        val autoSnap = createSnapshot || (now - lastSnapshotTime > 120_000L && _draftText.value.isNotBlank())
        val words = container.novelRepository.saveChapterContent(
            chapterId = chapterId,
            content = _draftText.value,
            createSnapshot = autoSnap,
            snapshotReason = reason
        )
        if (autoSnap) lastSnapshotTime = now
        recordSessionDelta(words)
        _saveStatus.value = if (createSnapshot) "Snapshot saved" else "Saved"
    }

    private suspend fun recordSessionDelta(currentWords: Int) {
        val delta = currentWords - lastSavedWords
        if (delta > 0) {
            sessionWordsDelta += delta
            val elapsedSec = ((System.currentTimeMillis() - sessionStartTime) / 1000L).coerceAtLeast(1L)
            container.authorRepository.logWritingSession(
                novelId = _activeNovelId.value,
                chapterId = _activeChapterId.value,
                wordsAdded = delta,
                durationSeconds = elapsedSec
            )
            sessionStartTime = System.currentTimeMillis()
        }
        lastSavedWords = currentWords
    }

    fun replaceText(find: String, replacement: String, replaceAll: Boolean): Int {
        if (find.isEmpty()) return 0
        val current = _draftText.value
        val count = if (replaceAll) {
            val regex = Regex(Regex.escape(find), RegexOption.IGNORE_CASE)
            val matches = regex.findAll(current).count()
            if (matches > 0) {
                undoStack.addLast(current)
                _undoCount.value = undoStack.size
                onTextChanged(current.replace(regex, Regex.escapeReplacement(replacement)))
            }
            matches
        } else {
            val idx = current.indexOf(find, ignoreCase = true)
            if (idx >= 0) {
                undoStack.addLast(current)
                _undoCount.value = undoStack.size
                val updated = current.substring(0, idx) + replacement + current.substring(idx + find.length)
                onTextChanged(updated)
                1
            } else 0
        }
        return count
    }

    fun restoreSnapshot(snapshot: ChapterSnapshotEntity) {
        viewModelScope.launch {
            container.novelRepository.restoreSnapshot(snapshot)
            _draftText.value = snapshot.content
            _metrics.value = TextMetrics.analyze(snapshot.content)
            _saveStatus.value = "Restored snapshot"
        }
    }

    fun renameCurrentChapter(newTitle: String) {
        val chapterId = _activeChapterId.value
        if (chapterId == 0L || newTitle.isBlank()) return
        viewModelScope.launch {
            val existing = container.novelRepository.getChapterOnce(chapterId) ?: return@launch
            container.novelRepository.updateChapterMeta(chapterId, newTitle, existing.summary, existing.status, existing.notes)
            _chapterTitle.value = newTitle.trim()
        }
    }

    fun updateChapterStatus(status: String) {
        val chapterId = _activeChapterId.value
        if (chapterId == 0L) return
        viewModelScope.launch {
            val existing = container.novelRepository.getChapterOnce(chapterId) ?: return@launch
            container.novelRepository.updateChapterMeta(chapterId, existing.title, existing.summary, status, existing.notes)
        }
    }

    fun insertFormatting(prefix: String, suffix: String = prefix) {
        onTextChanged(_draftText.value + prefix + suffix)
    }

    fun toggleFocusMode() { _focusMode.value = !_focusMode.value }
    fun toggleReadingMode() { _readingMode.value = !_readingMode.value }

    fun setFontSize(sp: Float) { viewModelScope.launch { container.preferences.setEditorFontSize(sp) } }
    fun setLineSpacing(s: Float) { viewModelScope.launch { container.preferences.setEditorLineSpacing(s) } }
    fun setEditorTheme(preset: String) { viewModelScope.launch { container.preferences.setEditorThemePreset(preset) } }
    fun setUseSerif(useSerif: Boolean) { viewModelScope.launch { container.preferences.setUseReadingSerif(useSerif) } }

    fun readAloud() {
        container.ttsManager.setSpeechRate(settings.value.ttsSpeechRate)
        container.ttsManager.speak(_draftText.value)
    }

    fun pauseTts() = container.ttsManager.pause()
    fun resumeTts() = container.ttsManager.resume()
    fun stopTts() = container.ttsManager.stop()
    fun setTtsRate(rate: Float) {
        container.ttsManager.setSpeechRate(rate)
        viewModelScope.launch { container.preferences.setTtsRate(rate) }
    }

    override fun onCleared() {
        super.onCleared()
        container.ttsManager.stop()
    }
}
