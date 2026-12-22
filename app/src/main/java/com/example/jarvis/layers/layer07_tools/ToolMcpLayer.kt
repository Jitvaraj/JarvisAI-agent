package com.example.jarvis.layers.layer07_tools

import com.example.jarvis.core.McpConnectionState
import com.example.jarvis.core.McpServerSlot
import com.example.jarvis.core.ToolDefinition
import com.example.jarvis.core.ToolRiskTier
import com.example.jarvis.core.ToolSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * LAYER 07 — TOOL & MCP LAYER
 *
 * Provides the tool registry, tool schemas, permissions metadata, and modular MCP
 * (Model Context Protocol) integration interfaces for future external tool servers.
 * Note: Tools never execute directly here — all executions are routed through Layer 08
 * and gated by Layer 04 (JGE).
 */

interface McpClientInterface {
    val serverId: String
    suspend fun connect(endpoint: String): Result<Unit>
    suspend fun listTools(): Result<List<ToolDefinition>>
    suspend fun callTool(toolName: String, argumentsJson: String): Result<String>
    suspend fun disconnect()
}

/**
 * Modular MCP placeholder client for future SSE/WebSocket/Stdio MCP servers.
 */
class FoundationMcpClientPlaceholder(
    override val serverId: String
) : McpClientInterface {
    override suspend fun connect(endpoint: String): Result<Unit> =
        Result.failure(
            UnsupportedOperationException(
                "MCP transport is reserved in Foundation Mode. Configure an MCP bridge in future phase."
            )
        )

    override suspend fun listTools(): Result<List<ToolDefinition>> = Result.success(emptyList())

    override suspend fun callTool(toolName: String, argumentsJson: String): Result<String> =
        Result.failure(
            UnsupportedOperationException(
                "MCP tool execution is disabled in Foundation Mode."
            )
        )

    override suspend fun disconnect() = Unit
}

interface ToolRegistry {
    fun observeTools(): Flow<List<ToolDefinition>>
    fun observeMcpSlots(): Flow<List<McpServerSlot>>
    fun getRegisteredTools(): List<ToolDefinition>
    fun findTool(toolId: String): ToolDefinition?
    fun registerTool(tool: ToolDefinition)
    fun registerMcpSlot(slot: McpServerSlot, client: McpClientInterface)
    fun getMcpClient(serverId: String): McpClientInterface?
}

class DefaultToolRegistry : ToolRegistry {

    private val toolsFlow = MutableStateFlow(defaultBuiltInTools())
    private val mcpSlotsFlow = MutableStateFlow(defaultMcpSlots())
    private val mcpClients = mutableMapOf<String, McpClientInterface>(
        "mcp_workspace_slot" to FoundationMcpClientPlaceholder("mcp_workspace_slot"),
        "mcp_filesystem_slot" to FoundationMcpClientPlaceholder("mcp_filesystem_slot"),
        "mcp_web_research_slot" to FoundationMcpClientPlaceholder("mcp_web_research_slot")
    )

    override fun observeTools(): Flow<List<ToolDefinition>> = toolsFlow.asStateFlow()

    override fun observeMcpSlots(): Flow<List<McpServerSlot>> = mcpSlotsFlow.asStateFlow()

    override fun getRegisteredTools(): List<ToolDefinition> = toolsFlow.value

    override fun findTool(toolId: String): ToolDefinition? =
        toolsFlow.value.firstOrNull { it.id == toolId }

    override fun registerTool(tool: ToolDefinition) {
        toolsFlow.value = (toolsFlow.value.filterNot { it.id == tool.id } + tool)
    }

    override fun registerMcpSlot(slot: McpServerSlot, client: McpClientInterface) {
        mcpClients[slot.id] = client
        mcpSlotsFlow.value = (mcpSlotsFlow.value.filterNot { it.id == slot.id } + slot)
    }

    override fun getMcpClient(serverId: String): McpClientInterface? = mcpClients[serverId]

    private fun defaultBuiltInTools(): List<ToolDefinition> = listOf(
        ToolDefinition(
            id = "device_time_inspector",
            name = "Device Clock Inspector",
            description = "Reads local device timestamp and timezone without external network calls.",
            category = "Local Telemetry",
            riskTier = ToolRiskTier.READ_ONLY_LOCAL,
            source = ToolSource.BUILTIN,
            requiredPermission = "foundation.local.clock.read",
            inputSchemaJson = """{"type":"object","properties":{"format":{"type":"string","enum":["iso8601","readable"]}}}""",
            outputSchemaJson = """{"type":"object","properties":{"localTime":{"type":"string"},"timezone":{"type":"string"}}}"""
        ),
        ToolDefinition(
            id = "system_diagnostic_tool",
            name = "Foundation Layer Diagnostic",
            description = "Inspects active 10-layer pipeline status, JGE/ARL slot state, and local storage health.",
            category = "Architecture",
            riskTier = ToolRiskTier.READ_ONLY_LOCAL,
            source = ToolSource.BUILTIN,
            requiredPermission = "foundation.architecture.inspect",
            inputSchemaJson = """{"type":"object","properties":{"includeMemoryStats":{"type":"boolean"}}}""",
            outputSchemaJson = """{"type":"object","properties":{"layersActive":{"type":"integer"},"jgeStatus":{"type":"string"},"arlStatus":{"type":"string"}}}"""
        ),
        ToolDefinition(
            id = "memory_query_tool",
            name = "Memory Context Lookup",
            description = "Queries Layer 06 local memory records matching a topic keyword.",
            category = "Memory",
            riskTier = ToolRiskTier.READ_ONLY_LOCAL,
            source = ToolSource.BUILTIN,
            requiredPermission = "foundation.memory.read",
            inputSchemaJson = """{"type":"object","required":["query"],"properties":{"query":{"type":"string"}}}""",
            outputSchemaJson = """{"type":"object","properties":{"matchCount":{"type":"integer"},"summary":{"type":"string"}}}"""
        ),
        ToolDefinition(
            id = "mcp_workspace_email_draft",
            name = "Workspace Action (MCP Slot)",
            description = "Reserved MCP capability for external workspace automation. Strictly blocked in Foundation Mode.",
            category = "External MCP",
            riskTier = ToolRiskTier.MUTATING_ACTION,
            source = ToolSource.MCP_SERVER,
            requiredPermission = "jge.external.workspace.write",
            inputSchemaJson = """{"type":"object","required":["action","target"],"properties":{"action":{"type":"string"},"target":{"type":"string"}}}""",
            outputSchemaJson = """{"type":"object","properties":{"status":{"type":"string"}}}""",
            mcpServerId = "mcp_workspace_slot"
        ),
        ToolDefinition(
            id = "mcp_remote_fetch",
            name = "External Web Fetch (MCP Slot)",
            description = "Reserved external network tool via MCP bridge. Blocked until full JGE policy engine is integrated.",
            category = "External MCP",
            riskTier = ToolRiskTier.EXTERNAL_READ,
            source = ToolSource.MCP_SERVER,
            requiredPermission = "jge.external.network.read",
            inputSchemaJson = """{"type":"object","required":["url"],"properties":{"url":{"type":"string"}}}""",
            outputSchemaJson = """{"type":"object","properties":{"content":{"type":"string"}}}""",
            mcpServerId = "mcp_web_research_slot"
        )
    )

    private fun defaultMcpSlots(): List<McpServerSlot> = listOf(
        McpServerSlot(
            id = "mcp_workspace_slot",
            name = "Workspace MCP Bridge",
            transport = "SSE / HTTPS (Reserved)",
            endpointPlaceholder = "https://mcp.internal.example/workspace",
            description = "Future Model Context Protocol connector for calendar, mail, and task automation.",
            state = McpConnectionState.RESERVED_DISCONNECTED,
            exposedToolCount = 1
        ),
        McpServerSlot(
            id = "mcp_filesystem_slot",
            name = "Scoped Document MCP",
            transport = "SAF / Local Bridge (Reserved)",
            endpointPlaceholder = "local://saf-document-bridge",
            description = "Future user-consented document sandbox connector via Storage Access Framework.",
            state = McpConnectionState.RESERVED_DISCONNECTED,
            exposedToolCount = 0
        ),
        McpServerSlot(
            id = "mcp_web_research_slot",
            name = "Web Intelligence MCP",
            transport = "Streamable HTTP (Reserved)",
            endpointPlaceholder = "https://mcp.internal.example/search",
            description = "Future audited web retrieval MCP server gated by JGE outbound policy.",
            state = McpConnectionState.RESERVED_DISCONNECTED,
            exposedToolCount = 1
        )
    )
}
