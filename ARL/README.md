# ARL — Agent Reasoning Layer (Layer 05 Integration Slot)

**Status:** `RESERVED — FOUNDATION PASSTHROUGH STUB`  
**Kotlin Package:** `com.example.jarvis.layers.layer05_arl`

---

## Purpose

Layer 05 isolates task decomposition, context synthesis, multi-step planning, and output verification from Layer 03 (`AgentCore`) and Layer 10 (`Infrastructure`).

## Defined Interfaces (`ArlContracts.kt`)

- `ArlTaskDecomposer`: `decompose(request: ArlReasoningRequest): ArlTaskGraph`
- `ArlContextProcessor`: `processContext(request, memories, knowledge): ArlContextFrame`
- `ArlPlanner`: `createPlan(taskGraph, contextFrame, availableTools): ArlExecutionPlan`
- `ArlVerifier`: `verifyResponse(plan, candidateResponse): ArlVerificationResult`
- `ArlReasoningEngine`: Composite interface bound in `JarvisContainer`.

## Foundation Mode Behavior (`FoundationArlStub.kt`)

- Executes a deterministic single-step passthrough without inventing proprietary heuristics.
- Merges relevant Layer 06 Memory and Layer 09 Knowledge snippets into a structured `ArlContextFrame`.
- Marks reasoning artifacts with `isFoundationPassthrough = true` in Layer 10 Observability.

## Integration Notes & Reserved Sections

1. `JarvisAgentCore` depends strictly on the `ArlReasoningEngine` interface.
2. When integrating the proprietary ARL protocol:
   - Implement `ArlReasoningEngine` with your multi-step reasoning engine.
   - Swap `FoundationArlStub()` in `JarvisContainer` (`di/JarvisServiceLocator.kt`).
   - Resolve `TODO(ARL)` markers in `FoundationArlStub.kt`.
