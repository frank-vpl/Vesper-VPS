package io.vesper.vps.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.vesper.vps.R
import io.vesper.vps.domain.TerminalPalette

/** Keeps the actions inside the terminal, leaving the IME and the drag handles alone. */
@Composable internal fun SelectionActions(
    position: SelectionPosition, theme: TerminalPalette, copy: () -> Unit,
    paste: (() -> Unit)?, selectAll: () -> Unit, close: () -> Unit
) {
    if (position.dragging) return
    val fg = if (theme.isLight) Color(0xff14182a) else Color(0xfff3f5ff)
    val bg = lerp(Color(theme.surface), fg, if (theme.isLight) .04f else .10f)
    val density = LocalDensity.current
    Ltr {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val center = with(density) { position.center.toDp() }
            val top = with(density) { position.top.toDp() }
            val bottom = with(density) { position.bottom.toDp() }
            val h = 46.dp
            val w = minOf(maxWidth, if (paste != null) 294.dp else 228.dp)
            val x = (center - w / 2).coerceIn(0.dp, maxWidth - w)
            val y = when {
                top >= h + 8.dp -> top - h - 8.dp
                bottom + h + 25.dp <= maxHeight -> bottom + 25.dp
                else -> (maxHeight - h) / 2
            }.coerceIn(0.dp, (maxHeight - h).coerceAtLeast(0.dp))
            Surface(Modifier.offset { IntOffset(x.roundToPx(), y.roundToPx()) }.width(w).height(h),
                color = bg, shape = RoundedCornerShape(13.dp), shadowElevation = 7.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        @Composable fun Choice(label: Int, action: () -> Unit) {
                            TextButton(action, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                Text(tr(label), fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                                    maxLines = 1, color = fg)
                            }
                        }
                        Choice(R.string.copy, copy)
                        if (paste != null) Choice(R.string.paste, paste)
                        Choice(R.string.select_all, selectAll)
                    }
                    IconButton(onClick = close, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Close, tr(R.string.close), tint = fg, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

@Composable internal fun ReadingTools(
    theme: TerminalPalette, edit: () -> Unit, search: () -> Unit, selectAll: () -> Unit,
    top: () -> Unit, bottom: () -> Unit
) {
    val accent = Color(theme.accent)
    Row(Modifier.fillMaxWidth().background(Color(theme.surface), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
        .padding(horizontal = 8.dp).height(50.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(onClick = edit, shape = RoundedCornerShape(13.dp), color = accent.copy(alpha = .14f),
            modifier = Modifier.weight(1f, fill = false)) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.MenuBook, tr(R.string.edit_mode), tint = accent, modifier = Modifier.size(18.dp))
                Text(tr(R.string.read_mode), color = accent, fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.weight(.1f))
        IconButton(onClick = search) { Icon(Icons.Outlined.Search, tr(R.string.find_output), tint = accent) }
        IconButton(onClick = selectAll) { Icon(Icons.Outlined.SelectAll, tr(R.string.select_all), tint = accent) }
        IconButton(onClick = top) { Icon(Icons.Outlined.VerticalAlignTop, tr(R.string.scroll_top), tint = accent) }
        IconButton(onClick = bottom) { Icon(Icons.Outlined.VerticalAlignBottom, tr(R.string.follow), tint = accent) }
    }
}
