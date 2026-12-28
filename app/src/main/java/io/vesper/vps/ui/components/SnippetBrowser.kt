package io.vesper.vps.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.vesper.vps.R
import io.vesper.vps.domain.Snippet
import io.vesper.vps.domain.TerminalPalette

@Composable internal fun SnippetBrowser(
    snippets: List<Snippet>, modifier: Modifier, theme: TerminalPalette? = null,
    onPick: (Snippet) -> Unit, onEdit: (Snippet) -> Unit, onDelete: (Snippet) -> Unit,
    onRun: ((Snippet) -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    val term = query.trim()
    val visible = remember(snippets, term) {
        if (term.isEmpty()) snippets else snippets.filter {
            it.name.contains(term, ignoreCase = true) || it.command.contains(term, ignoreCase = true)
        }
    }
    val colors = MaterialTheme.colorScheme
    val accent = if (theme == null) colors.primary else Color(theme.accent)
    val fg = if (theme == null) colors.onSurface else if (theme.isLight) Color(0xff162039) else Color(0xffedf1ff)
    val bg = if (theme == null) colors.surfaceContainer else Color(theme.surface)
    val muted = lerp(bg, fg, .70f)
    val tile = lerp(bg, fg, .065f)
    val focus = LocalFocusManager.current
    val list = rememberLazyListState()
    LaunchedEffect(term) { list.scrollToItem(0) }
    Column(modifier.background(bg).padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(14.dp))
                .background(tile).padding(start = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Search, null, tint = muted, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(value = query, onValueChange = { query = it }, singleLine = true,
                    modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = fg),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                    decorationBox = { field ->
                        Box {
                            if (query.isEmpty()) Text(tr(R.string.search_snippets), color = muted,
                                style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            field()
                        }
                    })
                if (query.isNotEmpty()) IconButton({ query = "" }, Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Close, tr(R.string.clear), tint = muted, modifier = Modifier.size(18.dp))
                }
            }
            IconButton({ focus.clearFocus(); onEdit(Snippet()) },
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = .14f))) {
                Icon(Icons.Outlined.Add, tr(R.string.new_snippet), tint = accent)
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = list, contentPadding = PaddingValues(vertical = 6.dp)) {
            if (visible.isEmpty()) item {
                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(tr(if (term.isEmpty()) R.string.no_items else R.string.no_results), color = muted)
                }
            }
            items(visible, key = { it.id }) { snippet ->
                var menu by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth().clickable(onClickLabel = tr(if (onRun == null) R.string.edit else R.string.insert)) {
                    focus.clearFocus()
                    onPick(snippet)
                }.padding(start = 16.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(tile),
                        contentAlignment = Alignment.Center) {
                        Text("{}", fontFamily = FontFamily.Monospace, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = muted)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(snippet.name, style = MaterialTheme.typography.titleSmall, color = fg,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Ltr {
                            Text(remember(snippet.command) { snippet.command.lineSequence().first().take(250) },
                                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                                color = muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                    Box {
                        IconButton({ menu = true }, Modifier.size(40.dp)) {
                            Icon(Icons.Outlined.MoreHoriz, tr(R.string.more), tint = muted)
                        }
                        DropdownMenu(menu, { menu = false }) {
                            if (onRun != null) DropdownMenuItem(text = { Text(tr(R.string.run_snippet)) },
                                leadingIcon = { Icon(Icons.Outlined.PlayArrow, null) },
                                onClick = { menu = false; focus.clearFocus(); onRun(snippet) })
                            DropdownMenuItem(text = { Text(tr(R.string.edit)) }, leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                onClick = { menu = false; focus.clearFocus(); onEdit(snippet) })
                            DropdownMenuItem(text = { Text(tr(R.string.delete), color = colors.error) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = colors.error) },
                                onClick = { menu = false; focus.clearFocus(); onDelete(snippet) })
                        }
                    }
                }
            }
        }
    }
}

@Composable internal fun SnippetDeck(
    snippets: List<Snippet>, theme: TerminalPalette, modifier: Modifier,
    pick: (Snippet) -> Unit, edit: (Snippet) -> Unit, delete: (Snippet) -> Unit, run: (Snippet) -> Unit,
    keys: () -> Unit, history: () -> Unit, colors: () -> Unit, close: () -> Unit
) {
    val accent = Color(theme.accent)
    val muted = lerp(Color(theme.muted), if (theme.isLight) Color.Black else Color.White, .33f)
    BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
        .background(Color(theme.surface))) {
        val short = maxHeight < 170.dp
        Column(Modifier.fillMaxSize()) {
            SnippetBrowser(snippets, Modifier.weight(1f).fillMaxWidth(), theme, pick, edit, delete, run)
            if (!short) {
                HorizontalDivider(color = muted.copy(alpha = .12f))
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(keys) { Icon(Icons.Outlined.GridView, tr(R.string.extra_keyboard), tint = muted) }
                    IconButton(close, Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(accent.copy(alpha = .18f))) {
                        Text("{}", fontFamily = FontFamily.Monospace, fontSize = 17.sp, color = accent, fontWeight = FontWeight.Bold)
                    }
                    IconButton(history) { Icon(Icons.Outlined.History, tr(R.string.recent), tint = muted) }
                    IconButton(colors) { Icon(Icons.Outlined.Palette, tr(R.string.terminal_theme), tint = muted) }
                    VerticalDivider(Modifier.height(18.dp), color = muted.copy(alpha = .2f))
                    IconButton(close) { Icon(Icons.Outlined.KeyboardHide, tr(R.string.close), tint = muted) }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 300)
@Composable private fun SnippetDeckPreview() {
    VesperTheme(io.vesper.vps.domain.Appearance.DARK) {
        SnippetDeck(listOf(Snippet(name = "Disk usage", command = "df -h"),
            Snippet(name = "Listening ports", command = "ss -lnt"),
            Snippet(name = "System uptime", command = "uptime -p")),
            TerminalPalette.VESPER_DARK, Modifier.fillMaxSize(), {}, {}, {}, {}, {}, {}, {}, {})
    }
}
