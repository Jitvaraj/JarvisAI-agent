package com.example.jarvis.layers.layer09_knowledge

import com.example.jarvis.core.KnowledgeDocument
import kotlinx.coroutines.flow.Flow

/**
 * LAYER 09 — KNOWLEDGE LAYER
 *
 * Strictly independent from Layer 06 (Memory & Context).
 * Handles structured document storage, search/retrieval, and future external knowledge
 * connectors (e.g., local RAG index, Drive, Notion, or remote vector stores).
 */

interface ExternalKnowledgeConnector {
    val connectorId: String
    val displayName: String
    val isConnected: Boolean
    suspend fun syncDocuments(): Result<List<KnowledgeDocument>>
}

class ReservedExternalKnowledgeConnector(
    override val connectorId: String = "external_vector_slot",
    override val displayName: String = "External Vector / Cloud Docs (Reserved)"
) : ExternalKnowledgeConnector {
    override val isConnected: Boolean = false
    override suspend fun syncDocuments(): Result<List<KnowledgeDocument>> =
        Result.failure(UnsupportedOperationException("External knowledge connectors are reserved in Foundation Mode."))
}

interface KnowledgeManager {
    fun observeDocuments(): Flow<List<KnowledgeDocument>>
    suspend fun addDocument(document: KnowledgeDocument)
    suspend fun deleteDocument(id: String)
    suspend fun searchDocuments(query: String, limit: Int = 5): List<KnowledgeDocument>
    suspend fun seedFoundationKnowledgeIfEmpty()
    fun listExternalConnectors(): List<ExternalKnowledgeConnector>
}
