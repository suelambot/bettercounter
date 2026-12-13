package org.kde.bettercounter.logic

internal class VirtualFolders(val separator: String, initialPath: List<String> = emptyList()) {
    var path = initialPath
        private set

    val counterPrefix get() = if (path.isEmpty()) "" else title + separator
    val title get() = if (path.isEmpty()) "/" else path.joinToString(separator)

    data class Listing(val folders: List<String>, val counters: MutableList<String>)

    // Keep names with empty components accessible as literal root counters.
    private fun parts(name: String): List<String> =
        name.split(separator).takeUnless { it.any(String::isBlank) } ?: listOf(name)

    fun open(folder: String) {
        path = path + folder
    }

    fun up() {
        path = path.dropLast(1)
    }

    fun showCounter(name: String) {
        path = parts(name).dropLast(1)
    }

    fun list(names: List<String>): Listing {
        val entries = names.map { it to parts(it) }
        // Removing the last counter in a folder can also remove its ancestors.
        var depth = 0
        for ((_, components) in entries) {
            var common = 0
            while (common < path.size && common < components.lastIndex && components[common] == path[common]) {
                common++
            }
            depth = maxOf(depth, common)
            if (depth == path.size) break
        }
        path = path.take(depth)
        val folders = linkedSetOf<String>()
        val counters = mutableListOf<String>()
        for ((name, components) in entries) {
            if (components.size <= depth || components.take(depth) != path) continue
            if (components.lastIndex == depth) counters.add(name)
            else folders.add(components[depth])
        }
        return Listing(folders.toList(), counters)
    }

    fun displayName(name: String): String = if (path.isEmpty()) name else parts(name).last()
}

internal fun CounterFilter.activeFolder(folders: VirtualFolders?): VirtualFolders? =
    folders.takeIf { isBlank }

internal fun isCounterNameMissing(name: String, folderPrefix: String): Boolean =
    name.isBlank() || name.trim() == folderPrefix.trim()

internal fun reorderVisibleCounters(all: List<String>, ordered: List<String>): MutableList<String> {
    val visible = ordered.toSet()
    val reordered = ordered.iterator()
    return all.mapTo(mutableListOf()) { if (it in visible) reordered.next() else it }
}
