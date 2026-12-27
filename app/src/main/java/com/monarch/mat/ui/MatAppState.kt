package com.monarch.mat.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.monarch.mat.agents.AgentHarness
import com.monarch.mat.agents.AgentMessageBus
import com.monarch.mat.agents.FinOpsGuard
import com.monarch.mat.agents.TeamPipeline
import com.monarch.mat.agents.TokenSaver
import com.monarch.mat.audit.AppSecAuditor
import com.monarch.mat.audit.CyberRole
import com.monarch.mat.audit.ScopeGuard
import com.monarch.mat.collab.MultiplayerWorkspace
import com.monarch.mat.editor.WorkspaceEditor
import com.monarch.mat.feature.terminal.ShellSessions
import com.monarch.mat.pets.PetMood
import com.monarch.mat.pets.PetSpecies
import java.io.File

/**
 * Single hoisted state holder for Monarch AI (MAT).
 * Unifies Terminal, Editor, AppSec Auditor, and Free Agents onto the exact same
 * workspace directory (`ShellSessions.workspace(context)`) and preserves all
 * conversation/comms/FinOps state across drawer navigation.
 */
class MatAppState(context: Context) {

    val prefs = MatPrefs(context)
    val workspaceDir: File = ShellSessions.workspace(context)

    val tokenSaver = TokenSaver()
    val finOpsGuard = FinOpsGuard()
    val messageBus = AgentMessageBus()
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

    // Dispatched into the real embedded Termux PTY TerminalPanel when non-null.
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

    /**
     * Switches to the embedded Linux Terminal tab and executes [command] inside the live PTY.
     */
    fun sendToTerminal(command: String) {
        if (command.isBlank()) return
        pendingTerminalCommand = command
        selectedView = 1
        multiplayer.recordEvent("Terminal", "DISPATCH", command.take(80))
    }

    fun consumeTerminalCommand() {
        pendingTerminalCommand = null
    }
}
