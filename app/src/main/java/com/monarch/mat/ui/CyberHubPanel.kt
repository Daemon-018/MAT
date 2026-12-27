package com.monarch.mat.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import com.monarch.mat.agents.ChatEntry
import com.monarch.mat.agents.EntryKind
import com.monarch.mat.agents.FinOpsDecision
import com.monarch.mat.agents.LocalCommandBridge
import com.monarch.mat.agents.MessageType
import com.monarch.mat.audit.CyberRole
import com.monarch.mat.pets.PetMood
import com.monarch.mat.terminal.TermuxEnvInstaller
import kotlinx.coroutines.launch

/**
 * Eta/AntiGem-inspired chat-first workspace:
 * - Clean open message feed with user bubbles, tool cards, and agent handoffs
 * - Floating pill composer with Role/Agent chips, TokenSaver meter, and Send/Team actions
 */
@Composable
fun CyberHubPanel(
    state: MatAppState,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Read storeTick so recomposition triggers on new entries/sessions.
    @Suppress("UNUSED_VARIABLE")
    val tick = state.storeTick
    val activeEntries = state.conversationStore.activeSession().entries
    var showSetupBar by remember { mutableStateOf(false) }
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
            state.addChatEntry(
                kind = if (failed) EntryKind.ALERT else EntryKind.AGENT,
                sender = label,
                body = state.liveOutput.takeLast(1200)
            )
            state.multiplayer.recordEvent("Bridge", if (failed) "WARN" else "EXEC", label)
        }
    }

    Column(modifier = modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        // Compact status bar (FinOps + TokenSaver + quick Setup toggle)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "TokenSaver ${if (state.tokenSaverOn) "ON" else "OFF"} • Saved ${state.tokensSavedTotal} tok",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        "Used ${state.finOpsGuard.totalTokensUsed} tok • ${state.conversationStore.activeSession().title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = { showSetupBar = !showSetupBar }) {
                    Text(if (showSetupBar) "Hide Tools" else "Tools")
                }
            }
        }

        if (showSetupBar) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = {
                    val cmd = TermuxEnvInstaller.bootstrapProotEnvironmentCommand()
                    state.addChatEntry(EntryKind.TOOL_CARD, "Installer", "Slim Debian proot-distro bootstrap", cmd)
                }) { Text("1. Debian Proot") }
                OutlinedButton(onClick = {
                    val cmd = TermuxEnvInstaller.installFreeAgentsCommand()
                    state.addChatEntry(EntryKind.TOOL_CARD, "Installer", "Install free key-free agents", cmd)
                }) { Text("2. Free Agents") }
                OutlinedButton(onClick = {
                    val cmd = TermuxEnvInstaller.installAppSecToolsCommand()
                    state.addChatEntry(EntryKind.TOOL_CARD, "Installer", "Install semgrep, bandit, lynis, yara", cmd)
                }) { Text("3. AppSec Tools") }
                OutlinedButton(onClick = {
                    val findings = state.auditor.scanDirectoryOffline(state.workspaceDir)
                    val report = state.auditor.generateMarkdownReport("MAT Workspace", findings)
                    state.auditReport = report
                    state.addChatEntry(
                        kind = if (findings.isNotEmpty()) EntryKind.ALERT else EntryKind.TOOL_CARD,
                        sender = "AppSec Auditor",
                        body = report
                    )
                    state.petMood = if (findings.isNotEmpty()) PetMood.ALERT_FOUND else PetMood.DONE
                }) { Text("Offline Audit") }
                OutlinedButton(onClick = {
                    val info = state.createCheckpoint("manual")
                    state.addChatEntry(EntryKind.HANDOFF, "Checkpoint", "Saved snapshot '${info.label}' (${info.fileCount} files).")
                }) { Text("Snapshot") }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = toolToInstall,
                    onValueChange = { toolToInstall = it },
                    label = { Text("Install any apt/npm/pip package") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = {
                    if (toolToInstall.isNotBlank()) {
                        val pkg = toolToInstall.trim()
                        val cmd = TermuxEnvInstaller.installAnyToolCommand(pkg)
                        state.addChatEntry(EntryKind.TOOL_CARD, "Installer", "Install '$pkg' in Debian proot", cmd)
                        toolToInstall = ""
                    }
                }) { Text("Prep") }
            }
        }

        if (state.statusBanner.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                state.statusBanner,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Spacer(Modifier.height(6.dp))

        // Open chat feed (Eta silhouette: user bubbles right, tool cards & open replies left)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeEntries.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "${state.selectedPet.emoji}  Ready to build & defend",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Pick a free agent and role below, tap a playbook pill, or run the full 4-agent team pipeline (`Pro Builder → Red Review → Threat Hunter → Blue Guardian`).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(activeEntries, key = { it.id }) { entry ->
                ChatEntryCard(
                    entry = entry,
                    isRunning = state.isRunningLive,
                    onRunLive = { cmd -> runLive(cmd, entry.sender) },
                    onSendTerminal = { cmd -> state.sendToTerminal(cmd) },
                    onCopy = { txt -> copyText("MAT", txt) }
                )
            }

            if (state.isRunningLive && state.liveOutput.isNotBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text("Streaming live output...", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                state.liveOutput.takeLast(900),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Quick playbook pills floating above the composer
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.selectedRole.quickTemplates.forEach { (title, tpl) ->
                OutlinedButton(onClick = { state.prompt = tpl }) {
                    Text(title, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Floating pill composer (AntiGem/Eta style)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CyberRole.entries.forEach { role ->
                        FilterChip(
                            selected = state.selectedRole == role,
                            onClick = { state.selectedRole = role },
                            label = { Text(role.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AgentHarness.entries.forEach { harness ->
                        FilterChip(
                            selected = state.selectedHarness == harness,
                            onClick = { state.selectedHarness = harness },
                            label = { Text(harness.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = state.prompt,
                    onValueChange = { state.prompt = it },
                    placeholder = { Text("Ask ${state.selectedRole.displayName} or launch 4-agent team...") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            val text = state.prompt.trim()
                            if (text.isNotEmpty() && !state.multiplayer.humanTakeoverActive.value) {
                                state.createCheckpoint("pre-agent")
                                state.addChatEntry(EntryKind.USER, "You", text)
                                val wrapped = state.selectedRole.wrapPrompt(text)
                                val compressed = if (state.tokenSaverOn) state.tokenSaver.compress(wrapped) else null
                                val finalPrompt = compressed?.compressedPrompt ?: wrapped
                                state.tokensSavedTotal = state.tokenSaver.totalTokensSaved

                                val cmd = state.selectedHarness.buildCommand(finalPrompt, state.workspaceDir.absolutePath)
                                when (state.finOpsGuard.checkBeforeDispatch(cmd)) {
                                    FinOpsDecision.Allowed -> {
                                        state.finOpsGuard.recordUsage(state.selectedHarness, finalPrompt.length, 0)
                                        state.generatedCommand = cmd
                                        state.addChatEntry(
                                            kind = EntryKind.TOOL_CARD,
                                            sender = "${state.selectedRole.displayName} • ${state.selectedHarness.displayName}",
                                            body = "Command ready (${compressed?.tokensSaved ?: 0} tokens trimmed).",
                                            command = cmd,
                                            tokensSaved = compressed?.tokensSaved ?: 0
                                        )
                                        state.messageBus.post(state.selectedRole.displayName, state.selectedHarness.displayName, MessageType.TASK, text, compressed?.tokensSaved ?: 0)
                                        state.petMood = PetMood.DONE
                                        state.prompt = ""
                                    }
                                    is FinOpsDecision.PausedLoopDetected -> {
                                        state.petMood = PetMood.NEEDS_ATTENTION
                                        state.addChatEntry(EntryKind.ALERT, "FinOps Guard", "Paused: repeated command loop detected.")
                                    }
                                    is FinOpsDecision.PausedTokenCap -> {
                                        state.petMood = PetMood.NEEDS_ATTENTION
                                        state.addChatEntry(EntryKind.ALERT, "FinOps Guard", "Paused: session token cap reached.")
                                    }
                                    is FinOpsDecision.PausedBudgetExceeded -> {
                                        state.petMood = PetMood.NEEDS_ATTENTION
                                        state.addChatEntry(EntryKind.ALERT, "FinOps Guard", "Paused: session budget cap reached.")
                                    }
                                }
                            }
                        },
                        enabled = !state.isRunningLive,
                        modifier = Modifier.weight(1f)
                    ) { Text("Send") }

                    Button(
                        onClick = {
                            val text = state.prompt.trim()
                            if (text.isNotEmpty() && !state.multiplayer.humanTakeoverActive.value) {
                                state.createCheckpoint("pre-team")
                                state.addChatEntry(EntryKind.USER, "You", "[4-Agent Team] $text")
                                val script = state.teamPipeline.runCollaborativePlan(
                                    userTask = text,
                                    harness = state.selectedHarness,
                                    workspacePath = state.workspaceDir.absolutePath,
                                    useTokenSaver = state.tokenSaverOn
                                )
                                state.tokensSavedTotal = state.tokenSaver.totalTokensSaved
                                state.generatedCommand = script
                                state.messageBus.messages.value.takeLast(4).forEach { msg ->
                                    state.addChatEntry(
                                        kind = EntryKind.HANDOFF,
                                        sender = "${msg.from} → ${msg.to}",
                                        body = msg.content,
                                        tokensSaved = msg.tokensSaved
                                    )
                                }
                                state.addChatEntry(
                                    kind = EntryKind.TOOL_CARD,
                                    sender = "TeamPipeline (4×)",
                                    body = "Collaborative pipeline ready.",
                                    command = script
                                )
                                state.multiplayer.recordEvent("TeamPipeline", "HANDOFF_4", text.take(80))
                                state.petMood = PetMood.DONE
                                state.prompt = ""
                            }
                        },
                        enabled = !state.isRunningLive,
                        modifier = Modifier.weight(1f)
                    ) { Text("Team 4×") }
                }
            }
        }
    }
}

@Composable
private fun ChatEntryCard(
    entry: ChatEntry,
    isRunning: Boolean,
    onRunLive: (String) -> Unit,
    onSendTerminal: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    val isUser = entry.kind == EntryKind.USER
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        val bgColor = when (entry.kind) {
            EntryKind.USER -> MaterialTheme.colorScheme.primaryContainer
            EntryKind.HANDOFF -> MaterialTheme.colorScheme.secondaryContainer
            EntryKind.ALERT -> MaterialTheme.colorScheme.errorContainer
            EntryKind.TOOL_CARD -> MaterialTheme.colorScheme.surfaceVariant
            EntryKind.AGENT -> MaterialTheme.colorScheme.surface
        }
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(containerColor = bgColor),
            modifier = if (isUser) Modifier.widthIn(max = 310.dp) else Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(10.dp)) {
                Text(
                    "${entry.sender} • ${entry.timestamp}" +
                        if (entry.tokensSaved > 0) " • -${entry.tokensSaved} tok" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(3.dp))
                Text(entry.body, style = MaterialTheme.typography.bodySmall)
                if (!entry.command.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = entry.command,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { onRunLive(entry.command) },
                            enabled = !isRunning
                        ) { Text("▶ Live", style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(onClick = { onSendTerminal(entry.command) }) {
                            Text("→ Termux", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onCopy(entry.command) }) {
                            Text("Copy", style = MaterialTheme.typography.labelSmall)
                        }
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
