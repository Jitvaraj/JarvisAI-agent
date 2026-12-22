package com.example.jarvis.layers.layer06_memory

import com.example.jarvis.core.ChatMessage
import com.example.jarvis.core.MemoryCategory
import com.example.jarvis.core.MemoryEntry
import kotlinx.coroutines.flow.Flow

/**
 * LAYER 06 — MEMORY & CONTEXT LAYER
 *
 * Manages local-first conversation history, session memory, persistent memory entries,
 * user preferences, and context retrieval. Completely independent of Layer 09 (Knowledge)
 * and extensible without modifying Layer 03 (Agent Core).
 */
interface MemoryManager {
    fun observeMessages(sessionId: String = ChatMessage.DEFAULT_SESSION_ID): Flow<List<ChatMessage>>
    fun observeMemories(): Flow<List<MemoryEntry>>
    fun observePreferences(): Flow<Map<String, String>>

    suspend fun appendMessage(message: ChatMessage)
    suspend fun updateMessage(message: ChatMessage)
    suspend fun getRecentMessages(
        sessionId: String = ChatMessage.DEFAULT_SESSION_ID,
        limit: Int = 16
    ): List<ChatMessage>

    suspend fun clearSessionMessages(sessionId: String = ChatMessage.DEFAULT_SESSION_ID)

    suspend fun saveMemory(entry: MemoryEntry)
    suspend fun deleteMemory(id: String)
    suspend fun togglePinMemory(id: String, pinned: Boolean)
    suspend fun retrieveRelevantMemories(query: String, limit: Int = 8): List<MemoryEntry>

    suspend fun setPreference(key: String, value: String)
    suspend fun getAllPreferences(): Map<String, String>
}

interface MemoryCategoryHelper {
    fun buildPreferenceEntry(key: String, value: String): MemoryEntry =
        MemoryEntry(
            category = MemoryCategory.PREFERENCE,
            key = key,
            value = value,
            isPinned = true
        )
}
