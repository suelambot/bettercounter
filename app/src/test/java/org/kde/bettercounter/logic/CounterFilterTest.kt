package org.kde.bettercounter.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterFilterTest {
    private val counters = listOf("Coffee morning", "Iced coffee", "Tea", ".*")
    private val filter = CounterFilter()

    @Test
    fun defaultSearchIgnoresCaseAndMatchesSubstrings() {
        filter.update("oFF")
        assertEquals(listOf("Coffee morning", "Iced coffee"), filter.filter(counters))
    }

    @Test
    fun defaultSearchTreatsRegexCharactersLiterally() {
        filter.update(".*")
        assertEquals(listOf(".*"), filter.filter(counters))
    }

    @Test
    fun defaultSearchTrimsWhitespace() {
        filter.update("  tea  ")
        assertEquals(listOf("Tea"), filter.filter(counters))
    }

    @Test
    fun regexRespectsStartAnchor() {
        filter.update("(?i)^coffee", regexEnabled = true)
        assertEquals(listOf("Coffee morning"), filter.filter(counters))
    }

    @Test
    fun regexMatchesAlternativesWithinNames() {
        filter.update("Coffee|Tea", regexEnabled = true)
        assertEquals(listOf("Coffee morning", "Tea"), filter.filter(counters))
    }

    @Test
    fun regexIsCaseSensitiveUnlessOverridden() {
        filter.update("coffee", regexEnabled = true)
        assertEquals(listOf("Iced coffee"), filter.filter(counters))
        filter.update("(?i)coffee", regexEnabled = true)
        assertEquals(listOf("Coffee morning", "Iced coffee"), filter.filter(counters))
    }

    @Test
    fun invalidRegexKeepsLastValidFilterUntilCorrected() {
        filter.update("Tea", regexEnabled = true)
        val result = filter.update("Coffee(", regexEnabled = true)
        assertTrue(result is CounterFilter.Update.Invalid && result.description.isNotBlank())
        assertEquals(listOf("Tea"), filter.filter(counters))
        filter.update("Coffee( morning)", regexEnabled = true)
        assertEquals(listOf("Coffee morning"), filter.filter(counters))
    }

    @Test
    fun emptyAndBlankQueriesRestoreAllCountersInBothModes() {
        for (regexEnabled in listOf(false, true)) {
            for (query in listOf("", "   ")) {
                filter.update("Tea", regexEnabled)
                filter.update(query, regexEnabled)
                assertEquals(counters, filter.filter(counters))
            }
        }
    }

    @Test
    fun changingModeReevaluatesTheSameQuery() {
        filter.update(".*")
        assertEquals(CounterFilter.Update.Changed, filter.update(".*", regexEnabled = true))
        assertEquals(counters, filter.filter(counters))
        assertEquals(CounterFilter.Update.Changed, filter.update(".*", regexEnabled = false))
        assertEquals(listOf(".*"), filter.filter(counters))
    }
}
