package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.ChapterEntity
import com.example.data.db.DeletedItemEntity
import com.example.data.db.NovelEntity
import com.example.data.db.NovelStatus
import com.example.data.db.NovelWithStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val container: AppContainer,
    private val context: Context
) : ViewModel() {
    val searchQuery = MutableStateFlow("")
    val selectedGenreFilter = MutableStateFlow("All")
    val showArchived = MutableStateFlow(false)
    val selectedNovelId = MutableStateFlow(0L)

    val allNovels: StateFlow<List<NovelWithStats>> = container.novelRepository.allNovelsWithStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredNovels: StateFlow<List<NovelWithStats>> = combine(
        allNovels,
        searchQuery,
        selectedGenreFilter,
        showArchived
    ) { list, query, genre, archived ->
        list.filter { item ->
            val n = item.novel
            val matchesArchive = if (archived) n.status == NovelStatus.ARCHIVED else n.status != NovelStatus.ARCHIVED
            val matchesGenre = genre == "All" || n.genre.equals(genre, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                n.title.contains(query, ignoreCase = true) ||
                n.synopsis.contains(query, ignoreCase = true) ||
                n.tags.contains(query, ignoreCase = true)
            matchesArchive && matchesGenre && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedNovelChapters: StateFlow<List<ChapterEntity>> = selectedNovelId
        .flatMapLatest { id ->
            if (id == 0L) flowOf(emptyList()) else container.novelRepository.observeChapters(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedItems: StateFlow<List<DeletedItemEntity>> = container.novelRepository.observeDeletedItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    fun clearMessage() { _statusMessage.value = null }

    fun selectNovel(novelId: Long) {
        selectedNovelId.value = novelId
        viewModelScope.launch { container.preferences.setActiveNovel(novelId) }
    }

    fun createNovel(
        title: String,
        subtitle: String,
        genre: String,
        synopsis: String,
        targetWords: Int,
        tags: String,
        coverUri: Uri?
    ) {
        viewModelScope.launch {
            val savedPath = coverUri?.let { copyCoverLocally(it) }.orEmpty()
            val id = container.novelRepository.createNovel(
                title = title,
                subtitle = subtitle,
                genre = genre,
                synopsis = synopsis,
                targetWordCount = targetWords,
                coverUri = savedPath,
                tags = tags
            )
            // Create an initial Chapter 1 so the author can write immediately
            container.novelRepository.createChapter(novelId = id, title = "Chapter 1")
            container.preferences.setActiveNovel(id)
            selectedNovelId.value = id
            _statusMessage.value = "Created \"$title\""
        }
    }

    fun updateNovel(novel: NovelEntity, newCoverUri: Uri? = null) {
        viewModelScope.launch {
            val coverPath = if (newCoverUri != null) copyCoverLocally(newCoverUri) else novel.coverUri
            container.novelRepository.updateNovel(novel.copy(coverUri = coverPath))
            _statusMessage.value = "Updated \"${novel.title}\""
        }
    }

    fun setArchived(novelId: Long, archived: Boolean) {
        viewModelScope.launch {
            container.novelRepository.setNovelArchived(novelId, archived)
            _statusMessage.value = if (archived) "Novel archived" else "Novel restored"
        }
    }

    fun deleteNovel(novelId: Long) {
        viewModelScope.launch {
            container.novelRepository.deleteNovel(novelId)
            if (selectedNovelId.value == novelId) selectedNovelId.value = 0L
            _statusMessage.value = "Novel deleted"
        }
    }

    fun createChapter(novelId: Long, title: String, summary: String = "") {
        viewModelScope.launch {
            container.novelRepository.createChapter(novelId, title, summary = summary)
            _statusMessage.value = "Added chapter \"$title\""
        }
    }

    fun updateChapterMeta(chapterId: Long, title: String, summary: String, status: String) {
        viewModelScope.launch {
            container.novelRepository.updateChapterMeta(chapterId, title, summary, status)
        }
    }

    fun moveChapter(novelId: Long, chapters: List<ChapterEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in chapters.indices || toIndex !in chapters.indices || fromIndex == toIndex) return
        val mutable = chapters.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        viewModelScope.launch {
            container.novelRepository.reorderChapters(novelId, mutable.map { it.id })
        }
    }

    fun deleteChapterWithRecovery(chapterId: Long) {
        viewModelScope.launch {
            container.novelRepository.deleteChapterWithRecovery(chapterId)
            _statusMessage.value = "Chapter moved to Recovery Bin"
        }
    }

    fun restoreDeletedChapter(item: DeletedItemEntity) {
        viewModelScope.launch {
            val restoredId = container.novelRepository.restoreDeletedChapter(item)
            _statusMessage.value = if (restoredId != null) {
                "Restored \"${item.title}\""
            } else {
                "Parent novel no longer exists"
            }
        }
    }

    fun discardRecoveryItem(id: Long) {
        viewModelScope.launch {
            container.novelRepository.permanentlyDiscardRecoveryItem(id)
        }
    }

    fun openChapterInEditor(novelId: Long, chapterId: Long) {
        viewModelScope.launch {
            container.preferences.setActiveWorkspace(novelId, chapterId)
        }
    }

    private suspend fun copyCoverLocally(uri: Uri): String = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "covers").apply { mkdirs() }
            val file = File(dir, "cover_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            if (file.exists() && file.length() > 0L) file.absolutePath else ""
        }.getOrDefault("")
    }
}
