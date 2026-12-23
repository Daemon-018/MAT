package com.monarch.mat

import com.monarch.mat.agents.AgentHarness
import com.monarch.mat.agents.FinOpsDecision
import com.monarch.mat.agents.FinOpsGuard
import com.monarch.mat.agents.FinOpsPolicy
import com.monarch.mat.agents.TokenSaver
import com.monarch.mat.audit.CyberRole
import com.monarch.mat.audit.ScopeGuard
import com.monarch.mat.terminal.TermuxEnvInstaller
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
    fun cyberRole_wrapsSystemPromptSafely() {
        val wrapped = CyberRole.PURPLE_TEAM.wrapPrompt("Check logging coverage")
        assertTrue(wrapped.contains("Purple Team"))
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
}
