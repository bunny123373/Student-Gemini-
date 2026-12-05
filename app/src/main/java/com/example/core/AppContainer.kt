package com.example.core

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.ChatRepositoryImpl
import com.example.data.repository.NotesRepositoryImpl
import com.example.data.repository.QuestionBankRepositoryImpl
import com.example.data.repository.SettingsRepositoryImpl
import com.example.data.repository.ToolStateRepositoryImpl
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.NotesRepository
import com.example.domain.repository.QuestionBankRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.ToolStateRepository
import com.example.services.AiServiceManager
import com.example.services.MediaProcessingService

class AppContainer(context: Context) {
    val applicationContext: Context = context.applicationContext
    private val appContext = applicationContext

    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    private val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val toolStateRepository: ToolStateRepository by lazy {
        ToolStateRepositoryImpl(
            favoriteDao = database.favoriteToolDao(),
            historyDao = database.historyDao()
        )
    }

    val notesRepository: NotesRepository by lazy {
        NotesRepositoryImpl(database.noteDao())
    }

    val chatRepository: ChatRepository by lazy {
        ChatRepositoryImpl(
            chatThreadDao = database.chatThreadDao(),
            chatDao = database.chatMessageDao()
        )
    }

    val questionBankRepository: QuestionBankRepository by lazy {
        QuestionBankRepositoryImpl(database.questionBankDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(settingsDataStore)
    }

    val aiServiceManager: AiServiceManager by lazy {
        AiServiceManager(settingsRepository)
    }

    val mediaProcessingService: MediaProcessingService by lazy {
        MediaProcessingService(appContext)
    }
}
