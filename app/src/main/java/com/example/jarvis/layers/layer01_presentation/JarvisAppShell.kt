package com.example.jarvis.layers.layer01_presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.jarvis.layers.layer01_presentation.screens.ActivityScreen
import com.example.jarvis.layers.layer01_presentation.screens.AgentHomeScreen
import com.example.jarvis.layers.layer01_presentation.screens.MemoryScreen
import com.example.jarvis.layers.layer01_presentation.screens.SettingsScreen
import com.example.jarvis.layers.layer01_presentation.screens.ToolsScreen
import com.example.ui.theme.ElectricBlueDim
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassPanelFillHigh
import com.example.ui.theme.IceCyan
import com.example.ui.theme.JarvisDeepBlack
import com.example.ui.theme.JarvisHairlineBorder
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextSecondary
import kotlinx.coroutines.launch

object JarvisRoutes {
    const val AGENT = "agent"
    const val MEMORY = "memory"
    const val TOOLS = "tools"
    const val ACTIVITY = "activity"
    const val SETTINGS = "settings"
}

private data class JarvisNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_DESTINATIONS = listOf(
    JarvisNavDestination(JarvisRoutes.AGENT, R.string.nav_agent, Icons.Filled.BlurOn, Icons.Outlined.BlurOn, "nav_agent"),
    JarvisNavDestination(JarvisRoutes.MEMORY, R.string.nav_memory, Icons.Filled.Memory, Icons.Outlined.Memory, "nav_memory"),
    JarvisNavDestination(JarvisRoutes.TOOLS, R.string.nav_tools, Icons.Filled.Build, Icons.Outlined.Build, "nav_tools"),
    JarvisNavDestination(JarvisRoutes.ACTIVITY, R.string.nav_activity, Icons.Filled.Timeline, Icons.Outlined.Timeline, "nav_activity"),
    JarvisNavDestination(JarvisRoutes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun JarvisAppShell(
    viewModel: JarvisViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val processingState by viewModel.processingState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val inputText by viewModel.inputText.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val providerProfiles by viewModel.providerProfiles.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val knowledgeDocs by viewModel.knowledgeDocs.collectAsStateWithLifecycle()
    val registeredTools by viewModel.registeredTools.collectAsStateWithLifecycle()
    val mcpSlots by viewModel.mcpSlots.collectAsStateWithLifecycle()
    val executionLogs by viewModel.executionLogs.collectAsStateWithLifecycle()
    val activityEvents by viewModel.activityEvents.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.uiNotifications.collect { note ->
            snackbarHostState.showSnackbar("${note.title}: ${note.message}")
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val copiedFeedbackText = stringResource(R.string.copied_feedback)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = JarvisDeepBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = GlassPanelFillHigh,
                        contentColor = IceCyan,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.04f), Color.Transparent)
                                )
                            )
                            .border(0.5.dp, GlassBorderBright.copy(alpha = 0.25f))
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = IceCyan,
                                    selectedTextColor = IceCyan,
                                    indicatorColor = ElectricBlueDim,
                                    unselectedIconColor = JarvisTextMuted,
                                    unselectedTextColor = JarvisTextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = GlassPanelFillHigh,
                        contentColor = IceCyan,
                        modifier = Modifier
                            .fillMaxHeight()
                            .border(0.5.dp, JarvisHairlineBorder)
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = IceCyan,
                                    selectedTextColor = IceCyan,
                                    indicatorColor = ElectricBlueDim,
                                    unselectedIconColor = JarvisTextMuted,
                                    unselectedTextColor = JarvisTextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = JarvisRoutes.AGENT,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(JarvisRoutes.AGENT) {
                        AgentHomeScreen(
                            processingState = processingState,
                            messages = messages,
                            inputText = inputText,
                            pendingAttachments = pendingAttachments,
                            activeProvider = providerProfiles.firstOrNull { it.isActive },
                            onInputTextChanged = viewModel::updateInputText,
                            onSendClicked = viewModel::submitUserInput,
                            onStopClicked = viewModel::cancelActiveGeneration,
                            onAttachmentAdded = viewModel::addAttachment,
                            onAttachmentRemoved = viewModel::removeAttachment,
                            onMicClicked = viewModel::triggerVoicePlaceholder,
                            onRetryMessage = viewModel::retryFailedMessage,
                            onClearSession = viewModel::clearSessionConversation,
                            onCopiedNotice = {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(copiedFeedbackText)
                                }
                            }
                        )
                    }
                    composable(JarvisRoutes.MEMORY) {
                        MemoryScreen(
                            memories = memories,
                            preferences = preferences,
                            knowledgeDocs = knowledgeDocs,
                            onSaveMemory = viewModel::saveMemoryEntry,
                            onTogglePinMemory = viewModel::toggleMemoryPin,
                            onDeleteMemory = viewModel::deleteMemory,
                            onAddKnowledge = viewModel::addKnowledgeDocument,
                            onDeleteKnowledge = viewModel::deleteKnowledgeDocument
                        )
                    }
                    composable(JarvisRoutes.TOOLS) {
                        ToolsScreen(
                            tools = registeredTools,
                            mcpSlots = mcpSlots,
                            executionLogs = executionLogs,
                            onTestBoundary = viewModel::testToolBoundary
                        )
                    }
                    composable(JarvisRoutes.ACTIVITY) {
                        ActivityScreen(
                            events = activityEvents,
                            onClearLogs = viewModel::clearActivityLog
                        )
                    }
                    composable(JarvisRoutes.SETTINGS) {
                        SettingsScreen(
                            providerProfiles = providerProfiles,
                            architectureLayers = viewModel.architectureOverview,
                            onSelectProvider = viewModel::selectProvider,
                            onSelectModel = viewModel::selectModel,
                            onSaveApiKey = viewModel::saveApiKey,
                            onClearApiKey = viewModel::clearApiKey,
                            onTestConnection = viewModel::testProviderConnection
                        )
                    }
                }
            }
        }
    }
}
