package com.monarch.mat.agents

import com.monarch.mat.audit.CyberRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MessageType(val badge: String) {
    TASK("TASK"),
    ANALYSIS("ANALYSIS"),
    FINDING("FINDING"),
    DEFENSE_PATCH("PATCH"),
    HANDOFF("HANDOFF"),
    PAUSED("PAUSED")
}

data class AgentMessage(
    val id: String,
    val timestamp: String,
    val from: String,
    val to: String,
    val type: MessageType,
    val content: String,
    val tokensSaved: Int = 0
)

/**
 * Shared live communication bus allowing MAT's specialist agents
 * to pass findings, handoffs, and defensive patches to each other.
 */
class AgentMessageBus {

    private val _messages = MutableStateFlow<List<AgentMessage>>(emptyList())
    val messages: StateFlow<List<AgentMessage>> = _messages.asStateFlow()

    fun post(
        from: String,
        to: String,
        type: MessageType,
        content: String,
        tokensSaved: Int = 0
    ): AgentMessage {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val msg = AgentMessage(
            id = "msg-${System.nanoTime()}",
            timestamp = ts,
            from = from,
            to = to,
            type = type,
            content = content,
            tokensSaved = tokensSaved
        )
        _messages.value = (_messages.value + msg).takeLast(120)
        return msg
    }

    fun clear() {
        _messages.value = emptyList()
    }
}

data class PipelineStepSpec(
    val role: CyberRole,
    val nextRole: String,
    val messageType: MessageType,
    val instruction: String
)

/**
 * Orchestrates a collaborative 4-agent handoff sequence for a single user task:
 * 1. Pro App Builder -> plans architecture & implementation
 * 2. Adversarial Assessor -> stress-tests assumptions & threat model (non-weaponized)
 * 3. Threat Hunter -> maps IOCs, logs & intrusion visibility
 * 4. Blue Team Guardian -> produces hardening, Sigma/YARA rules & code patches
 *
 * Every handoff passes through TokenSaver and FinOpsGuard.
 */
class TeamPipeline(
    private val messageBus: AgentMessageBus,
    private val tokenSaver: TokenSaver,
    private val finOpsGuard: FinOpsGuard
) {
    private val stages = listOf(
        PipelineStepSpec(
            role = CyberRole.PRO_BUILDER,
            nextRole = CyberRole.ADVERSARIAL_ASSESSOR.displayName,
            messageType = MessageType.ANALYSIS,
            instruction = "Break down the user task into clean architecture, modules, and minimal-diff steps."
        ),
        PipelineStepSpec(
            role = CyberRole.ADVERSARIAL_ASSESSOR,
            nextRole = CyberRole.THREAT_HUNTER.displayName,
            messageType = MessageType.FINDING,
            instruction = "Think like an attacker conceptually: list auth, API, and logic weaknesses using STRIDE/OWASP. No exploit payloads."
        ),
        PipelineStepSpec(
            role = CyberRole.THREAT_HUNTER,
            nextRole = CyberRole.BLUE_TEAM.displayName,
            messageType = MessageType.HANDOFF,
            instruction = "Identify suspicious indicators, missing telemetry, and how to spot an intruder targeting those weaknesses."
        ),
        PipelineStepSpec(
            role = CyberRole.BLUE_TEAM,
            nextRole = "User (Final Plan)",
            messageType = MessageType.DEFENSE_PATCH,
            instruction = "Deliver exact defensive patches, hardening checklist, and Sigma/YARA detection rules."
        )
    )

    /**
     * Generates a safe, TokenSaver-compressed, FinOps-checked multi-agent command sequence
     * and posts each inter-agent handoff live onto the shared AgentMessageBus.
     */
    fun runCollaborativePlan(
        userTask: String,
        harness: AgentHarness,
        workspacePath: String,
        useTokenSaver: Boolean = true
    ): String {
        val cleanTask = userTask.trim()
        if (cleanTask.isEmpty()) return ""

        messageBus.post("User", "All Agents", MessageType.TASK, cleanTask)
        var handoffContext = cleanTask
        val scriptParts = mutableListOf<String>()

        for (stage in stages) {
            val rawPrompt = stage.role.wrapPrompt(
                "TASK: $handoffContext\nSTEP: ${stage.instruction}"
            )
            val compressed = if (useTokenSaver) tokenSaver.compress(rawPrompt) else null
            val finalPrompt = compressed?.compressedPrompt ?: rawPrompt
            val saved = compressed?.tokensSaved ?: 0

            val cmd = harness.buildCommand(finalPrompt, workspacePath)
            val decision = finOpsGuard.checkBeforeDispatch(cmd)
            if (decision != FinOpsDecision.Allowed) {
                val reason = when (decision) {
                    is FinOpsDecision.PausedLoopDetected -> "Loop detected (${decision.repeatCount}x)"
                    is FinOpsDecision.PausedTokenCap -> "Token cap reached (${decision.usedTokens})"
                    is FinOpsDecision.PausedBudgetExceeded -> "Budget cap reached"
                    FinOpsDecision.Allowed -> ""
                }
                messageBus.post(stage.role.displayName, "User", MessageType.PAUSED, "FinOps Guard paused: $reason")
                break
            }

            finOpsGuard.recordUsage(harness, finalPrompt.length, 0)
            messageBus.post(
                from = stage.role.displayName,
                to = stage.nextRole,
                type = stage.messageType,
                content = stage.instruction,
                tokensSaved = saved
            )
            scriptParts.add("# --- ${stage.role.displayName} -> ${stage.nextRole} ---\n$cmd")

            // Compact context carried to next agent to prevent prompt bloat.
            handoffContext = "${stage.role.displayName} reviewed: ${cleanTask.take(180)}"
        }

        return scriptParts.joinToString("\n\n")
    }
}
