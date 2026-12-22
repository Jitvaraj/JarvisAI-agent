package com.example.jarvis.layers.layer01_presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jarvis.core.ExecutionRecord
import com.example.jarvis.core.ExecutionStatus
import com.example.jarvis.core.McpServerSlot
import com.example.jarvis.core.ToolDefinition
import com.example.jarvis.core.ToolRiskTier
import com.example.jarvis.layers.layer01_presentation.components.GlassCard
import com.example.jarvis.layers.layer01_presentation.components.JarvisGlassBackdrop
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueDim
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassPanelFill
import com.example.ui.theme.GlassPanelFillHigh
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceCyanDim
import com.example.ui.theme.IceCyanSoft
import com.example.ui.theme.JarvisErrorContainer
import com.example.ui.theme.JarvisErrorRed
import com.example.ui.theme.JarvisSurfaceDark
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.JarvisWarningAmber
import com.example.ui.theme.JarvisWarningContainer

@Composable
fun ToolsScreen(
    tools: List<ToolDefinition>,
    mcpSlots: List<McpServerSlot>,
    executionLogs: List<ExecutionRecord>,
    onTestBoundary: (ToolDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "LAYER 07 & 08 • ${stringResource(R.string.tools_screen_title)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = JarvisTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GlassCard(
                            shape = RoundedCornerShape(14.dp),
                            fillColor = JarvisWarningContainer,
                            brightRimColor = JarvisWarningAmber.copy(alpha = 0.55f),
                            subtleRimColor = JarvisWarningAmber.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = JarvisWarningAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.tools_foundation_notice),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JarvisTextPrimary
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.tools_registry_title).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = IceCyan
                    )
                }

                items(tools, key = { it.id }) { tool ->
                    ToolCard(
                        tool = tool,
                        onTestBoundary = { onTestBoundary(tool) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.tools_mcp_slots_title).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlueBright
                    )
                }

                items(mcpSlots, key = { it.id }) { slot ->
                    McpSlotCard(slot = slot)
                }

                if (executionLogs.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "RECENT LAYER 08 EXECUTION LOGS",
                            style = MaterialTheme.typography.labelMedium,
                            color = IceCyanSoft
                        )
                    }
                    items(executionLogs.take(6), key = { it.id }) { record ->
                        ExecutionLogRow(record = record)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    tool: ToolDefinition,
    onTestBoundary: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val isLocalSafe = tool.riskTier == ToolRiskTier.READ_ONLY_LOCAL
    val tierColor = if (isLocalSafe) IceCyan else JarvisErrorRed
    val tierContainer = if (isLocalSafe) ElectricBlueDim else JarvisErrorContainer

    GlassCard(
        shape = RoundedCornerShape(16.dp),
        fillColor = GlassPanelFillHigh,
        brightRimColor = GlassBorderBright.copy(alpha = 0.42f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_card_${tool.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = if (isLocalSafe) IceCyan else JarvisWarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tool.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisTextPrimary
                    )
                }

                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Hide schema" else "Show schema",
                        tint = JarvisTextSecondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tool.riskTier.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = tierColor,
                    modifier = Modifier
                        .background(tierContainer, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = tool.source.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlueBright,
                    modifier = Modifier
                        .background(IceCyanDim, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextSecondary
            )

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .background(JarvisSurfaceDark.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Permission: ${tool.requiredPermission}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IceCyanSoft
                    )
                    Text(
                        text = "Input Schema: ${tool.inputSchemaJson}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextSecondary
                    )
                    Text(
                        text = "Output Schema: ${tool.outputSchemaJson}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onTestBoundary,
                border = BorderStroke(1.dp, (if (isLocalSafe) IceCyan else JarvisWarningAmber).copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (isLocalSafe) IceCyanSoft else JarvisWarningAmber
                ),
                modifier = Modifier.testTag("test_tool_${tool.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.tools_test_boundary))
            }
        }
    }
}

@Composable
private fun McpSlotCard(slot: McpServerSlot) {
    GlassCard(
        shape = RoundedCornerShape(16.dp),
        fillColor = GlassPanelFill,
        brightRimColor = IceCyan.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Hub,
                    contentDescription = null,
                    tint = IceCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = slot.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${slot.state.label} • ${slot.transport}",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisWarningAmber
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = slot.description,
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Endpoint Slot: ${slot.endpointPlaceholder}",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisTextMuted
            )
        }
    }
}

@Composable
private fun ExecutionLogRow(record: ExecutionRecord) {
    val isAllowed = record.status == ExecutionStatus.SUCCEEDED
    GlassCard(
        shape = RoundedCornerShape(12.dp),
        fillColor = GlassPanelFill,
        brightRimColor = (if (isAllowed) IceCyan else JarvisErrorRed).copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = record.toolName,
                    style = MaterialTheme.typography.titleSmall,
                    color = JarvisTextPrimary
                )
                Text(
                    text = "${record.status.label.uppercase()} • SIMULATED",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isAllowed) IceCyan else JarvisErrorRed
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = record.outputSummary ?: record.jgeDecisionReason,
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextSecondary
            )
        }
    }
}
