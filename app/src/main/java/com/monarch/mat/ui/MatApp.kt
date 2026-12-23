package com.monarch.mat.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.monarch.mat.collab.MultiplayerWorkspace
import com.monarch.mat.feature.models.ModelsPanel
import com.monarch.mat.feature.terminal.TerminalPanel
import com.monarch.mat.pets.CompanionPetPill
import com.monarch.mat.pets.PetMood
import com.monarch.mat.pets.PetPickerDialog
import com.monarch.mat.pets.PetSpecies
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
 * AntiGem-inspired app shell for Monarch AI Terminal (MAT):
 * Navigation drawer sidebar, theme switcher, animated Companion Pet pill,
 * 4-agent Cyber Hub, embedded Termux terminal, multi-file Code Editor,
 * Browser Preview, Multiplayer Team room, and local GGUF model manager.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatApp() {
    var selectedView by remember { mutableIntStateOf(0) }
    var themeMode by remember { mutableStateOf(MatThemeMode.MIDNIGHT) }
    var selectedPet by remember { mutableStateOf(PetSpecies.MONARCH) }
    var petMood by remember { mutableStateOf(PetMood.IDLE) }
    var showPetPicker by remember { mutableStateOf(false) }

    val multiplayer = remember { MultiplayerWorkspace() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = matColorScheme(themeMode)) {
        if (showPetPicker) {
            PetPickerDialog(
                selected = selectedPet,
                onSelect = { selectedPet = it },
                onDismiss = { showPetPicker = false }
            )
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Column(Modifier.padding(16.dp)) {
                        Text("Monarch AI", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Pocket Cyber & Multi-Agent IDE • v0.2.0",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    DESTINATIONS.forEach { dest ->
                        NavigationDrawerItem(
                            label = { Text("${dest.emoji}  ${dest.label}") },
                            selected = selectedView == dest.index,
                            onClick = {
                                selectedView = dest.index
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp))
                    NavigationDrawerItem(
                        label = { Text("${selectedPet.emoji}  Companion Pets (${selectedPet.displayName})") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showPetPicker = true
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
                                selected = themeMode == mode,
                                onClick = { themeMode = mode },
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
                                    DESTINATIONS[selectedView].label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        },
                        actions = {
                            CompanionPetPill(
                                species = selectedPet,
                                mood = petMood,
                                onClick = { showPetPicker = true }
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
                    when (selectedView) {
                        0 -> CyberHubPanel(
                            multiplayer = multiplayer,
                            onPetMoodChange = { petMood = it },
                            modifier = Modifier.fillMaxSize()
                        )
                        1 -> TerminalPanel(modifier = Modifier.fillMaxSize())
                        2 -> EditorAuditView(
                            multiplayer = multiplayer,
                            onPetMoodChange = { petMood = it },
                            modifier = Modifier.fillMaxSize()
                        )
                        3 -> BrowserPreviewPanel(modifier = Modifier.fillMaxSize())
                        4 -> MultiplayerTeamPanel(
                            multiplayer = multiplayer,
                            modifier = Modifier.fillMaxSize()
                        )
                        5 -> ModelsPanel(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
