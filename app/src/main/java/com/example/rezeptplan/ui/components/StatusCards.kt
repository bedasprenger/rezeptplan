package com.example.rezeptplan.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rezeptplan.ui.GenerationStatus
import com.example.rezeptplan.ui.UserMessage

/** Ladefortschritt für Rezepte (unbestimmt) und Bilder (x von y). */
@Composable
fun GenerationProgressCard(
    status: GenerationStatus,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (status == GenerationStatus.Idle) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = statusTitle(status), style = MaterialTheme.typography.titleSmall)
            Text(text = statusDetail(status), style = MaterialTheme.typography.bodyMedium)
            when (status) {
                is GenerationStatus.GeneratingImages -> LinearProgressIndicator(
                    progress = { status.progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                else -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
                Text("Abbrechen")
            }
        }
    }
}

private fun statusTitle(status: GenerationStatus): String = when (status) {
    is GenerationStatus.GeneratingRecipes -> "Rezepte werden erstellt …"
    GenerationStatus.SavingPlan -> "Wochenplan wird gespeichert …"
    is GenerationStatus.GeneratingImages -> "Rezeptbilder werden erstellt …"
    GenerationStatus.Idle -> ""
}

private fun statusDetail(status: GenerationStatus): String = when (status) {
    is GenerationStatus.GeneratingRecipes ->
        if (status.attempt == 1) "Gemini plant 21 Gänge für 7 Abende. Das dauert etwa eine Minute."
        else "Versuch ${status.attempt} von ${status.maxAttempts}: Gemini korrigiert Regelverstösse."
    GenerationStatus.SavingPlan -> "Fast fertig."
    is GenerationStatus.GeneratingImages ->
        "${status.completed} von ${status.total} Bildern" +
            if (status.failed > 0) " (${status.failed} fehlgeschlagen)" else ""
    GenerationStatus.Idle -> ""
}

/** Fehler- oder Hinweiskarte mit optionaler «Erneut versuchen»-Aktion. */
@Composable
fun MessageCard(
    message: UserMessage,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val container = if (message.isError) MaterialTheme.colorScheme.errorContainer
    else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (message.isError) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.onSurface
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    imageVector = if (message.isError) Icons.Outlined.ErrorOutline else Icons.Outlined.Info,
                    contentDescription = null,
                )
                Text(text = message.text, style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.align(Alignment.End)) {
                TextButton(onClick = onDismiss) { Text("Schliessen") }
                if (onRetry != null) TextButton(onClick = onRetry) { Text("Erneut versuchen") }
            }
        }
    }
}
