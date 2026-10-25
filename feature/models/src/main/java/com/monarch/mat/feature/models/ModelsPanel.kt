package com.monarch.mat.feature.models

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Placeholder for local model discovery (GGUF scanning, llama.cpp runtime).
 */
@Composable
fun ModelsPanel(modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = "Local Models",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "GGUF discovery and llama.cpp runtime are stubbed until Milestone 2 model tooling lands.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
