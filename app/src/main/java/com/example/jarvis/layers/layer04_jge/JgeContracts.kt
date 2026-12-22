package com.example.jarvis.layers.layer04_jge

import com.example.jarvis.core.ToolDefinition
import com.example.jarvis.core.ToolRiskTier

/**
 * LAYER 04 — JGE INTEGRATION SLOT (Jarvis Governance Engine) — RESERVED
 *
 * IMPORTANT ARCHITECTURAL RULE:
 * Do NOT invent or hardcode the proprietary JGE protocol rules inside this slot.
 * All permission checks, action approvals, policy configurations, and execution
 * authorizations pass through these defined interfaces so the final JGE engine
 * can be dropped in without modifying Layer 01 (Presentation), Layer 03 (Agent Core),
 * or Layer 08 (Execution).
 */

enum class JgePolicyMode(val label: String) {
    FOUNDATION_SAFE("Foundation Safe Mode"),
    /** TODO(JGE): Add production strict/delegated policy modes during proprietary JGE integration. */
    RESERVED_STRICT("Reserved — Proprietary JGE")
}

data class JgePolicyConfig(
    val mode: JgePolicyMode = JgePolicyMode.FOUNDATION_SAFE,
    val allowReadOnlyLocalInspection: Boolean = true,
    val allowExternalActions: Boolean = false,
    val allowUnrestrictedExecution: Boolean = false,
    val maxSessionRequestsPerMinute: Int = 30
)

enum class JgeDecisionOutcome {
    APPROVED,
    APPROVED_READ_ONLY_FOUNDATION,
    REQUIRES_USER_APPROVAL,
    DENIED_FOUNDATION_MODE,
    DENIED_POLICY
}

data class JgePermissionRequest(
    val subject: String,
    val capability: String,
    val riskTier: ToolRiskTier,
    val contextMetadata: Map<String, String> = emptyMap()
)

data class JgePermissionDecision(
    val outcome: JgeDecisionOutcome,
    val reason: String,
    val isSimulatedFoundationCheck: Boolean = true,
    val policyVersion: String = "JGE-SLOT-v1.0-FOUNDATION"
) {
    val isAllowed: Boolean
        get() = outcome == JgeDecisionOutcome.APPROVED ||
            outcome == JgeDecisionOutcome.APPROVED_READ_ONLY_FOUNDATION
}

data class JgeActionApprovalRequest(
    val actionId: String,
    val tool: ToolDefinition,
    val parametersSummary: String,
    val requestedByLayer: String
)

data class JgeActionApprovalResult(
    val approved: Boolean,
    val outcome: JgeDecisionOutcome,
    val reason: String,
    val isSimulatedFoundationCheck: Boolean = true
)

data class JgeExecutionIntent(
    val tool: ToolDefinition,
    val inputSummary: String,
    val callerId: String
)

/**
 * Opaque authorization token issued exclusively by Layer 04 (JGE) and verified
 * by Layer 08 (Execution Layer) before any tool runs.
 */
data class JgeAuthorizationToken(
    val tokenId: String,
    val toolId: String,
    val issuedAtMs: Long,
    val expiresAtMs: Long,
    val scope: String,
    val isFoundationScoped: Boolean
)

/** Entry point 1: Permission checking interface. */
interface JgePermissionGate {
    suspend fun checkPermission(request: JgePermissionRequest): JgePermissionDecision
}

/** Entry point 2: Explicit action approval interface. */
interface JgeActionApproval {
    suspend fun requestApproval(request: JgeActionApprovalRequest): JgeActionApprovalResult
}

/** Entry point 3: Policy configuration interface. */
interface JgePolicyConfiguration {
    fun getPolicyConfig(): JgePolicyConfig
    fun updatePolicyConfig(config: JgePolicyConfig)
}

/** Entry point 4: Execution authorization boundary consumed by Layer 08. */
interface JgeExecutionAuthorizer {
    suspend fun authorizeExecution(intent: JgeExecutionIntent): Pair<JgePermissionDecision, JgeAuthorizationToken?>
    fun verifyToken(token: JgeAuthorizationToken?, expectedToolId: String): Boolean
}

/** Composite Layer 04 JGE slot contract. */
interface JgeGovernanceEngine :
    JgePermissionGate,
    JgeActionApproval,
    JgePolicyConfiguration,
    JgeExecutionAuthorizer {
    val slotStatus: String
}
