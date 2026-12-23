package com.monarch.mat.collab

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WorkspaceMember(
    val id: String,
    val name: String,
    val role: String,
    val isSteering: Boolean = false
)

data class SessionEvent(
    val timestamp: String,
    val actor: String,
    val action: String,
    val detail: String
)

/**
 * Multiplayer Agent Workspace enabling teammates to watch, audit, steer,
 * hand off agent sessions, share logs, and optionally sync to a team relay URL.
 */
class MultiplayerWorkspace(
    val roomCode: String = "MAT-${(1000..9999).random()}"
) {
    private val _members = MutableStateFlow(
        listOf(
            WorkspaceMember(id = "local-lead", name = "You (Lead)", role = "Reviewer", isSteering = true)
        )
    )
    val members: StateFlow<List<WorkspaceMember>> = _members.asStateFlow()

    private val _events = MutableStateFlow<List<SessionEvent>>(emptyList())
    val events: StateFlow<List<SessionEvent>> = _events.asStateFlow()

    private val _humanTakeoverActive = MutableStateFlow(false)
    val humanTakeoverActive: StateFlow<Boolean> = _humanTakeoverActive.asStateFlow()

    private val _relayUrl = MutableStateFlow("")
    val relayUrl: StateFlow<String> = _relayUrl.asStateFlow()

    fun setRelayUrl(url: String) {
        _relayUrl.value = url.trim()
    }

    fun addMember(name: String, role: String) {
        val id = "peer-${System.currentTimeMillis()}"
        _members.value = _members.value + WorkspaceMember(id = id, name = name, role = role)
        recordEvent("Workspace", "JOIN", "$name joined as $role")
    }

    fun transferSteering(memberId: String) {
        _members.value = _members.value.map { it.copy(isSteering = it.id == memberId) }
        val active = _members.value.firstOrNull { it.id == memberId }?.name ?: memberId
        recordEvent("Workspace", "STEER", "Control handed to $active")
    }

    fun toggleHumanTakeover(enabled: Boolean) {
        _humanTakeoverActive.value = enabled
        val state = if (enabled) "Human takeover paused agents" else "Agents resumed"
        recordEvent("Handoff", "TOGGLE", state)
    }

    fun recordEvent(actor: String, action: String, detail: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _events.value = (_events.value + SessionEvent(ts, actor, action, detail)).takeLast(120)
    }

    fun exportMarkdown(): String = buildString {
        appendLine("# Monarch AI Multiplayer Audit Trail ($roomCode)")
        appendLine()
        appendLine("Members: ${_members.value.joinToString(", ") { "${it.name} (${it.role})" }}")
        appendLine()
        _events.value.forEach { ev ->
            appendLine("- [${ev.timestamp}] **${ev.actor}** (${ev.action}): ${ev.detail}")
        }
    }

    /**
     * Pushes the room's Markdown audit trail to a user-configured HTTP relay endpoint.
     */
    suspend fun syncToRelay(): Result<Int> = withContext(Dispatchers.IO) {
        val target = _relayUrl.value
        if (target.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No relay URL configured."))
        }
        try {
            val conn = (URL(target).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 8_000
                doOutput = true
                setRequestProperty("Content-Type", "text/markdown; charset=utf-8")
                setRequestProperty("X-MAT-Room", roomCode)
            }
            conn.outputStream.use { it.write(exportMarkdown().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            Result.success(code)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
