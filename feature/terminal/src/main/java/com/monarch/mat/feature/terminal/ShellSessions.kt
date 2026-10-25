package com.monarch.mat.feature.terminal

import android.content.Context
import com.termux.terminal.TerminalEmulator
import com.termux.terminal.TerminalSession
import java.io.File

/**
 * Creates PTY-backed shell sessions via the vendored Termux terminal-emulator.
 *
 * The session is lazy: the native process is forked only when the view first reports a
 * size and calls [TerminalSession.updateSize], so creating a session does not spawn
 * anything on its own.
 */
object ShellSessions {

    /** The shell the session runs. Android's system shell is present on every device. */
    const val SHELL_PATH: String = "/system/bin/sh"

    /** Scrollback retained by the emulator. */
    private const val TRANSCRIPT_ROWS = 5000

    /**
     * Working directory for the shell. App-private storage, because scoped storage blocks
     * writes elsewhere without a user grant. Created on first use.
     */
    fun workspace(context: Context): File =
        File(context.filesDir, "terminal-home").apply { mkdirs() }

    /**
     * Builds a session for [context]. [onFinished] runs when the shell exits (user types
     * `exit`, or the process dies), which is the UI's cue to offer a restart.
     */
    fun create(
        context: Context,
        onFinished: () -> Unit,
    ): TerminalSession {
        val home = workspace(context)
        val env = arrayOf(
            "TERM=xterm-256color",
            "COLORTERM=truecolor",
            "HOME=${home.absolutePath}",
            "PWD=${home.absolutePath}",
            "PATH=/product/bin:/apex/com.android.runtime/bin:/apex/com.android.art/bin" +
                ":/system_ext/bin:/system/bin:/system/xbin:/odm/bin:/vendor/bin:/vendor/xbin",
            "LANG=en_US.UTF-8",
        )
        val client = MatTerminalSessionClient(context, onFinished)
        // argv[0] must be supplied: the JNI calls execvp(cmd, argv) and a null argv would
        // not reach exec. The path is also the command, so argv[0] is the shell itself.
        return TerminalSession(
            SHELL_PATH,
            home.absolutePath,
            arrayOf(SHELL_PATH),
            env,
            TRANSCRIPT_ROWS,
            client,
        )
    }

    /** Default cursor shape returned to the emulator. */
    const val CURSOR_STYLE: Int = TerminalEmulator.TERMINAL_CURSOR_STYLE_BLOCK
}
