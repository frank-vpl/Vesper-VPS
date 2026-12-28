package io.vesper.vps.domain

/** Pure group-picker rules shared by the host editor and its unit tests. */
object GroupPicker {
    fun available(stored: List<String>, assigned: List<String>, current: String): List<String> =
        (stored + assigned + current).map(String::trim).filter(String::isNotBlank)
            .distinctBy { it.lowercase() }.sortedWith(String.CASE_INSENSITIVE_ORDER)

    fun matching(groups: List<String>, query: String): List<String> {
        val needle = query.trim()
        return if (needle.isEmpty()) groups else groups.filter { it.contains(needle, true) }
    }

    fun canCreate(groups: List<String>, query: String): Boolean {
        val name = query.trim()
        return name.isNotEmpty() && groups.none { it.equals(name, true) }
    }
}
