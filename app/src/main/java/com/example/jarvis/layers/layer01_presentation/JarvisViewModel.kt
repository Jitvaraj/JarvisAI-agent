package com.example.jarvis.layers.layer01_presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jarvis.core.ActivityCategory
import com.example.jarvis.core.ActivityEvent
import com.example.jarvis.core.AgentNotification
import com.example.jarvis.core.AgentProcessingState
import com.example.jarvis.core.AiProviderId
import com.example.jarvis.core.ChatMessage
import com.example.jarvis.core.ExecutionRecord
import com.example.jarvis.core.KnowledgeDocument
import com.example.jarvis.core.KnowledgeSourceType
import com.example.jarvis.core.LayerDescriptor
import com.example.jarvis.core.McpServerSlot
import com.example.jarvis.core.MemoryCategory
import com.example.jarvis.core.MemoryEntry
import com.example.jarvis.core.ProviderProfileUi
import com.example.jarvis.core.ToolDefinition
import com.example.jarvis.core.UserAttachment
import com.example.jarvis.di.JarvisContainer
import com.example.jarvis.layers.layer02_interaction.ValidatedInteraction
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * LAYER 01 — PRESENTATION STATE & VIEWMODEL
 *
 * Strictly decoupled from AI provider HTTP logic and SQL schemas.
 * All user prompts enter through Layer 02 (InteractionGateway) before reaching Layer 03 (AgentCore).
 */
class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val container = JarvisContainer.getInstance(application)
    private val interactionGateway = container.interactionGateway
    private val agentCore = container.agentCore
    private val memoryManager = container.memoryManager
    private val knowledgeManager = container.knowledgeManager
    private val toolRegistry = container.toolRegistry
    private val executionCoordinator = container.executionCoordinator
    private val aiProviderRouter = container.aiProviderRouter
    private val observabilityBus = container.observabilityBus

    private var activeGenerationJob: Job? = null

    val processingState: StateFlow<AgentProcessingState> = agentCore.processingState
    val pendingAttachments: StateFlow<List<UserAttachment>> = interactionGateway.pendingAttachments
    val providerProfiles: StateFlow<List<ProviderProfileUi>> = aiProviderRouter.profiles

    val messages: StateFlow<List<ChatMessage>> = memoryManager.observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val memories: StateFlow<List<MemoryEntry>> = memoryManager.observeMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<Map<String, String>> = memoryManager.observePreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val knowledgeDocs: StateFlow<List<KnowledgeDocument>> = knowledgeManager.observeDocuments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val registeredTools: StateFlow<List<ToolDefinition>> = toolRegistry.observeTools()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mcpSlots: StateFlow<List<McpServerSlot>> = toolRegistry.observeMcpSlots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val executionLogs: StateFlow<List<ExecutionRecord>> = executionCoordinator.observeExecutionLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activityEvents: StateFlow<List<ActivityEvent>> = observabilityBus.observeEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val architectureOverview: List<LayerDescriptor> = container.getArchitectureOverview()

    private val _uiMessages = MutableSharedFlow<AgentNotification>(extraBufferCapacity = 16)
    val uiNotifications: SharedFlow<AgentNotification> = _uiMessages.asSharedFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    init {
        viewModelScope.launch {
            knowledgeManager.seedFoundationKnowledgeIfEmpty()
            observabilityBus.logEvent(
                ActivityEvent(
                    layerNumber = 3,
                    layerName = "Agent Core",
                    category = ActivityCategory.AGENT_STATE,
                    title = "JARVIS Foundation Initialized",
                    detail = "10 architectural layers online. JGE & ARL slots active in Foundation Mode.",
                    isSimulated = true
                )
            )
        }
        viewModelScope.launch {
            interactionGateway.notifications.collect { note ->
                _uiMessages.emit(note)
            }
        }
    }

    fun updateInputText(text: String) {
        _inputText.value = text
    }

    fun submitUserInput() {
        val raw = _inputText.value
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            when (val validated = interactionGateway.validateAndSubmit(raw)) {
                is ValidatedInteraction.ValidationError -> {
                    _uiMessages.emit(
                        AgentNotification(
                            title = "Input Validation",
                            message = validated.reason,
                            isWarning = true
                        )
                    )
                }
                is ValidatedInteraction.SlashCommand -> {
                    _inputText.value = ""
                    agentCore.handleSlashCommand(validated.command, validated.argument)
                }
                is ValidatedInteraction.PromptSubmission -> {
                    _inputText.value = ""
                    agentCore.processPrompt(validated.normalizedText, validated.attachments)
                }
            }
        }
    }

    fun cancelActiveGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
    }

    fun retryFailedMessage(messageId: String) {
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            agentCore.retryMessage(messageId)
        }
    }

    fun clearSessionConversation() {
        viewModelScope.launch {
            memoryManager.clearSessionMessages()
        }
    }

    fun addAttachment(attachment: UserAttachment) {
        interactionGateway.addAttachment(attachment)
    }

    fun removeAttachment(attachmentId: String) {
        interactionGateway.removeAttachment(attachmentId)
    }

    fun triggerVoicePlaceholder() {
        viewModelScope.launch {
            interactionGateway.triggerVoicePlaceholder()
        }
    }

    // Layer 06 Memory Operations
    fun saveMemoryEntry(key: String, value: String, category: MemoryCategory, pinned: Boolean) {
        if (key.isBlank() || value.isBlank()) return
        viewModelScope.launch {
            memoryManager.saveMemory(
                MemoryEntry(
                    category = category,
                    key = key.trim(),
                    value = value.trim(),
                    isPinned = pinned
                )
            )
            if (category == MemoryCategory.PREFERENCE) {
                memoryManager.setPreference(key.trim(), value.trim())
            }
            observabilityBus.logEvent(
                ActivityEvent(
                    layerNumber = 6,
                    layerName = "Memory Layer",
                    category = ActivityCategory.CONVERSATION,
                    title = "Memory Stored: ${key.trim()}",
                    detail = "Saved ${category.label} locally in Room.",
                    isSimulated = false
                )
            )
        }
    }

    fun toggleMemoryPin(id: String, pinned: Boolean) {
        viewModelScope.launch {
            memoryManager.togglePinMemory(id, pinned)
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            memoryManager.deleteMemory(id)
        }
    }

    // Layer 09 Knowledge Operations (strictly independent from Memory)
    fun addKnowledgeDocument(title: String, content: String, tagsRaw: String) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            knowledgeManager.addDocument(
                KnowledgeDocument(
                    title = title.trim(),
                    content = content.trim(),
                    tags = tags,
                    sourceType = KnowledgeSourceType.LOCAL_DOCUMENT
                )
            )
            observabilityBus.logEvent(
                ActivityEvent(
                    layerNumber = 9,
                    layerName = "Knowledge Layer",
                    category = ActivityCategory.CONVERSATION,
                    title = "Knowledge Added: ${title.trim()}",
                    detail = "Indexed independent local document (${content.length} chars).",
                    isSimulated = false
                )
            )
        }
    }

    fun deleteKnowledgeDocument(id: String) {
        viewModelScope.launch {
            knowledgeManager.deleteDocument(id)
        }
    }

    // Layer 07 & Layer 08 Tool Execution Boundary Test
    fun testToolBoundary(tool: ToolDefinition) {
        viewModelScope.launch {
            val record = executionCoordinator.executeTool(
                tool = tool,
                inputSummary = "Manual boundary check from Tools inspector",
                requestedBy = "layer01_tools_ui"
            )
            _uiMessages.emit(
                AgentNotification(
                    title = "${tool.name}: ${record.status.label}",
                    message = record.outputSummary ?: record.jgeDecisionReason,
                    isWarning = record.status != com.example.jarvis.core.ExecutionStatus.SUCCEEDED
                )
            )
        }
    }

    fun clearActivityLog() {
        viewModelScope.launch {
            observabilityBus.clearEvents()
        }
    }

    // Layer 10 Provider Management
    fun selectProvider(providerId: AiProviderId) {
        viewModelScope.launch {
            aiProviderRouter.selectProvider(providerId)
        }
    }

    fun selectModel(providerId: AiProviderId, modelId: String) {
        if (modelId.isBlank()) return
        viewModelScope.launch {
            aiProviderRouter.selectModel(providerId, modelId.trim())
        }
    }

    fun saveApiKey(providerId: AiProviderId, rawKey: String) {
        if (rawKey.isBlank()) return
        viewModelScope.launch {
            aiProviderRouter.saveApiKey(providerId, rawKey)
            _uiMessages.emit(
                AgentNotification(
                    title = "${providerId.displayName} Key Encrypted",
                    message = "Stored locally via Android Keystore AES-256-GCM."
                )
            )
        }
    }

    fun clearApiKey(providerId: AiProviderId) {
        viewModelScope.launch {
            aiProviderRouter.clearApiKey(providerId)
        }
    }

    fun testProviderConnection(providerId: AiProviderId) {
        viewModelScope.launch {
            aiProviderRouter.testConnection(providerId)
        }
    }
}
