package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.ai.AiProviderStatus
import com.example.ai.AiRequest
import com.example.ai.AiRole
import com.example.ai.AiRunState
import com.example.data.db.ChapterEntity
import com.example.data.db.NovelEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AiStudioVM"

@OptIn(ExperimentalCoroutinesApi::class)
class AiViewModel(private val container: AppContainer) : ViewModel() {
    val cloudAiEnabled: StateFlow<Boolean> = container.aiRepository.cloudAiEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val providerStatus: StateFlow<AiProviderStatus> = container.aiRepository.providerStatus
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiProviderStatus.DISABLED_OFFLINE)

    val novels: StateFlow<List<NovelEntity>> = container.novelRepository.observeAllNovels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedNovelId = MutableStateFlow(0L)
    val selectedNovelId: StateFlow<Long> = _selectedNovelId.asStateFlow()

    val chaptersForNovel: StateFlow<List<ChapterEntity>> = _selectedNovelId
        .flatMapLatest { if (it == 0L) flowOf(emptyList()) else container.novelRepository.observeChapters(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedRole = MutableStateFlow(AiRole.LITERARY_CRITIC)
    val promptText = MutableStateFlow("")
    val excerptText = MutableStateFlow("")

    private val _runState = MutableStateFlow<AiRunState>(AiRunState.Idle)
    val runState: StateFlow<AiRunState> = _runState.asStateFlow()

    private val _pendingConsentPreview = MutableStateFlow<String?>(null)
    val pendingConsentPreview: StateFlow<String?> = _pendingConsentPreview.asStateFlow()

    private var pendingRequest: AiRequest? = null
    private var activeJob: Job? = null

    val modelLabel: String get() = container.aiRepository.modelLabel

    fun setCloudAiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.aiRepository.setCloudAiEnabled(enabled)
            if (!enabled) {
                activeJob?.cancel()
                _runState.value = AiRunState.Idle
            }
        }
    }

    fun selectNovel(novelId: Long) { _selectedNovelId.value = novelId }

    fun attachChapterExcerpt(chapter: ChapterEntity) {
        val capped = chapter.content.take(12_000)
        excerptText.value = capped
    }

    fun prepareConsentRequest() {
        val role = selectedRole.value
        val prompt = promptText.value.trim()
        if (prompt.isBlank()) {
            _runState.value = AiRunState.Error("Enter a question or editorial instruction first.")
            return
        }
        val novelTitle = novels.value.firstOrNull { it.id == _selectedNovelId.value }?.title.orEmpty()
        val req = AiRequest(
            role = role,
            prompt = prompt,
            selectedExcerpt = excerptText.value.trim(),
            includeNovelTitle = novelTitle,
            explicitPerRequestConsent = false
        )
        pendingRequest = req
        _pendingConsentPreview.value = container.aiRepository.buildTransmissionPreview(req)
    }

    fun cancelConsentDialog() {
        pendingRequest = null
        _pendingConsentPreview.value = null
    }

    fun confirmConsentAndRun() {
        val req = pendingRequest?.copy(explicitPerRequestConsent = true) ?: return
        pendingRequest = null
        _pendingConsentPreview.value = null

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _runState.value = AiRunState.Thinking
            try {
                val acc = StringBuilder()
                container.aiRepository.streamWithConsent(req).collect { delta ->
                    acc.append(delta)
                    _runState.value = AiRunState.Streaming(req.role, acc.toString())
                }
                val result = acc.toString()
                if (result.isNotBlank()) {
                    _runState.value = AiRunState.Success(req.role, result, container.aiRepository.modelLabel)
                } else {
                    _runState.value = AiRunState.Error("The AI provider returned an empty response.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Consented AI request failed", e)
                _runState.value = AiRunState.Error(
                    e.localizedMessage ?: "AI request failed. Check network or App Check configuration."
                )
            }
        }
    }

    fun stopGeneration() {
        activeJob?.cancel()
        if (_runState.value is AiRunState.Thinking || _runState.value is AiRunState.Streaming) {
            _runState.value = AiRunState.Idle
        }
    }
}
