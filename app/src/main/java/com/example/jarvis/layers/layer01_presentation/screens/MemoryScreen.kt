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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jarvis.core.KnowledgeDocument
import com.example.jarvis.core.MemoryCategory
import com.example.jarvis.core.MemoryEntry
import com.example.jarvis.layers.layer01_presentation.components.GlassCard
import com.example.jarvis.layers.layer01_presentation.components.JarvisGlassBackdrop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueDim
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassPanelFill
import com.example.ui.theme.GlassPanelFillHigh
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceCyanDim
import com.example.ui.theme.IceCyanSoft
import com.example.ui.theme.JarvisDeepBlack
import com.example.ui.theme.JarvisHairlineBorder
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@Composable
fun MemoryScreen(
    memories: List<MemoryEntry>,
    preferences: Map<String, String>,
    knowledgeDocs: List<KnowledgeDocument>,
    onSaveMemory: (key: String, value: String, category: MemoryCategory, pinned: Boolean) -> Unit,
    onTogglePinMemory: (id: String, pinned: Boolean) -> Unit,
    onDeleteMemory: (id: String) -> Unit,
    onAddKnowledge: (title: String, content: String, tagsRaw: String) -> Unit,
    onDeleteKnowledge: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var showAddKnowledgeDialog by remember { mutableStateOf(false) }

    val filteredMemories = remember(memories, searchQuery) {
        if (searchQuery.isBlank()) memories
        else memories.filter {
            it.key.contains(searchQuery, ignoreCase = true) ||
                it.value.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredDocs = remember(knowledgeDocs, searchQuery) {
        if (searchQuery.isBlank()) knowledgeDocs
        else knowledgeDocs.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.content.contains(searchQuery, ignoreCase = true) ||
                it.tags.any { tag -> tag.contains(searchQuery, ignoreCase = true) }
        }
    }

    JarvisGlassBackdrop(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) showAddMemoryDialog = true
                        else showAddKnowledgeDialog = true
                    },
                    containerColor = ElectricBlue,
                    contentColor = JarvisDeepBlack,
                    modifier = Modifier.testTag("memory_add_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(
                            if (selectedTab == 0) R.string.memory_add_fact else R.string.knowledge_add_doc
                        )
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 860.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (selectedTab == 0) "LAYER 06 • MEMORY & CONTEXT" else "LAYER 09 • KNOWLEDGE STORE",
                        style = MaterialTheme.typography.headlineSmall,
                        color = JarvisTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (selectedTab == 0) {
                            "Local-first Room memory, pinned context & preferences (${memories.size} entries, ${preferences.size} prefs)."
                        } else {
                            "Independent local document retrieval layer (${knowledgeDocs.size} indexed docs). External connectors reserved."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = GlassPanelFill,
                        contentColor = IceCyan,
                        indicator = { tabPositions ->
                            SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = IceCyan
                            )
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(stringResource(R.string.memory_tab_context)) },
                            modifier = Modifier.testTag("tab_memory_context")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(stringResource(R.string.memory_tab_knowledge)) },
                            modifier = Modifier.testTag("tab_knowledge_store")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = JarvisTextSecondary
                            )
                        },
                        placeholder = {
                            Text(
                                text = stringResource(
                                    if (selectedTab == 0) R.string.memory_search_hint else R.string.knowledge_search_hint
                                ),
                                color = JarvisTextMuted
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IceCyan,
                            unfocusedBorderColor = JarvisHairlineBorder,
                            focusedContainerColor = GlassPanelFill,
                            unfocusedContainerColor = GlassPanelFill,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_search_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedTab == 0) {
                        if (filteredMemories.isEmpty()) {
                            EmptyLayerState(
                                icon = Icons.Default.Memory,
                                title = stringResource(R.string.memory_empty_title),
                                subtitle = stringResource(R.string.memory_empty_subtitle),
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(bottom = 84.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredMemories, key = { it.id }) { entry ->
                                    MemoryEntryCard(
                                        entry = entry,
                                        onTogglePin = { onTogglePinMemory(entry.id, !entry.isPinned) },
                                        onDelete = { onDeleteMemory(entry.id) }
                                    )
                                }
                            }
                        }
                    } else {
                        if (filteredDocs.isEmpty()) {
                            EmptyLayerState(
                                icon = Icons.Default.Description,
                                title = stringResource(R.string.knowledge_empty_title),
                                subtitle = stringResource(R.string.knowledge_empty_subtitle),
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(bottom = 84.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredDocs, key = { it.id }) { doc ->
                                    KnowledgeDocumentCard(
                                        document = doc,
                                        onDelete = { onDeleteKnowledge(doc.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMemoryDialog) {
        AddMemoryDialog(
            onDismiss = { showAddMemoryDialog = false },
            onSave = { key, value, category, pinned ->
                onSaveMemory(key, value, category, pinned)
                showAddMemoryDialog = false
            }
        )
    }

    if (showAddKnowledgeDialog) {
        AddKnowledgeDialog(
            onDismiss = { showAddKnowledgeDialog = false },
            onSave = { title, content, tags ->
                onAddKnowledge(title, content, tags)
                showAddKnowledgeDialog = false
            }
        )
    }
}

@Composable
private fun MemoryEntryCard(
    entry: MemoryEntry,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        shape = RoundedCornerShape(16.dp),
        fillColor = GlassPanelFillHigh,
        brightRimColor = if (entry.isPinned) IceCyan.copy(alpha = 0.55f) else GlassBorderBright.copy(alpha = 0.35f),
        subtleRimColor = GlassBorderSubtle,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = IceCyanSoft,
                        modifier = Modifier
                            .background(ElectricBlueDim, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = entry.key,
                        style = MaterialTheme.typography.titleSmall,
                        color = JarvisTextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = entry.value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextSecondary
                )
            }

            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (entry.isPinned) "Unpin memory" else "Pin memory",
                    tint = if (entry.isPinned) IceCyan else JarvisTextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete memory",
                    tint = JarvisTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun KnowledgeDocumentCard(
    document: KnowledgeDocument,
    onDelete: () -> Unit
) {
    GlassCard(
        shape = RoundedCornerShape(16.dp),
        fillColor = GlassPanelFillHigh,
        brightRimColor = GlassBorderBright.copy(alpha = 0.42f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("knowledge_card_${document.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.sourceType.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = IceCyan,
                        modifier = Modifier
                            .background(IceCyanDim, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = document.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisTextPrimary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete knowledge document",
                        tint = JarvisTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = document.content,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextSecondary
            )
            if (document.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = document.tags.joinToString("  •  ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlueBright
                )
            }
        }
    }
}

@Composable
private fun EmptyLayerState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = IceCyan.copy(alpha = 0.7f),
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = JarvisTextPrimary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = JarvisTextSecondary
        )
    }
}

@Composable
private fun AddMemoryDialog(
    onDismiss: () -> Unit,
    onSave: (key: String, value: String, category: MemoryCategory, pinned: Boolean) -> Unit
) {
    var key by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MemoryCategory.FACT) }
    var pinned by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JarvisSurfaceElevated,
        title = { Text("Store Memory Fact (Layer 06)", color = JarvisTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlueDim,
                                selectedLabelColor = IceCyanSoft
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("Memory Key") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_memory_key")
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Value / Context") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_memory_value")
                )
                FilterChip(
                    selected = pinned,
                    onClick = { pinned = !pinned },
                    label = { Text(if (pinned) "Pinned to Context" else "Standard Memory") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(key, value, category, pinned) },
                enabled = key.isNotBlank() && value.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = JarvisDeepBlack),
                modifier = Modifier.testTag("dialog_memory_save")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = JarvisTextSecondary)
            }
        }
    )
}

@Composable
private fun AddKnowledgeDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, tags: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JarvisSurfaceElevated,
        title = { Text("Add Knowledge Document (Layer 09)", color = JarvisTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_knowledge_title")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Content") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_knowledge_content")
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, tags) },
                enabled = title.isNotBlank() && content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = JarvisDeepBlack),
                modifier = Modifier.testTag("dialog_knowledge_save")
            ) {
                Text("Index")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = JarvisTextSecondary)
            }
        }
    )
}
