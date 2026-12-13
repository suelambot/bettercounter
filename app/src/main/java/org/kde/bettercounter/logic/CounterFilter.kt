package org.kde.bettercounter.logic

import java.util.regex.PatternSyntaxException

internal class CounterFilter {
    sealed interface Update {
        object Changed : Update
        object Unchanged : Update
        object Invalid : Update
    }

    private var query = ""
    private var regex: Regex? = null

    val isEmpty: Boolean get() = query.isEmpty()
    val isBlank: Boolean get() = query.isBlank()

    fun update(query: String, regexEnabled: Boolean = false): Update {
        val useRegex = regexEnabled && query.isNotBlank()
        if (query == this.query && useRegex == (regex != null)) return Update.Unchanged

        // Commit the new filter only after compilation succeeds.
        val pattern = try {
            if (useRegex) Regex(query) else null
        } catch (_: PatternSyntaxException) {
            return Update.Invalid
        }
        this.query = query
        regex = pattern
        return Update.Changed
    }

    fun filter(counters: List<String>): MutableList<String> {
        if (query.isBlank()) return counters.toMutableList()
        regex?.let { return counters.filterTo(mutableListOf(), it::containsMatchIn) }

        val lowerCaseQuery = query.trim().lowercase()
        return counters.filterTo(mutableListOf()) { it.lowercase().contains(lowerCaseQuery) }
    }
}
