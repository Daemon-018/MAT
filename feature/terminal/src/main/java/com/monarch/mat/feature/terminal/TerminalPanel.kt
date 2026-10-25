package com.monarch.mat.feature.terminal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Placeholder for the terminal surface. Milestone 2 vendors the Apache-2.0
 * Termux `terminal-emulator`/`terminal-view` modules and wires a PTY shell.
 */
@Composable
fun TerminalPanel(modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = "Terminal",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "PTY shell surface. Termux terminal-emulator/terminal-view integration is planned.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
