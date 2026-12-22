package com.example.jarvis.layers.layer08_execution

import com.example.jarvis.core.ActivityCategory
import com.example.jarvis.core.ActivityEvent
import com.example.jarvis.core.ExecutionRecord
import com.example.jarvis.core.ExecutionStatus
import com.example.jarvis.core.ToolDefinition
import com.example.jarvis.layers.layer04_jge.JgeExecutionAuthorizer
import com.example.jarvis.layers.layer04_jge.JgeExecutionIntent
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * LAYER 08 — EXECUTION LAYER
 *
 * Manages approved actions, execution lifecycle, result handling, error handling,
 * and execution logs.
 *
 * SECURITY INVARIANT:
 * Every execution attempt MUST pass through Layer 04 (JGE) authorization boundary
 * and present a verified JgeAuthorizationToken. Arbitrary or unauthorized execution
 * is strictly forbidden.
 */

interface ExecutionLogStore {
    fun observeExecutionLogs(): Flow<List<ExecutionRecord>>
    suspend fun recordExecution(record: ExecutionRecord)
    suspend fun logObservability(event: ActivityEvent)
}

interface LocalReadOnlyToolHandler {
    suspend fun runSafeLocalTool(tool: ToolDefinition, inputSummary: String): String
}

interface ExecutionCoordinator {
    fun observeExecutionLogs(): Flow<List<ExecutionRecord>>
    suspend fun executeTool(
        tool: ToolDefinition,
        inputSummary: String,
        requestedBy: String
    ): ExecutionRecord
}

class JgeGatedExecutionCoordinator(
    private val jgeAuthorizer: JgeExecutionAuthorizer,
    private val logStore: ExecutionLogStore,
    private val safeToolHandler: LocalReadOnlyToolHandler
) : ExecutionCoordinator {

    override fun observeExecutionLogs(): Flow<List<ExecutionRecord>> =
        logStore.observeExecutionLogs()

    override suspend fun executeTool(
        tool: ToolDefinition,
        inputSummary: String,
        requestedBy: String
    ): ExecutionRecord {
        logStore.logObservability(
            ActivityEvent(
                layerNumber = 8,
                layerName = "Execution Layer",
                category = ActivityCategory.TOOL_REQUEST,
                title = "Tool Request: ${tool.name}",
                detail = "Routing '${tool.id}' (${tool.riskTier.label}) to Layer 04 JGE boundary.",
                isSimulated = true
            )
        )

        val intent = JgeExecutionIntent(
            tool = tool,
            inputSummary = inputSummary,
            callerId = requestedBy
        )
        val (decision, token) = jgeAuthorizer.authorizeExecution(intent)

        logStore.logObservability(
            ActivityEvent(
                layerNumber = 4,
                layerName = "JGE Slot",
                category = ActivityCategory.JGE_GOVERNANCE,
                title = if (decision.isAllowed) "JGE Approved (Foundation)" else "JGE Blocked Action",
                detail = decision.reason,
                isSimulated = decision.isSimulatedFoundationCheck
            )
        )

        if (!decision.isAllowed || !jgeAuthorizer.verifyToken(token, tool.id)) {
            val blocked = ExecutionRecord(
                toolId = tool.id,
                toolName = tool.name,
                requestedBy = requestedBy,
                inputSummary = inputSummary,
                status = ExecutionStatus.BLOCKED_BY_JGE,
                jgeDecisionReason = decision.reason,
                outputSummary = "Execution halted at Layer 04 JGE boundary.",
                isSimulated = true
            )
            logStore.recordExecution(blocked)
            logStore.logObservability(
                ActivityEvent(
                    layerNumber = 8,
                    layerName = "Execution Layer",
                    category = ActivityCategory.EXECUTION,
                    title = "Blocked: ${tool.name}",
                    detail = decision.reason,
                    isSimulated = true
                )
            )
            return blocked
        }

        return try {
            val output = safeToolHandler.runSafeLocalTool(tool, inputSummary)
            val succeeded = ExecutionRecord(
                toolId = tool.id,
                toolName = tool.name,
                requestedBy = requestedBy,
                inputSummary = inputSummary,
                status = ExecutionStatus.SUCCEEDED,
                jgeDecisionReason = decision.reason,
                outputSummary = output,
                isSimulated = true
            )
            logStore.recordExecution(succeeded)
            logStore.logObservability(
                ActivityEvent(
                    layerNumber = 8,
                    layerName = "Execution Layer",
                    category = ActivityCategory.EXECUTION,
                    title = "Executed (Foundation Local): ${tool.name}",
                    detail = output,
                    isSimulated = true
                )
            )
            succeeded
        } catch (e: Exception) {
            val failed = ExecutionRecord(
                toolId = tool.id,
                toolName = tool.name,
                requestedBy = requestedBy,
                inputSummary = inputSummary,
                status = ExecutionStatus.FAILED,
                jgeDecisionReason = decision.reason,
                outputSummary = e.localizedMessage ?: "Execution failure",
                isSimulated = true
            )
            logStore.recordExecution(failed)
            logStore.logObservability(
                ActivityEvent(
                    layerNumber = 8,
                    layerName = "Execution Layer",
                    category = ActivityCategory.ERROR,
                    title = "Execution Failed: ${tool.name}",
                    detail = e.localizedMessage ?: "Unknown execution error",
                    isSimulated = true,
                    isError = true
                )
            )
            failed
        }
    }
}

class FoundationSafeToolHandler(
    private val diagnosticProvider: suspend () -> String
) : LocalReadOnlyToolHandler {
    override suspend fun runSafeLocalTool(tool: ToolDefinition, inputSummary: String): String {
        return when (tool.id) {
            "device_time_inspector" -> {
                val now = Date()
                val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(now)
                val tz = TimeZone.getDefault().id
                "Local timestamp: $iso (Timezone: $tz)"
            }
            "system_diagnostic_tool" -> diagnosticProvider()
            "memory_query_tool" -> "Foundation read-only memory query executed for: \"$inputSummary\""
            else -> throw SecurityException(
                "Tool '${tool.id}' has no local foundation handler and cannot run external commands."
            )
        }
    }
}
