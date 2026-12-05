package com.example.domain.repository

import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatMessage
import com.example.domain.model.HistoryItem
import com.example.domain.model.NoteItem
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface ToolStateRepository {
    val favoriteToolIds: Flow<Set<String>>
    val historyItems: Flow<List<HistoryItem>>
    suspend fun toggleFavorite(toolId: String)
    suspend fun removeFavorite(toolId: String)
    suspend fun recordHistory(toolId: String, toolName: String, summary: String)
    suspend fun deleteHistoryItem(id: Long)
    suspend fun clearHistory()
}

interface NotesRepository {
    val notes: Flow<List<NoteItem>>
    suspend fun upsertNote(note: NoteItem): Long
    suspend fun deleteNote(id: Long)
    suspend fun togglePin(id: Long, pinned: Boolean)
}

interface ChatRepository {
    val threads: Flow<List<com.example.domain.model.ChatThread>>
    fun messagesForThread(threadId: Long): Flow<List<ChatMessage>>
    suspend fun createThread(title: String = "New chat"): Long
    suspend fun updateThread(threadId: Long, title: String? = null)
    suspend fun deleteThread(threadId: Long)
    suspend fun insertMessage(
        threadId: Long,
        isUser: Boolean,
        content: String,
        attachments: List<com.example.domain.model.ChatAttachment> = emptyList(),
        generatedImagePath: String? = null
    ): Long
    suspend fun deleteMessage(id: Long)
    suspend fun clearThread(threadId: Long)
    suspend fun clearAllChats()
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLanguage(language: String)
    suspend fun setAiProvider(provider: AiProvider)
    suspend fun setGeminiModel(model: String)
    suspend fun setCustomBaseUrl(url: String)
    suspend fun setCustomModel(model: String)
    suspend fun setCustomApiKey(key: String)
    suspend fun setRequestTimeoutSeconds(seconds: Int)
    suspend fun setDefaultImageQuality(quality: Int)
    suspend fun incrementDailyUsage()
    suspend fun resetDailyUsage()
    suspend fun setStudentModeEnabled(enabled: Boolean)
    suspend fun setStudentDepartment(departmentCode: String)
    suspend fun setStudentSemester(semester: String)
}

interface QuestionBankRepository {
    val items: Flow<List<com.example.domain.model.QuestionBankItem>>
    suspend fun upsert(item: com.example.domain.model.QuestionBankItem): Long
    suspend fun toggleMastered(id: Long, mastered: Boolean)
    suspend fun updateAnswer(id: Long, answerMarkdown: String)
    suspend fun delete(id: Long)
    suspend fun clearDepartment(department: String)
}
