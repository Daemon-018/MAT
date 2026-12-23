package com.monarch.mat.pets

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class PetSpecies(
    val displayName: String,
    val emoji: String,
    val tagline: String
) {
    MONARCH("Monarch", "🦋", "Fluttering through audits & FinOps"),
    CYBER_OWL("Cyber Owl", "🦉", "Watching logs & Blue Team alerts"),
    BYTE_FOX("Byte Fox", "🦊", "Agile Termux & Debian helper"),
    SHIELD_TURTLE("Shield Turtle", "🐢", "Guarding scope & hardening configs")
}

enum class PetMood(val badge: String) {
    IDLE("Chilling • Ready"),
    WORKING("Thinking..."),
    NEEDS_ATTENTION("Paused • Needs You!"),
    ALERT_FOUND("Findings Spotted!"),
    DONE("Ready!")
}

@Composable
fun CompanionPetPill(
    species: PetSpecies,
    mood: PetMood,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "petPulse")
    val scale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (mood == PetMood.WORKING || mood == PetMood.NEEDS_ATTENTION) 1.16f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (mood == PetMood.WORKING) 550 else 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "petScale"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = when (mood) {
            PetMood.NEEDS_ATTENTION, PetMood.ALERT_FOUND -> MaterialTheme.colorScheme.errorContainer
            PetMood.WORKING -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(text = species.emoji, fontSize = 18.sp, modifier = Modifier.scale(scale))
            Spacer(Modifier.width(6.dp))
            Column {
                Text(species.displayName, style = MaterialTheme.typography.labelMedium)
                Text(mood.badge, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun PetPickerDialog(
    selected: PetSpecies,
    onSelect: (PetSpecies) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("MAT Companion Pets") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PetSpecies.entries.forEach { pet ->
                    val isSelected = pet == selected
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(pet)
                                onDismiss()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(pet.emoji, fontSize = 26.sp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${pet.displayName}${if (isSelected) " (Active)" else ""}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(pet.tagline, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
