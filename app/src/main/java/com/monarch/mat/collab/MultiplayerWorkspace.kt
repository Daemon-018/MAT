package com.monarch.mat.collab

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 * and hand off agent sessions together from mobile devices.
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

    fun addMember(name: String, role: String) {
        val id = "peer-${System.currentTimeMillis()}"
        _members.value = _members.value + WorkspaceMember(id = id, name = name, role = role)
        recordEvent("Workspace", "JOIN", "$name joined as $role")
    }

    fun toggleHumanTakeover(enabled: Boolean) {
        _humanTakeoverActive.value = enabled
        val state = if (enabled) "Human takeover paused agents" else "Agents resumed"
        recordEvent("Handoff", "TOGGLE", state)
    }

    fun recordEvent(actor: String, action: String, detail: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _events.value = (_events.value + SessionEvent(ts, actor, action, detail)).takeLast(100)
    }
}
