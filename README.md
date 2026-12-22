# J.A.R.V.I.S — Master Foundation Build (v1.0)

A modular, 10-layer AI agent foundation for Android built with Kotlin, Jetpack Compose, Room, and OkHttp SSE streaming. Designed to evolve from **Foundation Mode** into a full governed autonomous agent when proprietary **JGE** and **ARL** protocols are integrated.

---

## 10-Layer Architecture & Communication Flow

```text
User
  │
  ▼
[Layer 01] Presentation Layer      (Compose UI, HolographicOrb, NavigationBar/Rail, Screens)
  │
  ▼
[Layer 02] Interaction Layer       (Input validation, Slash commands, Attachments, Voice slot)
  │
  ▼
[Layer 03] Agent Core              (Task lifecycle, cross-layer coordinator)
  │
  ├──▶ [Layer 04] JGE Integration Slot  [RESERVED — Jarvis Governance Engine]
  │       Permission gate, action approvals, policy config, execution tokens
  │
  ├──▶ [Layer 05] ARL Integration Slot  [RESERVED — Agent Reasoning Layer]
  │       Task decomposition, context synthesis, planning, verification
  │
  ├──▶ [Layer 06] Memory & Context      (Local-first Room: sessions, facts, preferences)
  ├──▶ [Layer 09] Knowledge Layer       (Independent Room document store & search)
  ├──▶ [Layer 07] Tool & MCP Layer      (Tool registry, JSON schemas, MCP server slots)
  │       │
  │       ▼
  │    [Layer 08] Execution Layer       (Strictly gated by Layer 04 JGE tokens)
  │
  ▼
[Layer 10] Infrastructure Layer    (Keystore AES-GCM, Room DB, Gemini/OpenAI/Groq/OpenRouter)
  │
  ▼
Response + Telemetry (Activity & Observability)
```

---

## Package Structure

- `app/src/main/java/com/example/jarvis/core/` — Shared strongly-typed domain models.
- `app/src/main/java/com/example/jarvis/di/` — `JarvisContainer` manual constructor-injection wiring.
- `app/src/main/java/com/example/jarvis/layers/layer01_presentation/` — UI screens, `HolographicOrb`, `JarvisViewModel`, `JarvisAppShell`.
- `app/src/main/java/com/example/jarvis/layers/layer02_interaction/` — `InteractionGateway` & `DefaultInteractionGateway`.
- `app/src/main/java/com/example/jarvis/layers/layer03_agent/` — `AgentCore` & `JarvisAgentCore`.
- `app/src/main/java/com/example/jarvis/layers/layer04_jge/` — Reserved JGE interfaces & `FoundationJgeStub`.
- `app/src/main/java/com/example/jarvis/layers/layer05_arl/` — Reserved ARL interfaces & `FoundationArlStub`.
- `app/src/main/java/com/example/jarvis/layers/layer06_memory/` — `MemoryManager` contract.
- `app/src/main/java/com/example/jarvis/layers/layer07_tools/` — `ToolRegistry` & `McpClientInterface`.
- `app/src/main/java/com/example/jarvis/layers/layer08_execution/` — `JgeGatedExecutionCoordinator`.
- `app/src/main/java/com/example/jarvis/layers/layer09_knowledge/` — `KnowledgeManager` & `ExternalKnowledgeConnector`.
- `app/src/main/java/com/example/jarvis/layers/layer10_infrastructure/` — Room DB, Repositories, Keystore AES-GCM, SSE AI Provider Adapters.
- `JGE/README.md` & `ARL/README.md` — Dedicated protocol placeholder documentation.

---

## Setup & Usage Instructions

1. **Explore Immediately (No API Key Required):** Launch the app in **Foundation Mode**. All 5 screens (`Agent`, `Memory`, `Tools`, `Activity`, `Settings`) are active. Try `/status`, `/tools`, or inspect JGE gating on the Tools screen.
2. **Configure an AI Provider:** Open **Settings**, select **Google Gemini**, **OpenAI**, **Groq**, or **OpenRouter**, enter your API key, choose or customize a model, and tap **Test Connection**.
3. **Replacing JGE or ARL Protocols:** Implement `JgeGovernanceEngine` (Layer 04) or `ArlReasoningEngine` (Layer 05) and swap the binding in `JarvisServiceLocator.kt` (`JarvisContainer`). No changes to Layer 01, Layer 03, or Layer 08 are required.

---

## Security & Secret Storage Notice

- API keys are encrypted on-device using **Android Keystore (`AES/GCM/NoPadding`)** and stored in private app preferences (`MODE_PRIVATE`). Keys are never logged or displayed in plain text after saving.
- **Architectural Limitation:** This standalone mobile foundation performs direct HTTPS requests from the device to the configured provider because no server-side proxy is attached. For production multi-user deployments, route provider calls through a secure backend proxy.
