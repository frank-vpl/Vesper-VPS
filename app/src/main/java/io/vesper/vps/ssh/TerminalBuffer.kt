package io.vesper.vps.ssh

/**
 * Bounded, plain-text VT-style viewport. Handles common cursor/erase sequences
 * and split escape chunks, but intentionally is not a full xterm emulator.
 */
class TerminalBuffer(private val maxLines: Int = 1500, private val columns: Int = 512) {
    private val lines = mutableListOf(StringBuilder())
    private var row = 0
    private var col = 0
    private var state = 0 // 0=text, 1=ESC, 2=CSI, 3=OSC, 4=OSC ESC
    private val sequence = StringBuilder()

    @Synchronized fun append(text: String) {
        for (c in text) when (state) {
            1 -> when (c) {
                '[' -> { sequence.clear(); state = 2 }
                ']' -> state = 3
                else -> state = 0
            }
            2 -> if (c in '@'..'~') {
                control(c, sequence.toString()); state = 0
            } else if (sequence.length < 80) sequence.append(c) else state = 0
            3 -> when (c) { '\u0007' -> state = 0; '\u001b' -> state = 4 }
            4 -> state = if (c == '\\') 0 else 3
            else -> when (c) {
                '\u001b' -> state = 1
                '\r' -> col = 0
                '\n' -> { row++; col = 0; ensureRow() }
                '\b' -> col = (col - 1).coerceAtLeast(0)
                '\t' -> { val n = 8 - col % 8; repeat(n) { write(' ') } }
                else -> if (c >= ' ' && c != '\u007f') write(c)
            }
        }
    }

    private fun ensureRow() {
        row = row.coerceIn(0, maxLines)
        while (lines.size <= row) lines.add(StringBuilder())
        if (lines.size > maxLines) {
            val excess = lines.size - maxLines
            lines.subList(0, excess).clear()
            row -= excess
        }
    }

    private fun write(c: Char) {
        if (col >= columns) { row++; col = 0; ensureRow() }
        val line = lines[row]
        while (line.length < col) line.append(' ')
        if (line.length == col) line.append(c) else line.setCharAt(col, c)
        col++
    }

    private fun control(final: Char, raw: String) {
        if (raw.startsWith("?") || raw.startsWith(">")) return
        val args = raw.split(';').map { it.toIntOrNull()?.coerceIn(0, maxLines) ?: 0 }
        val n = args.firstOrNull() ?: 0
        val count = n.coerceAtLeast(1)
        when (final) {
            'A' -> row = (row - count).coerceAtLeast(0)
            'B' -> { row = (row + count).coerceAtMost(maxLines); ensureRow() }
            'C' -> col = (col + count).coerceAtMost(columns - 1)
            'D' -> col = (col - count).coerceAtLeast(0)
            'G' -> col = (count - 1).coerceIn(0, columns - 1)
            'H', 'f' -> {
                row = (count - 1).coerceAtMost(maxLines - 1)
                col = ((args.getOrNull(1) ?: 1).coerceAtLeast(1) - 1).coerceAtMost(columns - 1)
                ensureRow()
            }
            'J' -> if (n == 2 || n == 3) clear() else if (n == 0) {
                val line = lines[row]
                if (line.length > col) line.delete(col, line.length)
                if (row + 1 < lines.size) lines.subList(row + 1, lines.size).clear()
            }
            'K' -> when (n) {
                2 -> lines[row].clear()
                1 -> for (i in 0..minOf(col, lines[row].lastIndex)) lines[row].setCharAt(i, ' ')
                else -> if (lines[row].length > col) lines[row].delete(col, lines[row].length)
            }
        }
    }

    @Synchronized fun snapshot(): String = lines.joinToString("\n").takeLast(120_000)
    @Synchronized fun clear() { lines.clear(); lines.add(StringBuilder()); row = 0; col = 0 }
}
