# Changelog

All notable changes to **JARVIS — Master Foundation Build** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [v1.0.0-alpha.1] - 2026-12-22 (Foundation Prerelease)

### Added
- **10-Layer Modular Architecture** (`Layer 01` Presentation through `Layer 10` Infrastructure) with strict interface boundaries and constructor injection in `JarvisContainer`.
- **Holographic Glassmorphic UI (`Layer 01`)**: Deep blue-black obsidian theme (`#030509`) with translucent sapphire glassmorphism, luminous ice-cyan rims, zero-allocation 3D gyroscopic `HolographicOrb`, streaming chat bubbles, copy/retry actions, attachment picker, microphone placeholder, and adaptive `NavigationBar` / `NavigationRail` layouts.
- **Interaction & Agent Core (`Layer 02` & `Layer 03`)**: Input validation, `/status`, `/tools`, and `/clear` commands, and end-to-end 10-layer pipeline orchestration.
- **Reserved Protocol Slots (`Layer 04` JGE & `Layer 05` ARL)**: Clean interfaces, `FoundationJgeStub`, `FoundationArlStub`, `TODO` markers, and documentation in `JGE/README.md` and `ARL/README.md`.
- **Local-First Memory & Independent Knowledge (`Layer 06` & `Layer 09`)**: Room-backed session history, pinned facts, preferences, and independent knowledge document storage & search.
- **Tools, MCP Slots & JGE-Gated Execution (`Layer 07` & `Layer 08`)**: Built-in foundation inspection tools, reserved MCP server slots, and strict JGE authorization token enforcement prior to execution.
- **Multi-Provider Infrastructure (`Layer 10`)**: OkHttp SSE streaming adapters and connection testing for Google Gemini, OpenAI, Groq, and OpenRouter, backed by Android Keystore `AES-256-GCM` local key encryption.
- **Activity & Observability Screen**: Filterable telemetry stream separating `REAL OP` events from `SIMULATED / FOUNDATION` checks.
- **Robolectric & Unit Test Suite**: Automated verification across all 10 layers, JGE/ARL replacement, error/retry flows, and phone/tablet UI navigation.

### Known Prerelease Limitations
- JGE governance, ARL reasoning, voice ASR capture, and external MCP connections operate as Foundation Mode placeholders.
- Provider requests are sent directly from the client device; no server-side proxy backend is included in this prerelease.
