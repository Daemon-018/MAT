package com.monarch.mat.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.monarch.mat.agents.AgentHarness
import com.monarch.mat.agents.FinOpsDecision
import com.monarch.mat.agents.LocalCommandBridge
import com.monarch.mat.agents.MessageType
import com.monarch.mat.audit.CyberRole
import com.monarch.mat.pets.PetMood
import com.monarch.mat.terminal.TermuxEnvInstaller
import kotlinx.coroutines.launch

@Composable
fun CyberHubPanel(
    state: MatAppState,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val commsFeed by state.messageBus.messages.collectAsState()
    var toolToInstall by remember { mutableStateOf("") }

    fun copyText(label: String, text: String) {
        ctx.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun runLive(cmd: String, label: String) {
        if (cmd.isBlank() || state.isRunningLive) return
        state.isRunningLive = true
        state.liveOutput = "$ $label\n"
        state.petMood = PetMood.WORKING
        scope.launch {
            val sb = StringBuilder(state.liveOutput)
            LocalCommandBridge.stream(cmd, state.workspaceDir).collect { line ->
                sb.append(line).append("\n")
                state.liveOutput = sb.toString()
            }
            state.isRunningLive = false
            val lastLine = state.liveOutput.trimEnd().lines().lastOrNull().orEmpty()
            val failed = lastLine.startsWith("[exit code:") && lastLine != "[exit code: 0]"
            state.petMood = if (failed) PetMood.NEEDS_ATTENTION else PetMood.DONE
            state.messageBus.post(
                from = "LocalBridge",
                to = state.selectedRole.displayName,
                type = if (failed) MessageType.PAUSED else MessageType.ANALYSIS,
                content = "$label finished."
            )
            state.multiplayer.recordEvent("Bridge", if (failed) "WARN" else "EXEC", label)
        }
    }

    Column(modifier = modifier.padding(12.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("TokenSaver + FinOps Guard", style = MaterialTheme.typography.labelLarge)
                    Switch(
                        checked = state.tokenSaverOn,
                        onCheckedChange = { state.updateTokenSaver(it) }
                    )
                }
                Text(
                    "Used: ${state.finOpsGuard.totalTokensUsed} tok • Saved: ${state.tokensSavedTotal} tok • Comms: ${commsFeed.size}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CyberRole.entries.forEach { role ->
                FilterChip(
                    selected = state.selectedRole == role,
                    onClick = { state.selectedRole = role },
                    label = { Text(role.displayName) }
                )
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AgentHarness.entries.forEach { harness ->
                FilterChip(
                    selected = state.selectedHarness == harness,
                    onClick = { state.selectedHarness = harness },
                    label = { Text(harness.displayName) }
                )
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            state.selectedRole.quickTemplates.forEach { (title, tpl) ->
                OutlinedButton(onClick = { state.prompt = tpl }) { Text(title) }
            }
        }

        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = state.prompt,
            onValueChange = { state.prompt = it },
            label = { Text("Task for ${state.selectedRole.displayName} or Full 4-Agent Team") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val text = state.prompt
                    if (text.isNotBlank() && !state.multiplayer.humanTakeoverActive.value) {
                        val wrapped = state.selectedRole.wrapPrompt(text)
                        val compressed = if (state.tokenSaverOn) state.tokenSaver.compress(wrapped) else null
                        val finalPrompt = compressed?.compressedPrompt ?: wrapped
                        state.tokensSavedTotal = state.tokenSaver.totalTokensSaved

                        val cmd = state.selectedHarness.buildCommand(finalPrompt, state.workspaceDir.absolutePath)
                        when (state.finOpsGuard.checkBeforeDispatch(cmd)) {
                            FinOpsDecision.Allowed -> {
                                state.finOpsGuard.recordUsage(state.selectedHarness, finalPrompt.length, 0)
                                state.generatedCommand = cmd
                                state.messageBus.post(
                                    from = state.selectedRole.displayName,
                                    to = state.selectedHarness.displayName,
                                    type = MessageType.TASK,
                                    content = text,
                                    tokensSaved = compressed?.tokensSaved ?: 0
                                )
                                runLive(cmd, "${state.selectedHarness.displayName} (${state.selectedRole.displayName})")
                            }
                            is FinOpsDecision.PausedLoopDetected -> {
                                state.petMood = PetMood.NEEDS_ATTENTION
                                state.generatedCommand = "Paused by FinOps Guard: repeated loop detected."
                                state.messageBus.post(state.selectedRole.displayName, "User", MessageType.PAUSED, state.generatedCommand)
                            }
                            is FinOpsDecision.PausedTokenCap -> {
                                state.petMood = PetMood.NEEDS_ATTENTION
                                state.generatedCommand = "Paused by FinOps Guard: token cap reached."
                            }
                            is FinOpsDecision.PausedBudgetExceeded -> {
                                state.petMood = PetMood.NEEDS_ATTENTION
                                state.generatedCommand = "Paused by FinOps Guard: budget exceeded."
                            }
                        }
                    }
                },
                enabled = !state.isRunningLive,
                modifier = Modifier.weight(1f)
            ) { Text("Run 1 Agent") }

            Button(
                onClick = {
                    val text = state.prompt
                    if (text.isNotBlank() && !state.multiplayer.humanTakeoverActive.value) {
                        state.petMood = PetMood.WORKING
                        state.generatedCommand = state.teamPipeline.runCollaborativePlan(
                            userTask = text,
                            harness = state.selectedHarness,
                            workspacePath = state.workspaceDir.absolutePath,
                            useTokenSaver = state.tokenSaverOn
                        )
                        state.tokensSavedTotal = state.tokenSaver.totalTokensSaved
                        state.multiplayer.recordEvent("TeamPipeline", "HANDOFF_4", text.take(80))
                        state.petMood = PetMood.DONE
                    }
                },
                enabled = !state.isRunningLive,
                modifier = Modifier.weight(1f)
            ) { Text("Run 4-Agent Team") }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = {
                state.generatedCommand = TermuxEnvInstaller.bootstrapProotEnvironmentCommand()
            }) { Text("1. Debian Proot") }
            OutlinedButton(onClick = {
                state.generatedCommand = TermuxEnvInstaller.installFreeAgentsCommand()
            }) { Text("2. Free Agents") }
            OutlinedButton(onClick = {
                state.generatedCommand = TermuxEnvInstaller.installAppSecToolsCommand()
            }) { Text("3. AppSec Tools") }
            OutlinedButton(onClick = {
                val findings = state.auditor.scanDirectoryOffline(state.workspaceDir)
                state.auditReport = state.auditor.generateMarkdownReport("MAT Workspace", findings)
                state.messageBus.post(
                    from = "AppSec Auditor",
                    to = CyberRole.BLUE_TEAM.displayName,
                    type = if (findings.isNotEmpty()) MessageType.FINDING else MessageType.ANALYSIS,
                    content = "Offline scan found ${findings.size} issues."
                )
                state.petMood = if (findings.isNotEmpty()) PetMood.ALERT_FOUND else PetMood.DONE
                state.multiplayer.recordEvent("AppSec", "SCAN", "Found ${findings.size} offline issues")
            }) { Text("Offline Audit") }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = toolToInstall,
                onValueChange = { toolToInstall = it },
                label = { Text("Any tool (apt/npm/pip)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                if (toolToInstall.isNotBlank()) {
                    state.generatedCommand = TermuxEnvInstaller.installAnyToolCommand(toolToInstall)
                    toolToInstall = ""
                }
            }) { Text("Prep") }
        }

        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.liveOutput.isNotBlank()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (state.isRunningLive) "Live Output (Running...)" else "Live Output (Done)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                OutlinedButton(onClick = { copyText("MAT Output", state.liveOutput) }) { Text("Copy") }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(state.liveOutput, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (state.generatedCommand.isNotBlank()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(10.dp)) {
                            Text("Command Ready", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { runLive(state.generatedCommand, "Bridge Exec") },
                                    enabled = !state.isRunningLive
                                ) { Text("▶ Live") }
                                OutlinedButton(onClick = { state.sendToTerminal(state.generatedCommand) }) {
                                    Text("→ Terminal")
                                }
                                OutlinedButton(onClick = { copyText("MAT Command", state.generatedCommand) }) {
                                    Text("Copy")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(state.generatedCommand, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (commsFeed.isNotEmpty()) {
                item { Text("Live Agent Comms (${commsFeed.size})", style = MaterialTheme.typography.labelLarge) }
                items(commsFeed.reversed()) { msg ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Column(Modifier.padding(8.dp)) {
                            Text(
                                "[${msg.timestamp}] ${msg.from} → ${msg.to} [${msg.type.badge}]" +
                                    if (msg.tokensSaved > 0) " • -${msg.tokensSaved} tok" else "",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(msg.content, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (state.auditReport.isNotBlank()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Text(state.auditReport, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserPreviewPanel(
    state: MatAppState,
    modifier: Modifier = Modifier
) {
    var urlInput by remember(state.previewUrl) { mutableStateOf(state.previewUrl) }

    Column(modifier = modifier.padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text("Localhost or Authorized URL") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { state.updatePreviewUrl(urlInput) }) { Text("Go") }
        }
        Spacer(Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewClient = WebViewClient()
                        settings.javaScriptEnabled = true
                        loadUrl(state.previewUrl)
                    }
                },
                update = { it.loadUrl(state.previewUrl) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun MultiplayerTeamPanel(
    state: MatAppState,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val members by state.multiplayer.members.collectAsState()
    val events by state.multiplayer.events.collectAsState()
    val takeover by state.multiplayer.humanTakeoverActive.collectAsState()
    val relayUrl by state.multiplayer.relayUrl.collectAsState()
    var peerName by remember { mutableStateOf("") }
    var relayInput by remember(relayUrl) { mutableStateOf(relayUrl) }
    var syncStatus by remember { mutableStateOf("") }

    Column(modifier = modifier.padding(12.dp)) {
        Text("Multiplayer Room: ${state.multiplayer.roomCode}", style = MaterialTheme.typography.titleMedium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Human Takeover (Pause Agents)")
            Switch(checked = takeover, onCheckedChange = { state.multiplayer.toggleHumanTakeover(it) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = peerName,
                onValueChange = { peerName = it },
                label = { Text("Teammate name") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                if (peerName.isNotBlank()) {
                    state.multiplayer.addMember(peerName, "Auditor")
                    peerName = ""
                }
            }) { Text("Invite") }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = relayInput,
                onValueChange = { relayInput = it },
                label = { Text("Optional Relay URL (HTTP POST)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                state.updateRelayUrl(relayInput)
                scope.launch {
                    val res = state.multiplayer.syncToRelay()
                    syncStatus = res.fold(
                        onSuccess = { "Synced (HTTP $it)" },
                        onFailure = { "Sync failed: ${it.message}" }
                    )
                }
            }) { Text("Sync") }
        }
        if (syncStatus.isNotBlank()) {
            Text(syncStatus, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Monarch AI Audit Trail ${state.multiplayer.roomCode}")
                putExtra(Intent.EXTRA_TEXT, state.multiplayer.exportMarkdown())
            }
            ctx.startActivity(Intent.createChooser(sendIntent, "Share Audit Trail"))
        }) { Text("Share Audit Trail") }
        Spacer(Modifier.height(8.dp))
        members.forEach { m ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${m.name} (${m.role})${if (m.isSteering) " [STEERING]" else ""}", style = MaterialTheme.typography.bodyMedium)
                if (!m.isSteering) {
                    OutlinedButton(onClick = { state.multiplayer.transferSteering(m.id) }) { Text("Give Steer") }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(events.reversed()) { ev ->
                Text("[${ev.timestamp}] ${ev.actor} (${ev.action}): ${ev.detail}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
