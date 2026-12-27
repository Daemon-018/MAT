package com.monarch.mat.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.monarch.mat.feature.models.ModelsPanel
import com.monarch.mat.feature.terminal.TerminalPanel
import com.monarch.mat.pets.CompanionPetPill
import com.monarch.mat.pets.PetPickerDialog
import kotlinx.coroutines.launch

private data class DrawerDestination(val index: Int, val emoji: String, val label: String)

private val DESTINATIONS = listOf(
    DrawerDestination(0, "🤖", "Agent Chat & Cyber Hub"),
    DrawerDestination(1, "💻", "Linux Terminal"),
    DrawerDestination(2, "📝", "Code Editor & Audit"),
    DrawerDestination(3, "🌐", "Browser Preview"),
    DrawerDestination(4, "👥", "Multiplayer Team"),
    DrawerDestination(5, "🧠", "Local Models (GGUF)")
)

/**
 * Cohesive AntiGem-inspired shell for Monarch AI Terminal (MAT) v0.4.0.
 * All workspace tabs share one hoisted [MatAppState] and one unified
 * `terminal-home` workspace directory.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatApp() {
    val context = LocalContext.current
    val appState = remember { MatAppState(context.applicationContext) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = matColorScheme(appState.themeMode)) {
        if (appState.showPetPicker) {
            PetPickerDialog(
                selected = appState.selectedPet,
                onSelect = { appState.updatePet(it) },
                onDismiss = { appState.showPetPicker = false }
            )
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Column(Modifier.padding(16.dp)) {
                        Text("Monarch AI", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Pocket Cyber & Multi-Agent IDE • v0.4.0",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Workspace: terminal-home",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    DESTINATIONS.forEach { dest ->
                        NavigationDrawerItem(
                            label = { Text("${dest.emoji}  ${dest.label}") },
                            selected = appState.selectedView == dest.index,
                            onClick = {
                                appState.selectedView = dest.index
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp))
                    NavigationDrawerItem(
                        label = { Text("${appState.selectedPet.emoji}  Companion Pets (${appState.selectedPet.displayName})") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            appState.showPetPicker = true
                        },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Theme",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MatThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = appState.themeMode == mode,
                                onClick = { appState.updateTheme(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            TextButton(onClick = { scope.launch { drawerState.open() } }) {
                                Text("☰", style = MaterialTheme.typography.titleLarge)
                            }
                        },
                        title = {
                            Column {
                                Text("Monarch AI", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    DESTINATIONS[appState.selectedView].label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        },
                        actions = {
                            CompanionPetPill(
                                species = appState.selectedPet,
                                mood = appState.petMood,
                                onClick = { appState.showPetPicker = true }
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (appState.selectedView) {
                        0 -> CyberHubPanel(
                            state = appState,
                            modifier = Modifier.fillMaxSize()
                        )
                        1 -> TerminalPanel(
                            modifier = Modifier.fillMaxSize(),
                            pendingCommand = appState.pendingTerminalCommand,
                            onCommandConsumed = { appState.consumeTerminalCommand() }
                        )
                        2 -> EditorAuditView(
                            state = appState,
                            modifier = Modifier.fillMaxSize()
                        )
                        3 -> BrowserPreviewPanel(
                            state = appState,
                            modifier = Modifier.fillMaxSize()
                        )
                        4 -> MultiplayerTeamPanel(
                            state = appState,
                            modifier = Modifier.fillMaxSize()
                        )
                        5 -> ModelsPanel(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
