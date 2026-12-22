package com.example.jarvis.core

import java.util.UUID

/**
 * Strongly typed shared domain contracts across the 10 JARVIS architectural layers.
 * Layer 01 (Presentation) depends only on these domain contracts and Layer 02 (Interaction),
 * keeping UI strictly decoupled from AI provider adapters and storage engines.
 */

enum class AgentProcessingState(val label: String) {
    IDLE("IDLE"),
    VALIDATING_INPUT("VALIDATING"),
    AUTHORIZING_JGE("JGE BOUNDARY"),
    REASONING_ARL("ARL REASONING"),
    RETRIEVING_CONTEXT("CONTEXT SYNC"),
    EXECUTING_TOOL("EXECUTING"),
    STREAMING_RESPONSE("RESPONDING"),
    ERROR("ATTENTION")
}

enum class MessageRole {
    USER,
    JARVIS,
    SYSTEM
}

enum class MessageStatus {
    COMPLETE,
    STREAMING,
    ERROR
}

data class UserAttachment(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val uriString: String
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sessionId: String = DEFAULT_SESSION_ID,
    val role: MessageRole,
    val content: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val status: MessageStatus = MessageStatus.COMPLETE,
    val providerId: AiProviderId? = null,
    val modelId: String? = null,
    val isFoundationSimulated: Boolean = false,
    val attachmentSummary: String? = null,
    val errorDetail: String? = null,
    val pipelineTrace: String? = null
) {
    companion object {
        const val DEFAULT_SESSION_ID = "primary-session"
    }
}

enum class MemoryCategory(val label: String) {
    FACT("Fact"),
    PREFERENCE("Preference"),
    SESSION_CONTEXT("Session Context")
}

data class MemoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val category: MemoryCategory,
    val key: String,
    val value: String,
    val isPinned: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

enum class KnowledgeSourceType(val label: String) {
    LOCAL_DOCUMENT("Local Document"),
    ARCHITECTURE_REF("Architecture Ref"),
    EXTERNAL_SLOT("External Connector (Reserved)")
}

data class KnowledgeDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val tags: List<String> = emptyList(),
    val sourceType: KnowledgeSourceType = KnowledgeSourceType.LOCAL_DOCUMENT,
    val updatedAtMs: Long = System.currentTimeMillis()
)

enum class ToolRiskTier(val label: String) {
    READ_ONLY_LOCAL("Read-Only Local"),
    EXTERNAL_READ("External Read (Blocked in Foundation)"),
    MUTATING_ACTION("Mutating Action (Blocked in Foundation)")
}

enum class ToolSource(val label: String) {
    BUILTIN("Built-in Foundation"),
    MCP_SERVER("MCP Server Slot")
}

data class ToolDefinition(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val riskTier: ToolRiskTier,
    val source: ToolSource,
    val requiredPermission: String,
    val inputSchemaJson: String,
    val outputSchemaJson: String,
    val mcpServerId: String? = null
)

enum class McpConnectionState(val label: String) {
    RESERVED_DISCONNECTED("RESERVED — DISCONNECTED"),
    CONNECTING("CONNECTING"),
    CONNECTED("CONNECTED"),
    ERROR("ERROR")
}

data class McpServerSlot(
    val id: String,
    val name: String,
    val transport: String,
    val endpointPlaceholder: String,
    val description: String,
    val state: McpConnectionState = McpConnectionState.RESERVED_DISCONNECTED,
    val exposedToolCount: Int = 0
)

enum class ExecutionStatus(val label: String) {
    PENDING_AUTH("Pending JGE Auth"),
    AUTHORIZED("Authorized"),
    BLOCKED_BY_JGE("Blocked by JGE"),
    RUNNING("Running"),
    SUCCEEDED("Succeeded"),
    FAILED("Failed")
}

data class ExecutionRecord(
    val id: String = UUID.randomUUID().toString(),
    val toolId: String,
    val toolName: String,
    val requestedBy: String,
    val inputSummary: String,
    val status: ExecutionStatus,
    val jgeDecisionReason: String,
    val outputSummary: String? = null,
    val isSimulated: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class ActivityCategory(val label: String) {
    CONVERSATION("Conversation"),
    AGENT_STATE("Agent State"),
    JGE_GOVERNANCE("JGE Boundary"),
    ARL_REASONING("ARL Reasoning"),
    TOOL_REQUEST("Tool Request"),
    EXECUTION("Execution"),
    PROVIDER("Provider"),
    ERROR("Error")
}

data class ActivityEvent(
    val id: String = UUID.randomUUID().toString(),
    val layerNumber: Int,
    val layerName: String,
    val category: ActivityCategory,
    val title: String,
    val detail: String,
    val isSimulated: Boolean,
    val isError: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class AiProviderId(
    val displayName: String,
    val defaultModel: String,
    val availableModels: List<String>,
    val endpointBaseUrl: String,
    val keyHint: String
) {
    GEMINI(
        displayName = "Google Gemini",
        defaultModel = "gemini-2.5-flash",
        availableModels = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.5-flash-lite"
        ),
        endpointBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        keyHint = "AIza..."
    ),
    OPENAI(
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        availableModels = listOf(
            "gpt-4o-mini",
            "gpt-4o",
            "o3-mini"
        ),
        endpointBaseUrl = "https://api.openai.com/v1",
        keyHint = "sk-..."
    ),
    GROQ(
        displayName = "Groq",
        defaultModel = "llama-3.3-70b-versatile",
        availableModels = listOf(
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "mixtral-8x7b-32768"
        ),
        endpointBaseUrl = "https://api.groq.com/openai/v1",
        keyHint = "gsk_..."
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        defaultModel = "openai/gpt-4o-mini",
        availableModels = listOf(
            "openai/gpt-4o-mini",
            "anthropic/claude-3.5-sonnet",
            "google/gemini-2.5-flash",
            "meta-llama/llama-3.3-70b-instruct"
        ),
        endpointBaseUrl = "https://openrouter.ai/api/v1",
        keyHint = "sk-or-..."
    )
}

enum class ProviderConnectionState(val label: String) {
    UNCONFIGURED("Unconfigured"),
    CONFIGURED_UNTESTED("Key Saved (Untested)"),
    TESTING("Testing Connection…"),
    CONNECTED("Connected"),
    AUTH_ERROR("Auth Error"),
    NETWORK_ERROR("Network Error")
}

data class ProviderProfileUi(
    val providerId: AiProviderId,
    val isActive: Boolean,
    val hasApiKey: Boolean,
    val maskedKeyPreview: String?,
    val selectedModel: String,
    val customModelId: String,
    val connectionState: ProviderConnectionState,
    val statusMessage: String? = null,
    val lastCheckedMs: Long? = null
)

data class AgentNotification(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val message: String,
    val isWarning: Boolean = false
)

data class LayerDescriptor(
    val number: Int,
    val name: String,
    val role: String,
    val status: String,
    val isReservedSlot: Boolean = false
)
