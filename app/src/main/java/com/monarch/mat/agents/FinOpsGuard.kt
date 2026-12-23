package com.monarch.mat.agents

data class FinOpsPolicy(
    val maxSessionTokens: Int = 120_000,
    val maxSessionUsd: Double = 0.50,
    val maxRepeatedCommands: Int = 3
)

sealed class FinOpsDecision {
    data object Allowed : FinOpsDecision()
    data class PausedBudgetExceeded(val usedUsd: Double, val limitUsd: Double) : FinOpsDecision()
    data class PausedTokenCap(val usedTokens: Int, val limitTokens: Int) : FinOpsDecision()
    data class PausedLoopDetected(val repeatedCommand: String, val repeatCount: Int) : FinOpsDecision()
}

/**
 * Runtime FinOps guard that caps token spend and halts runaway multi-agent loops.
 */
class FinOpsGuard(private var policy: FinOpsPolicy = FinOpsPolicy()) {

    var totalTokensUsed: Int = 0
        private set

    var totalCostUsd: Double = 0.0
        private set

    private val recentCommands = ArrayDeque<String>()

    fun updatePolicy(newPolicy: FinOpsPolicy) {
        policy = newPolicy
    }

    fun checkBeforeDispatch(command: String): FinOpsDecision {
        if (totalTokensUsed >= policy.maxSessionTokens) {
            return FinOpsDecision.PausedTokenCap(totalTokensUsed, policy.maxSessionTokens)
        }
        if (totalCostUsd >= policy.maxSessionUsd) {
            return FinOpsDecision.PausedBudgetExceeded(totalCostUsd, policy.maxSessionUsd)
        }

        val normalized = command.trim()
        recentCommands.addLast(normalized)
        if (recentCommands.size > policy.maxRepeatedCommands) {
            recentCommands.removeFirst()
        }

        val consecutiveMatches = recentCommands.count { it == normalized }
        if (consecutiveMatches >= policy.maxRepeatedCommands) {
            return FinOpsDecision.PausedLoopDetected(normalized, consecutiveMatches)
        }

        return FinOpsDecision.Allowed
    }

    fun recordUsage(harness: AgentHarness, inputChars: Int, outputChars: Int) {
        val estimatedTokens = ((inputChars + outputChars) / 4).coerceAtLeast(1)
        totalTokensUsed += estimatedTokens
        totalCostUsd += (estimatedTokens / 1000.0) * harness.costPer1kTokensUsd
    }

    fun resetSession() {
        totalTokensUsed = 0
        totalCostUsd = 0.0
        recentCommands.clear()
    }
}
