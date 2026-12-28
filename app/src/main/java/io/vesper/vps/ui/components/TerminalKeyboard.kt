package io.vesper.vps.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.vesper.vps.domain.TerminalKeys
import io.vesper.vps.domain.TerminalPalette

/** Termius-style extra keyboard: sticky modifiers plus every navigation, function, control and symbol key. */
@Composable fun TerminalKeyboard(theme: TerminalPalette, enabled: Boolean, onKey: (String) -> Unit) {
    var ctrl by remember { mutableStateOf(false) }
    var alt by remember { mutableStateOf(false) }
    var shift by remember { mutableStateOf(false) }
    val bg = Color(theme.surface)
    val fg = Color(theme.foreground)
    val accent = Color(theme.accent)
    fun send(label: String) {
        onKey(TerminalKeys.sequence(label, ctrl, alt, shift))
        ctrl = false; alt = false; shift = false
    }
    @Composable fun Key(label: String, modifier: Modifier = Modifier, wide: Boolean = false) {
        val active = (label == "Ctrl" && ctrl) || (label == "Alt" && alt) || (label == "Shift" && shift)
        Button(onClick = {
            when (label) {
                "Ctrl" -> ctrl = !ctrl
                "Alt" -> alt = !alt
                "Shift" -> shift = !shift
                else -> send(label)
            }
        }, enabled = enabled, modifier = modifier.height(42.dp).widthIn(min = if (wide) 58.dp else 44.dp),
            shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (active) accent else bg,
                contentColor = if (active) Color(theme.background) else fg,
                disabledContainerColor = bg.copy(alpha = .45f), disabledContentColor = fg.copy(alpha = .45f))) {
            Text(label, fontFamily = FontFamily.Monospace, fontSize = if (label.length > 4) 11.sp else 13.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
        }
    }
    @Composable fun RowOf(labels: List<String>) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            labels.forEach { Key(it, wide = it.length > 3) }
        }
    }
    Surface(color = Color(theme.background), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            RowOf(listOf("Esc", "Tab", "Ctrl", "Alt", "Shift", "↑", "↓", "←", "→", "Enter"))
            RowOf(listOf("Home", "End", "PgUp", "PgDn", "Ins", "Del", "Backspace", "Space"))
            RowOf((1..12).map { "F$it" })
            RowOf(TerminalKeys.controlLetters.take(13).map { it.label })
            RowOf(TerminalKeys.controlLetters.drop(13).map { it.label })
            RowOf(TerminalKeys.symbols.take(16).map { it.label })
            RowOf(TerminalKeys.symbols.drop(16).map { it.label })
            RowOf(('1'..'9').map { it.toString() } + listOf("0"))
        }
    }
}
