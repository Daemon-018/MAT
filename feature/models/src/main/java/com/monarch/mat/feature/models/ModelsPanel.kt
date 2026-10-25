package com.monarch.mat.feature.models

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.monarch.mat.core.model.models.LocalModel
import com.monarch.mat.core.model.models.LocalModelScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Local model discovery: lists the `.gguf` files the app can read, with the
 * header facts [LocalModelScanner] pulls from each file.
 *
 * The scanner is storage-agnostic by design, so this panel decides the roots:
 * only app-specific storage (internal `files/` and `Android/data/…/files`),
 * which needs no permission on any supported API level. Public folders such as
 * `/sdcard/Download` are out of reach without All Files Access — which was
 * deliberately not requested — so reaching them later means a SAF folder grant,
 * not a manifest permission.
 */
@Composable
fun ModelsPanel(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val roots = remember { scanRoots(context) }

    // `null` means "scan still running".
    var models by remember { mutableStateOf<List<LocalModel>?>(null) }

    suspend fun refresh() {
        models = withContext(Dispatchers.IO) { LocalModelScanner.scan(roots) }
    }

    LaunchedEffect(roots) { refresh() }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Local Models",
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { scope.launch { refresh() } }) {
                Text("Rescan")
            }
        }

        Text(
            text = roots.joinToString(separator = "\n") { it.path },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )

        when (val found = models) {
            null -> ScanningState(Modifier.fillMaxSize())
            else -> ModelList(found, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ScanningState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp))
        Text(
            text = "Scanning for .gguf files…",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun ModelList(models: List<LocalModel>, modifier: Modifier = Modifier) {
    if (models.isEmpty()) {
        Column(modifier = modifier) {
            Text(
                text = "No .gguf files found.",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Copy a model into one of the folders above (for example with " +
                    "`adb push model.gguf /sdcard/Android/data/com.monarch.mat/files/`) " +
                    "and tap Rescan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        return
    }

    LazyColumn(modifier = modifier) {
        items(models, key = { it.path }) { model ->
            ModelCard(model)
        }
    }
}

@Composable
private fun ModelCard(model: LocalModel) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = model.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = modelMeta(model),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = model.path,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** `Q4_K_M · llama · 4.3 GB · 25 Oct 2026`, skipping anything unknown. */
private fun modelMeta(model: LocalModel): String = buildList {
    model.quantization?.let { add(it) }
    model.architecture?.let { add(it) }
    add(formatBytes(model.sizeBytes))
    formatModified(model.lastModified).takeIf { it.isNotEmpty() }?.let { add(it) }
}.joinToString(separator = " · ")

/** The storage roots this panel exposes to [LocalModelScanner]. */
private fun scanRoots(context: Context): List<File> = listOfNotNull(
    context.filesDir,
    context.getExternalFilesDir(null),
)