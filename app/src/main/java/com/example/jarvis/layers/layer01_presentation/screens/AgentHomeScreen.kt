package com.example.jarvis.layers.layer01_presentation.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import com.example.jarvis.layers.layer01_presentation.components.GlassCard
import com.example.jarvis.layers.layer01_presentation.components.GlassPill
import com.example.jarvis.layers.layer01_presentation.components.HolographicOrb
import com.example.jarvis.layers.layer01_presentation.components.JarvisGlassBackdrop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueDim
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassHighlightSheen
import com.example.ui.theme.GlassPanelFill
import com.example.ui.theme.GlassPanelFillHigh
import com.example.ui.theme.GlassUserFill
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceCyanDim
import com.example.ui.theme.IceCyanSoft
import com.example.ui.theme.JarvisErrorContainer
import com.example.ui.theme.JarvisErrorRed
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

    JarvisGlassBackdrop(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 780.dp

            if (isWideScreen) {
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
                            orbSize = 244.dp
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

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (messages.isEmpty()) 12.dp else 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        HolographicOrb(
                            processingState = processingState,
                            contentDescriptionText = stringResource(R.string.orb_content_desc),
                            orbSize = if (messages.isEmpty()) 204.dp else 136.dp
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
        AgentProcessingState.IDLE -> if (isLive) IceCyan else ElectricBlueBright
        AgentProcessingState.ERROR -> JarvisErrorRed
        else -> IceCyan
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
                GlassPill(
                    fillColor = if (isLive) ElectricBlueDim.copy(alpha = 0.78f) else IceCyanDim.copy(alpha = 0.75f),
                    borderColor = (if (isLive) ElectricBlueBright else IceCyan).copy(alpha = 0.45f)
                ) {
                    Text(
                        text = if (isLive) {
                            "${activeProvider?.providerId?.displayName?.uppercase()}"
                        } else {
                            stringResource(R.string.foundation_mode_badge)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLive) IceCyanSoft else IceCyan,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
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
                    GlassPill(
                        onClick = { onQuickPrompt(cmd) },
                        fillColor = GlassPanelFill,
                        borderColor = GlassBorderBright.copy(alpha = 0.4f),
                        modifier = Modifier.testTag("quick_prompt_${cmd.hashCode()}")
                    ) {
                        Text(
                            text = cmd,
                            style = MaterialTheme.typography.labelMedium,
                            color = IceCyanSoft,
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
        val bubbleShape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = if (isUser) 18.dp else 4.dp,
            bottomEnd = if (isUser) 4.dp else 18.dp
        )

        GlassCard(
            shape = bubbleShape,
            fillColor = when {
                isError -> JarvisErrorContainer
                isUser -> GlassUserFill
                else -> GlassPanelFill
            },
            brightRimColor = when {
                isError -> JarvisErrorRed.copy(alpha = 0.65f)
                isUser -> ElectricBlueBright.copy(alpha = 0.55f)
                else -> IceCyan.copy(alpha = 0.42f)
            },
            subtleRimColor = when {
                isError -> JarvisErrorRed.copy(alpha = 0.20f)
                else -> GlassBorderSubtle
            },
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
                        color = if (isUser) ElectricBlueBright else IceCyan,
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
                                    color = IceCyanSoft,
                                    modifier = Modifier
                                        .background(ElectricBlueDim, RoundedCornerShape(4.dp))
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
                        color = IceCyanSoft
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
                            tint = IceCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.retry_action),
                            color = IceCyan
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
                    GlassPill(
                        fillColor = GlassPanelFillHigh,
                        borderColor = IceCyan.copy(alpha = 0.45f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                        ) {
                            Text(
                                text = att.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = IceCyanSoft,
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

        val dockShape = RoundedCornerShape(28.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(GlassPanelFillHigh)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(GlassHighlightSheen, Color.Transparent)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(GlassBorderBright, GlassBorderSubtle)
                    ),
                    shape = dockShape
                )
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
                    cursorColor = IceCyan,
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
                    tint = IceCyan,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = { if (isBusy) onStopClicked() else onSendClicked() },
                modifier = Modifier
                    .padding(end = 2.dp)
                    .clip(CircleShape)
                    .background(
                        if (isBusy) JarvisErrorContainer
                        else ElectricBlue.copy(alpha = 0.28f)
                    )
                    .border(
                        1.dp,
                        if (isBusy) JarvisErrorRed.copy(alpha = 0.5f) else IceCyan.copy(alpha = 0.5f),
                        CircleShape
                    )
                    .testTag("send_button")
            ) {
                Icon(
                    imageVector = if (isBusy) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(
                        if (isBusy) R.string.stop_content_desc else R.string.send_content_desc
                    ),
                    tint = if (isBusy) JarvisErrorRed else IceCyan,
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
