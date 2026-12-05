package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteToolDao {
    @Query("SELECT * FROM favorite_tools ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteToolEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_tools WHERE toolId = :toolId)")
    suspend fun isFavorite(toolId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FavoriteToolEntity)

    @Query("DELETE FROM favorite_tools WHERE toolId = :toolId")
    suspend fun deleteById(toolId: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_entries ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<HistoryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntryEntity)

    @Query("DELETE FROM history_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history_entries")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity): Long

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePin(id: Long, pinned: Boolean, updatedAt: Long)
}

@Dao
interface ChatThreadDao {
    @Query("SELECT * FROM chat_threads ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ChatThreadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(thread: ChatThreadEntity): Long

    @Query("UPDATE chat_threads SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTitleAndTime(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE chat_threads SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: Long, updatedAt: Long)

    @Query("DELETE FROM chat_threads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM chat_threads")
    suspend fun clearAll()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY id ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE threadId = :threadId ORDER BY id ASC")
    fun observeByThread(threadId: Long): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM chat_messages WHERE threadId = :threadId")
    suspend fun deleteByThread(threadId: Long)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface QuestionBankDao {
    @Query("SELECT * FROM question_bank ORDER BY isMastered ASC, createdAt DESC")
    fun observeAll(): Flow<List<QuestionBankEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: QuestionBankEntity): Long

    @Query("UPDATE question_bank SET isMastered = :mastered WHERE id = :id")
    suspend fun updateMastered(id: Long, mastered: Boolean)

    @Query("UPDATE question_bank SET answerMarkdown = :answer WHERE id = :id")
    suspend fun updateAnswer(id: Long, answer: String)

    @Query("DELETE FROM question_bank WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM question_bank WHERE department = :department")
    suspend fun deleteByDepartment(department: String)
}
