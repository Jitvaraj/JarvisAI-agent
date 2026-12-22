package com.example.jarvis.layers.layer05_arl

import com.example.jarvis.core.KnowledgeDocument
import com.example.jarvis.core.MemoryEntry
import com.example.jarvis.core.ToolDefinition
import com.example.jarvis.core.UserAttachment

/**
 * LAYER 05 — ARL INTEGRATION SLOT (Agent Reasoning Layer) — RESERVED
 *
 * IMPORTANT ARCHITECTURAL RULE:
 * Do NOT invent or hardcode the final proprietary ARL reasoning protocol here.
 * Keep every reasoning stage (decomposition, context processing, planning, verification)
 * behind clean, replaceable interfaces so ARL can be swapped independently of Agent Core.
 */

data class ArlReasoningRequest(
    val userPrompt: String,
    val attachments: List<UserAttachment> = emptyList(),
    val sessionId: String
)

data class ArlSubTask(
    val id: String,
    val description: String,
    val requiresMemory: Boolean,
    val requiresKnowledge: Boolean,
    val candidateToolId: String? = null
)

data class ArlTaskGraph(
    val requestSummary: String,
    val subTasks: List<ArlSubTask>,
    val isFoundationPassthrough: Boolean = true
)

data class ArlContextFrame(
    val memoryHits: List<MemoryEntry>,
    val knowledgeHits: List<KnowledgeDocument>,
    val synthesizedContextPrompt: String
)

data class ArlExecutionPlan(
    val planId: String,
    val steps: List<String>,
    val selectedToolIds: List<String>,
    val systemDirective: String,
    val isFoundationPassthrough: Boolean = true
)

data class ArlVerificationResult(
    val passed: Boolean,
    val notes: String,
    val isFoundationPassthrough: Boolean = true
)

/** Stage 1: Task decomposition interface. */
interface ArlTaskDecomposer {
    suspend fun decompose(request: ArlReasoningRequest): ArlTaskGraph
}

/** Stage 2: Context processing interface. */
interface ArlContextProcessor {
    suspend fun processContext(
        request: ArlReasoningRequest,
        memories: List<MemoryEntry>,
        knowledge: List<KnowledgeDocument>
    ): ArlContextFrame
}

/** Stage 3: Planning interface. */
interface ArlPlanner {
    suspend fun createPlan(
        taskGraph: ArlTaskGraph,
        contextFrame: ArlContextFrame,
        availableTools: List<ToolDefinition>
    ): ArlExecutionPlan
}

/** Stage 4: Verification interface. */
interface ArlVerifier {
    suspend fun verifyResponse(
        plan: ArlExecutionPlan,
        candidateResponse: String
    ): ArlVerificationResult
}

/** Composite Layer 05 ARL slot contract. */
interface ArlReasoningEngine :
    ArlTaskDecomposer,
    ArlContextProcessor,
    ArlPlanner,
    ArlVerifier {
    val slotStatus: String
}
