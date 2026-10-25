package com.monarch.mat.feature.terminal

import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.termux.view.TerminalView
import java.util.concurrent.atomic.AtomicReference

private val TerminalBackground = Color(0xFF0B0B0B)
private const val TerminalTextSizeSp = 12

/**
 * A live PTY shell rendered with the vendored Termux `TerminalView`.
 *
 * The session is created per [generation]; when the shell exits the user gets a restart
 * action that builds a fresh session in the same view.
 */
@Composable
fun TerminalPanel(modifier: Modifier = Modifier) {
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

    val viewClient = remember {
        MatTerminalViewClient(
            onSingleTap = { viewRef.get()?.let { toggleKeyboard(context, it) } },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalBackground),
    ) {
        // Keyed on the session: a new shell session gets a fresh TerminalView, which is
        // simpler and safer than re-attaching sessions to a recycled view.
        key(session) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    // Upstream only exposes (Context, AttributeSet); attrs are null for a programmatic view.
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
}

/** Taps toggle the soft keyboard rather than a hardware-key overlay. */
private fun toggleKeyboard(context: Context, view: View) {
    val imm = context.getSystemService(InputMethodManager::class.java) ?: return
    if (!view.isFocused) view.requestFocus()
    if (imm.isActive(view)) {
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    } else {
        imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
    }
}
