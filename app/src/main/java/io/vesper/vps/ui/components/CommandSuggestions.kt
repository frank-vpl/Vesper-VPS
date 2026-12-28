package io.vesper.vps.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.vesper.vps.domain.TerminalPalette
import io.vesper.vps.ssh.CommandHistory

internal data class Matches(val prompt: CommandHistory.Prompt, val commands: List<String>)

/** A non-focusable overlay in terminal coordinates. The IME remains attached to the shell. */
@Composable internal fun CommandSuggestions(
    matches: Matches, view: TerminalSurface, theme: TerminalPalette, choose: (String) -> Unit
) {
    val prompt = matches.prompt
    val accent = Color(theme.accent)
    val fg = if (theme.isLight) Color(0xff182336) else Color(0xfff0f3ff)
    val bg = lerp(Color(theme.surface), fg, if (theme.isLight) .045f else .14f)
    val lineHeight = 40.dp
    Ltr {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val top = with(density) { view.cursorTop(prompt.y).toDp() }
            val bottom = with(density) { view.cursorTop(prompt.y + 1).toDp() }
            val above = top - 5.dp
            val below = maxHeight - bottom - 5.dp
            val rows = (maxOf(above, below) / lineHeight).toInt().coerceIn(0, matches.commands.size)
            if (rows == 0) return@BoxWithConstraints
            val height = lineHeight * rows
            val width = minOf(maxWidth, (matches.commands.maxOf { it.length } * 8 + 30).coerceIn(132, 282).dp)
            val left = with(density) { view.cursorLeft(prompt.x).toDp() } - 18.dp
            val x = left.coerceIn(0.dp, maxWidth - width)
            val y = if (above >= height) above - height else bottom + 5.dp
            Surface(Modifier.offset { IntOffset(x.roundToPx(), y.roundToPx()) }.width(width),
                color = bg, shape = RoundedCornerShape(12.dp), shadowElevation = 5.dp) {
                Column {
                    matches.commands.take(rows).forEachIndexed { index, command ->
                        Box(Modifier.fillMaxWidth().height(lineHeight).clickable { choose(command) }) {
                            if (index > 0) HorizontalDivider(color = fg.copy(alpha = .10f))
                            Text(buildAnnotatedString {
                                withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) { append(prompt.prefix) }
                                append(command.substring(prompt.prefix.length))
                            }, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterStart).padding(horizontal = 12.dp),
                                color = fg, fontFamily = FontFamily.Monospace, fontSize = 13.sp,
                                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
