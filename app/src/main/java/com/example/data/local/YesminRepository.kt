package com.example.data.local

import com.example.data.model.AiBrainConfig
import kotlinx.coroutines.flow.Flow

class YesminRepository(
    private val db: YesminDatabase,
    private val settingsDataStore: SettingsDataStore,
    val apiKeyVault: ApiKeyVault
) {
    val configFlow: Flow<AiBrainConfig> = settingsDataStore.configFlow
    val chatMessagesFlow: Flow<List<ChatMessageEntity>> = db.chatDao().observeMessages()
    val memoriesFlow: Flow<List<MemoryItemEntity>> = db.memoryDao().observeMemories()
    val notesFlow: Flow<List<AssistantNoteEntity>> = db.noteDao().observeNotes()
    val remindersFlow: Flow<List<ReminderTaskEntity>> = db.reminderDao().observeTasks()
    val codeSnippetsFlow: Flow<List<SavedCodeSnippetEntity>> = db.codeSnippetDao().observeSnippets()
    val appPreferencesFlow: Flow<List<AppPreferenceEntity>> = db.appPreferenceDao().observePreferences()

    suspend fun updateConfig(transform: (AiBrainConfig) -> AiBrainConfig) {
        settingsDataStore.updateConfig(transform)
    }

    suspend fun addChatMessage(
        isUser: Boolean,
        text: String,
        actionBadge: String? = null,
        imageUri: String? = null
    ) {
        db.chatDao().insertMessage(
            ChatMessageEntity(
                isUser = isUser,
                text = text,
                actionBadge = actionBadge,
                imageAttachmentUri = imageUri
            )
        )
    }

    suspend fun getRecentChatHistory(limit: Int = 14): List<ChatMessageEntity> {
        return db.chatDao().getRecentMessages(limit).reversed()
    }

    suspend fun clearChatHistory() = db.chatDao().clearAll()

    suspend fun addMemory(category: String, content: String) {
        val clean = content.trim()
        if (clean.isEmpty()) return
        val existing = db.memoryDao().getAllMemoriesOnce()
        if (existing.none { it.content.equals(clean, ignoreCase = true) }) {
            db.memoryDao().insertMemory(MemoryItemEntity(category = category, content = clean))
        }
    }

    suspend fun getAllMemoriesOnce(): List<MemoryItemEntity> = db.memoryDao().getAllMemoriesOnce()

    suspend fun deleteMemory(id: Long) = db.memoryDao().deleteMemory(id)

    suspend fun clearAllMemories() = db.memoryDao().clearAll()

    suspend fun saveNote(title: String, body: String) {
        db.noteDao().insertNote(AssistantNoteEntity(title = title.trim(), body = body.trim()))
    }

    suspend fun deleteNote(id: Long) = db.noteDao().deleteNote(id)

    suspend fun addReminder(title: String, timeLabel: String) {
        db.reminderDao().insertTask(
            ReminderTaskEntity(title = title.trim(), timeLabel = timeLabel.trim())
        )
    }

    suspend fun toggleReminderDone(task: ReminderTaskEntity) {
        db.reminderDao().updateTask(task.copy(isDone = !task.isDone))
    }

    suspend fun deleteReminder(id: Long) = db.reminderDao().deleteTask(id)

    suspend fun saveCodeSnippet(title: String, language: String, code: String, explanation: String) {
        db.codeSnippetDao().insertSnippet(
            SavedCodeSnippetEntity(
                title = title.trim().ifEmpty { "untitled.$language" },
                language = language,
                code = code,
                explanation = explanation
            )
        )
    }

    suspend fun deleteCodeSnippet(id: Long) = db.codeSnippetDao().deleteSnippet(id)

    suspend fun toggleFavoriteApp(packageName: String) {
        val current = db.appPreferenceDao().getPreference(packageName)
        db.appPreferenceDao().upsertPreference(
            AppPreferenceEntity(
                packageName = packageName,
                isFavorite = !(current?.isFavorite ?: false),
                lastOpenedAt = current?.lastOpenedAt ?: 0L
            )
        )
    }

    suspend fun markAppOpened(packageName: String) {
        val current = db.appPreferenceDao().getPreference(packageName)
        db.appPreferenceDao().upsertPreference(
            AppPreferenceEntity(
                packageName = packageName,
                isFavorite = current?.isFavorite ?: false,
                lastOpenedAt = System.currentTimeMillis()
            )
        )
    }
}
