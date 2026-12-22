package com.example.jarvis.layers.layer10_infrastructure.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM conversation_messages WHERE sessionId = :sessionId ORDER BY timestampMs ASC")
    fun observeBySession(sessionId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM conversation_messages WHERE sessionId = :sessionId ORDER BY timestampMs DESC LIMIT :limit")
    suspend fun getRecentBySession(sessionId: String, limit: Int): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MessageEntity)

    @Update
    suspend fun update(entity: MessageEntity)

    @Query("DELETE FROM conversation_messages WHERE sessionId = :sessionId")
    suspend fun clearSession(sessionId: String)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_entries ORDER BY isPinned DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memory_entries ORDER BY isPinned DESC, updatedAtMs DESC")
    suspend fun getAllSnapshot(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MemoryEntity)

    @Query("UPDATE memory_entries SET isPinned = :pinned, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean, updatedAtMs: Long)

    @Query("DELETE FROM memory_entries WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PreferenceDao {
    @Query("SELECT * FROM user_preferences ORDER BY key ASC")
    fun observeAll(): Flow<List<PreferenceEntity>>

    @Query("SELECT * FROM user_preferences")
    suspend fun getAllSnapshot(): List<PreferenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PreferenceEntity)
}

@Dao
interface KnowledgeDao {
    @Query("SELECT * FROM knowledge_documents ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<KnowledgeEntity>>

    @Query("SELECT * FROM knowledge_documents ORDER BY updatedAtMs DESC")
    suspend fun getAllSnapshot(): List<KnowledgeEntity>

    @Query("SELECT COUNT(*) FROM knowledge_documents")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KnowledgeEntity)

    @Query("DELETE FROM knowledge_documents WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExecutionLogDao {
    @Query("SELECT * FROM execution_logs ORDER BY timestampMs DESC LIMIT 100")
    fun observeAll(): Flow<List<ExecutionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ExecutionLogEntity)
}

@Dao
interface ActivityEventDao {
    @Query("SELECT * FROM activity_events ORDER BY timestampMs DESC LIMIT 200")
    fun observeAll(): Flow<List<ActivityEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ActivityEventEntity)

    @Query("DELETE FROM activity_events")
    suspend fun clearAll()
}
