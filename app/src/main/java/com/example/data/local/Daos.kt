package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_items ORDER BY createdAt DESC")
    fun observeMemories(): Flow<List<MemoryItemEntity>>

    @Query("SELECT * FROM memory_items ORDER BY createdAt DESC")
    suspend fun getAllMemoriesOnce(): List<MemoryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(item: MemoryItemEntity): Long

    @Query("DELETE FROM memory_items WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("DELETE FROM memory_items")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM assistant_notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<AssistantNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: AssistantNoteEntity): Long

    @Query("DELETE FROM assistant_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminder_tasks ORDER BY isDone ASC, createdAt DESC")
    fun observeTasks(): Flow<List<ReminderTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: ReminderTaskEntity): Long

    @Update
    suspend fun updateTask(task: ReminderTaskEntity)

    @Query("DELETE FROM reminder_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)
}

@Dao
interface CodeSnippetDao {
    @Query("SELECT * FROM saved_code_snippets ORDER BY updatedAt DESC")
    fun observeSnippets(): Flow<List<SavedCodeSnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: SavedCodeSnippetEntity): Long

    @Query("DELETE FROM saved_code_snippets WHERE id = :id")
    suspend fun deleteSnippet(id: Long)
}

@Dao
interface AppPreferenceDao {
    @Query("SELECT * FROM app_preferences")
    fun observePreferences(): Flow<List<AppPreferenceEntity>>

    @Query("SELECT * FROM app_preferences WHERE packageName = :pkg LIMIT 1")
    suspend fun getPreference(pkg: String): AppPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreference(pref: AppPreferenceEntity)
}
