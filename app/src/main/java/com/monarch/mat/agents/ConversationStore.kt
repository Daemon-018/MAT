package com.monarch.mat.agents

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class EntryKind {
    USER,
    AGENT,
    TOOL_CARD,
    HANDOFF,
    ALERT
}

data class ChatEntry(
    val id: String,
    val timestamp: String,
    val kind: EntryKind,
    val sender: String,
    val body: String,
    val command: String? = null,
    val tokensSaved: Int = 0
)

data class ChatSession(
    val id: String,
    val title: String,
    val createdAt: String,
    val entries: List<ChatEntry> = emptyList()
)

/**
 * In-memory conversation manager inspired by AntiGem's chat-engine/history sidebar:
 * supports multiple sessions, new chat, switching, searching, and structured tool cards.
 */
class ConversationStore {

    private val timeFmt = SimpleDateFormat("HH:mm", Locale.US)

    private val _sessions = mutableListOf(newSessionRecord("Welcome Session"))
    val sessions: List<ChatSession> get() = _sessions.toList()

    var activeSessionId: String = _sessions.first().id
        private set

    fun activeSession(): ChatSession =
        _sessions.firstOrNull { it.id == activeSessionId } ?: _sessions.first()

    fun createSession(title: String = "New Audit Chat"): ChatSession {
        val created = newSessionRecord(title)
        _sessions.add(0, created)
        activeSessionId = created.id
        return created
    }

    fun selectSession(sessionId: String) {
        if (_sessions.any { it.id == sessionId }) {
            activeSessionId = sessionId
        }
    }

    fun deleteSession(sessionId: String) {
        if (_sessions.size <= 1) {
            _sessions[0] = newSessionRecord("New Audit Chat")
            activeSessionId = _sessions[0].id
            return
        }
        _sessions.removeAll { it.id == sessionId }
        if (activeSessionId == sessionId) {
            activeSessionId = _sessions.first().id
        }
    }

    fun searchSessions(query: String): List<ChatSession> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return sessions
        return _sessions.filter { s ->
            s.title.lowercase().contains(q) || s.entries.any { it.body.lowercase().contains(q) }
        }
    }

    fun appendEntry(
        kind: EntryKind,
        sender: String,
        body: String,
        command: String? = null,
        tokensSaved: Int = 0
    ): ChatEntry {
        val entry = ChatEntry(
            id = "e-${System.nanoTime()}",
            timestamp = timeFmt.format(Date()),
            kind = kind,
            sender = sender,
            body = body,
            command = command,
            tokensSaved = tokensSaved
        )
        val idx = _sessions.indexOfFirst { it.id == activeSessionId }
        if (idx >= 0) {
            val current = _sessions[idx]
            val updatedTitle = if (current.entries.isEmpty() && kind == EntryKind.USER) {
                body.trim().take(32).ifBlank { current.title }
            } else {
                current.title
            }
            _sessions[idx] = current.copy(
                title = updatedTitle,
                entries = (current.entries + entry).takeLast(200)
            )
        }
        return entry
    }

    private fun newSessionRecord(title: String): ChatSession = ChatSession(
        id = "s-${System.nanoTime()}",
        title = title,
        createdAt = timeFmt.format(Date()),
        entries = emptyList()
    )
}
