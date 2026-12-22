package com.example.jarvis.layers.layer10_infrastructure.repositories

import com.example.jarvis.core.ActivityCategory
import com.example.jarvis.core.ActivityEvent
import com.example.jarvis.core.AiProviderId
import com.example.jarvis.core.ChatMessage
import com.example.jarvis.core.ExecutionRecord
import com.example.jarvis.core.ExecutionStatus
import com.example.jarvis.core.KnowledgeDocument
import com.example.jarvis.core.KnowledgeSourceType
import com.example.jarvis.core.MemoryCategory
import com.example.jarvis.core.MemoryEntry
import com.example.jarvis.core.MessageRole
import com.example.jarvis.core.MessageStatus
import com.example.jarvis.layers.layer03_agent.AgentObservabilitySink
import com.example.jarvis.layers.layer06_memory.MemoryManager
import com.example.jarvis.layers.layer08_execution.ExecutionLogStore
import com.example.jarvis.layers.layer09_knowledge.ExternalKnowledgeConnector
import com.example.jarvis.layers.layer09_knowledge.KnowledgeManager
import com.example.jarvis.layers.layer09_knowledge.ReservedExternalKnowledgeConnector
import com.example.jarvis.layers.layer10_infrastructure.db.ActivityEventDao
import com.example.jarvis.layers.layer10_infrastructure.db.ActivityEventEntity
import com.example.jarvis.layers.layer10_infrastructure.db.ExecutionLogDao
import com.example.jarvis.layers.layer10_infrastructure.db.ExecutionLogEntity
import com.example.jarvis.layers.layer10_infrastructure.db.KnowledgeDao
import com.example.jarvis.layers.layer10_infrastructure.db.KnowledgeEntity
import com.example.jarvis.layers.layer10_infrastructure.db.MemoryDao
import com.example.jarvis.layers.layer10_infrastructure.db.MemoryEntity
import com.example.jarvis.layers.layer10_infrastructure.db.MessageDao
import com.example.jarvis.layers.layer10_infrastructure.db.MessageEntity
import com.example.jarvis.layers.layer10_infrastructure.db.PreferenceDao
import com.example.jarvis.layers.layer10_infrastructure.db.PreferenceEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomMemoryManager(
    private val messageDao: MessageDao,
    private val memoryDao: MemoryDao,
    private val preferenceDao: PreferenceDao
) : MemoryManager {

    override fun observeMessages(sessionId: String): Flow<List<ChatMessage>> =
        messageDao.observeBySession(sessionId).map { list -> list.map { it.toDomain() } }

    override fun observeMemories(): Flow<List<MemoryEntry>> =
        memoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observePreferences(): Flow<Map<String, String>> =
        preferenceDao.observeAll().map { list -> list.associate { it.key to it.value } }

    override suspend fun appendMessage(message: ChatMessage) {
        messageDao.insert(message.toEntity())
    }

    override suspend fun updateMessage(message: ChatMessage) {
        messageDao.update(message.toEntity())
    }

    override suspend fun getRecentMessages(sessionId: String, limit: Int): List<ChatMessage> =
        messageDao.getRecentBySession(sessionId, limit).reversed().map { it.toDomain() }

    override suspend fun clearSessionMessages(sessionId: String) {
        messageDao.clearSession(sessionId)
    }

    override suspend fun saveMemory(entry: MemoryEntry) {
        memoryDao.upsert(entry.toEntity())
    }

    override suspend fun deleteMemory(id: String) {
        memoryDao.deleteById(id)
    }

    override suspend fun togglePinMemory(id: String, pinned: Boolean) {
        memoryDao.setPinned(id, pinned, System.currentTimeMillis())
    }

    override suspend fun retrieveRelevantMemories(query: String, limit: Int): List<MemoryEntry> {
        val tokens = query.lowercase()
            .split(Regex("\\W+"))
            .filter { it.length >= 3 }
            .toSet()

        val all = memoryDao.getAllSnapshot().map { it.toDomain() }
        if (tokens.isEmpty()) {
            return all.filter { it.isPinned }.take(limit)
        }

        return all
            .map { entry ->
                val text = "${entry.key} ${entry.value}".lowercase()
                val score = tokens.count { it in text } + if (entry.isPinned) 2 else 0
                entry to score
            }
            .filter { (entry, score) -> score > 0 || entry.isPinned }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    override suspend fun setPreference(key: String, value: String) {
        preferenceDao.upsert(
            PreferenceEntity(
                key = key,
                value = value,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun getAllPreferences(): Map<String, String> =
        preferenceDao.getAllSnapshot().associate { it.key to it.value }
}

class RoomKnowledgeManager(
    private val knowledgeDao: KnowledgeDao,
    private val externalConnectors: List<ExternalKnowledgeConnector> = listOf(
        ReservedExternalKnowledgeConnector()
    )
) : KnowledgeManager {

    override fun observeDocuments(): Flow<List<KnowledgeDocument>> =
        knowledgeDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun addDocument(document: KnowledgeDocument) {
        knowledgeDao.upsert(document.toEntity())
    }

    override suspend fun deleteDocument(id: String) {
        knowledgeDao.deleteById(id)
    }

    override suspend fun searchDocuments(query: String, limit: Int): List<KnowledgeDocument> {
        val tokens = query.lowercase()
            .split(Regex("\\W+"))
            .filter { it.length >= 3 }
            .toSet()
        val docs = knowledgeDao.getAllSnapshot().map { it.toDomain() }
        if (tokens.isEmpty()) return emptyList()

        return docs
            .map { doc ->
                val haystack = "${doc.title} ${doc.content} ${doc.tags.joinToString(" ")}".lowercase()
                val hits = tokens.count { it in haystack }
                doc to hits
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    override suspend fun seedFoundationKnowledgeIfEmpty() {
        if (knowledgeDao.count() > 0) return
        val seeds = listOf(
            KnowledgeDocument(
                id = "doc-jarvis-10-layer-arch",
                title = "JARVIS 10-Layer Pipeline Specification",
                content = "Requests flow strictly through Presentation (L01) -> Interaction (L02) -> Agent Core (L03) -> JGE Boundary (L04) -> ARL Reasoning (L05) -> Memory (L06) / Knowledge (L09) / Tools (L07) -> Execution (L08) -> Infrastructure (L10).",
                tags = listOf("architecture", "jarvis", "layers", "pipeline"),
                sourceType = KnowledgeSourceType.ARCHITECTURE_REF
            ),
            KnowledgeDocument(
                id = "doc-jge-arl-slots",
                title = "JGE & ARL Reserved Protocol Slots",
                content = "Layer 04 (JGE) enforces authorization tokens before Layer 08 execution. Layer 05 (ARL) abstracts task decomposition, context synthesis, planning, and verification. Both run in Foundation Mode until proprietary protocols are plugged in.",
                tags = listOf("jge", "arl", "security", "foundation"),
                sourceType = KnowledgeSourceType.ARCHITECTURE_REF
            )
        )
        seeds.forEach { knowledgeDao.upsert(it.toEntity()) }
    }

    override fun listExternalConnectors(): List<ExternalKnowledgeConnector> = externalConnectors
}

class ActivityObservabilityBus(
    private val activityDao: ActivityEventDao
) : AgentObservabilitySink {

    fun observeEvents(): Flow<List<ActivityEvent>> =
        activityDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun logEvent(event: ActivityEvent) {
        activityDao.insert(event.toEntity())
    }

    suspend fun clearEvents() {
        activityDao.clearAll()
    }
}

class RoomExecutionLogStore(
    private val executionLogDao: ExecutionLogDao,
    private val observabilitySink: AgentObservabilitySink
) : ExecutionLogStore {

    override fun observeExecutionLogs(): Flow<List<ExecutionRecord>> =
        executionLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun recordExecution(record: ExecutionRecord) {
        executionLogDao.insert(record.toEntity())
    }

    override suspend fun logObservability(event: ActivityEvent) {
        observabilitySink.logEvent(event)
    }
}

private fun MessageEntity.toDomain() = ChatMessage(
    id = id,
    sessionId = sessionId,
    role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.SYSTEM),
    content = content,
    timestampMs = timestampMs,
    status = runCatching { MessageStatus.valueOf(status) }.getOrDefault(MessageStatus.COMPLETE),
    providerId = providerId?.let { runCatching { AiProviderId.valueOf(it) }.getOrNull() },
    modelId = modelId,
    isFoundationSimulated = isFoundationSimulated,
    attachmentSummary = attachmentSummary,
    errorDetail = errorDetail,
    pipelineTrace = pipelineTrace
)

private fun ChatMessage.toEntity() = MessageEntity(
    id = id,
    sessionId = sessionId,
    role = role.name,
    content = content,
    timestampMs = timestampMs,
    status = status.name,
    providerId = providerId?.name,
    modelId = modelId,
    isFoundationSimulated = isFoundationSimulated,
    attachmentSummary = attachmentSummary,
    errorDetail = errorDetail,
    pipelineTrace = pipelineTrace
)

private fun MemoryEntity.toDomain() = MemoryEntry(
    id = id,
    category = runCatching { MemoryCategory.valueOf(category) }.getOrDefault(MemoryCategory.FACT),
    key = key,
    value = value,
    isPinned = isPinned,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs
)

private fun MemoryEntry.toEntity() = MemoryEntity(
    id = id,
    category = category.name,
    key = key,
    value = value,
    isPinned = isPinned,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs
)

private fun KnowledgeEntity.toDomain() = KnowledgeDocument(
    id = id,
    title = title,
    content = content,
    tags = if (tagsJoined.isBlank()) emptyList() else tagsJoined.split(",").map { it.trim() },
    sourceType = runCatching { KnowledgeSourceType.valueOf(sourceType) }
        .getOrDefault(KnowledgeSourceType.LOCAL_DOCUMENT),
    updatedAtMs = updatedAtMs
)

private fun KnowledgeDocument.toEntity() = KnowledgeEntity(
    id = id,
    title = title,
    content = content,
    tagsJoined = tags.joinToString(","),
    sourceType = sourceType.name,
    updatedAtMs = updatedAtMs
)

private fun ExecutionLogEntity.toDomain() = ExecutionRecord(
    id = id,
    toolId = toolId,
    toolName = toolName,
    requestedBy = requestedBy,
    inputSummary = inputSummary,
    status = runCatching { ExecutionStatus.valueOf(status) }.getOrDefault(ExecutionStatus.FAILED),
    jgeDecisionReason = jgeDecisionReason,
    outputSummary = outputSummary,
    isSimulated = isSimulated,
    timestampMs = timestampMs
)

private fun ExecutionRecord.toEntity() = ExecutionLogEntity(
    id = id,
    toolId = toolId,
    toolName = toolName,
    requestedBy = requestedBy,
    inputSummary = inputSummary,
    status = status.name,
    jgeDecisionReason = jgeDecisionReason,
    outputSummary = outputSummary,
    isSimulated = isSimulated,
    timestampMs = timestampMs
)

private fun ActivityEventEntity.toDomain() = ActivityEvent(
    id = id,
    layerNumber = layerNumber,
    layerName = layerName,
    category = runCatching { ActivityCategory.valueOf(category) }.getOrDefault(ActivityCategory.AGENT_STATE),
    title = title,
    detail = detail,
    isSimulated = isSimulated,
    isError = isError,
    timestampMs = timestampMs
)

private fun ActivityEvent.toEntity() = ActivityEventEntity(
    id = id,
    layerNumber = layerNumber,
    layerName = layerName,
    category = category.name,
    title = title,
    detail = detail,
    isSimulated = isSimulated,
    isError = isError,
    timestampMs = timestampMs
)
