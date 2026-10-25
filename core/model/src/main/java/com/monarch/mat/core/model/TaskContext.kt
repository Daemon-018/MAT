package com.monarch.mat.core.model

/**
 * Task contexts in the unified chat surface. These set the working mode of the
 * orchestrator for a session (see docs/ARCHITECTURE.md).
 */
enum class TaskContext(val label: String, val description: String) {
    BUILD("Build", "Design, scaffold, implement and test software projects"),
    LEARN("Learn", "Explain concepts, guided exercises and quizzes"),
    RED_TEAM("Red Team", "Authorized offensive security workflows (scoped, consent-gated)"),
    BLUE_TEAM("Blue Team", "Log analysis, IOC detection and remediation guidance"),
    TERMINAL("Terminal", "Direct shell access in the workspace jail"),
}
