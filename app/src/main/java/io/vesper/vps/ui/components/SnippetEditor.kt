package io.vesper.vps.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.vesper.vps.R
import io.vesper.vps.domain.Snippet

/** Shared snippet editor used by Toolkit and by the terminal snippets panel. */
@Composable fun SnippetEditor(initial: Snippet, close: () -> Unit, save: (Snippet) -> Unit) {
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var command by remember(initial.id) { mutableStateOf(initial.command) }
    AlertDialog(onDismissRequest = close,
        title = { Text(tr(if (initial.name.isBlank()) R.string.new_snippet else R.string.edit)) },
        text = { Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text(tr(R.string.name)) },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Ltr {
                OutlinedTextField(command, { command = it }, label = { Text(tr(R.string.snippet_command)) },
                    minLines = 5, maxLines = 12, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
            }
        } },
        confirmButton = { Button(onClick = { save(initial.copy(name = name.trim(), command = command)) },
            enabled = name.isNotBlank() && command.isNotBlank()) { Text(tr(R.string.save)) } },
        dismissButton = { TextButton(close) { Text(tr(R.string.cancel)) } })
}
