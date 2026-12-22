# JGE — Jarvis Governance Engine (Layer 04 Integration Slot)

**Status:** `RESERVED — FOUNDATION SAFE STUB`  
**Kotlin Package:** `com.example.jarvis.layers.layer04_jge`

---

## Purpose

Layer 04 defines the mandatory governance and authorization boundary for JARVIS. Every conversational turn and every Layer 08 tool execution attempt MUST pass through this boundary.

## Defined Interfaces (`JgeContracts.kt`)

- `JgePermissionGate`: `checkPermission(request: JgePermissionRequest): JgePermissionDecision`
- `JgeActionApproval`: `requestApproval(request: JgeActionApprovalRequest): JgeActionApprovalResult`
- `JgePolicyConfiguration`: `getPolicyConfig()` / `updatePolicyConfig(config: JgePolicyConfig)`
- `JgeExecutionAuthorizer`: `authorizeExecution(intent: JgeExecutionIntent)` & `verifyToken(token, expectedToolId)`
- `JgeGovernanceEngine`: Composite interface bound in `JarvisContainer`.

## Foundation Mode Behavior (`FoundationJgeStub.kt`)

- Permits read-only local inspection (`ToolRiskTier.READ_ONLY_LOCAL`) with `APPROVED_READ_ONLY_FOUNDATION`.
- Explicitly blocks `ToolRiskTier.EXTERNAL_READ` and `ToolRiskTier.MUTATING_ACTION` with `DENIED_FOUNDATION_MODE`.
- Marks every governance decision with `isSimulatedFoundationCheck = true` in Layer 10 Observability.

## Integration Notes & Reserved Sections

1. Do **not** couple UI or Layer 08 execution logic to concrete JGE internals.
2. When integrating the proprietary JGE protocol:
   - Implement `JgeGovernanceEngine` in a dedicated module/class.
   - Replace `FoundationJgeStub()` in `JarvisContainer` (`di/JarvisServiceLocator.kt`).
   - Address `TODO(JGE)` markers in `JgeContracts.kt` and `FoundationJgeStub.kt` (cryptographic capability tokens, signed policy graphs, user approval prompts).
