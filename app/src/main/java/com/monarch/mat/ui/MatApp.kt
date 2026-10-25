package com.monarch.mat.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.monarch.mat.core.model.TaskContext

import com.monarch.mat.feature.chat.ChatPanel
import com.monarch.mat.feature.models.ModelsPanel
import com.monarch.mat.feature.terminal.TerminalPanel

private val TABS = listOf("Chat", "Terminal", "Models")

/**
 * App shell: top bar + tab row for the three surfaces available in this
 * milestone. The Build/Learn/Red/Blue contexts are picked inside Chat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedContext by remember { mutableStateOf(TaskContext.BUILD) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Monarch AI Terminal") }) },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(selectedTabIndex = selectedTab) {
                TABS.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) },
                    )
                }
            }
            when (selectedTab) {
                0 -> ContextPicker(
                    selected = selectedContext,
                    onSelect = { selectedContext = it },
                ) { ChatPanel(context = selectedContext, modifier = Modifier.fillMaxSize()) }
                1 -> TerminalPanel(modifier = Modifier.fillMaxSize())
                2 -> ModelsPanel(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun ContextPicker(
    selected: TaskContext,
    onSelect: (TaskContext) -> Unit,
    content: @Composable () -> Unit,
) {
    Column {
        TabRow(selectedTabIndex = selected.ordinal) {
            TaskContext.entries.forEach { context ->
                Tab(
                    selected = selected == context,
                    onClick = { onSelect(context) },
                    text = { Text(context.label, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }
        content()
    }
}
