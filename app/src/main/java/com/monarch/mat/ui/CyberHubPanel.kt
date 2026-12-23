package com.monarch.mat.ui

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
import com.monarch.mat.agents.AgentMessageBus
import com.monarch.mat.agents.FinOpsDecision
import com.monarch.mat.agents.FinOpsGuard
import com.monarch.mat.agents.LocalCommandBridge
import com.monarch.mat.agents.MessageType
import com.monarch.mat.agents.TeamPipeline
import com.monarch.mat.agents.TokenSaver
import com.monarch.mat.audit.AppSecAuditor
import com.monarch.mat.audit.CyberRole
import com.monarch.mat.audit.ScopeGuard
import com.monarch.mat.collab.MultiplayerWorkspace
import com.monarch.mat.pets.PetMood
import com.monarch.mat.terminal.TermuxEnvInstaller
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CyberHubPanel(
    multiplayer: MultiplayerWorkspace,
    onPetMoodChange: (PetMood) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val workspaceDir = remember { File(ctx.filesDir, "workspace").apply { mkdirs() } }
    val tokenSaver = remember { TokenSaver() }
    val finOpsGuard = remember { FinOpsGuard() }
    val messageBus = remember { AgentMessageBus() }
    val teamPipeline = remember { TeamPipeline(messageBus, tokenSaver, finOpsGuard) }
    val scopeGuard = remember { ScopeGuard().apply { allowWorkspacePath(workspaceDir.absolutePath) } }
    val auditor = remember { AppSecAuditor(scopeGuard) }

    val commsFeed by messageBus.messages.collectAsState()

    var selectedHarness by remember { mutableStateOf(AgentHarness.ANTIGRAVITY) }
    var selectedRole by remember { mutableStateOf(CyberRole.PRO_BUILDER) }
    var tokenSaverOn by remember { mutableStateOf(true) }
    var prompt by remember { mutableStateOf("") }
    var toolToInstall by remember { mutableStateOf("") }
    var generatedCommand by remember { mutableStateOf("") }
    var liveOutput by remember { mutableStateOf("") }
    var isRunningLive by remember { mutableStateOf(false) }
    var auditReport by remember { mutableStateOf("") }
    var tokensSavedTotal by remember { mutableStateOf(0) }

    fun runLive(cmd: String, label: String) {
        if (cmd.isBlank() || isRunningLive) return
        isRunningLive = true
        liveOutput = "$ $label\n"
        onPetMoodChange(PetMood.WORKING)
        scope.launch {
            val sb = StringBuilder(liveOutput)
            LocalCommandBridge.stream(cmd, workspaceDir).collect { line ->
                sb.append(line).append("\n")
                liveOutput = sb.toString()
            }
            isRunningLive = false
            val failed = liveOutput.contains("[exit code: 0]").not() && liveOutput.contains("[exit code:")
            onPetMoodChange(if (failed) PetMood.NEEDS_ATTENTION else PetMood.DONE)
            messageBus.post(
                from = "LocalBridge",
                to = selectedRole.displayName,
                type = if (failed) MessageType.PAUSED else MessageType.ANALYSIS,
                content = "$label finished."
            )
            multiplayer.recordEvent("Bridge", if (failed) "WARN" else "EXEC", label)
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
                    Switch(checked = tokenSaverOn, onCheckedChange = { tokenSaverOn = it })
                }
                Text(
                    "Used: ${finOpsGuard.totalTokensUsed} tok • Saved: $tokensSavedTotal tok • Comms: ${commsFeed.size}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CyberRole.entries.forEach { role ->
                FilterChip(
                    selected = selectedRole == role,
                    onClick = { selectedRole = role },
                    label = { Text(role.displayName) }
                )
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AgentHarness.entries.forEach { harness ->
                FilterChip(
                    selected = selectedHarness == harness,
                    onClick = { selectedHarness = harness },
                    label = { Text(harness.displayName) }
                )
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            selectedRole.quickTemplates.forEach { (title, tpl) ->
                OutlinedButton(onClick = { prompt = tpl }) { Text(title) }
            }
        }

        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Task for ${selectedRole.displayName} or Full 4-Agent Team") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (prompt.isNotBlank() && !multiplayer.humanTakeoverActive.value) {
                        val wrapped = selectedRole.wrapPrompt(prompt)
                        val compressed = if (tokenSaverOn) tokenSaver.compress(wrapped) else null
                        val finalPrompt = compressed?.compressedPrompt ?: wrapped
                        tokensSavedTotal = tokenSaver.totalTokensSaved

                        val cmd = selectedHarness.buildCommand(finalPrompt, workspaceDir.absolutePath)
                        val decision = finOpsGuard.checkBeforeDispatch(cmd)
                        when (decision) {
                            FinOpsDecision.Allowed -> {
                                finOpsGuard.recordUsage(selectedHarness, finalPrompt.length, 0)
                                generatedCommand = cmd
                                messageBus.post(
                                    from = selectedRole.displayName,
                                    to = selectedHarness.displayName,
                                    type = MessageType.TASK,
                                    content = prompt,
                                    tokensSaved = compressed?.tokensSaved ?: 0
                                )
                                runLive(cmd, "${selectedHarness.displayName} (${selectedRole.displayName})")
                            }
                            is FinOpsDecision.PausedLoopDetected -> {
                                onPetMoodChange(PetMood.NEEDS_ATTENTION)
                                generatedCommand = "Paused by FinOps Guard: repeated loop detected."
                                messageBus.post(selectedRole.displayName, "User", MessageType.PAUSED, generatedCommand)
                            }
                            is FinOpsDecision.PausedTokenCap -> {
                                onPetMoodChange(PetMood.NEEDS_ATTENTION)
                                generatedCommand = "Paused by FinOps Guard: token cap reached."
                            }
                            is FinOpsDecision.PausedBudgetExceeded -> {
                                onPetMoodChange(PetMood.NEEDS_ATTENTION)
                                generatedCommand = "Paused by FinOps Guard: budget exceeded."
                            }
                        }
                    }
                },
                enabled = !isRunningLive,
                modifier = Modifier.weight(1f)
            ) { Text("Run 1 Agent") }

            Button(
                onClick = {
                    if (prompt.isNotBlank() && !multiplayer.humanTakeoverActive.value) {
                        onPetMoodChange(PetMood.WORKING)
                        val script = teamPipeline.runCollaborativePlan(
                            userTask = prompt,
                            harness = selectedHarness,
                            workspacePath = workspaceDir.absolutePath,
                            useTokenSaver = tokenSaverOn
                        )
                        tokensSavedTotal = tokenSaver.totalTokensSaved
                        generatedCommand = script
                        multiplayer.recordEvent("TeamPipeline", "HANDOFF_4", prompt.take(80))
                        onPetMoodChange(PetMood.DONE)
                    }
                },
                enabled = !isRunningLive,
                modifier = Modifier.weight(1f)
            ) { Text("Run 4-Agent Team") }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = {
                generatedCommand = TermuxEnvInstaller.bootstrapProotEnvironmentCommand()
            }) { Text("1. Debian Proot") }
            OutlinedButton(onClick = {
                generatedCommand = TermuxEnvInstaller.installFreeAgentsCommand()
            }) { Text("2. Free Agents") }
            OutlinedButton(onClick = {
                generatedCommand = TermuxEnvInstaller.installAppSecToolsCommand()
            }) { Text("3. AppSec Tools") }
            OutlinedButton(onClick = {
                val findings = auditor.scanDirectoryOffline(workspaceDir)
                auditReport = auditor.generateMarkdownReport("MAT Workspace", findings)
                messageBus.post(
                    from = "AppSec Auditor",
                    to = CyberRole.BLUE_TEAM.displayName,
                    type = if (findings.isNotEmpty()) MessageType.FINDING else MessageType.ANALYSIS,
                    content = "Offline scan found ${findings.size} issues."
                )
                onPetMoodChange(if (findings.isNotEmpty()) PetMood.ALERT_FOUND else PetMood.DONE)
                multiplayer.recordEvent("AppSec", "SCAN", "Found ${findings.size} offline issues")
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
                    generatedCommand = TermuxEnvInstaller.installAnyToolCommand(toolToInstall)
                    toolToInstall = ""
                }
            }) { Text("Prep") }
        }

        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (liveOutput.isNotBlank()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                if (isRunningLive) "Live Output (Running...)" else "Live Output (Done)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(liveOutput, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (generatedCommand.isNotBlank()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Command Ready", style = MaterialTheme.typography.labelLarge)
                                Button(
                                    onClick = { runLive(generatedCommand, "Bridge Exec") },
                                    enabled = !isRunningLive
                                ) { Text("▶ Run Live") }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(generatedCommand, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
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
            if (auditReport.isNotBlank()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Text(auditReport, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserPreviewPanel(modifier: Modifier = Modifier) {
    var url by remember { mutableStateOf("http://localhost:8080") }
    var activeUrl by remember { mutableStateOf(url) }

    Column(modifier = modifier.padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Localhost or Authorized URL") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { activeUrl = url }) { Text("Go") }
        }
        Spacer(Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewClient = WebViewClient()
                        settings.javaScriptEnabled = true
                        loadUrl(activeUrl)
                    }
                },
                update = { it.loadUrl(activeUrl) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun MultiplayerTeamPanel(
    multiplayer: MultiplayerWorkspace,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val members by multiplayer.members.collectAsState()
    val events by multiplayer.events.collectAsState()
    val takeover by multiplayer.humanTakeoverActive.collectAsState()
    val relayUrl by multiplayer.relayUrl.collectAsState()
    var peerName by remember { mutableStateOf("") }
    var relayInput by remember { mutableStateOf(relayUrl) }
    var syncStatus by remember { mutableStateOf("") }

    Column(modifier = modifier.padding(12.dp)) {
        Text("Multiplayer Room: ${multiplayer.roomCode}", style = MaterialTheme.typography.titleMedium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Human Takeover (Pause Agents)")
            Switch(checked = takeover, onCheckedChange = { multiplayer.toggleHumanTakeover(it) })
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
                    multiplayer.addMember(peerName, "Auditor")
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
                multiplayer.setRelayUrl(relayInput)
                scope.launch {
                    val res = multiplayer.syncToRelay()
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
                putExtra(Intent.EXTRA_SUBJECT, "Monarch AI Audit Trail ${multiplayer.roomCode}")
                putExtra(Intent.EXTRA_TEXT, multiplayer.exportMarkdown())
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
                    OutlinedButton(onClick = { multiplayer.transferSteering(m.id) }) { Text("Give Steer") }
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
