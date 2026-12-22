package com.example.jarvis.di

import android.content.Context
import com.example.jarvis.core.LayerDescriptor
import com.example.jarvis.layers.layer02_interaction.DefaultInteractionGateway
import com.example.jarvis.layers.layer02_interaction.InteractionGateway
import com.example.jarvis.layers.layer03_agent.AgentCore
import com.example.jarvis.layers.layer03_agent.JarvisAgentCore
import com.example.jarvis.layers.layer04_jge.FoundationJgeStub
import com.example.jarvis.layers.layer04_jge.JgeGovernanceEngine
import com.example.jarvis.layers.layer05_arl.ArlReasoningEngine
import com.example.jarvis.layers.layer05_arl.FoundationArlStub
import com.example.jarvis.layers.layer06_memory.MemoryManager
import com.example.jarvis.layers.layer07_tools.DefaultToolRegistry
import com.example.jarvis.layers.layer07_tools.ToolRegistry
import com.example.jarvis.layers.layer08_execution.ExecutionCoordinator
import com.example.jarvis.layers.layer08_execution.FoundationSafeToolHandler
import com.example.jarvis.layers.layer08_execution.JgeGatedExecutionCoordinator
import com.example.jarvis.layers.layer09_knowledge.KnowledgeManager
import com.example.jarvis.layers.layer10_infrastructure.db.JarvisDatabase
import com.example.jarvis.layers.layer10_infrastructure.providers.AiProviderRouter
import com.example.jarvis.layers.layer10_infrastructure.repositories.ActivityObservabilityBus
import com.example.jarvis.layers.layer10_infrastructure.repositories.RoomExecutionLogStore
import com.example.jarvis.layers.layer10_infrastructure.repositories.RoomKnowledgeManager
import com.example.jarvis.layers.layer10_infrastructure.repositories.RoomMemoryManager
import com.example.jarvis.layers.layer10_infrastructure.security.SecureProviderKeyStore

/**
 * Clean constructor-injection service locator wiring all 10 JARVIS architectural layers.
 * Replacing Layer 04 (JGE) or Layer 05 (ARL) requires changing only the single slot
 * instantiation below without touching UI, Agent Core, or Execution logic.
 */
class JarvisContainer(context: Context) {

    private val database: JarvisDatabase = JarvisDatabase.getInstance(context)

    // Layer 10 — Infrastructure & Observability
    val observabilityBus: ActivityObservabilityBus = ActivityObservabilityBus(database.activityEventDao())
    val secretStore: SecureProviderKeyStore = SecureProviderKeyStore(context)
    val aiProviderRouter: AiProviderRouter = AiProviderRouter(
        secretStore = secretStore,
        observability = observabilityBus
    )

    // Layer 06 — Memory & Context (Local-first Room)
    val memoryManager: MemoryManager = RoomMemoryManager(
        messageDao = database.messageDao(),
        memoryDao = database.memoryDao(),
        preferenceDao = database.preferenceDao()
    )

    // Layer 09 — Knowledge (Independent from Memory)
    val knowledgeManager: KnowledgeManager = RoomKnowledgeManager(
        knowledgeDao = database.knowledgeDao()
    )

    // Layer 04 — JGE Integration Slot (RESERVED — Replace independently)
    val jgeEngine: JgeGovernanceEngine = FoundationJgeStub()

    // Layer 05 — ARL Integration Slot (RESERVED — Replace independently)
    val arlEngine: ArlReasoningEngine = FoundationArlStub()

    // Layer 07 — Tool & MCP Registry
    val toolRegistry: ToolRegistry = DefaultToolRegistry()

    // Layer 08 — Execution Layer (Strictly gated by Layer 04 JGE)
    private val executionLogStore = RoomExecutionLogStore(
        executionLogDao = database.executionLogDao(),
        observabilitySink = observabilityBus
    )

    private val safeToolHandler = FoundationSafeToolHandler(
        diagnosticProvider = {
            val provider = aiProviderRouter.getActiveDescriptor()
            "10 Layers Active | JGE: ${jgeEngine.slotStatus} | ARL: ${arlEngine.slotStatus} | " +
                "Tools: ${toolRegistry.getRegisteredTools().size} | Provider: ${provider.providerId.displayName}"
        }
    )

    val executionCoordinator: ExecutionCoordinator = JgeGatedExecutionCoordinator(
        jgeAuthorizer = jgeEngine,
        logStore = executionLogStore,
        safeToolHandler = safeToolHandler
    )

    // Layer 03 — Agent Core
    val agentCore: AgentCore = JarvisAgentCore(
        jgeEngine = jgeEngine,
        arlEngine = arlEngine,
        memoryManager = memoryManager,
        toolRegistry = toolRegistry,
        executionCoordinator = executionCoordinator,
        knowledgeManager = knowledgeManager,
        aiProviderGateway = aiProviderRouter,
        observability = observabilityBus
    )

    // Layer 02 — Interaction Layer
    val interactionGateway: InteractionGateway = DefaultInteractionGateway(
        onLogActivity = { event -> observabilityBus.logEvent(event) }
    )

    fun getArchitectureOverview(): List<LayerDescriptor> = listOf(
        LayerDescriptor(1, "Presentation Layer", "Compose UI, Holographic Orb, Navigation", "Active"),
        LayerDescriptor(2, "Interaction Layer", "Input validation, commands, attachments, voice slot", "Active"),
        LayerDescriptor(3, "Agent Core", "Task lifecycle & cross-layer orchestration", "Active"),
        LayerDescriptor(4, "JGE Integration Slot", "Governance, permissions & execution boundary", jgeEngine.slotStatus, isReservedSlot = true),
        LayerDescriptor(5, "ARL Integration Slot", "Decomposition, planning & verification", arlEngine.slotStatus, isReservedSlot = true),
        LayerDescriptor(6, "Memory & Context Layer", "Local-first session history, facts & preferences", "Active (Room)"),
        LayerDescriptor(7, "Tool & MCP Layer", "Tool schemas, discovery & MCP server slots", "Active (Foundation)"),
        LayerDescriptor(8, "Execution Layer", "JGE-gated execution lifecycle & audit logs", "Gated (JGE)"),
        LayerDescriptor(9, "Knowledge Layer", "Independent document storage & retrieval", "Active (Room)"),
        LayerDescriptor(10, "Infrastructure Layer", "Keystore, Room DB, OkHttp SSE provider adapters", "Active")
    )

    companion object {
        @Volatile
        private var INSTANCE: JarvisContainer? = null

        fun getInstance(context: Context): JarvisContainer =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: JarvisContainer(context.applicationContext).also { INSTANCE = it }
            }
    }
}
