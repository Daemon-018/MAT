package com.monarch.mat.audit

/**
 * Enforces explicit authorization scope before running any static or endpoint audit.
 */
class ScopeGuard {

    private val allowedPaths = mutableSetOf<String>()
    private val allowedHosts = mutableSetOf<String>()

    fun allowWorkspacePath(path: String) {
        val clean = path.trim()
        if (clean.isNotEmpty()) allowedPaths.add(clean)
    }

    fun allowHost(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isNotEmpty()) allowedHosts.add(clean)
    }

    fun isPathAllowed(path: String): Boolean {
        val clean = path.trim()
        return allowedPaths.any { clean.startsWith(it) }
    }

    fun isHostAllowed(host: String): Boolean {
        val clean = host.trim().lowercase()
        return allowedHosts.contains(clean)
    }

    fun listAllowedTargets(): List<String> = allowedPaths.toList() + allowedHosts.toList()
}
