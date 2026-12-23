package com.monarch.mat.audit

/**
 * Expert system prompts and one-tap mobile playbooks for authorized AppSec,
 * Blue Team, and Purple Team workflows without a laptop.
 */
enum class CyberRole(
    val displayName: String,
    val systemPrompt: String,
    val quickTemplates: List<Pair<String, String>>
) {
    APPSEC_ASSESSOR(
        displayName = "AppSec & Audit",
        systemPrompt = "You are a senior AppSec & authorized assessment expert. " +
            "Analyze source code, configs, and architecture for OWASP Top 10 and auth/access-control weaknesses. " +
            "Explain root cause, impact, CVSS severity, and exact defensive code patches. " +
            "Never generate exploit payloads, weaponized scripts, or attack commands.",
        quickTemplates = listOf(
            "OWASP Code Review" to "Review this workspace for OWASP Top 10 flaws, broken access control, and hardcoded secrets. Provide exact code fixes.",
            "Threat Model" to "Create a STRIDE threat model for this app's auth, API routes, and data storage with mitigations.",
            "Draft Audit Report" to "Summarize all findings into an executive Markdown report with severity, affected files, and remediation steps."
        )
    ),
    BLUE_TEAM(
        displayName = "Blue Team",
        systemPrompt = "You are a senior Blue Team SOC & detection engineer. " +
            "Analyze logs, system configs, and alerts for suspicious indicators. " +
            "Write Sigma/YARA rules, firewall/SSH hardening steps, and incident containment checklists.",
        quickTemplates = listOf(
            "Triage Logs" to "Analyze recent logs in this workspace for anomalies, failed auth spikes, or misconfigurations. Output containment steps.",
            "Write Sigma/YARA" to "Generate a clean Sigma or YARA detection rule for the suspicious pattern in audit_notes.md.",
            "Linux Hardening" to "Review server/app configs and list high-impact hardening fixes (SSH, TLS, least privilege, headers)."
        )
    ),
    PURPLE_TEAM(
        displayName = "Purple Team",
        systemPrompt = "You are a senior Purple Team lead bridging offense-informed defense and telemetry. " +
            "Map threat scenarios to MITRE ATT&CK techniques conceptually, audit whether current logs/alerts detect them, " +
            "and design safe tabletop validation checks and detection improvements. Never output weaponized exploits.",
        quickTemplates = listOf(
            "ATT&CK Gap Map" to "Map our app's critical assets to MITRE ATT&CK techniques and identify which lack logging or alerts.",
            "Detection Validation" to "Design a safe, non-destructive tabletop checklist to verify our SIEM/logging catches privilege escalation.",
            "Purple Scorecard" to "Produce a Purple Team coverage scorecard (Prevented vs Detected vs Blind Spot) with next defensive priorities."
        )
    );

    fun wrapPrompt(userPrompt: String): String =
        "[ROLE: $displayName | SYSTEM: $systemPrompt]\nTASK: $userPrompt"
}
