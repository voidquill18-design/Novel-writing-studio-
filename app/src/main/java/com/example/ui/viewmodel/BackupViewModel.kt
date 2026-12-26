package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.BackupHistoryEntity
import com.example.data.db.NovelEntity
import com.example.data.repository.BackupPreview
import com.example.data.repository.RestoreConflictStrategy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BackupViewModel(private val container: AppContainer) : ViewModel() {
    val novels: StateFlow<List<NovelEntity>> = container.novelRepository.observeAllNovels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<BackupHistoryEntity>> = container.authorRepository.backupHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _pendingBytes = MutableStateFlow<ByteArray?>(null)
    private val _pendingFileName = MutableStateFlow("backup.zip")
    private val _restorePreview = MutableStateFlow<BackupPreview?>(null)
    val restorePreview: StateFlow<BackupPreview?> = _restorePreview.asStateFlow()

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun dismissPreview() {
        _restorePreview.value = null
        _pendingBytes.value = null
    }

    fun exportBackup(uri: Uri, fileName: String, selectedNovelIds: Set<Long>? = null) {
        viewModelScope.launch {
            _busy.value = true
            _errorMessage.value = null
            runCatching {
                container.backupRepository.exportToUri(uri, fileName, selectedNovelIds)
            }.onSuccess { res ->
                _statusMessage.value = "Exported ${res.itemCount} items (${res.sizeBytes / 1024} KB). SHA-256: ${res.sha256.take(12)}…"
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Backup export failed."
            }
            _busy.value = false
        }
    }

    fun inspectBackupFromUri(uri: Uri, fileName: String) {
        viewModelScope.launch {
            _busy.value = true
            _errorMessage.value = null
            runCatching {
                val bytes = container.backupRepository.readBytesFromUri(uri)
                val preview = container.backupRepository.inspectBackup(bytes)
                bytes to preview
            }.onSuccess { (bytes, preview) ->
                _pendingBytes.value = bytes
                _pendingFileName.value = fileName
                _restorePreview.value = preview
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Could not read backup archive."
            }
            _busy.value = false
        }
    }

    fun confirmRestore(strategy: RestoreConflictStrategy) {
        val bytes = _pendingBytes.value ?: return
        val fileName = _pendingFileName.value
        viewModelScope.launch {
            _busy.value = true
            _errorMessage.value = null
            runCatching {
                container.backupRepository.restoreBackup(bytes, fileName, strategy)
            }.onSuccess { count ->
                _restorePreview.value = null
                _pendingBytes.value = null
                _statusMessage.value = "Restored $count item(s) using ${strategy.label}."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Restore failed."
            }
            _busy.value = false
        }
    }
}
