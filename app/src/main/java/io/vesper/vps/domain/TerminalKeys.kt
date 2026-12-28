package io.vesper.vps.domain

/** Pure terminal key sequences, kept separate from Compose so every key can be unit-tested. */
object TerminalKeys {
    data class Key(val label: String, val value: String = label)

    val functionKeys: List<Key> = (1..12).map { Key("F$it") }
    val controlLetters: List<Key> = ('A'..'Z').map { Key("^$it", it.toString()) }
    val symbols: List<Key> = listOf("|", "\\", "/", "?", "-", "_", ":", ";", "!", "@", "#", "$", "%", "^", "&", "*",
        "(", ")", "[", "]", "{", "}", "<", ">", "=", "+", "~", "`", "'", "\"", ",", ".").map { Key(it) }

    fun sequence(label: String, ctrl: Boolean = false, alt: Boolean = false, shift: Boolean = false, application: Boolean = false): String {
        val modifier = 1 + (if (shift) 1 else 0) + (if (alt) 2 else 0) + (if (ctrl) 4 else 0)
        fun csi(final: String) = if (modifier == 1) "\u001b[$final" else "\u001b[1;$modifier$final"
        fun cursor(final: String) = if (application && modifier == 1) "\u001bO$final" else csi(final)
        fun tilde(code: Int) = if (modifier == 1) "\u001b[$code~" else "\u001b[$code;$modifier~"
        return when (label) {
            "Shift+Tab" -> "\u001b[Z"
            "^XX" -> "\u0018\u0018"
            "Esc" -> "\u001b"
            "Tab" -> if (shift) "\u001b[Z" else "\t"
            "Enter" -> "\r"
            "Backspace" -> "\u007f"
            "Space" -> (if (alt) "\u001b" else "") + (if (ctrl) "\u0000" else " ")
            "↑" -> cursor("A"); "↓" -> cursor("B"); "→" -> cursor("C"); "←" -> cursor("D")
            "Home" -> cursor("H"); "End" -> cursor("F")
            "Ins" -> tilde(2); "Del" -> tilde(3); "PgUp" -> tilde(5); "PgDn" -> tilde(6)
            "F1" -> if (modifier == 1) "\u001bOP" else csi("P")
            "F2" -> if (modifier == 1) "\u001bOQ" else csi("Q")
            "F3" -> if (modifier == 1) "\u001bOR" else csi("R")
            "F4" -> if (modifier == 1) "\u001bOS" else csi("S")
            "F5" -> tilde(15); "F6" -> tilde(17); "F7" -> tilde(18); "F8" -> tilde(19)
            "F9" -> tilde(20); "F10" -> tilde(21); "F11" -> tilde(23); "F12" -> tilde(24)
            else -> {
                val raw = if (label.length == 2 && label[0] == '^') label[1].toString() else label
                val shifted = if (shift) shifted(raw) else raw
                val body = if ((ctrl || (label.length == 2 && label[0] == '^')) && shifted.length == 1) control(shifted[0]) else shifted
                if (alt) "\u001b$body" else body
            }
        }
    }

    fun control(letter: Char): String = when (val c = letter.uppercaseChar()) {
        in 'A'..'Z' -> (c.code - 'A'.code + 1).toChar().toString()
        ' ', '@' -> "\u0000"
        '[' -> "\u001b"; '\\' -> "\u001c"; ']' -> "\u001d"; '^' -> "\u001e"; '_' -> "\u001f"; '?' -> "\u007f"
        else -> letter.toString()
    }

    private fun shifted(value: String): String {
        if (value.length != 1) return value
        val map = mapOf('1' to '!', '2' to '@', '3' to '#', '4' to '$', '5' to '%', '6' to '^', '7' to '&',
            '8' to '*', '9' to '(', '0' to ')', '-' to '_', '=' to '+', '[' to '{', ']' to '}', '\\' to '|',
            ';' to ':', '\'' to '"', ',' to '<', '.' to '>', '/' to '?', '`' to '~')
        return (map[value[0]] ?: value[0].uppercaseChar()).toString()
    }
}
