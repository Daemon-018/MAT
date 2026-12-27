package com.monarch.mat.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.monarch.mat.agents.AgentHarness
import com.monarch.mat.agents.AgentMessageBus
import com.monarch.mat.agents.ConversationStore
import com.monarch.mat.agents.EntryKind
import com.monarch.mat.agents.FinOpsGuard
import com.monarch.mat.agents.TeamPipeline
import com.monarch.mat.agents.TokenSaver
import com.monarch.mat.audit.AppSecAuditor
import com.monarch.mat.audit.CyberRole
import com.monarch.mat.audit.ScopeGuard
import com.monarch.mat.collab.MultiplayerWorkspace
import com.monarch.mat.editor.CheckpointInfo
import com.monarch.mat.editor.CheckpointManager
import com.monarch.mat.editor.WorkspaceEditor
import com.monarch.mat.feature.terminal.ShellSessions
import com.monarch.mat.pets.PetMood
import com.monarch.mat.pets.PetSpecies
import com.monarch.mat.terminal.ScriptAssets
import java.io.File

/**
 * Single hoisted state holder for Monarch AI (MAT) v0.5.0.
 * Combines AntiGem-inspired chat history, project checkpoints, unified
 * `terminal-home` workspace, free agents, FinOps/TokenSaver, and Companion Pets.
 */
class MatAppState(context: Context) {

    val prefs = MatPrefs(context)
    val workspaceDir: File = ShellSessions.workspace(context)
    val chatsDir: File = File(context.filesDir, "chats").apply { mkdirs() }
    val backupDir: File = File(workspaceDir, "backups").apply { mkdirs() }
    val binDir: File = runCatching { ScriptAssets.extractAll(context) }
        .getOrElse { File(context.filesDir, "bin").apply { mkdirs() } }

    val tokenSaver = TokenSaver()
    val finOpsGuard = FinOpsGuard()
    val messageBus = AgentMessageBus()
    val conversationStore = ConversationStore(chatsDir)
    val checkpointManager = CheckpointManager(workspaceDir)
    val teamPipeline = TeamPipeline(messageBus, tokenSaver, finOpsGuard)
    val scopeGuard = ScopeGuard().apply { allowWorkspacePath(workspaceDir.absolutePath) }
    val auditor = AppSecAuditor(scopeGuard)
    val editor = WorkspaceEditor(workspaceDir)
    val multiplayer = MultiplayerWorkspace().apply { setRelayUrl(prefs.relayUrl) }

    var selectedView by mutableIntStateOf(0)
    var themeMode by mutableStateOf(prefs.themeMode)
    var selectedPet by mutableStateOf(prefs.selectedPet)
    var petMood by mutableStateOf(PetMood.IDLE)
    var showPetPicker by mutableStateOf(false)

    // Reactive tick bumped whenever conversationStore mutates.
    var storeTick by mutableIntStateOf(0)
    var checkpoints by mutableStateOf(checkpointManager.listCheckpoints())
    var statusBanner by mutableStateOf("")

    var selectedHarness by mutableStateOf(AgentHarness.ANTIGRAVITY)
    var selectedRole by mutableStateOf(CyberRole.PRO_BUILDER)
    var tokenSaverOn by mutableStateOf(prefs.tokenSaverOn)
    var prompt by mutableStateOf("")
    var generatedCommand by mutableStateOf("")
    var liveOutput by mutableStateOf("")
    var isRunningLive by mutableStateOf(false)
    var auditReport by mutableStateOf("")
    var tokensSavedTotal by mutableIntStateOf(0)
    var previewUrl by mutableStateOf(prefs.lastPreviewUrl)
    var pendingTerminalCommand by mutableStateOf<String?>(null)

    fun updateTheme(mode: MatThemeMode) {
        themeMode = mode
        prefs.themeMode = mode
    }

    fun updatePet(pet: PetSpecies) {
        selectedPet = pet
        prefs.selectedPet = pet
    }

    fun updateTokenSaver(enabled: Boolean) {
        tokenSaverOn = enabled
        prefs.tokenSaverOn = enabled
    }

    fun updatePreviewUrl(url: String) {
        previewUrl = url.trim()
        prefs.lastPreviewUrl = previewUrl
    }

    fun updateRelayUrl(url: String) {
        multiplayer.setRelayUrl(url)
        prefs.relayUrl = url.trim()
    }

    fun newChat(title: String = "New Audit Chat") {
        conversationStore.createSession(title)
        selectedView = 0
        storeTick++
    }

    fun selectChat(sessionId: String) {
        conversationStore.selectSession(sessionId)
        selectedView = 0
        storeTick++
    }

    fun deleteChat(sessionId: String) {
        conversationStore.deleteSession(sessionId)
        storeTick++
    }

    fun addChatEntry(
        kind: EntryKind,
        sender: String,
        body: String,
        command: String? = null,
        tokensSaved: Int = 0
    ) {
        conversationStore.appendEntry(kind, sender, body, command, tokensSaved)
        storeTick++
    }

    fun createCheckpoint(label: String = "auto"): CheckpointInfo {
        val info = checkpointManager.createCheckpoint(label)
        checkpoints = checkpointManager.listCheckpoints()
        statusBanner = "Checkpoint saved (${info.fileCount} files)"
        multiplayer.recordEvent("Checkpoint", "SAVE", "${info.label} (${info.fileCount} files)")
        return info
    }

    fun restoreCheckpoint(info: CheckpointInfo) {
        val count = checkpointManager.restoreCheckpoint(info)
        statusBanner = "Restored $count file(s) from ${info.label}"
        multiplayer.recordEvent("Checkpoint", "RESTORE", "${info.label} ($count files)")
    }

    fun sendToTerminal(command: String) {
        if (command.isBlank()) return
        pendingTerminalCommand = command
        selectedView = 1
        multiplayer.recordEvent("Terminal", "DISPATCH", command.take(80))
    }

    fun consumeTerminalCommand() {
        pendingTerminalCommand = null
    }

    fun cloneRepoToTerminal(repoUrl: String, folderName: String = ""): Boolean {
        val cmd = ScriptAssets.buildGitCloneCommand(binDir, repoUrl, folderName)
        if (cmd == null) {
            statusBanner = "Invalid repo URL or folder name (https:// only)."
            return false
        }
        statusBanner = "Cloning into terminal-home/..."
        sendToTerminal(cmd)
        return true
    }

    fun backupChatsToTerminal() {
        val cmd = ScriptAssets.buildBackupChatsCommand(binDir, chatsDir, backupDir)
        statusBanner = "Backing up chats to terminal-home/backups/..."
        sendToTerminal(cmd)
    }

    fun restoreLatestChatsToTerminal() {
        val cmd = ScriptAssets.buildRestoreLatestChatsCommand(binDir, chatsDir, backupDir)
        statusBanner = "Restoring latest chat backup..."
        sendToTerminal(cmd)
    }
}
