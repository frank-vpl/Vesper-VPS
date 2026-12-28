package io.vesper.vps.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.vesper.vps.R
import io.vesper.vps.domain.TerminalKeys
import io.vesper.vps.domain.TerminalPalette

private val shortcuts = listOf("Ctrl", "Esc", "Tab", "←", "↑", "↓", "→", "Shift+Tab", "Alt", "Shift", "^C", "^D", "Enter")
private val mainKeys = listOf(
    listOf("Alt", "Tab", "Ins", "Del", "Home", "PgUp", "PgDn", "End"),
    listOf("|", "\\", "?", "-", "/", ":", ";", "!"),
    listOf("~", "@", "$", "*", "^", "%", "=", "`"),
    listOf("<", ">", "(", ")", "{", "}", "[", "]"),
    (1..8).map { "F$it" },
    listOf("F9", "F10", "F11", "F12", "^_", "^W", "^R", "^XX"),
    listOf("^C", "^L", "^S", "^Z", "^X", "^G", "^N", "^P")
)
private val moreKeys = listOf(
    listOf("Ctrl", "Alt", "Shift", "Esc", "←", "↑", "↓", "→"),
    listOf("1", "2", "3", "4", "5", "6", "7", "8"),
    listOf("9", "0", "#", "_", "&", "+", "'", "\""),
    listOf(",", ".", "Space", "Backspace", "Enter", "Shift+Tab")
) + TerminalKeys.controlLetters.map { it.label }.chunked(8)

@Composable internal fun TerminalKeyboard(
    theme: TerminalPalette, expanded: Boolean, enabled: Boolean, pressed: Set<String>,
    modifier: Modifier, key: (String) -> Unit, toggle: () -> Unit, snippets: () -> Unit,
    history: () -> Unit, themes: () -> Unit, paste: () -> Unit, tools: () -> Unit, read: () -> Unit
) {
    var more by remember(expanded) { mutableStateOf(false) }
    val surface = Color(theme.surface)
    val color = Color(theme.accent)
    val ink = lerp(Color(theme.muted), if (theme.isLight) Color.Black else Color.White, .32f)
    val cap = lerp(surface, if (theme.isLight) Color.Black else Color.White, .055f)
    val shape = RoundedCornerShape(8.dp)

    @Composable fun KeyCap(label: String, mod: Modifier, compact: Boolean) {
        val active = label in pressed
        val title = when (label) {
            "Enter" -> "↵"
            "Backspace" -> "⌫"
            "Space" -> "␣"
            "Shift+Tab" -> if (compact) "shift+tab" else "⇤"
            else -> if (label.startsWith("^") || label.first() == 'F') label else label.lowercase()
        }
        val textColor = when {
            !enabled -> ink.copy(alpha = .4f)
            active -> Color(theme.background)
            compact -> color
            else -> ink
        }
        Box(mod.clip(shape).background(if (active) color else if (compact) Color.Transparent else cap)
            .semantics { selected = active }
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label) { key(label) },
            contentAlignment = Alignment.Center) {
            Text(title, color = textColor, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = when {
                    title in listOf("←", "→", "↑", "↓", "↵", "⌫") -> 21.sp
                    compact -> 14.sp
                    title.length > 3 -> 11.sp
                    else -> 14.sp
                }, maxLines = 1, softWrap = false)
        }
    }
    @Composable fun SnippetsButton() {
        val label = tr(R.string.snippets)
        IconButton(onClick = snippets, modifier = Modifier.size(44.dp).semantics { contentDescription = label }) {
            Text("{}", fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 17.sp,
                fontWeight = FontWeight.Bold, color = if (expanded) ink else color)
        }
    }
    @Composable fun Tool(icon: ImageVector, label: Int, active: Boolean = false, action: () -> Unit) {
        IconButton(onClick = action, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
            .background(if (active) color.copy(alpha = .19f) else Color.Transparent)) {
            Icon(icon, tr(label), tint = if (!expanded || active) color else ink, modifier = Modifier.size(21.dp))
        }
    }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(surface)) {
        if (!expanded) {
            Row(Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 4.dp).horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically) {
                Tool(Icons.Outlined.GridView, R.string.extra_keyboard, action = toggle)
                Tool(Icons.Outlined.MenuBook, R.string.read_mode, action = read)
                Tool(Icons.Outlined.MoreHoriz, R.string.menu, action = tools)
                SnippetsButton()
                Tool(Icons.Outlined.ContentPaste, R.string.paste, action = paste)
                shortcuts.forEach { KeyCap(it, Modifier.height(42.dp).widthIn(min = 42.dp).padding(horizontal = 4.dp), true) }
                Tool(Icons.Outlined.Palette, R.string.terminal_theme, action = themes)
                Tool(Icons.Outlined.History, R.string.recent, action = history)
            }
        } else {
            Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (if (more) moreKeys else mainKeys).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEachIndexed { index, label ->
                            if (index == 4) Spacer(Modifier.width(2.dp))
                            KeyCap(label, Modifier.weight(1f).height(36.dp), false)
                        }
                    }
                }
            }
            HorizontalDivider(color = ink.copy(alpha = .1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Tool(if (more) Icons.Outlined.GridView else Icons.Outlined.Functions, R.string.more_keys, true) { more = !more }
                SnippetsButton()
                Tool(Icons.Outlined.History, R.string.recent, action = history)
                Tool(Icons.Outlined.Palette, R.string.terminal_theme, action = themes)
                Tool(Icons.Outlined.MoreHoriz, R.string.menu, action = tools)
                Tool(Icons.Outlined.KeyboardHide, R.string.close, action = toggle)
            }
        }
    }
}
