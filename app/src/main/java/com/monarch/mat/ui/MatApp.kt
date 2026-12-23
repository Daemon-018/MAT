package com.monarch.mat.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.monarch.mat.collab.MultiplayerWorkspace
import com.monarch.mat.core.model.TaskContext
import com.monarch.mat.feature.chat.ChatPanel
import com.monarch.mat.feature.models.ModelsPanel
import com.monarch.mat.feature.terminal.TerminalPanel
import com.monarch.mat.pets.CompanionPetPill
import com.monarch.mat.pets.PetMood
import com.monarch.mat.pets.PetPickerDialog
import com.monarch.mat.pets.PetSpecies

private val TABS = listOf("Chat", "Cyber Hub", "Terminal", "Browser", "Team", "Models")

/**
 * App shell: top bar with Companion Pet pill + scrollable tab row across
 * Chat, Cyber Hub (Free Agents + TokenSaver + Debian Proot + AppSec),
 * embedded Terminal, Browser Preview, Multiplayer Team, and GGUF Models.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedContext by remember { mutableStateOf(TaskContext.BUILD) }
    var selectedPet by remember { mutableStateOf(PetSpecies.MONARCH) }
    var petMood by remember { mutableStateOf(PetMood.IDLE) }
    var showPetPicker by remember { mutableStateOf(false) }
    val multiplayer = remember { MultiplayerWorkspace() }

    if (showPetPicker) {
        PetPickerDialog(
            selected = selectedPet,
            onSelect = { selectedPet = it },
            onDismiss = { showPetPicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Monarch AI (MAT)") },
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
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
                TABS.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }
            when (selectedTab) {
                0 -> ContextPicker(
                    selected = selectedContext,
                    onSelect = { selectedContext = it }
                ) { ChatPanel(context = selectedContext, modifier = Modifier.fillMaxSize()) }
                1 -> CyberHubPanel(
                    multiplayer = multiplayer,
                    onPetMoodChange = { petMood = it },
                    modifier = Modifier.fillMaxSize()
                )
                2 -> TerminalPanel(modifier = Modifier.fillMaxSize())
                3 -> BrowserPreviewPanel(modifier = Modifier.fillMaxSize())
                4 -> MultiplayerTeamPanel(multiplayer = multiplayer, modifier = Modifier.fillMaxSize())
                5 -> ModelsPanel(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun ContextPicker(
    selected: TaskContext,
    onSelect: (TaskContext) -> Unit,
    content: @Composable () -> Unit
) {
    Column {
        TabRow(selectedTabIndex = selected.ordinal) {
            TaskContext.entries.forEach { context ->
                Tab(
                    selected = selected == context,
                    onClick = { onSelect(context) },
                    text = { Text(context.label, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
        content()
    }
}
