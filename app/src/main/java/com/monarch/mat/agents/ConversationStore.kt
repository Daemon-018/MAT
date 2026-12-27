package com.monarch.mat.agents

import java.io.File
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
 * Conversation manager with zero-dependency disk persistence (`*.mat` files in [storageDir]).
 * Pass `storageDir = null` for pure in-memory usage in tests.
 */
class ConversationStore(
    private val storageDir: File? = null
) {
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
    private val _sessions = mutableListOf<ChatSession>()

    val sessions: List<ChatSession> get() = _sessions.toList()

    var activeSessionId: String = ""
        private set

    init {
        storageDir?.mkdirs()
        loadAllFromDisk()
        if (_sessions.isEmpty()) {
            val initial = newSessionRecord("Welcome Session")
            _sessions.add(initial)
            saveSessionToDisk(initial)
        }
        activeSessionId = _sessions.first().id
    }

    fun activeSession(): ChatSession =
        _sessions.firstOrNull { it.id == activeSessionId } ?: _sessions.first()

    fun createSession(title: String = "New Audit Chat"): ChatSession {
        val created = newSessionRecord(title)
        _sessions.add(0, created)
        activeSessionId = created.id
        saveSessionToDisk(created)
        return created
    }

    fun selectSession(sessionId: String) {
        if (_sessions.any { it.id == sessionId }) {
            activeSessionId = sessionId
        }
    }

    fun deleteSession(sessionId: String) {
        storageDir?.let { File(it, "$sessionId.mat").delete() }
        if (_sessions.size <= 1) {
            val replacement = newSessionRecord("New Audit Chat")
            _sessions.clear()
            _sessions.add(replacement)
            activeSessionId = replacement.id
            saveSessionToDisk(replacement)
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
            val updated = current.copy(
                title = updatedTitle,
                entries = (current.entries + entry).takeLast(200)
            )
            _sessions[idx] = updated
            saveSessionToDisk(updated)
        }
        return entry
    }

    fun reloadFromDisk() {
        _sessions.clear()
        loadAllFromDisk()
        if (_sessions.isEmpty()) {
            val initial = newSessionRecord("Welcome Session")
            _sessions.add(initial)
            saveSessionToDisk(initial)
        }
        activeSessionId = _sessions.first().id
    }

    private fun newSessionRecord(title: String): ChatSession = ChatSession(
        id = "s-${System.nanoTime()}",
        title = title,
        createdAt = timeFmt.format(Date()),
        entries = emptyList()
    )

    private fun escape(value: String): String =
        value.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "")

    private fun unescape(value: String): String {
        val out = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    'n' -> out.append('\n')
                    't' -> out.append('\t')
                    '\\' -> out.append('\\')
                    else -> out.append(value[i + 1])
                }
                i += 2
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    private fun saveSessionToDisk(session: ChatSession) {
        val dir = storageDir ?: return
        dir.mkdirs()
        val file = File(dir, "${session.id}.mat")
        val content = buildString {
            appendLine("SESSION\t${escape(session.id)}\t${escape(session.title)}\t${escape(session.createdAt)}")
            session.entries.forEach { e ->
                appendLine(
                    listOf(
                        "ENTRY",
                        escape(e.id),
                        escape(e.timestamp),
                        e.kind.name,
                        escape(e.sender),
                        escape(e.body),
                        escape(e.command.orEmpty()),
                        e.tokensSaved.toString()
                    ).joinToString("\t")
                )
            }
        }
        file.writeText(content)
    }

    private fun loadAllFromDisk() {
        val dir = storageDir ?: return
        if (!dir.exists()) return
        val files = dir.listFiles { f -> f.isFile && f.extension == "mat" }
            ?.sortedByDescending { it.lastModified() }
            ?: return

        files.forEach { file ->
            runCatching {
                val lines = file.readLines()
                val header = lines.firstOrNull()?.split('\t') ?: return@runCatching
                if (header.size < 4 || header[0] != "SESSION") return@runCatching
                val entries = lines.drop(1).mapNotNull { line ->
                    val p = line.split('\t')
                    if (p.size < 8 || p[0] != "ENTRY") return@mapNotNull null
                    val kind = EntryKind.entries.firstOrNull { it.name == p[3] } ?: EntryKind.AGENT
                    val cmd = unescape(p[6]).ifEmpty { null }
                    ChatEntry(
                        id = unescape(p[1]),
                        timestamp = unescape(p[2]),
                        kind = kind,
                        sender = unescape(p[4]),
                        body = unescape(p[5]),
                        command = cmd,
                        tokensSaved = p[7].toIntOrNull() ?: 0
                    )
                }
                _sessions.add(
                    ChatSession(
                        id = unescape(header[1]),
                        title = unescape(header[2]),
                        createdAt = unescape(header[3]),
                        entries = entries
                    )
                )
            }
        }
    }
}
