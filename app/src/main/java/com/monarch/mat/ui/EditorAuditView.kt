package com.monarch.mat.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.monarch.mat.audit.AppSecAuditor
import com.monarch.mat.audit.ScopeGuard
import com.monarch.mat.collab.MultiplayerWorkspace
import com.monarch.mat.editor.WorkspaceEditor
import com.monarch.mat.pets.PetMood
import java.io.File

/**
 * Touch-friendly multi-buffer code editor + offline OWASP/AppSec scanner.
 */
@Composable
fun EditorAuditView(
    multiplayer: MultiplayerWorkspace,
    onPetMoodChange: (PetMood) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val workspaceDir = remember { File(ctx.filesDir, "workspace").apply { mkdirs() } }
    val editor = remember { WorkspaceEditor(workspaceDir) }
    val scopeGuard = remember { ScopeGuard().apply { allowWorkspacePath(workspaceDir.absolutePath) } }
    val auditor = remember { AppSecAuditor(scopeGuard) }

    var files by remember { mutableStateOf(editor.listFiles()) }
    var activeBuffer by remember {
        mutableStateOf(
            files.firstOrNull()?.let { editor.open(it) } ?: editor.createFile("audit_notes.md")
        )
    }
    var newFileName by remember { mutableStateOf("") }
    var reportText by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("") }

    Column(modifier = modifier.padding(12.dp)) {
        Text("Code Editor & AppSec Audit", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))

        // Open file tabs (AntiGem style)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            files.forEach { f ->
                val isSelected = f.absolutePath == activeBuffer.path
                FilterChip(
                    selected = isSelected,
                    onClick = { activeBuffer = editor.open(f) },
                    label = {
                        Text(f.name + if (isSelected && activeBuffer.isDirty) " *" else "")
                    }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newFileName,
                onValueChange = { newFileName = it },
                label = { Text("New file (e.g. scan.py)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                if (newFileName.isNotBlank()) {
                    activeBuffer = editor.createFile(newFileName)
                    files = editor.listFiles()
                    newFileName = ""
                    statusText = "Created ${activeBuffer.name}"
                }
            }) { Text("New") }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = activeBuffer.content,
            onValueChange = { activeBuffer = activeBuffer.copy(content = it, isDirty = true) },
            textStyle = TextStyle(fontFamily = FontFamily.Monospace),
            label = { Text(activeBuffer.name) },
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        )

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                activeBuffer = editor.save(activeBuffer)
                files = editor.listFiles()
                statusText = "Saved ${activeBuffer.name}"
                multiplayer.recordEvent("Editor", "SAVE", activeBuffer.name)
            }) { Text("Save") }

            OutlinedButton(onClick = {
                val findings = auditor.scanDirectoryOffline(workspaceDir)
                reportText = auditor.generateMarkdownReport("MAT Workspace", findings)
                statusText = "Audit complete: ${findings.size} finding(s)"
                onPetMoodChange(if (findings.isNotEmpty()) PetMood.ALERT_FOUND else PetMood.DONE)
                multiplayer.recordEvent("AppSec", "SCAN", "Found ${findings.size} issues")
            }) { Text("Run AppSec Scan") }
        }

        if (statusText.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(statusText, style = MaterialTheme.typography.labelSmall)
        }

        if (reportText.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                text = reportText,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
