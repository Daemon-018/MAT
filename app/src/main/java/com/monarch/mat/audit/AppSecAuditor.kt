package com.monarch.mat.audit

import java.io.File

enum class Severity { HIGH, MEDIUM, LOW }

data class AuditFinding(
    val ruleId: String,
    val severity: Severity,
    val filePath: String,
    val line: Int,
    val summary: String,
    val remediation: String
)

/**
 * Offline defensive AppSec and OWASP static code auditor for local repositories.
 */
class AppSecAuditor(val scopeGuard: ScopeGuard) {

    private val rules = listOf(
        Triple(
            "SEC-001",
            Regex("""(?i)(api_key|secret_key|password|token)\s*=\s*["'][^"']{8,}["']"""),
            "Possible hardcoded credential or API secret" to "Move secrets to environment variables or Android Keystore."
        ),
        Triple(
            "SEC-002",
            Regex("""http://(?!localhost|127\.0\.0\.1)"""),
            "Cleartext HTTP endpoint detected" to "Enforce HTTPS/TLS for all external network requests."
        ),
        Triple(
            "SEC-003",
            Regex("""(?i)(SELECT|INSERT|UPDATE|DELETE)\s+.+\+\s*\w+"""),
            "String concatenation in SQL query" to "Use parameterized queries or prepared statements."
        ),
        Triple(
            "SEC-004",
            Regex("""android:debuggable\s*=\s*["']true["']"""),
            "Debuggable flag enabled in manifest" to "Remove android:debuggable=true from release builds."
        )
    )

    fun scanDirectoryOffline(rootDir: File): List<AuditFinding> {
        if (!scopeGuard.isPathAllowed(rootDir.absolutePath)) return emptyList()
        val findings = mutableListOf<AuditFinding>()
        val targetExtensions = setOf("kt", "java", "py", "js", "ts", "xml", "env", "json")

        rootDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in targetExtensions && it.length() < 512_000 }
            .forEach { file ->
                file.readLines().forEachIndexed { idx, lineText ->
                    rules.forEach { (ruleId, regex, msgPair) ->
                        if (regex.containsMatchIn(lineText)) {
                            val sev = if (ruleId == "SEC-001" || ruleId == "SEC-003") Severity.HIGH else Severity.MEDIUM
                            findings.add(
                                AuditFinding(
                                    ruleId = ruleId,
                                    severity = sev,
                                    filePath = file.relativeTo(rootDir).path,
                                    line = idx + 1,
                                    summary = msgPair.first,
                                    remediation = msgPair.second
                                )
                            )
                        }
                    }
                }
            }
        return findings
    }

    fun generateMarkdownReport(projectName: String, findings: List<AuditFinding>): String = buildString {
        appendLine("# AppSec Assessment Report: $projectName")
        appendLine()
        appendLine("Total findings: **${findings.size}**")
        appendLine()
        if (findings.isEmpty()) {
            appendLine("No issues detected by offline static rules.")
            return@buildString
        }
        findings.forEach { f ->
            appendLine("### [${f.severity}] ${f.ruleId}: ${f.summary}")
            appendLine("- **File**: `${f.filePath}:${f.line}`")
            appendLine("- **Fix**: ${f.remediation}")
            appendLine()
        }
    }
}
