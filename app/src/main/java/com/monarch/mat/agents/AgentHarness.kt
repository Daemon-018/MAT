package com.monarch.mat.agents

/**
 * Supported free-tier and local key-free AI coding/AppSec CLI harnesses in Termux.
 */
enum class AgentHarness(
    val id: String,
    val displayName: String,
    val binaryName: String,
    val defaultFlags: List<String>,
    val authMode: String,
    val costPer1kTokensUsd: Double = 0.0
) {
    ANTIGRAVITY(
        id = "antigravity",
        displayName = "Antigravity CLI",
        binaryName = "agy",
        defaultFlags = listOf("--non-interactive"),
        authMode = "Google Free Tier"
    ),
    OPENCODE(
        id = "opencode",
        displayName = "OpenCode (Free)",
        binaryName = "opencode",
        defaultFlags = listOf("run"),
        authMode = "OpenCode Free Models"
    ),
    COPILOT_CLI(
        id = "copilot",
        displayName = "GitHub Copilot CLI",
        binaryName = "gh",
        defaultFlags = listOf("copilot", "suggest", "-t", "shell"),
        authMode = "GitHub Free/Student"
    ),
    AIDER_OLLAMA(
        id = "aider-ollama",
        displayName = "Aider + Ollama",
        binaryName = "aider",
        defaultFlags = listOf("--model", "ollama_chat/qwen2.5-coder:3b", "--yes"),
        authMode = "100% Local Free"
    ),
    GOOSE_OLLAMA(
        id = "goose-ollama",
        displayName = "Goose + Ollama",
        binaryName = "goose",
        defaultFlags = listOf("run", "-t"),
        authMode = "100% Local Free"
    );

    fun buildCommand(prompt: String, workspacePath: String): String {
        val escapedPrompt = prompt.replace("'", "'\\''")
        val escapedPath = workspacePath.replace("'", "'\\''")
        val flags = defaultFlags.joinToString(" ")
        val innerCmd = "cd '$escapedPath' && $binaryName $flags '$escapedPrompt'"
        val escapedInner = innerCmd.replace("\"", "\\\"")
        return "if command -v proot-distro >/dev/null 2>&1 && proot-distro list --installed 2>/dev/null | grep -q debian; then " +
            "proot-distro login debian -- bash -lc \"$escapedInner\"; " +
            "else $innerCmd; fi"
    }
}
