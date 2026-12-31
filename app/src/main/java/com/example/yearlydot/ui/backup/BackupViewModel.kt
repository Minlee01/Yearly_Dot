package com.example.yearlydot.ui.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yearlydot.YearDotsApp
import com.example.yearlydot.data.backup.BackupRepository
import com.example.yearlydot.data.backup.RestoreResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class BackupViewModel(
    private val backupRepository: BackupRepository,
    // 백업 쓰기가 화면을 닫아도 끝나도록 앱 범위에서 실행한다
    private val appScope: CoroutineScope
) : ViewModel() {

    val lastBackupAt: StateFlow<Long?> = backupRepository.lastBackupAt
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun shouldRemind(): Boolean = backupRepository.shouldRemindBackup()

    fun markReminderShown() {
        viewModelScope.launch { backupRepository.markReminderShown() }
    }

    fun backup(resolver: ContentResolver, uri: Uri, onResult: (Boolean) -> Unit) {
        appScope.launch {
            val ok = runCatching {
                resolver.openOutputStream(uri, "wt")?.use { backupRepository.writeBackup(it) } ?: error("no stream")
            }.isSuccess
            withContext(Dispatchers.Main) { onResult(ok) }
        }
    }

    fun restore(resolver: ContentResolver, uri: Uri, onResult: (RestoreResult?) -> Unit) {
        appScope.launch {
            val result = runCatching {
                resolver.openInputStream(uri)?.use { backupRepository.restore(it) }
            }.getOrNull()
            withContext(Dispatchers.Main) { onResult(result) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                BackupViewModel(container.backupRepository, container.applicationScope)
            }
        }
    }
}
