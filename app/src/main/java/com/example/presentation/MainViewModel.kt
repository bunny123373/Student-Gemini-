package com.example.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppContainer
import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.HistoryItem
import com.example.domain.model.NoteItem
import com.example.domain.model.ThemeMode
import com.example.domain.model.ToolCatalog
import com.example.domain.repository.NotesRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.ToolStateRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val toolStateRepository: ToolStateRepository,
    private val settingsRepository: SettingsRepository,
    private val notesRepository: NotesRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val favoriteToolIds: StateFlow<Set<String>> = toolStateRepository.favoriteToolIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val historyItems: StateFlow<List<HistoryItem>> = toolStateRepository.historyItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteItem>> = notesRepository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleFavorite(toolId: String) {
        viewModelScope.launch {
            toolStateRepository.toggleFavorite(toolId)
        }
    }

    fun removeFavorite(toolId: String) {
        viewModelScope.launch {
            toolStateRepository.removeFavorite(toolId)
        }
    }

    fun recordToolActivity(toolId: String, summary: String) {
        val toolName = ToolCatalog.findById(toolId)?.name ?: toolId
        viewModelScope.launch {
            toolStateRepository.recordHistory(toolId, toolName, summary)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            toolStateRepository.deleteHistoryItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            toolStateRepository.clearHistory()
        }
    }

    // Settings mutations
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setLanguage(language: String) = viewModelScope.launch { settingsRepository.setLanguage(language) }
    fun setAiProvider(provider: AiProvider) = viewModelScope.launch { settingsRepository.setAiProvider(provider) }
    fun setGeminiModel(model: String) = viewModelScope.launch { settingsRepository.setGeminiModel(model) }
    fun setCustomBaseUrl(url: String) = viewModelScope.launch { settingsRepository.setCustomBaseUrl(url) }
    fun setCustomModel(model: String) = viewModelScope.launch { settingsRepository.setCustomModel(model) }
    fun setCustomApiKey(key: String) = viewModelScope.launch { settingsRepository.setCustomApiKey(key) }
    fun setRequestTimeoutSeconds(seconds: Int) = viewModelScope.launch { settingsRepository.setRequestTimeoutSeconds(seconds) }
    fun setDefaultImageQuality(quality: Int) = viewModelScope.launch { settingsRepository.setDefaultImageQuality(quality) }
    fun resetDailyUsage() = viewModelScope.launch { settingsRepository.resetDailyUsage() }
    fun setStudentModeEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setStudentModeEnabled(enabled) }
    fun setStudentDepartment(departmentCode: String) = viewModelScope.launch { settingsRepository.setStudentDepartment(departmentCode) }
    fun setStudentSemester(semester: String) = viewModelScope.launch { settingsRepository.setStudentSemester(semester) }

    // Notes mutations
    fun saveNote(note: NoteItem) = viewModelScope.launch { notesRepository.upsertNote(note) }
    fun deleteNote(id: Long) = viewModelScope.launch { notesRepository.deleteNote(id) }
    fun togglePinNote(id: Long, pinned: Boolean) = viewModelScope.launch { notesRepository.togglePin(id, pinned) }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainViewModel(
                    toolStateRepository = container.toolStateRepository,
                    settingsRepository = container.settingsRepository,
                    notesRepository = container.notesRepository
                )
            }
        }
    }
}
