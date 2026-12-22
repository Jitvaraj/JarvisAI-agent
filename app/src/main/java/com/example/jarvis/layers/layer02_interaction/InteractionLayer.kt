package com.example.jarvis.layers.layer02_interaction

import com.example.jarvis.core.ActivityCategory
import com.example.jarvis.core.ActivityEvent
import com.example.jarvis.core.AgentNotification
import com.example.jarvis.core.UserAttachment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * LAYER 02 — INTERACTION LAYER
 *
 * All user inputs (text, voice trigger placeholder, attachments, slash commands)
 * MUST enter through this layer for validation, normalization, and event dispatch
 * before reaching Layer 03 (Agent Core).
 */

sealed interface ValidatedInteraction {
    data class PromptSubmission(
        val normalizedText: String,
        val attachments: List<UserAttachment>,
        val commandName: String? = null
    ) : ValidatedInteraction

    data class SlashCommand(
        val command: String,
        val argument: String
    ) : ValidatedInteraction

    data class ValidationError(val reason: String) : ValidatedInteraction
}

data class VoiceInputState(
    val isAvailableInFoundation: Boolean = false,
    val statusMessage: String = "Voice interface ready (audio capture module reserved)"
)

interface InteractionGateway {
    val notifications: Flow<AgentNotification>
    val pendingAttachments: StateFlow<List<UserAttachment>>
    val voiceState: StateFlow<VoiceInputState>

    fun addAttachment(attachment: UserAttachment)
    fun removeAttachment(attachmentId: String)
    fun clearAttachments()

    suspend fun triggerVoicePlaceholder()
    suspend fun emitNotification(title: String, message: String, isWarning: Boolean = false)
    suspend fun validateAndSubmit(rawText: String): ValidatedInteraction
}

class DefaultInteractionGateway(
    private val onLogActivity: suspend (ActivityEvent) -> Unit
) : InteractionGateway {

    private val _notifications = MutableSharedFlow<AgentNotification>(extraBufferCapacity = 16)
    override val notifications: Flow<AgentNotification> = _notifications.asSharedFlow()

    private val _pendingAttachments = MutableStateFlow<List<UserAttachment>>(emptyList())
    override val pendingAttachments: StateFlow<List<UserAttachment>> = _pendingAttachments.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceInputState())
    override val voiceState: StateFlow<VoiceInputState> = _voiceState.asStateFlow()

    override fun addAttachment(attachment: UserAttachment) {
        val current = _pendingAttachments.value
        if (current.size >= MAX_ATTACHMENTS) {
            _notifications.tryEmit(
                AgentNotification(
                    title = "Attachment Limit",
                    message = "Maximum $MAX_ATTACHMENTS attachments per turn in Foundation Mode.",
                    isWarning = true
                )
            )
            return
        }
        _pendingAttachments.value = current + attachment
    }

    override fun removeAttachment(attachmentId: String) {
        _pendingAttachments.value = _pendingAttachments.value.filterNot { it.id == attachmentId }
    }

    override fun clearAttachments() {
        _pendingAttachments.value = emptyList()
    }

    override suspend fun triggerVoicePlaceholder() {
        onLogActivity(
            ActivityEvent(
                layerNumber = 2,
                layerName = "Interaction Layer",
                category = ActivityCategory.CONVERSATION,
                title = "Voice Interface Triggered",
                detail = "Microphone placeholder activated — audio capture & ASR pipeline reserved for future phase.",
                isSimulated = true
            )
        )
        emitNotification(
            title = "Voice Interface Placeholder",
            message = "Voice input interface is wired in Layer 02; live microphone ASR will be enabled in a future update.",
            isWarning = false
        )
    }

    override suspend fun emitNotification(title: String, message: String, isWarning: Boolean) {
        _notifications.emit(
            AgentNotification(
                title = title,
                message = message,
                isWarning = isWarning
            )
        )
    }

    override suspend fun validateAndSubmit(rawText: String): ValidatedInteraction {
        val trimmed = rawText.trim()
        val attachments = _pendingAttachments.value

        if (trimmed.isEmpty() && attachments.isEmpty()) {
            return ValidatedInteraction.ValidationError("Enter a command or message for JARVIS.")
        }
        if (trimmed.length > MAX_INPUT_CHARS) {
            return ValidatedInteraction.ValidationError(
                "Input exceeds $MAX_INPUT_CHARS characters (${trimmed.length} provided)."
            )
        }

        if (trimmed.startsWith("/")) {
            val parts = trimmed.split(" ", limit = 2)
            val command = parts[0].lowercase()
            val arg = parts.getOrElse(1) { "" }.trim()
            onLogActivity(
                ActivityEvent(
                    layerNumber = 2,
                    layerName = "Interaction Layer",
                    category = ActivityCategory.CONVERSATION,
                    title = "Command Validated: $command",
                    detail = "Slash command routed from Layer 02 to Layer 03 Agent Core.",
                    isSimulated = false
                )
            )
            return ValidatedInteraction.SlashCommand(command = command, argument = arg)
        }

        val normalized = if (trimmed.isEmpty() && attachments.isNotEmpty()) {
            "Inspect attached context (${attachments.joinToString { it.displayName }})."
        } else {
            trimmed
        }

        _pendingAttachments.value = emptyList()

        onLogActivity(
            ActivityEvent(
                layerNumber = 2,
                layerName = "Interaction Layer",
                category = ActivityCategory.CONVERSATION,
                title = "Input Validated",
                detail = "Accepted ${normalized.length} chars and ${attachments.size} attachment(s).",
                isSimulated = false
            )
        )

        return ValidatedInteraction.PromptSubmission(
            normalizedText = normalized,
            attachments = attachments
        )
    }

    companion object {
        const val MAX_INPUT_CHARS = 8000
        const val MAX_ATTACHMENTS = 4
    }
}
