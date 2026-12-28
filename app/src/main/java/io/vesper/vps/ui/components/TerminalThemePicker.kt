package io.vesper.vps.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.vesper.vps.R
import io.vesper.vps.domain.TerminalPalette

@Composable fun TerminalThemeGrid(selected: TerminalPalette, modifier: Modifier = Modifier, onSelect: (TerminalPalette) -> Unit) {
    LazyVerticalGrid(columns = GridCells.Adaptive(104.dp), modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(2.dp)) {
        items(TerminalPalette.entries, key = { it.name }) { theme ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(14.dp))
                    .background(Color(theme.background))
                    .border(if (theme == selected) 2.dp else 1.dp,
                        if (theme == selected) Color(theme.accent) else Color(theme.muted).copy(alpha = .45f), RoundedCornerShape(14.dp))
                    .clickable { onSelect(theme) }.padding(9.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.fillMaxWidth(.88f).height(7.dp).clip(CircleShape).background(Color(theme.foreground)))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.weight(1.2f).height(7.dp).clip(CircleShape).background(Color(theme.muted)))
                            Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(Color(theme.foreground).copy(alpha = .75f)))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(24.dp).height(7.dp).clip(CircleShape).background(Color(theme.accent)))
                            Box(Modifier.width(18.dp).height(7.dp).clip(CircleShape).background(Color(theme.foreground).copy(alpha = .65f)))
                            Box(Modifier.width(5.dp).height(10.dp).background(Color(theme.accent)))
                        }
                    }
                    if (theme == selected) Box(Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape)
                        .background(Color(theme.accent)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Check, null, tint = Color(theme.background), modifier = Modifier.size(14.dp))
                    }
                }
                Text(theme.display, style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (theme == selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (theme == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable fun TerminalThemeDialog(selected: TerminalPalette, dismiss: () -> Unit, onSelect: (TerminalPalette) -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Text(tr(R.string.terminal_theme)) },
        text = { TerminalThemeGrid(selected, Modifier.fillMaxWidth().heightIn(max = 520.dp)) { onSelect(it); dismiss() } },
        confirmButton = { TextButton(onClick = dismiss) { Text(tr(R.string.close)) } })
}
