package com.example.data.repository

import com.example.data.local.ChatMessageDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadDao
import com.example.data.local.ChatThreadEntity
import com.example.data.local.FavoriteToolDao
import com.example.data.local.FavoriteToolEntity
import com.example.data.local.HistoryDao
import com.example.data.local.HistoryEntryEntity
import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.data.local.QuestionBankDao
import com.example.data.local.QuestionBankEntity
import com.example.data.local.SettingsDataStore
import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatThread
import com.example.domain.model.HistoryItem
import com.example.domain.model.NoteItem
import com.example.domain.model.QuestionBankItem
import com.example.domain.model.ThemeMode
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.NotesRepository
import com.example.domain.repository.QuestionBankRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.ToolStateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ToolStateRepositoryImpl(
    private val favoriteDao: FavoriteToolDao,
    private val historyDao: HistoryDao
) : ToolStateRepository {

    override val favoriteToolIds: Flow<Set<String>> = favoriteDao.observeAll().map { list ->
        list.map { it.toolId }.toSet()
    }

    override val historyItems: Flow<List<HistoryItem>> = historyDao.observeRecent().map { list ->
        list.map { entity ->
            HistoryItem(
                id = entity.id,
                toolId = entity.toolId,
                toolName = entity.toolName,
                summary = entity.summary,
                timestamp = entity.timestamp
            )
        }
    }

    override suspend fun toggleFavorite(toolId: String) {
        if (favoriteDao.isFavorite(toolId)) {
            favoriteDao.deleteById(toolId)
        } else {
            favoriteDao.insert(FavoriteToolEntity(toolId = toolId))
        }
    }

    override suspend fun removeFavorite(toolId: String) {
        favoriteDao.deleteById(toolId)
    }

    override suspend fun recordHistory(toolId: String, toolName: String, summary: String) {
        historyDao.insert(
            HistoryEntryEntity(
                toolId = toolId,
                toolName = toolName,
                summary = summary,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    override suspend fun clearHistory() {
        historyDao.clearAll()
    }
}

class NotesRepositoryImpl(
    private val noteDao: NoteDao
) : NotesRepository {

    override val notes: Flow<List<NoteItem>> = noteDao.observeAll().map { entities ->
        entities.map {
            NoteItem(
                id = it.id,
                title = it.title,
                content = it.content,
                isPinned = it.isPinned,
                updatedAt = it.updatedAt
            )
        }
    }

    override suspend fun upsertNote(note: NoteItem): Long {
        return noteDao.upsert(
            NoteEntity(
                id = note.id,
                title = note.title.trim(),
                content = note.content,
                isPinned = note.isPinned,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteNote(id: Long) {
        noteDao.deleteById(id)
    }

    override suspend fun togglePin(id: Long, pinned: Boolean) {
        noteDao.updatePin(id, pinned, System.currentTimeMillis())
    }
}

class ChatRepositoryImpl(
    private val chatThreadDao: ChatThreadDao,
    private val chatDao: ChatMessageDao
) : ChatRepository {

    override val threads: Flow<List<ChatThread>> = chatThreadDao.observeAll().map { entities ->
        entities.map {
            ChatThread(
                id = it.id,
                title = it.title,
                updatedAt = it.updatedAt
            )
        }
    }

    override fun messagesForThread(threadId: Long): Flow<List<ChatMessage>> =
        chatDao.observeByThread(threadId).map { entities ->
            entities.map {
                ChatMessage(
                    id = it.id,
                    threadId = it.threadId,
                    isUser = it.isUser,
                    content = it.content,
                    attachments = decodeAttachments(it.attachmentsJson),
                    generatedImagePath = it.generatedImagePath,
                    timestamp = it.timestamp
                )
            }
        }

    override suspend fun createThread(title: String): Long {
        return chatThreadDao.insert(
            ChatThreadEntity(
                title = title.ifBlank { "New chat" },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun updateThread(threadId: Long, title: String?) {
        val now = System.currentTimeMillis()
        if (title != null) {
            chatThreadDao.updateTitleAndTime(threadId, title, now)
        } else {
            chatThreadDao.touch(threadId, now)
        }
    }

    override suspend fun deleteThread(threadId: Long) {
        chatDao.deleteByThread(threadId)
        chatThreadDao.deleteById(threadId)
    }

    override suspend fun insertMessage(
        threadId: Long,
        isUser: Boolean,
        content: String,
        attachments: List<com.example.domain.model.ChatAttachment>,
        generatedImagePath: String?
    ): Long {
        val now = System.currentTimeMillis()
        chatThreadDao.touch(threadId, now)
        return chatDao.insert(
            ChatMessageEntity(
                threadId = threadId,
                isUser = isUser,
                content = content,
                attachmentsJson = encodeAttachments(attachments),
                generatedImagePath = generatedImagePath,
                timestamp = now
            )
        )
    }

    override suspend fun deleteMessage(id: Long) {
        chatDao.deleteById(id)
    }

    override suspend fun clearThread(threadId: Long) {
        chatDao.deleteByThread(threadId)
    }

    override suspend fun clearAllChats() {
        chatDao.clearAll()
        chatThreadDao.clearAll()
    }

    private fun encodeAttachments(attachments: List<com.example.domain.model.ChatAttachment>): String {
        if (attachments.isEmpty()) return ""
        val arr = org.json.JSONArray()
        attachments.forEach { att ->
            val obj = org.json.JSONObject().apply {
                put("id", att.id)
                put("localPath", att.localPath)
                put("displayName", att.displayName)
                put("mimeType", att.mimeType)
                put("sizeBytes", att.sizeBytes)
                put("isImage", att.isImage)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeAttachments(raw: String): List<com.example.domain.model.ChatAttachment> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        com.example.domain.model.ChatAttachment(
                            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                            localPath = obj.optString("localPath", ""),
                            displayName = obj.optString("displayName", "attachment"),
                            mimeType = obj.optString("mimeType", "application/octet-stream"),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            isImage = obj.optBoolean("isImage", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

class SettingsRepositoryImpl(
    private val dataStore: SettingsDataStore
) : SettingsRepository {
    override val settings: Flow<AppSettings> = dataStore.settingsFlow
    override suspend fun setThemeMode(mode: ThemeMode) = dataStore.setThemeMode(mode)
    override suspend fun setLanguage(language: String) = dataStore.setLanguage(language)
    override suspend fun setAiProvider(provider: AiProvider) = dataStore.setAiProvider(provider)
    override suspend fun setGeminiModel(model: String) = dataStore.setGeminiModel(model)
    override suspend fun setCustomBaseUrl(url: String) = dataStore.setCustomBaseUrl(url)
    override suspend fun setCustomModel(model: String) = dataStore.setCustomModel(model)
    override suspend fun setCustomApiKey(key: String) = dataStore.setCustomApiKey(key)
    override suspend fun setRequestTimeoutSeconds(seconds: Int) = dataStore.setRequestTimeoutSeconds(seconds)
    override suspend fun setDefaultImageQuality(quality: Int) = dataStore.setDefaultImageQuality(quality)
    override suspend fun incrementDailyUsage() = dataStore.incrementDailyUsage()
    override suspend fun resetDailyUsage() = dataStore.resetDailyUsage()
    override suspend fun setStudentModeEnabled(enabled: Boolean) = dataStore.setStudentModeEnabled(enabled)
    override suspend fun setStudentDepartment(departmentCode: String) = dataStore.setStudentDepartment(departmentCode)
    override suspend fun setStudentSemester(semester: String) = dataStore.setStudentSemester(semester)
}

class QuestionBankRepositoryImpl(
    private val dao: QuestionBankDao
) : QuestionBankRepository {

    override val items: Flow<List<QuestionBankItem>> = dao.observeAll().map { entities ->
        entities.map {
            QuestionBankItem(
                id = it.id,
                department = it.department,
                subject = it.subject,
                question = it.question,
                marksLabel = it.marksLabel,
                difficulty = it.difficulty,
                answerMarkdown = it.answerMarkdown,
                isMastered = it.isMastered,
                createdAt = it.createdAt
            )
        }
    }

    override suspend fun upsert(item: QuestionBankItem): Long {
        return dao.upsert(
            QuestionBankEntity(
                id = item.id,
                department = item.department,
                subject = item.subject.trim(),
                question = item.question.trim(),
                marksLabel = item.marksLabel,
                difficulty = item.difficulty,
                answerMarkdown = item.answerMarkdown,
                isMastered = item.isMastered,
                createdAt = item.createdAt
            )
        )
    }

    override suspend fun toggleMastered(id: Long, mastered: Boolean) {
        dao.updateMastered(id, mastered)
    }

    override suspend fun updateAnswer(id: Long, answerMarkdown: String) {
        dao.updateAnswer(id, answerMarkdown)
    }

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun clearDepartment(department: String) {
        dao.deleteByDepartment(department)
    }
}
