package com.example.jarvis.layers.layer10_infrastructure.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversation_messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val content: String,
    val timestampMs: Long,
    val status: String,
    val providerId: String?,
    val modelId: String?,
    val isFoundationSimulated: Boolean,
    val attachmentSummary: String?,
    val errorDetail: String?,
    val pipelineTrace: String?
)

@Entity(tableName = "memory_entries")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val category: String,
    val key: String,
    val value: String,
    val isPinned: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "user_preferences")
data class PreferenceEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAtMs: Long
)

@Entity(tableName = "knowledge_documents")
data class KnowledgeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val tagsJoined: String,
    val sourceType: String,
    val updatedAtMs: Long
)

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
    @PrimaryKey val id: String,
    val toolId: String,
    val toolName: String,
    val requestedBy: String,
    val inputSummary: String,
    val status: String,
    val jgeDecisionReason: String,
    val outputSummary: String?,
    val isSimulated: Boolean,
    val timestampMs: Long
)

@Entity(tableName = "activity_events")
data class ActivityEventEntity(
    @PrimaryKey val id: String,
    val layerNumber: Int,
    val layerName: String,
    val category: String,
    val title: String,
    val detail: String,
    val isSimulated: Boolean,
    val isError: Boolean,
    val timestampMs: Long
)
