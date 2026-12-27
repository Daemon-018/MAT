package com.monarch.mat.feature.terminal

import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.termux.terminal.TerminalSession
import com.termux.view.TerminalView
import java.util.concurrent.atomic.AtomicReference

private val TerminalBackground = Color(0xFF0B0E17)
private const val TerminalTextSizeSp = 12

private val EXTRA_KEYS: List<Pair<String, String>> = listOf(
    "ESC" to "\u001B",
    "TAB" to "\t",
    "CTRL+C" to "\u0003",
    "CTRL+D" to "\u0004",
    "↑" to "\u001B[A",
    "↓" to "\u001B[B",
    "←" to "\u001B[D",
    "→" to "\u001B[C",
    "|" to "|",
    "/" to "/",
    "-" to "-",
    "~" to "~"
)

/**
 * Live PTY shell rendered with the vendored Termux `TerminalView`, plus:
 * - Direct command injection from Cyber Hub (`pendingCommand`)
 * - Touch-friendly mobile extra-keys bar (no laptop keyboard needed)
 */
@Composable
fun TerminalPanel(
    modifier: Modifier = Modifier,
    pendingCommand: String? = null,
    onCommandConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textSizePx = with(density) { TerminalTextSizeSp.dp.toPx().toInt() }

    var generation by remember { mutableIntStateOf(0) }
    var exited by remember(generation) { mutableStateOf(false) }
    val viewRef = remember { AtomicReference<TerminalView?>(null) }

    val session = remember(generation) {
        ShellSessions.create(context) { exited = true }
    }

    DisposableEffect(session) {
        onDispose { session.finishIfRunning() }
    }

    // Execute commands dispatched from Cyber Hub directly in the active PTY session.
    LaunchedEffect(pendingCommand, session, exited) {
        val cmd = pendingCommand
        if (!cmd.isNullOrBlank() && !exited) {
            writeToSession(session, if (cmd.endsWith("\n")) cmd else "$cmd\n")
            onCommandConsumed()
        }
    }

    val viewClient = remember {
        MatTerminalViewClient(
            onSingleTap = { viewRef.get()?.let { toggleKeyboard(context, it) } },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalBackground),
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            key(session) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        TerminalView(ctx, null).apply {
                            setBackgroundColor(TerminalBackground.toArgb())
                            setTerminalViewClient(viewClient)
                            setTextSize(textSizePx)
                            isFocusable = true
                            isFocusableInTouchMode = true
                            attachSession(session)
                            viewRef.set(this)
                            post { requestFocus() }
                        }
                    },
                )
            }

            if (exited) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Button(onClick = { generation++ }) {
                        Text("Shell exited — start a new session")
                    }
                }
            }
        }

        // Mobile extra-keys bar inspired by Termux & AntiGem.
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                EXTRA_KEYS.forEach { (label, sequence) ->
                    FilledTonalButton(
                        onClick = { writeToSession(session, sequence) },
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
                FilledTonalButton(
                    onClick = {
                        val text = context.getSystemService(ClipboardManager::class.java)
                            ?.primaryClip
                            ?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)
                            ?.coerceToText(context)
                            ?.toString()
                        if (!text.isNullOrEmpty()) writeToSession(session, text)
                    },
                ) {
                    Text("PASTE", style = MaterialTheme.typography.labelSmall)
                }
                FilledTonalButton(
                    onClick = { writeToSession(session, "clear\n") },
                ) {
                    Text("CLR", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private fun writeToSession(session: TerminalSession, text: String) {
    val bytes = text.toByteArray(Charsets.UTF_8)
    session.write(bytes, 0, bytes.size)
}

private fun toggleKeyboard(context: Context, view: View) {
    val imm = context.getSystemService(InputMethodManager::class.java) ?: return
    if (!view.isFocused) view.requestFocus()
    if (imm.isActive(view)) {
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    } else {
        imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
    }
}
