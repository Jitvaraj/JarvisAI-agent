package com.example.jarvis.layers.layer01_presentation.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jarvis.core.AgentProcessingState
import com.example.jarvis.core.ChatMessage
import com.example.jarvis.core.MessageRole
import com.example.jarvis.core.MessageStatus
import com.example.jarvis.core.ProviderProfileUi
import com.example.jarvis.core.UserAttachment
import com.example.jarvis.layers.layer01_presentation.components.HolographicOrb
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.ElectricGreenDim
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.HoloCyanMuted
import com.example.ui.theme.JarvisDeepBlack
import com.example.ui.theme.JarvisErrorContainer
import com.example.ui.theme.JarvisErrorRed
import com.example.ui.theme.JarvisHairlineBorder
import com.example.ui.theme.JarvisSurfaceDark
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.JarvisWarningAmber
import com.example.ui.theme.JarvisWarningContainer

@Composable
fun AgentHomeScreen(
    processingState: AgentProcessingState,
    messages: List<ChatMessage>,
    inputText: String,
    pendingAttachments: List<UserAttachment>,
    activeProvider: ProviderProfileUi?,
    onInputTextChanged: (String) -> Unit,
    onSendClicked: () -> Unit,
    onStopClicked: () -> Unit,
    onAttachmentAdded: (UserAttachment) -> Unit,
    onAttachmentRemoved: (String) -> Unit,
    onMicClicked: () -> Unit,
    onRetryMessage: (String) -> Unit,
    onClearSession: () -> Unit,
    onCopiedNotice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAttachmentAdded(extractAttachmentMetadata(context, uri))
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val isBusy = processingState != AgentProcessingState.IDLE &&
        processingState != AgentProcessingState.ERROR

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(JarvisDeepBlack, Color(0xFF060B10), JarvisDeepBlack)
                )
            )
    ) {
        val isWideScreen = maxWidth >= 780.dp

        if (isWideScreen) {
            // Adaptive side-by-side Tablet / Desktop layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    JarvisTopHeader(
                        processingState = processingState,
                        activeProvider = activeProvider,
                        hasMessages = messages.isNotEmpty(),
                        onClearSession = onClearSession
                    )
                    HolographicOrb(
                        processingState = processingState,
                        contentDescriptionText = stringResource(R.string.orb_content_desc),
                        orbSize = 232.dp
                    )
                    Text(
                        text = "LAYER 01 PRESENTATION • LAYER 03 AGENT CORE",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight()
                        .imePadding()
                ) {
                    ConversationArea(
                        messages = messages,
                        listState = listState,
                        onCopy = { text ->
                            clipboard.setText(AnnotatedString(text))
                            onCopiedNotice()
                        },
                        onRetry = onRetryMessage,
                        onQuickPrompt = { prompt ->
                            onInputTextChanged(prompt)
                            onSendClicked()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ComposerDock(
                        inputText = inputText,
                        isBusy = isBusy,
                        pendingAttachments = pendingAttachments,
                        onInputTextChanged = onInputTextChanged,
                        onSendClicked = onSendClicked,
                        onStopClicked = onStopClicked,
                        onAttachClicked = { documentPicker.launch(arrayOf("*/*")) },
                        onRemoveAttachment = onAttachmentRemoved,
                        onMicClicked = onMicClicked
                    )
                }
            }
        } else {
            // Portrait-oriented composition for phones & compact windows
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.Center)
                    .imePadding()
                    .padding(horizontal = 16.dp)
            ) {
                JarvisTopHeader(
                    processingState = processingState,
                    activeProvider = activeProvider,
                    hasMessages = messages.isNotEmpty(),
                    onClearSession = onClearSession,
                    modifier = Modifier.padding(top = 8.dp)
                )

                // Holographic Core Orb centerpiece
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (messages.isEmpty()) 12.dp else 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HolographicOrb(
                        processingState = processingState,
                        contentDescriptionText = stringResource(R.string.orb_content_desc),
                        orbSize = if (messages.isEmpty()) 192.dp else 128.dp
                    )
                }

                ConversationArea(
                    messages = messages,
                    listState = listState,
                    onCopy = { text ->
                        clipboard.setText(AnnotatedString(text))
                        onCopiedNotice()
                    },
                    onRetry = onRetryMessage,
                    onQuickPrompt = { prompt ->
                        onInputTextChanged(prompt)
                        onSendClicked()
                    },
                    modifier = Modifier.weight(1f)
                )

                ComposerDock(
                    inputText = inputText,
                    isBusy = isBusy,
                    pendingAttachments = pendingAttachments,
                    onInputTextChanged = onInputTextChanged,
                    onSendClicked = onSendClicked,
                    onStopClicked = onStopClicked,
                    onAttachClicked = { documentPicker.launch(arrayOf("*/*")) },
                    onRemoveAttachment = onAttachmentRemoved,
                    onMicClicked = onMicClicked,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun JarvisTopHeader(
    processingState: AgentProcessingState,
    activeProvider: ProviderProfileUi?,
    hasMessages: Boolean,
    onClearSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLive = activeProvider?.hasApiKey == true
    val statusColor = when (processingState) {
        AgentProcessingState.IDLE -> if (isLive) ElectricGreen else HoloCyan
        AgentProcessingState.ERROR -> JarvisErrorRed
        else -> ElectricLime
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.jarvis_brand_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = JarvisTextPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isLive) ElectricGreenDim else HoloCyanMuted,
                    border = BorderStroke(1.dp, (if (isLive) ElectricGreen else HoloCyan).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (isLive) {
                            "${activeProvider?.providerId?.displayName?.uppercase()}"
                        } else {
                            stringResource(R.string.foundation_mode_badge)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLive) ElectricLime else HoloCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${processingState.label} • ${activeProvider?.selectedModel ?: "Foundation"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (hasMessages) {
            IconButton(
                onClick = onClearSession,
                modifier = Modifier.testTag("clear_session_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = stringResource(R.string.clear_session_desc),
                    tint = JarvisTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ConversationArea(
    messages: List<ChatMessage>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onCopy: (String) -> Unit,
    onRetry: (String) -> Unit,
    onQuickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (messages.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "All 10 architectural layers standing by.",
                style = MaterialTheme.typography.titleMedium,
                color = JarvisTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Explore in Foundation Mode or add a Gemini, OpenAI, Groq, or OpenRouter key in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickCommands = listOf(
                    "/status",
                    "/tools",
                    "What time is it?",
                    "Explain JGE & ARL slots"
                )
                items(quickCommands) { cmd ->
                    Surface(
                        onClick = { onQuickPrompt(cmd) },
                        shape = RoundedCornerShape(50),
                        color = JarvisSurfaceElevated,
                        border = BorderStroke(1.dp, JarvisHairlineBorder),
                        modifier = Modifier.testTag("quick_prompt_${cmd.hashCode()}")
                    ) {
                        Text(
                            text = cmd,
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricLime,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    onCopy = onCopy,
                    onRetry = onRetry
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    onCopy: (String) -> Unit,
    onRetry: (String) -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val isError = message.status == MessageStatus.ERROR

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = when {
                isError -> JarvisErrorContainer
                isUser -> Color(0xFF0E1B14)
                else -> JarvisSurfaceDark
            },
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    isError -> JarvisErrorRed.copy(alpha = 0.6f)
                    isUser -> ElectricLime.copy(alpha = 0.35f)
                    else -> HoloCyan.copy(alpha = 0.28f)
                }
            ),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .testTag(if (isUser) "user_message_${message.id}" else "jarvis_message_${message.id}")
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "OPERATOR" else "J.A.R.V.I.S",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) ElectricLime else HoloCyan,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isUser) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (message.isFoundationSimulated) {
                                Text(
                                    text = "FOUNDATION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JarvisWarningAmber,
                                    modifier = Modifier
                                        .background(JarvisWarningContainer, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            } else if (message.providerId != null) {
                                Text(
                                    text = message.providerId.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricGreen,
                                    modifier = Modifier
                                        .background(ElectricGreenDim, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (message.status == MessageStatus.COMPLETE && message.content.isNotBlank()) {
                                IconButton(
                                    onClick = { onCopy(message.content) },
                                    modifier = Modifier.testTag("copy_response_${message.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = stringResource(R.string.copy_response_desc),
                                        tint = JarvisTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!message.attachmentSummary.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Attached: ${message.attachmentSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricLime
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val displayContent = when {
                    message.status == MessageStatus.STREAMING && message.content.isEmpty() ->
                        "Processing across 10-layer core…"
                    message.status == MessageStatus.STREAMING ->
                        "${message.content} ▍"
                    else -> message.content
                }

                Text(
                    text = displayContent,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) JarvisErrorRed else JarvisTextPrimary
                )

                if (!message.errorDetail.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message.errorDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextSecondary
                    )
                    TextButton(
                        onClick = { onRetry(message.id) },
                        modifier = Modifier.testTag("retry_button_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = ElectricLime,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.retry_action),
                            color = ElectricLime
                        )
                    }
                }

                if (!message.pipelineTrace.isNullOrBlank() && message.status == MessageStatus.COMPLETE) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message.pipelineTrace,
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ComposerDock(
    inputText: String,
    isBusy: Boolean,
    pendingAttachments: List<UserAttachment>,
    onInputTextChanged: (String) -> Unit,
    onSendClicked: () -> Unit,
    onStopClicked: () -> Unit,
    onAttachClicked: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onMicClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        AnimatedVisibility(visible = pendingAttachments.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pendingAttachments, key = { it.id }) { att ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = JarvisSurfaceElevated,
                        border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                        ) {
                            Text(
                                text = att.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricLime,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 160.dp)
                            )
                            IconButton(onClick = { onRemoveAttachment(att.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove attachment",
                                    tint = JarvisTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(JarvisSurfaceElevated)
                .border(1.dp, JarvisHairlineBorder, RoundedCornerShape(26.dp))
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onAttachClicked,
                modifier = Modifier.testTag("attach_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AttachFile,
                    contentDescription = stringResource(R.string.attach_content_desc),
                    tint = JarvisTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = onInputTextChanged,
                placeholder = {
                    Text(
                        text = stringResource(R.string.input_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisTextMuted
                    )
                },
                singleLine = false,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendClicked() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = ElectricLime,
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input")
            )

            IconButton(
                onClick = onMicClicked,
                modifier = Modifier.testTag("mic_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = stringResource(R.string.mic_content_desc),
                    tint = HoloCyan,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = { if (isBusy) onStopClicked() else onSendClicked() },
                modifier = Modifier
                    .padding(end = 2.dp)
                    .clip(CircleShape)
                    .background(if (isBusy) JarvisErrorContainer else ElectricGreenDim)
                    .testTag("send_button")
            ) {
                Icon(
                    imageVector = if (isBusy) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(
                        if (isBusy) R.string.stop_content_desc else R.string.send_content_desc
                    ),
                    tint = if (isBusy) JarvisErrorRed else ElectricLime,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun extractAttachmentMetadata(context: Context, uri: Uri): UserAttachment {
    var name = uri.lastPathSegment ?: "attachment"
    var size = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
        }
    }
    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
    return UserAttachment(
        displayName = name,
        mimeType = mime,
        sizeBytes = size,
        uriString = uri.toString()
    )
}
