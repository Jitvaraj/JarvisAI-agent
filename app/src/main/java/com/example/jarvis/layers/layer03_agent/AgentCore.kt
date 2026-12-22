package com.example.jarvis.layers.layer03_agent

import com.example.jarvis.core.ActivityCategory
import com.example.jarvis.core.ActivityEvent
import com.example.jarvis.core.AgentProcessingState
import com.example.jarvis.core.AiProviderId
import com.example.jarvis.core.ChatMessage
import com.example.jarvis.core.ExecutionStatus
import com.example.jarvis.core.MessageRole
import com.example.jarvis.core.MessageStatus
import com.example.jarvis.core.ToolRiskTier
import com.example.jarvis.core.UserAttachment
import com.example.jarvis.layers.layer04_jge.JgeGovernanceEngine
import com.example.jarvis.layers.layer04_jge.JgePermissionRequest
import com.example.jarvis.layers.layer05_arl.ArlReasoningEngine
import com.example.jarvis.layers.layer05_arl.ArlReasoningRequest
import com.example.jarvis.layers.layer06_memory.MemoryManager
import com.example.jarvis.layers.layer07_tools.ToolRegistry
import com.example.jarvis.layers.layer08_execution.ExecutionCoordinator
import com.example.jarvis.layers.layer09_knowledge.KnowledgeManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * LAYER 03 — AGENT CORE
 *
 * Central coordinator orchestrating the full 10-layer flow:
 * Interaction -> Agent Core -> JGE Authorization Boundary -> ARL Reasoning ->
 * Memory (L06) / Knowledge (L09) / Tool Selection (L07) -> Execution (L08) ->
 * Infrastructure AI Provider Router (L10) -> Response.
 */

sealed interface ProviderStreamChunk {
    data class Delta(val text: String) : ProviderStreamChunk
    data class Completed(val fullText: String) : ProviderStreamChunk
}

data class ActiveProviderDescriptor(
    val providerId: AiProviderId,
    val modelId: String,
    val hasConfiguredKey: Boolean
)

interface AiProviderGateway {
    fun getActiveDescriptor(): ActiveProviderDescriptor
    suspend fun streamChatCompletion(
        systemPrompt: String,
        conversationHistory: List<ChatMessage>,
        userPrompt: String
    ): kotlinx.coroutines.flow.Flow<ProviderStreamChunk>
}

interface AgentObservabilitySink {
    suspend fun logEvent(event: ActivityEvent)
}

interface AgentCore {
    val processingState: StateFlow<AgentProcessingState>
    suspend fun processPrompt(
        prompt: String,
        attachments: List<UserAttachment>,
        sessionId: String = ChatMessage.DEFAULT_SESSION_ID
    )
    suspend fun handleSlashCommand(
        command: String,
        argument: String,
        sessionId: String = ChatMessage.DEFAULT_SESSION_ID
    )
    suspend fun retryMessage(failedMessageId: String, sessionId: String = ChatMessage.DEFAULT_SESSION_ID)
}

class JarvisAgentCore(
    private val jgeEngine: JgeGovernanceEngine,
    private val arlEngine: ArlReasoningEngine,
    private val memoryManager: MemoryManager,
    private val toolRegistry: ToolRegistry,
    private val executionCoordinator: ExecutionCoordinator,
    private val knowledgeManager: KnowledgeManager,
    private val aiProviderGateway: AiProviderGateway,
    private val observability: AgentObservabilitySink
) : AgentCore {

    private val _processingState = MutableStateFlow(AgentProcessingState.IDLE)
    override val processingState: StateFlow<AgentProcessingState> = _processingState.asStateFlow()

    private suspend fun transitionState(state: AgentProcessingState, detail: String) {
        _processingState.value = state
        observability.logEvent(
            ActivityEvent(
                layerNumber = 3,
                layerName = "Agent Core",
                category = ActivityCategory.AGENT_STATE,
                title = "State -> ${state.label}",
                detail = detail,
                isSimulated = false
            )
        )
    }

    override suspend fun processPrompt(
        prompt: String,
        attachments: List<UserAttachment>,
        sessionId: String
    ) {
        val attachmentSummary = if (attachments.isNotEmpty()) {
            attachments.joinToString(", ") { "${it.displayName} (${it.mimeType})" }
        } else null

        val userMessage = ChatMessage(
            sessionId = sessionId,
            role = MessageRole.USER,
            content = prompt,
            status = MessageStatus.COMPLETE,
            attachmentSummary = attachmentSummary
        )
        memoryManager.appendMessage(userMessage)

        executeAgentPipeline(
            userPrompt = prompt,
            attachments = attachments,
            sessionId = sessionId,
            existingErrorMessageId = null
        )
    }

    override suspend fun handleSlashCommand(
        command: String,
        argument: String,
        sessionId: String
    ) {
        when (command) {
            "/clear" -> {
                memoryManager.clearSessionMessages(sessionId)
                observability.logEvent(
                    ActivityEvent(
                        layerNumber = 6,
                        layerName = "Memory Layer",
                        category = ActivityCategory.CONVERSATION,
                        title = "Session Cleared",
                        detail = "Cleared local conversation messages for session '$sessionId'.",
                        isSimulated = false
                    )
                )
            }
            "/status" -> {
                val desc = aiProviderGateway.getActiveDescriptor()
                val msg = ChatMessage(
                    sessionId = sessionId,
                    role = MessageRole.JARVIS,
                    content = buildString {
                        appendLine("JARVIS Core Diagnostics (10-Layer Pipeline)")
                        appendLine("• Agent Core: Online (${_processingState.value.label})")
                        appendLine("• Layer 04 JGE Slot: ${jgeEngine.slotStatus}")
                        appendLine("• Layer 05 ARL Slot: ${arlEngine.slotStatus}")
                        appendLine("• Layer 07 Tools: ${toolRegistry.getRegisteredTools().size} registered")
                        append("• Layer 10 Provider: ${desc.providerId.displayName} (${desc.modelId}) — ${if (desc.hasConfiguredKey) "Key Configured" else "Foundation Mode (No Key)"}")
                    },
                    isFoundationSimulated = true,
                    pipelineTrace = "L02 -> L03 -> L04(JGE) -> L07 -> L10"
                )
                memoryManager.appendMessage(msg)
            }
            "/tools" -> {
                val tools = toolRegistry.getRegisteredTools()
                val msg = ChatMessage(
                    sessionId = sessionId,
                    role = MessageRole.JARVIS,
                    content = buildString {
                        appendLine("Registered Capabilities (Layer 07 Tool & MCP Registry):")
                        tools.forEach { t ->
                            appendLine("• ${t.name} [${t.id}] — ${t.riskTier.label}")
                        }
                    }.trim(),
                    isFoundationSimulated = true,
                    pipelineTrace = "L02 -> L03 -> L07"
                )
                memoryManager.appendMessage(msg)
            }
            else -> {
                processPrompt(
                    prompt = if (argument.isBlank()) command else "$command $argument",
                    attachments = emptyList(),
                    sessionId = sessionId
                )
            }
        }
    }

    override suspend fun retryMessage(failedMessageId: String, sessionId: String) {
        val history = memoryManager.getRecentMessages(sessionId, limit = 30)
        val failedIdx = history.indexOfFirst { it.id == failedMessageId }
        if (failedIdx <= 0) return
        val precedingUser = history.subList(0, failedIdx)
            .lastOrNull { it.role == MessageRole.USER } ?: return

        executeAgentPipeline(
            userPrompt = precedingUser.content,
            attachments = emptyList(),
            sessionId = sessionId,
            existingErrorMessageId = failedMessageId
        )
    }

    private suspend fun executeAgentPipeline(
        userPrompt: String,
        attachments: List<UserAttachment>,
        sessionId: String,
        existingErrorMessageId: String?
    ) {
        val responseId = existingErrorMessageId ?: UUID.randomUUID().toString()
        val providerDescriptor = aiProviderGateway.getActiveDescriptor()

        val initialStreamingMsg = ChatMessage(
            id = responseId,
            sessionId = sessionId,
            role = MessageRole.JARVIS,
            content = "",
            status = MessageStatus.STREAMING,
            providerId = providerDescriptor.providerId,
            modelId = providerDescriptor.modelId,
            isFoundationSimulated = !providerDescriptor.hasConfiguredKey
        )
        if (existingErrorMessageId == null) {
            memoryManager.appendMessage(initialStreamingMsg)
        } else {
            memoryManager.updateMessage(initialStreamingMsg)
        }

        try {
            // 1. Layer 04 — JGE Authorization Boundary
            transitionState(AgentProcessingState.AUTHORIZING_JGE, "Checking JGE conversation permission")
            val jgeDecision = jgeEngine.checkPermission(
                JgePermissionRequest(
                    subject = "agent_core",
                    capability = "conversational_turn",
                    riskTier = ToolRiskTier.READ_ONLY_LOCAL
                )
            )
            observability.logEvent(
                ActivityEvent(
                    layerNumber = 4,
                    layerName = "JGE Slot",
                    category = ActivityCategory.JGE_GOVERNANCE,
                    title = "Turn Permission: ${jgeDecision.outcome.name}",
                    detail = jgeDecision.reason,
                    isSimulated = jgeDecision.isSimulatedFoundationCheck
                )
            )

            // 2. Layer 05 — ARL Reasoning Decomposition
            transitionState(AgentProcessingState.REASONING_ARL, "Running ARL task decomposition")
            val arlRequest = ArlReasoningRequest(
                userPrompt = userPrompt,
                attachments = attachments,
                sessionId = sessionId
            )
            val taskGraph = arlEngine.decompose(arlRequest)
            observability.logEvent(
                ActivityEvent(
                    layerNumber = 5,
                    layerName = "ARL Slot",
                    category = ActivityCategory.ARL_REASONING,
                    title = "ARL Decomposed (${taskGraph.subTasks.size} step)",
                    detail = "Foundation passthrough plan created for '${taskGraph.requestSummary.take(60)}'",
                    isSimulated = taskGraph.isFoundationPassthrough
                )
            )

            // 3. Layer 06 (Memory) & Layer 09 (Knowledge) Retrieval
            transitionState(AgentProcessingState.RETRIEVING_CONTEXT, "Retrieving Memory & Knowledge context")
            val memories = memoryManager.retrieveRelevantMemories(userPrompt, limit = 6)
            val knowledge = knowledgeManager.searchDocuments(userPrompt, limit = 3)
            val contextFrame = arlEngine.processContext(arlRequest, memories, knowledge)
            val availableTools = toolRegistry.getRegisteredTools()
            val plan = arlEngine.createPlan(taskGraph, contextFrame, availableTools)

            // 4. Layer 08 — Gated Tool Execution (if ARL selected a safe candidate tool)
            val toolOutputs = mutableListOf<String>()
            for (toolId in plan.selectedToolIds) {
                val tool = toolRegistry.findTool(toolId) ?: continue
                transitionState(AgentProcessingState.EXECUTING_TOOL, "Gating tool '${tool.name}' via JGE")
                val execRecord = executionCoordinator.executeTool(
                    tool = tool,
                    inputSummary = userPrompt.take(120),
                    requestedBy = "layer03_agent_core"
                )
                if (execRecord.status == ExecutionStatus.SUCCEEDED && !execRecord.outputSummary.isNullOrBlank()) {
                    toolOutputs.add("${tool.name}: ${execRecord.outputSummary}")
                }
            }

            val enrichedSystemPrompt = buildString {
                append(plan.systemDirective)
                if (toolOutputs.isNotEmpty()) {
                    append("\n\n[Layer 08 JGE-Approved Tool Telemetry]\n")
                    toolOutputs.forEach { appendLine("- $it") }
                }
            }

            // 5. Layer 10 — Inference via configured AI provider OR Foundation Mode response
            transitionState(
                AgentProcessingState.STREAMING_RESPONSE,
                if (providerDescriptor.hasConfiguredKey) {
                    "Streaming from ${providerDescriptor.providerId.displayName} (${providerDescriptor.modelId})"
                } else {
                    "Generating Foundation Mode response (no API key configured)"
                }
            )

            if (!providerDescriptor.hasConfiguredKey) {
                val foundationReply = buildFoundationModeResponse(
                    userPrompt = userPrompt,
                    memoryCount = memories.size,
                    knowledgeCount = knowledge.size,
                    toolOutputs = toolOutputs,
                    provider = providerDescriptor
                )
                val verification = arlEngine.verifyResponse(plan, foundationReply)
                val trace = "L02→L03→L04(JGE:${jgeDecision.outcome.name})→L05(ARL)→L06(${memories.size})→L09(${knowledge.size})→Foundation"
                memoryManager.updateMessage(
                    initialStreamingMsg.copy(
                        content = foundationReply,
                        status = MessageStatus.COMPLETE,
                        isFoundationSimulated = true,
                        pipelineTrace = "$trace | Verify:${verification.passed}"
                    )
                )
                observability.logEvent(
                    ActivityEvent(
                        layerNumber = 3,
                        layerName = "Agent Core",
                        category = ActivityCategory.CONVERSATION,
                        title = "Foundation Response Delivered",
                        detail = "Responded locally without external API key (${foundationReply.length} chars).",
                        isSimulated = true
                    )
                )
            } else {
                val history = memoryManager.getRecentMessages(sessionId, limit = 14)
                    .filter { it.id != responseId && it.status == MessageStatus.COMPLETE }
                val buffer = StringBuilder()

                aiProviderGateway.streamChatCompletion(
                    systemPrompt = enrichedSystemPrompt,
                    conversationHistory = history,
                    userPrompt = userPrompt
                ).collect { chunk ->
                    when (chunk) {
                        is ProviderStreamChunk.Delta -> {
                            buffer.append(chunk.text)
                            memoryManager.updateMessage(
                                initialStreamingMsg.copy(
                                    content = buffer.toString(),
                                    status = MessageStatus.STREAMING,
                                    isFoundationSimulated = false
                                )
                            )
                        }
                        is ProviderStreamChunk.Completed -> {
                            if (buffer.isEmpty()) buffer.append(chunk.fullText)
                        }
                    }
                }

                val finalText = buffer.toString().trim()
                if (finalText.isBlank()) {
                    throw IllegalStateException("${providerDescriptor.providerId.displayName} returned an empty response.")
                }

                val verification = arlEngine.verifyResponse(plan, finalText)
                val trace = "L02→L03→L04(JGE)→L05(ARL)→L10(${providerDescriptor.providerId.displayName}:${providerDescriptor.modelId})"
                memoryManager.updateMessage(
                    initialStreamingMsg.copy(
                        content = finalText,
                        status = MessageStatus.COMPLETE,
                        isFoundationSimulated = false,
                        pipelineTrace = "$trace | Verify:${verification.passed}"
                    )
                )
                observability.logEvent(
                    ActivityEvent(
                        layerNumber = 10,
                        layerName = "Infrastructure",
                        category = ActivityCategory.PROVIDER,
                        title = "Live Response Complete (${providerDescriptor.providerId.displayName})",
                        detail = "Model ${providerDescriptor.modelId} streamed ${finalText.length} characters.",
                        isSimulated = false
                    )
                )
            }

            transitionState(AgentProcessingState.IDLE, "Pipeline completed")
        } catch (e: CancellationException) {
            _processingState.value = AgentProcessingState.IDLE
            throw e
        } catch (e: Exception) {
            val errorMsg = e.localizedMessage ?: "Provider request failed."
            _processingState.value = AgentProcessingState.ERROR
            memoryManager.updateMessage(
                initialStreamingMsg.copy(
                    content = "Unable to complete request via ${providerDescriptor.providerId.displayName}.",
                    status = MessageStatus.ERROR,
                    errorDetail = errorMsg,
                    isFoundationSimulated = false,
                    pipelineTrace = "L03→L10 Error"
                )
            )
            observability.logEvent(
                ActivityEvent(
                    layerNumber = 10,
                    layerName = "Infrastructure",
                    category = ActivityCategory.ERROR,
                    title = "Provider Error (${providerDescriptor.providerId.displayName})",
                    detail = errorMsg,
                    isSimulated = false,
                    isError = true
                )
            )
        }
    }

    private fun buildFoundationModeResponse(
        userPrompt: String,
        memoryCount: Int,
        knowledgeCount: Int,
        toolOutputs: List<String>,
        provider: ActiveProviderDescriptor
    ): String = buildString {
        appendLine("Foundation Mode Active — Pipeline Executed Without External API Key")
        appendLine()
        appendLine("Your request (\"${userPrompt.take(120)}\") traversed:")
        appendLine("• Layer 02 Interaction: Validated input & command routing")
        appendLine("• Layer 04 JGE Slot: Checked safe foundation boundary (read-only allowed, external actions blocked)")
        appendLine("• Layer 05 ARL Slot: Ran foundation passthrough decomposition")
        appendLine("• Layer 06 Memory: Matched $memoryCount local memory record(s)")
        appendLine("• Layer 09 Knowledge: Matched $knowledgeCount independent knowledge document(s)")
        if (toolOutputs.isNotEmpty()) {
            appendLine()
            appendLine("Approved Local Tool Output:")
            toolOutputs.forEach { appendLine("  → $it") }
        }
        appendLine()
        append("To enable live streaming intelligence, open Settings and add an API key for ${provider.providerId.displayName}, OpenAI, Groq, or OpenRouter.")
    }
}
