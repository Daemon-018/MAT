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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
    DrawerDestination(0, "🤖", "Agent Chat"),
    DrawerDestination(1, "💻", "Linux Terminal"),
    DrawerDestination(2, "📝", "Code Editor & Audit"),
    DrawerDestination(3, "🌐", "Browser Preview"),
    DrawerDestination(4, "👥", "Multiplayer Team"),
    DrawerDestination(5, "🧠", "Local Models (GGUF)")
)

/**
 * Eta/AntiGem-inspired shell for Monarch AI (MAT) v0.5.0:
 * - Floating circular header controls + centered title + status-dot subtitle
 * - Sliding overlay drawer with searchable chat history, checkpoints, themes (incl. Pure Black AMOLED) & pets
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatApp() {
    val context = LocalContext.current
    val appState = remember { MatAppState(context.applicationContext) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var historyQuery by remember { mutableStateOf("") }
    var cloneUrl by remember { mutableStateOf("") }

    // Trigger recomposition when conversation store updates.
    @Suppress("UNUSED_VARIABLE")
    val tick = appState.storeTick
    val filteredSessions = appState.conversationStore.searchSessions(historyQuery)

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
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Monarch AI", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "v0.5.0 • AntiGem-inspired Cyber IDE",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Workspace switcher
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

                        HorizontalDivider(Modifier.padding(vertical = 8.dp))

                        // Searchable Chat History (Eta sidebar)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text("Chat History", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = {
                                appState.newChat()
                                scope.launch { drawerState.close() }
                            }) { Text("+ New") }
                        }
                        OutlinedTextField(
                            value = historyQuery,
                            onValueChange = { historyQuery = it },
                            placeholder = { Text("Search chats...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        filteredSessions.forEach { session ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                            ) {
                                NavigationDrawerItem(
                                    label = { Text("${session.title} (${session.createdAt})") },
                                    selected = session.id == appState.conversationStore.activeSessionId && appState.selectedView == 0,
                                    onClick = {
                                        appState.selectChat(session.id)
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { appState.deleteChat(session.id) }) {
                                    Text("×")
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    appState.backupChatsToTerminal()
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Backup", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = {
                                    appState.restoreLatestChatsToTerminal()
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Restore", style = MaterialTheme.typography.labelSmall) }
                        }

                        HorizontalDivider(Modifier.padding(vertical = 8.dp))

                        // Clone GitHub Repo (uses bundled assets/bin/git_clone.sh)
                        Text(
                            "Clone Public Repo",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = cloneUrl,
                                onValueChange = { cloneUrl = it },
                                placeholder = { Text("https://github.com/...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = {
                                if (appState.cloneRepoToTerminal(cloneUrl)) {
                                    cloneUrl = ""
                                    scope.launch { drawerState.close() }
                                }
                            }) { Text("Clone", style = MaterialTheme.typography.labelSmall) }
                        }

                        HorizontalDivider(Modifier.padding(vertical = 8.dp))

                        // Project Checkpoints (AntiGem undo snapshots)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text("Checkpoints (${appState.checkpoints.size})", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { appState.createCheckpoint("drawer") }) { Text("+ Save") }
                        }
                        appState.checkpoints.take(3).forEach { cp ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "${cp.label} (${cp.fileCount}f)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedButton(onClick = {
                                    appState.restoreCheckpoint(cp)
                                    scope.launch { drawerState.close() }
                                }) { Text("Restore", style = MaterialTheme.typography.labelSmall) }
                            }
                        }

                        HorizontalDivider(Modifier.padding(vertical = 8.dp))

                        // Companion Pets + TokenSaver + Themes
                        NavigationDrawerItem(
                            label = { Text("${appState.selectedPet.emoji}  Companion Pets (${appState.selectedPet.displayName})") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                appState.showPetPicker = true
                            },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        ) {
                            Text("TokenSaver", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = appState.tokenSaverOn,
                                onCheckedChange = { appState.updateTokenSaver(it) }
                            )
                        }
                        Text(
                            "Theme",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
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
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                TextButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Text("☰", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        },
                        title = {
                            Column(modifier = Modifier.padding(start = 6.dp)) {
                                Text("Monarch AI", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "● ${appState.selectedHarness.displayName} • ${DESTINATIONS[appState.selectedView].label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        },
                        actions = {
                            CompanionPetPill(
                                species = appState.selectedPet,
                                mood = appState.petMood,
                                onClick = { appState.showPetPicker = true }
                            )
                            Spacer(Modifier.width(4.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                TextButton(onClick = { appState.newChat() }) {
                                    Text("+", style = MaterialTheme.typography.titleMedium)
                                }
                            }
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
                        0 -> CyberHubPanel(state = appState, modifier = Modifier.fillMaxSize())
                        1 -> TerminalPanel(
                            modifier = Modifier.fillMaxSize(),
                            pendingCommand = appState.pendingTerminalCommand,
                            onCommandConsumed = { appState.consumeTerminalCommand() }
                        )
                        2 -> EditorAuditView(state = appState, modifier = Modifier.fillMaxSize())
                        3 -> BrowserPreviewPanel(state = appState, modifier = Modifier.fillMaxSize())
                        4 -> MultiplayerTeamPanel(state = appState, modifier = Modifier.fillMaxSize())
                        5 -> ModelsPanel(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
