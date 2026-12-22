package com.example.jarvis.layers.layer01_presentation.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.jarvis.core.ActivityCategory
import com.example.jarvis.core.ActivityEvent
import com.example.jarvis.layers.layer01_presentation.components.GlassCard
import com.example.jarvis.layers.layer01_presentation.components.JarvisGlassBackdrop
import com.example.ui.theme.ElectricBlueDim
import com.example.ui.theme.GlassPanelFillHigh
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceCyanSoft
import com.example.ui.theme.JarvisErrorContainer
import com.example.ui.theme.JarvisErrorRed
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.JarvisWarningAmber
import com.example.ui.theme.JarvisWarningContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ActivityFilter(val label: String) {
    ALL("All"),
    AGENT("Agent"),
    JGE_ARL("JGE / ARL"),
    TOOLS("Tools & Exec"),
    PROVIDER("Provider"),
    ERRORS("Errors")
}

@Composable
fun ActivityScreen(
    events: List<ActivityEvent>,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(ActivityFilter.ALL) }

    val filteredEvents = remember(events, selectedFilter) {
        when (selectedFilter) {
            ActivityFilter.ALL -> events
            ActivityFilter.AGENT -> events.filter {
                it.category == ActivityCategory.CONVERSATION || it.category == ActivityCategory.AGENT_STATE
            }
            ActivityFilter.JGE_ARL -> events.filter {
                it.category == ActivityCategory.JGE_GOVERNANCE || it.category == ActivityCategory.ARL_REASONING
            }
            ActivityFilter.TOOLS -> events.filter {
                it.category == ActivityCategory.TOOL_REQUEST || it.category == ActivityCategory.EXECUTION
            }
            ActivityFilter.PROVIDER -> events.filter { it.category == ActivityCategory.PROVIDER }
            ActivityFilter.ERRORS -> events.filter { it.isError || it.category == ActivityCategory.ERROR }
        }
    }

    JarvisGlassBackdrop(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TELEMETRY • ${stringResource(R.string.activity_screen_title)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = JarvisTextPrimary
                        )
                        Text(
                            text = "Real operations vs simulated foundation checks clearly separated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextSecondary
                        )
                    }
                    IconButton(
                        onClick = onClearLogs,
                        modifier = Modifier.testTag("clear_activity_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ClearAll,
                            contentDescription = "Clear activity log",
                            tint = JarvisTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ActivityFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlueDim,
                                selectedLabelColor = IceCyanSoft
                            ),
                            modifier = Modifier.testTag("activity_filter_${filter.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filteredEvents.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = null,
                            tint = IceCyan.copy(alpha = 0.7f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.activity_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.activity_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredEvents, key = { it.id }) { event ->
                            ActivityEventCard(event = event)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityEventCard(event: ActivityEvent) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val timeString = remember(event.timestampMs) { timeFormatter.format(Date(event.timestampMs)) }

    val borderColor = when {
        event.isError -> JarvisErrorRed.copy(alpha = 0.55f)
        event.isSimulated -> JarvisWarningAmber.copy(alpha = 0.42f)
        else -> IceCyan.copy(alpha = 0.45f)
    }

    GlassCard(
        shape = RoundedCornerShape(14.dp),
        fillColor = GlassPanelFillHigh,
        brightRimColor = borderColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_event_${event.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "L${event.layerNumber.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IceCyan
                    )
                    Text(
                        text = when {
                            event.isError -> "ERROR"
                            event.isSimulated -> stringResource(R.string.activity_badge_simulated)
                            else -> stringResource(R.string.activity_badge_real)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            event.isError -> JarvisErrorRed
                            event.isSimulated -> JarvisWarningAmber
                            else -> IceCyanSoft
                        },
                        modifier = Modifier
                            .background(
                                color = when {
                                    event.isError -> JarvisErrorContainer
                                    event.isSimulated -> JarvisWarningContainer
                                    else -> ElectricBlueDim
                                },
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = timeString,
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisTextMuted
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleSmall,
                color = JarvisTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${event.layerName} • ${event.detail}",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextSecondary
            )
        }
    }
}
