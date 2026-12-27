package com.monarch.mat

import com.monarch.mat.agents.AgentHarness
import com.monarch.mat.agents.AgentMessageBus
import com.monarch.mat.agents.ConversationStore
import com.monarch.mat.agents.EntryKind
import com.monarch.mat.agents.FinOpsDecision
import com.monarch.mat.agents.FinOpsGuard
import com.monarch.mat.agents.FinOpsPolicy
import com.monarch.mat.agents.LocalCommandBridge
import com.monarch.mat.agents.TeamPipeline
import com.monarch.mat.agents.TokenSaver
import com.monarch.mat.audit.CyberRole
import com.monarch.mat.audit.ScopeGuard
import com.monarch.mat.collab.MultiplayerWorkspace
import com.monarch.mat.editor.CheckpointManager
import com.monarch.mat.editor.WorkspaceEditor
import com.monarch.mat.terminal.ScriptAssets
import com.monarch.mat.terminal.TermuxEnvInstaller
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonarchModulesTest {

    @Test
    fun finOpsGuard_pausesRepeatedLoop() {
        val guard = FinOpsGuard(FinOpsPolicy(maxRepeatedCommands = 3))
        assertTrue(guard.checkBeforeDispatch("agy --non-interactive 'scan'") is FinOpsDecision.Allowed)
        assertTrue(guard.checkBeforeDispatch("agy --non-interactive 'scan'") is FinOpsDecision.Allowed)
        assertTrue(guard.checkBeforeDispatch("agy --non-interactive 'scan'") is FinOpsDecision.PausedLoopDetected)
    }

    @Test
    fun finOpsGuard_pausesOnTokenCapForFreeHarnesses() {
        val guard = FinOpsGuard(FinOpsPolicy(maxSessionTokens = 5_000))
        guard.recordUsage(AgentHarness.OPENCODE, inputChars = 12_000, outputChars = 12_000)
        assertEquals(0.0, guard.totalCostUsd, 0.0001)
        assertTrue(guard.checkBeforeDispatch("opencode run 'next'") is FinOpsDecision.PausedTokenCap)
    }

    @Test
    fun tokenSaver_compressesFillerAndOversizedLogs() {
        val saver = TokenSaver(maxPromptChars = 200)
        val hugePrompt = "Please kindly    check this log:\n\n\n\n" + "ERROR line\n".repeat(40)
        val res = saver.compress(hugePrompt)
        assertTrue(res.compressedTokens < res.originalTokens)
        assertTrue(res.tokensSaved > 0)
        assertTrue(res.compressedPrompt.contains("trimmed"))
    }

    @Test
    fun teamPipeline_runsFourAgentHandoffOnMessageBus() {
        val bus = AgentMessageBus()
        val saver = TokenSaver()
        val guard = FinOpsGuard()
        val pipeline = TeamPipeline(bus, saver, guard)

        val script = pipeline.runCollaborativePlan(
            userTask = "Audit login flow and harden session tokens",
            harness = AgentHarness.OPENCODE,
            workspacePath = "/data/user/0/com.monarch.mat/files/workspace",
            useTokenSaver = true
        )

        // 1 user task + 4 agent handoffs = 5 messages on the bus.
        assertEquals(5, bus.messages.value.size)
        assertTrue(script.contains("Pro Builder -> Red Review"))
        assertTrue(script.contains("Threat Hunter -> Blue Guardian"))
        assertTrue(guard.totalTokensUsed > 0)
    }

    @Test
    fun cyberRole_wrapsSystemPromptSafely() {
        val wrapped = CyberRole.THREAT_HUNTER.wrapPrompt("Check logging coverage")
        assertTrue(wrapped.contains("Threat Hunter"))
        assertTrue(wrapped.contains("MITRE ATT&CK"))
    }

    @Test
    fun scopeGuard_blocksUnauthorizedPaths() {
        val scope = ScopeGuard()
        scope.allowWorkspacePath("/data/user/0/com.monarch.mat/files/workspace")
        assertTrue(scope.isPathAllowed("/data/user/0/com.monarch.mat/files/workspace/repo"))
        assertFalse(scope.isPathAllowed("/sdcard/unauthorized"))
    }

    @Test
    fun termuxEnvInstaller_usesSlimDebian() {
        val cmd = TermuxEnvInstaller.bootstrapProotEnvironmentCommand()
        assertTrue(cmd.contains("debian"))
        assertTrue(cmd.contains("--no-install-recommends"))
    }

    @Test
    fun workspaceEditor_createsAndSavesFiles() {
        val tmpDir = kotlin.io.path.createTempDirectory("mat-editor-test").toFile()
        try {
            val editor = WorkspaceEditor(tmpDir)
            val buf = editor.createFile("check.py", "print('ok')")
            val saved = editor.save(buf.copy(content = "print('updated')", isDirty = true))
            assertFalse(saved.isDirty)
            assertEquals("print('updated')", File(saved.path).readText())
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun multiplayerWorkspace_exportsMarkdownAuditTrail() {
        val ws = MultiplayerWorkspace("MAT-9999")
        ws.addMember("Alex", "Blue Team")
        val md = ws.exportMarkdown()
        assertTrue(md.contains("MAT-9999"))
        assertTrue(md.contains("Alex"))
    }

    @Test
    fun localCommandBridge_executesCommandInTempDir() = runBlocking {
        val tmpDir = kotlin.io.path.createTempDirectory("mat-bridge-test").toFile()
        try {
            val res = LocalCommandBridge.execute("echo monarch-ok", tmpDir, timeoutSeconds = 10)
            assertEquals(0, res.exitCode)
            assertTrue(res.output.contains("monarch-ok"))
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun conversationStore_createsSearchesAndAutoTitles() {
        val store = ConversationStore()
        store.createSession("Temp")
        store.appendEntry(EntryKind.USER, "You", "Audit JWT token handling")
        assertTrue(store.activeSession().title.contains("Audit JWT"))
        assertEquals(1, store.searchSessions("JWT").size)
    }

    @Test
    fun checkpointManager_snapshotsAndRestoresWorkspace() {
        val root = kotlin.io.path.createTempDirectory("mat-cp-test").toFile()
        val workspace = File(root, "terminal-home").apply { mkdirs() }
        val cpRoot = File(root, ".mat_checkpoints")
        try {
            val target = File(workspace, "app.py")
            target.writeText("v1")
            val mgr = CheckpointManager(workspace, cpRoot)
            val snap = mgr.createCheckpoint("before-edit")
            target.writeText("v2")
            val restored = mgr.restoreCheckpoint(snap)
            assertEquals(1, restored)
            assertEquals("v1", target.readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun conversationStore_persistsAcrossReloads() {
        val dir = kotlin.io.path.createTempDirectory("mat-chats-test").toFile()
        try {
            val s1 = ConversationStore(dir)
            s1.appendEntry(EntryKind.USER, "You", "Review API auth\nline 2")
            s1.appendEntry(EntryKind.TOOL_CARD, "Builder", "Ready", command = "echo ok\tnow", tokensSaved = 42)

            val s2 = ConversationStore(dir)
            val loaded = s2.activeSession()
            assertTrue(loaded.title.contains("Review API auth"))
            assertEquals(2, loaded.entries.size)
            assertEquals("Review API auth\nline 2", loaded.entries[0].body)
            assertEquals("echo ok\tnow", loaded.entries[1].command)
            assertEquals(42, loaded.entries[1].tokensSaved)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun scriptAssets_validatesHttpsAndFolderNames() {
        val binDir = File("/tmp/bin")
        assertTrue(ScriptAssets.isValidHttpsRepoUrl("https://github.com/Daemon-018/MAT.git"))
        assertFalse(ScriptAssets.isValidHttpsRepoUrl("http://github.com/Daemon-018/MAT.git"))
        assertFalse(ScriptAssets.isValidHttpsRepoUrl("https://evil.com/a;rm -rf /"))
        assertEquals("MAT", ScriptAssets.deriveSafeFolderName("https://github.com/Daemon-018/MAT.git"))
        assertEquals("", ScriptAssets.deriveSafeFolderName("https://github.com/a/b", "../escape"))
        val cmd = ScriptAssets.buildGitCloneCommand(binDir, "https://github.com/Daemon-018/MAT.git")
        assertTrue(cmd != null && cmd.contains("git_clone.sh"))
        assertTrue(ScriptAssets.buildGitCloneCommand(binDir, "http://insecure.example/repo") == null)
    }
}
