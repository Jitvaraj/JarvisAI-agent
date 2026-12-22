package com.example.jarvis.layers.layer01_presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jarvis.core.AiProviderId
import com.example.jarvis.core.LayerDescriptor
import com.example.jarvis.core.ProviderConnectionState
import com.example.jarvis.core.ProviderProfileUi
import com.example.jarvis.layers.layer01_presentation.components.GlassCard
import com.example.jarvis.layers.layer01_presentation.components.JarvisGlassBackdrop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueDim
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassPanelFill
import com.example.ui.theme.GlassPanelFillHigh
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceCyanDim
import com.example.ui.theme.IceCyanSoft
import com.example.ui.theme.JarvisDeepBlack
import com.example.ui.theme.JarvisErrorRed
import com.example.ui.theme.JarvisHairlineBorder
import com.example.ui.theme.JarvisSurfaceDark
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.JarvisWarningAmber
import com.example.ui.theme.JarvisWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    providerProfiles: List<ProviderProfileUi>,
    architectureLayers: List<LayerDescriptor>,
    onSelectProvider: (AiProviderId) -> Unit,
    onSelectModel: (AiProviderId, String) -> Unit,
    onSaveApiKey: (AiProviderId, String) -> Unit,
    onClearApiKey: (AiProviderId) -> Unit,
    onTestConnection: (AiProviderId) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProfile = providerProfiles.firstOrNull { it.isActive } ?: providerProfiles.firstOrNull()
    var apiKeyDraft by remember(activeProfile?.providerId) { mutableStateOf("") }
    var customModelDraft by remember(activeProfile?.providerId, activeProfile?.selectedModel) {
        mutableStateOf(activeProfile?.customModelId.orEmpty())
    }
    var revealDraft by remember { mutableStateOf(false) }

    JarvisGlassBackdrop(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "SYSTEM • ${stringResource(R.string.settings_screen_title)}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = JarvisTextPrimary
                    )
                }

                // Honest Keystore vs Backend Proxy Security Transparency Banner
                item {
                    GlassCard(
                        shape = RoundedCornerShape(16.dp),
                        fillColor = JarvisWarningContainer,
                        brightRimColor = JarvisWarningAmber.copy(alpha = 0.55f),
                        subtleRimColor = JarvisWarningAmber.copy(alpha = 0.18f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = JarvisWarningAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_security_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JarvisWarningAmber
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.settings_security_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JarvisTextPrimary
                                )
                            }
                        }
                    }
                }

                // Provider Selector Section
                item {
                    Text(
                        text = stringResource(R.string.settings_provider_section).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = IceCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        providerProfiles.forEach { profile ->
                            FilterChip(
                                selected = profile.isActive,
                                onClick = { onSelectProvider(profile.providerId) },
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(profile.providerId.displayName)
                                        if (profile.hasApiKey) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Configured",
                                                tint = IceCyan,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlueDim,
                                    selectedLabelColor = IceCyanSoft
                                ),
                                modifier = Modifier.testTag("provider_chip_${profile.providerId.name}")
                            )
                        }
                    }
                }

                // Active Provider Configuration Glass Card
                if (activeProfile != null) {
                    item {
                        val stateColor = when (activeProfile.connectionState) {
                            ProviderConnectionState.CONNECTED -> IceCyan
                            ProviderConnectionState.CONFIGURED_UNTESTED -> ElectricBlueBright
                            ProviderConnectionState.TESTING -> IceCyanSoft
                            ProviderConnectionState.AUTH_ERROR,
                            ProviderConnectionState.NETWORK_ERROR -> JarvisErrorRed
                            ProviderConnectionState.UNCONFIGURED -> JarvisWarningAmber
                        }

                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            fillColor = GlassPanelFillHigh,
                            brightRimColor = GlassBorderBright.copy(alpha = 0.48f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeProfile.providerId.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = JarvisTextPrimary
                                        )
                                        Text(
                                            text = activeProfile.providerId.endpointBaseUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JarvisTextMuted
                                        )
                                    }
                                    Text(
                                        text = activeProfile.connectionState.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = stateColor,
                                        modifier = Modifier
                                            .background(JarvisSurfaceDark.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("provider_status_badge")
                                    )
                                }

                                if (!activeProfile.statusMessage.isNullOrBlank()) {
                                    Text(
                                        text = activeProfile.statusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = stateColor
                                    )
                                }

                                if (activeProfile.hasApiKey && activeProfile.maskedKeyPreview != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ElectricBlueDim.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Key,
                                                contentDescription = null,
                                                tint = IceCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Encrypted Key: ${activeProfile.maskedKeyPreview}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = IceCyanSoft
                                            )
                                        }
                                        IconButton(
                                            onClick = { onClearApiKey(activeProfile.providerId) },
                                            modifier = Modifier.testTag("clear_api_key_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = stringResource(R.string.settings_clear_key),
                                                tint = JarvisErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = apiKeyDraft,
                                    onValueChange = { apiKeyDraft = it },
                                    label = { Text(stringResource(R.string.settings_api_key_label)) },
                                    placeholder = {
                                        Text(
                                            "${activeProfile.providerId.keyHint} (${stringResource(R.string.settings_api_key_hint)})",
                                            color = JarvisTextMuted
                                        )
                                    },
                                    singleLine = true,
                                    visualTransformation = if (revealDraft) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { revealDraft = !revealDraft }) {
                                            Icon(
                                                imageVector = if (revealDraft) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = if (revealDraft) "Hide API key" else "Show API key",
                                                tint = JarvisTextSecondary
                                            )
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = IceCyan,
                                        unfocusedBorderColor = JarvisHairlineBorder,
                                        focusedTextColor = JarvisTextPrimary,
                                        unfocusedTextColor = JarvisTextPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("api_key_input")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            onSaveApiKey(activeProfile.providerId, apiKeyDraft)
                                            apiKeyDraft = ""
                                        },
                                        enabled = apiKeyDraft.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricBlue,
                                            contentColor = JarvisDeepBlack
                                        ),
                                        modifier = Modifier.testTag("save_api_key_button")
                                    ) {
                                        Text(stringResource(R.string.settings_save_key))
                                    }

                                    OutlinedButton(
                                        onClick = { onTestConnection(activeProfile.providerId) },
                                        enabled = activeProfile.hasApiKey &&
                                            activeProfile.connectionState != ProviderConnectionState.TESTING,
                                        border = BorderStroke(1.dp, IceCyan.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = IceCyan),
                                        modifier = Modifier.testTag("test_connection_button")
                                    ) {
                                        if (activeProfile.connectionState == ProviderConnectionState.TESTING) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = IceCyan
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.NetworkCheck,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.settings_test_connection))
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.settings_model_label).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JarvisTextSecondary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeProfile.providerId.availableModels.forEach { model ->
                                        FilterChip(
                                            selected = activeProfile.selectedModel == model,
                                            onClick = {
                                                customModelDraft = ""
                                                onSelectModel(activeProfile.providerId, model)
                                            },
                                            label = { Text(model, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IceCyanDim,
                                                selectedLabelColor = IceCyan
                                            ),
                                            modifier = Modifier.testTag("model_chip_$model")
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customModelDraft,
                                        onValueChange = { customModelDraft = it },
                                        placeholder = {
                                            Text(
                                                stringResource(R.string.settings_custom_model_hint),
                                                color = JarvisTextMuted
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("custom_model_input")
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            onSelectModel(activeProfile.providerId, customModelDraft)
                                        },
                                        enabled = customModelDraft.isNotBlank()
                                    ) {
                                        Text("Use")
                                    }
                                }
                            }
                        }
                    }
                }

                // 10-Layer Architecture Inspector
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = IceCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_architecture_section).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = IceCyan
                        )
                    }
                }

                items(architectureLayers, key = { it.number }) { layer ->
                    GlassCard(
                        shape = RoundedCornerShape(14.dp),
                        fillColor = GlassPanelFill,
                        brightRimColor = if (layer.isReservedSlot) {
                            JarvisWarningAmber.copy(alpha = 0.45f)
                        } else {
                            GlassBorderBright.copy(alpha = 0.3f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "L${layer.number.toString().padStart(2, '0')} • ${layer.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JarvisTextPrimary
                                )
                                Text(
                                    text = layer.role,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JarvisTextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = layer.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (layer.isReservedSlot) JarvisWarningAmber else IceCyanSoft
                            )
                        }
                    }
                }
            }
        }
    }
}
