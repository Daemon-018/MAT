package com.monarch.mat.feature.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.monarch.mat.core.model.TaskContext

/**
 * Placeholder for the unified chat surface. Milestone 3 wires in the
 * orchestrator, streaming messages and the approval queue.
 */
@Composable
fun ChatPanel(
    context: TaskContext,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = context.label,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = context.description,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "Session ready. Orchestrator and agents arrive in Milestone 3.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}
