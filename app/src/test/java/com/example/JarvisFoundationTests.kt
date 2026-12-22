package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.jarvis.core.ActivityEvent
import com.example.jarvis.core.AiProviderId
import com.example.jarvis.core.ChatMessage
import com.example.jarvis.core.ExecutionStatus
import com.example.jarvis.core.KnowledgeDocument
import com.example.jarvis.core.MemoryCategory
import com.example.jarvis.core.MemoryEntry
import com.example.jarvis.core.MessageRole
import com.example.jarvis.core.MessageStatus
import com.example.jarvis.core.ProviderConnectionState
import com.example.jarvis.layers.layer02_interaction.DefaultInteractionGateway
import com.example.jarvis.layers.layer02_interaction.ValidatedInteraction
import com.example.jarvis.layers.layer03_agent.AgentObservabilitySink
import com.example.jarvis.layers.layer03_agent.JarvisAgentCore
import com.example.jarvis.layers.layer03_agent.ProviderStreamChunk
import com.example.jarvis.layers.layer04_jge.FoundationJgeStub
import com.example.jarvis.layers.layer04_jge.JgeActionApprovalRequest
import com.example.jarvis.layers.layer04_jge.JgeActionApprovalResult
import com.example.jarvis.layers.layer04_jge.JgeAuthorizationToken
import com.example.jarvis.layers.layer04_jge.JgeDecisionOutcome
import com.example.jarvis.layers.layer04_jge.JgeExecutionIntent
import com.example.jarvis.layers.layer04_jge.JgeGovernanceEngine
import com.example.jarvis.layers.layer04_jge.JgePermissionDecision
import com.example.jarvis.layers.layer04_jge.JgePermissionRequest
import com.example.jarvis.layers.layer04_jge.JgePolicyConfig
import com.example.jarvis.layers.layer05_arl.ArlContextFrame
import com.example.jarvis.layers.layer05_arl.ArlExecutionPlan
import com.example.jarvis.layers.layer05_arl.ArlReasoningEngine
import com.example.jarvis.layers.layer05_arl.ArlReasoningRequest
import com.example.jarvis.layers.layer05_arl.ArlSubTask
import com.example.jarvis.layers.layer05_arl.ArlTaskGraph
import com.example.jarvis.layers.layer05_arl.ArlVerificationResult
import com.example.jarvis.layers.layer05_arl.FoundationArlStub
import com.example.jarvis.layers.layer07_tools.DefaultToolRegistry
import com.example.jarvis.layers.layer08_execution.FoundationSafeToolHandler
import com.example.jarvis.layers.layer08_execution.JgeGatedExecutionCoordinator
import com.example.jarvis.layers.layer10_infrastructure.db.JarvisDatabase
import com.example.jarvis.layers.layer10_infrastructure.providers.AiProviderAdapter
import com.example.jarvis.layers.layer10_infrastructure.providers.AiProviderRouter
import com.example.jarvis.layers.layer10_infrastructure.providers.ConnectionTestResult
import com.example.jarvis.layers.layer10_infrastructure.repositories.ActivityObservabilityBus
import com.example.jarvis.layers.layer10_infrastructure.repositories.RoomExecutionLogStore
import com.example.jarvis.layers.layer10_infrastructure.repositories.RoomKnowledgeManager
import com.example.jarvis.layers.layer10_infrastructure.repositories.RoomMemoryManager
import com.example.jarvis.layers.layer10_infrastructure.security.InMemoryTestCipher
import com.example.jarvis.layers.layer10_infrastructure.security.SecureProviderKeyStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JarvisArchitectureAndLayerTests {

    private lateinit var context: Context
    private lateinit var db: JarvisDatabase
    private lateinit var observability: ActivityObservabilityBus
    private lateinit var memoryManager: RoomMemoryManager
    private lateinit var knowledgeManager: RoomKnowledgeManager
    private lateinit var secretStore: SecureProviderKeyStore

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, JarvisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        observability = ActivityObservabilityBus(db.activityEventDao())
        memoryManager = RoomMemoryManager(db.messageDao(), db.memoryDao(), db.preferenceDao())
        knowledgeManager = RoomKnowledgeManager(db.knowledgeDao())
        secretStore = SecureProviderKeyStore(context, InMemoryTestCipher())
        AiProviderId.entries.forEach { secretStore.clearApiKey(it) }
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `layer02 interaction validates empty input, slash commands, and normal prompts`() = runTest {
        val logged = mutableListOf<ActivityEvent>()
        val gateway = DefaultInteractionGateway { logged.add(it) }

        val invalid = gateway.validateAndSubmit("   ")
        assertTrue(invalid is ValidatedInteraction.ValidationError)

        val slash = gateway.validateAndSubmit("/status now")
        assertTrue(slash is ValidatedInteraction.SlashCommand)
        assertEquals("/status", (slash as ValidatedInteraction.SlashCommand).command)

        val valid = gateway.validateAndSubmit("Analyze telemetry")
        assertTrue(valid is ValidatedInteraction.PromptSubmission)
        assertEquals("Analyze telemetry", (valid as ValidatedInteraction.PromptSubmission).normalizedText)
        assertEquals(2, logged.size)
    }

    @Test
    fun `layer06 memory and layer09 knowledge remain strictly independent`() = runTest {
        memoryManager.saveMemory(
            MemoryEntry(category = MemoryCategory.FACT, key = "operator_role", value = "Lead Architect", isPinned = true)
        )
        knowledgeManager.addDocument(
            KnowledgeDocument(title = "Protocol Spec", content = "JGE governs execution tokens.", tags = listOf("jge"))
        )

        val memHits = memoryManager.retrieveRelevantMemories("Architect")
        val docHits = knowledgeManager.searchDocuments("tokens")

        assertEquals(1, memHits.size)
        assertEquals("Lead Architect", memHits.first().value)
        assertEquals(1, docHits.size)
        assertEquals("Protocol Spec", docHits.first().title)
        assertTrue(knowledgeManager.searchDocuments("Architect").isEmpty())
    }

    @Test
    fun `layer04 JGE strictly blocks mutating external tools while permitting read-only local foundation tools`() = runTest {
        val jge = FoundationJgeStub()
        val registry = DefaultToolRegistry()
        val execStore = RoomExecutionLogStore(db.executionLogDao(), observability)
        val coordinator = JgeGatedExecutionCoordinator(
            jgeAuthorizer = jge,
            logStore = execStore,
            safeToolHandler = FoundationSafeToolHandler { "Diag OK" }
        )

        val safeTool = registry.findTool("device_time_inspector")!!
        val safeResult = coordinator.executeTool(safeTool, "check time", "unit_test")
        assertEquals(ExecutionStatus.SUCCEEDED, safeResult.status)
        assertNotNull(safeResult.outputSummary)

        val blockedTool = registry.findTool("mcp_workspace_email_draft")!!
        val blockedResult = coordinator.executeTool(blockedTool, "send email", "unit_test")
        assertEquals(ExecutionStatus.BLOCKED_BY_JGE, blockedResult.status)
        assertTrue(blockedResult.jgeDecisionReason.contains("Blocked by JGE"))
    }

    @Test
    fun `provider configuration encrypts keys, switches providers, and surfaces API errors cleanly`() = runTest {
        val fakeAdapters = mapOf(
            AiProviderId.GEMINI to FakeAdapter(
                id = AiProviderId.GEMINI,
                testResult = ConnectionTestResult.Success("Gemini connected"),
                streamChunks = listOf("Hello ", "from Gemini")
            ),
            AiProviderId.OPENAI to FakeAdapter(
                id = AiProviderId.OPENAI,
                testResult = ConnectionTestResult.AuthFailure("HTTP 401: Invalid OpenAI key"),
                streamError = IOException("HTTP 401: Unauthorized")
            ),
            AiProviderId.GROQ to FakeAdapter(AiProviderId.GROQ, ConnectionTestResult.Success("Groq OK")),
            AiProviderId.OPENROUTER to FakeAdapter(AiProviderId.OPENROUTER, ConnectionTestResult.Success("OR OK"))
        )

        val router = AiProviderRouter(secretStore, observability, fakeAdapters)
        router.saveApiKey(AiProviderId.GEMINI, "AIzaTestSecretKey1234")
        assertTrue(secretStore.hasApiKey(AiProviderId.GEMINI))
        assertEquals("AIza••••1234", secretStore.getMaskedPreview(AiProviderId.GEMINI))

        router.testConnection(AiProviderId.GEMINI)
        val geminiProfile = router.profiles.value.first { it.providerId == AiProviderId.GEMINI }
        assertEquals(ProviderConnectionState.CONNECTED, geminiProfile.connectionState)

        router.selectProvider(AiProviderId.OPENAI)
        router.saveApiKey(AiProviderId.OPENAI, "sk-bad-key")
        router.testConnection(AiProviderId.OPENAI)
        val openAiProfile = router.profiles.value.first { it.providerId == AiProviderId.OPENAI }
        assertEquals(ProviderConnectionState.AUTH_ERROR, openAiProfile.connectionState)
    }

    @Test
    fun `JGE and ARL slots can be replaced independently without changing AgentCore`() = runTest {
        val customJge = object : JgeGovernanceEngine {
            override val slotStatus = "CUSTOM_TEST_JGE"
            override suspend fun checkPermission(request: JgePermissionRequest) =
                JgePermissionDecision(JgeDecisionOutcome.APPROVED, "Custom JGE approved", isSimulatedFoundationCheck = false)
            override suspend fun requestApproval(request: JgeActionApprovalRequest) =
                JgeActionApprovalResult(true, JgeDecisionOutcome.APPROVED, "Approved", isSimulatedFoundationCheck = false)
            override fun getPolicyConfig() = JgePolicyConfig()
            override fun updatePolicyConfig(config: JgePolicyConfig) {}
            override suspend fun authorizeExecution(intent: JgeExecutionIntent) =
                JgePermissionDecision(JgeDecisionOutcome.APPROVED, "Approved", false) to
                    JgeAuthorizationToken("tok", intent.tool.id, 0L, Long.MAX_VALUE, "TEST", false)
            override fun verifyToken(token: JgeAuthorizationToken?, expectedToolId: String) = true
        }

        val customArl = object : ArlReasoningEngine {
            override val slotStatus = "CUSTOM_TEST_ARL"
            override suspend fun decompose(request: ArlReasoningRequest) =
                ArlTaskGraph("custom", listOf(ArlSubTask("s1", "custom step", false, false)), isFoundationPassthrough = false)
            override suspend fun processContext(request: ArlReasoningRequest, memories: List<MemoryEntry>, knowledge: List<KnowledgeDocument>) =
                ArlContextFrame(memories, knowledge, "custom context")
            override suspend fun createPlan(taskGraph: ArlTaskGraph, contextFrame: ArlContextFrame, availableTools: List<com.example.jarvis.core.ToolDefinition>) =
                ArlExecutionPlan("p1", listOf("s1"), emptyList(), "custom directive", isFoundationPassthrough = false)
            override suspend fun verifyResponse(plan: ArlExecutionPlan, candidateResponse: String) =
                ArlVerificationResult(true, "verified", isFoundationPassthrough = false)
        }

        val fakeAdapter = FakeAdapter(
            id = AiProviderId.GROQ,
            testResult = ConnectionTestResult.Success("OK"),
            streamChunks = listOf("Custom ", "protocol ", "ready.")
        )
        val router = AiProviderRouter(secretStore, observability, mapOf(AiProviderId.GROQ to fakeAdapter))
        router.selectProvider(AiProviderId.GROQ)
        router.saveApiKey(AiProviderId.GROQ, "gsk_test_12345678")

        val registry = DefaultToolRegistry()
        val coordinator = JgeGatedExecutionCoordinator(
            jgeAuthorizer = customJge,
            logStore = RoomExecutionLogStore(db.executionLogDao(), observability),
            safeToolHandler = FoundationSafeToolHandler { "ok" }
        )

        val core = JarvisAgentCore(
            jgeEngine = customJge,
            arlEngine = customArl,
            memoryManager = memoryManager,
            toolRegistry = registry,
            executionCoordinator = coordinator,
            knowledgeManager = knowledgeManager,
            aiProviderGateway = router,
            observability = observability
        )

        core.processPrompt("Hello Jarvis", emptyList())
        val msgs = memoryManager.observeMessages().first()
        val jarvisReply = msgs.last { it.role == MessageRole.JARVIS }
        assertEquals(MessageStatus.COMPLETE, jarvisReply.status)
        assertEquals("Custom protocol ready.", jarvisReply.content)
        assertFalse(jarvisReply.isFoundationSimulated)
    }

    @Test
    fun `agent core handles provider failure cleanly and supports retry`() = runTest {
        var shouldFail = true
        val flakyAdapter = object : AiProviderAdapter {
            override val providerId = AiProviderId.OPENAI
            override suspend fun testConnection(apiKey: String, modelId: String) =
                ConnectionTestResult.Success("OK")
            override fun streamChat(
                apiKey: String,
                modelId: String,
                systemPrompt: String,
                history: List<ChatMessage>,
                userPrompt: String
            ): Flow<ProviderStreamChunk> = flow {
                if (shouldFail) throw IOException("Simulated 503 overload")
                emit(ProviderStreamChunk.Delta("Recovered reply"))
                emit(ProviderStreamChunk.Completed("Recovered reply"))
            }
        }
        val router = AiProviderRouter(secretStore, observability, mapOf(AiProviderId.OPENAI to flakyAdapter))
        router.selectProvider(AiProviderId.OPENAI)
        router.saveApiKey(AiProviderId.OPENAI, "sk-test-retry-1234")

        val jge = FoundationJgeStub()
        val core = JarvisAgentCore(
            jgeEngine = jge,
            arlEngine = FoundationArlStub(),
            memoryManager = memoryManager,
            toolRegistry = DefaultToolRegistry(),
            executionCoordinator = JgeGatedExecutionCoordinator(
                jge,
                RoomExecutionLogStore(db.executionLogDao(), observability),
                FoundationSafeToolHandler { "ok" }
            ),
            knowledgeManager = knowledgeManager,
            aiProviderGateway = router,
            observability = observability
        )

        core.processPrompt("Trigger failure", emptyList())
        val afterFail = memoryManager.observeMessages().first().last()
        assertEquals(MessageStatus.ERROR, afterFail.status)
        assertNotNull(afterFail.errorDetail)

        shouldFail = false
        core.retryMessage(afterFail.id)
        val afterRetry = memoryManager.observeMessages().first().last()
        assertEquals(MessageStatus.COMPLETE, afterRetry.status)
        assertEquals("Recovered reply", afterRetry.content)
        assertNull(afterRetry.errorDetail)
    }

    private class FakeAdapter(
        private val id: AiProviderId,
        private val testResult: ConnectionTestResult,
        private val streamChunks: List<String> = listOf("OK"),
        private val streamError: Throwable? = null
    ) : AiProviderAdapter {
        override val providerId: AiProviderId = id
        override suspend fun testConnection(apiKey: String, modelId: String): ConnectionTestResult = testResult
        override fun streamChat(
            apiKey: String,
            modelId: String,
            systemPrompt: String,
            history: List<ChatMessage>,
            userPrompt: String
        ): Flow<ProviderStreamChunk> = flow {
            if (streamError != null) throw streamError
            val sb = StringBuilder()
            for (c in streamChunks) {
                sb.append(c)
                emit(ProviderStreamChunk.Delta(c))
            }
            emit(ProviderStreamChunk.Completed(sb.toString()))
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JarvisUiNavigationAndScreenTests {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `all five screens navigate cleanly and foundation chat renders`() {
        composeRule.waitForIdle()

        // Home / Agent screen visible without API key
        composeRule.onNodeWithTag("chat_input").assertIsDisplayed()
        composeRule.onNodeWithTag("mic_button").assertIsDisplayed()
        composeRule.onNodeWithTag("attach_button").assertIsDisplayed()

        // Send a /status command
        composeRule.onNodeWithTag("chat_input").performTextInput("/status")
        composeRule.onNodeWithTag("send_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("JARVIS Core Diagnostics", substring = true).assertIsDisplayed()

        // Navigate to Memory
        composeRule.onNodeWithTag("nav_memory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_memory_context").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_knowledge_store").performClick()
        composeRule.waitForIdle()

        // Navigate to Tools & verify JGE boundary test
        composeRule.onNodeWithTag("nav_tools").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tool_card_device_time_inspector").assertIsDisplayed()

        // Navigate to Activity
        composeRule.onNodeWithTag("nav_activity").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("activity_filter_ALL").assertIsDisplayed()

        // Navigate to Settings & check 4 providers
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("provider_chip_GEMINI").assertIsDisplayed()
        composeRule.onNodeWithTag("provider_chip_OPENAI").assertIsDisplayed()
        composeRule.onNodeWithTag("provider_chip_GROQ").assertIsDisplayed()
        composeRule.onNodeWithTag("provider_chip_OPENROUTER").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h1200dp")
    fun `tablet layout renders cleanly with NavigationRail`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_agent").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_input").assertIsDisplayed()
    }
}
