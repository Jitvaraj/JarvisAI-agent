# J.A.R.V.I.S — Master Foundation Build

![Version](https://img.shields.io/badge/version-v1.0.0--alpha.1%20(Prerelease)-00E676?style=for-the-badge)
![Platform](https://img.shields.io/badge/Android-API%2024%2B-00E5FF?style=for-the-badge&logo=android&logoColor=white)
![Stack](https://img.shields.io/badge/Kotlin%20%2B%20Jetpack%20Compose-Material%203-B2FF59?style=for-the-badge)
![Architecture](https://img.shields.io/badge/Architecture-10--Layer%20Modular-2979FF?style=for-the-badge)

A futuristic, modular **10-layer AI agent foundation** for Android built with **Kotlin**, **Jetpack Compose**, **Room**, and **OkHttp SSE streaming**.

JARVIS is intentionally architected **not** as a single chatbot screen, but as an extensible agent core where presentation, interaction, governance (**JGE**), reasoning (**ARL**), memory, knowledge, tools/MCP, execution, and AI provider infrastructure are strictly decoupled behind typed interfaces.

> **Prerelease Status (`v1.0.0-alpha.1`):** Runs out-of-the-box in **Foundation Mode** without requiring an API key. Proprietary **JGE** and **ARL** protocol internals are cleanly isolated in reserved integration slots ready for future drop-in replacement.

---

## Highlights

- **Futuristic Glassmorphic Interface:** Deep blue-black obsidian canvas (`#030509`) with translucent sapphire glass panels, luminous ice-cyan rims, Space Grotesk + Inter + JetBrains Mono typography, and a zero-allocation **3D gyroscopic holographic orb** that reacts to live agent states (`IDLE`, `VALIDATING`, `JGE BOUNDARY`, `ARL REASONING`, `EXECUTING`, `RESPONDING`, `ERROR`).
- **Responsive Multi-Form-Factor UI:** Automatically adapts between a portrait `NavigationBar` on phones and a `NavigationRail` + split workspace on tablets, foldables, and desktops.
- **No-Key Exploration (Foundation Mode):** Launch and test all 5 screens (`Agent`, `Memory`, `Tools`, `Activity`, `Settings`), slash commands (`/status`, `/tools`, `/clear`), and JGE execution boundaries without configuring an API key.
- **Extensible Multi-Provider Adapters:** Real SSE streaming and connection testing for **Google Gemini**, **OpenAI**, **Groq**, and **OpenRouter** with user-configurable models and API keys.
- **Transparent Telemetry & Observability:** The **Activity** screen logs cross-layer events and explicitly distinguishes **`REAL OP`** (live LLM streams, Room persistence) from **`SIMULATED / FOUNDATION`** checks (JGE/ARL foundation stubs).

---

## 10-Layer Architecture & Flow

```text
User
  │
  ▼
[L01] Presentation Layer      ── Compose UI, HolographicOrb, NavigationBar/Rail, 5 Screens
  │
  ▼
[L02] Interaction Layer       ── Input validation, slash commands, attachments, voice slot
  │
  ▼
[L03] Agent Core              ── Task lifecycle & strict cross-layer orchestration
  │
  ├──▶ [L04] JGE Integration Slot  [RESERVED] ── Governance, permissions & execution tokens
  ├──▶ [L05] ARL Integration Slot  [RESERVED] ── Task decomposition, planning & verification
  ├──▶ [L06] Memory & Context      ── Local-first Room: session chat, pinned facts, prefs
  ├──▶ [L09] Knowledge Layer       ── Independent Room document store & retrieval
  ├──▶ [L07] Tool & MCP Layer      ── Tool schemas, discovery & reserved MCP server slots
  │       │
  │       ▼
  │    [L08] Execution Layer       ── Strictly gated by Layer 04 JGE authorization tokens
  │
  ▼
[L10] Infrastructure Layer    ── Android Keystore AES-256-GCM, Room DB, OkHttp SSE adapters
  │
  ▼
Streaming Response + Layer Telemetry
```

| Layer | Package | Responsibility | Foundation Status |
| :--- | :--- | :--- | :--- |
| **L01 Presentation** | `layers/layer01_presentation` | UI screens, `HolographicOrb`, `JarvisViewModel` | Active |
| **L02 Interaction** | `layers/layer02_interaction` | Validation, commands, attachments, voice interface | Active (Voice placeholder) |
| **L03 Agent Core** | `layers/layer03_agent` | Central request & response coordinator | Active |
| **L04 JGE Slot** | `layers/layer04_jge` & [`JGE/`](JGE/README.md) | Governance, approvals & execution authorization | **Reserved Stub** |
| **L05 ARL Slot** | `layers/layer05_arl` & [`ARL/`](ARL/README.md) | Decomposition, context synthesis, planning, verify | **Reserved Stub** |
| **L06 Memory** | `layers/layer06_memory` | Local-first Room conversation, facts & preferences | Active |
| **L07 Tools & MCP** | `layers/layer07_tools` | Tool registry, JSON schemas & MCP client slots | Active (Foundation tools) |
| **L08 Execution** | `layers/layer08_execution` | JGE-token-gated execution & audit logs | Strictly Gated |
| **L09 Knowledge** | `layers/layer09_knowledge` | Independent document store & external slot | Active |
| **L10 Infrastructure** | `layers/layer10_infrastructure` | Keystore vault, Room DB, Provider SSE adapters | Active |

---

## AI Provider Support & Security

Configured in **Settings** (`Layer 10`):

| Provider | Default Model | Transport |
| :--- | :--- | :--- |
| **Google Gemini** | `gemini-2.5-flash` | Generative Language REST + SSE (`x-goog-api-key`) |
| **OpenAI** | `gpt-4o-mini` | Chat Completions REST + SSE (`Bearer`) |
| **Groq** | `llama-3.3-70b-versatile` | OpenAI-compatible REST + SSE (`Bearer`) |
| **OpenRouter** | `openai/gpt-4o-mini` | OpenAI-compatible REST + SSE (`Bearer`) |

### Security & Storage Transparency
- API keys entered in Settings are encrypted on-device with **Android Keystore (`AES/GCM/NoPadding`)** and saved in `Context.MODE_PRIVATE` preferences. Keys are masked after saving and **never** hardcoded or logged.
- **Standalone Client Limitation:** This foundation build has no server-side proxy backend attached; provider HTTPS requests originate directly from the device. For production multi-user deployments, route provider requests through a secure server-side proxy.

---

## Getting Started (Build & Test)

### Prerequisites
- Android Studio (JDK 17+ / Gradle Wrapper included)
- Android SDK `compileSdk 37` / `minSdk 24`

### Run Local Unit & Robolectric UI Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Build Debug APK
```bash
./gradlew :app:assembleDebug
```

### Explore Without an API Key
1. Launch **JARVIS** — it starts in **Foundation Mode**.
2. Try quick prompts like `/status`, `/tools`, or `"What time is it?"` on the **Agent** tab.
3. Visit **Tools** and tap **Test JGE Boundary** to verify that read-only local tools succeed while external/mutating MCP tools are blocked by Layer 04.
4. Visit **Activity** to inspect layer-by-layer `REAL OP` vs. `SIMULATED / FOUNDATION` telemetry.
5. Visit **Settings** to enter an API key, switch providers/models, and run **Test Connection**.

---

## Protocol Replacement Guide

- **Layer 04 (JGE):** See [`JGE/README.md`](JGE/README.md). Implement `JgeGovernanceEngine` and swap `FoundationJgeStub()` in [`JarvisServiceLocator.kt`](app/src/main/java/com/example/jarvis/di/JarvisServiceLocator.kt).
- **Layer 05 (ARL):** See [`ARL/README.md`](ARL/README.md). Implement `ArlReasoningEngine` and swap `FoundationArlStub()` in [`JarvisServiceLocator.kt`](app/src/main/java/com/example/jarvis/di/JarvisServiceLocator.kt).

---

## Release `v1.0.0-alpha.1` (Foundation Prerelease)

- **Changelog:** [`CHANGELOG.md`](CHANGELOG.md)
- **CI & Automated Prerelease:** [`.github/workflows/android.yml`](.github/workflows/android.yml) runs `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug` on every push/PR, and automatically publishes a GitHub Prerelease with the debug APK attached when a `v*-*` tag is pushed.

### Tag & Publish This Prerelease
```bash
git tag -a v1.0.0-alpha.1 -m "JARVIS v1.0.0-alpha.1 — 10-Layer Foundation Prerelease"
git push origin v1.0.0-alpha.1
```
