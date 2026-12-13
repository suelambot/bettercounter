package org.kde.bettercounter.persistence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterRepetitionsTest {
    private fun counter(count: Int, goal: Int = 5, repetitions: Int? = 12) = CounterSummary(
        name = "Example",
        interval = Interval.DAY,
        goal = goal,
        color = CounterColor(0),
        lastIntervalCount = count,
        totalCount = count,
        leastRecent = null,
        mostRecent = null,
        repetitions = repetitions,
    )

    @Test
    fun progressAndCheckmarksFollowTheCumulativeCount() {
        data class Example(val count: Int, val cycle: String, val repeats: String, val cycleDone: Boolean, val done: Boolean)
        val cases = listOf(
            Example(0, "0/5", "0/12", false, false),
            Example(1, "1/5", "0/12", false, false),
            Example(4, "4/5", "0/12", false, false),
            Example(5, "0/5", "1/12", true, false),
            Example(6, "1/5", "1/12", false, false),
            Example(10, "0/5", "2/12", true, false),
            Example(59, "4/5", "11/12", false, false),
            Example(60, "0/5", "12/12", true, true),
            Example(61, "1/5", "12/12", false, true),
            Example(65, "0/5", "13/12", true, true),
        )
        for (case in cases) {
            val summary = counter(case.count)
            val progress = requireNotNull(summary.repetitionProgress)
            assertEquals(case.toString(), case.cycle, progress.cycleText)
            assertEquals(case.toString(), case.repeats, progress.repetitionsText)
            assertEquals(case.toString(), case.cycleDone, progress.cycleComplete)
            assertEquals(case.toString(), case.done, progress.repetitionsComplete)
            assertEquals(case.count, summary.lastIntervalCount)
        }
    }

    @Test
    fun decrementAndUndoRecomputeBothCheckmarks() {
        val progress = listOf(60, 59, 60).map { requireNotNull(counter(it).repetitionProgress) }
        assertEquals(listOf(0, 4, 0), progress.map { it.cycleProgress })
        assertEquals(listOf(12, 11, 12), progress.map { it.completedRepetitions })
        assertEquals(listOf(true, false, true), progress.map { it.cycleComplete })
        assertEquals(listOf(true, false, true), progress.map { it.repetitionsComplete })
    }

    @Test
    fun changingConfigurationDoesNotChangeTheCount() {
        val summary = counter(13)
        summary.goal = 3
        summary.repetitions = 4
        val changed = requireNotNull(summary.repetitionProgress)
        assertEquals("1/3", changed.cycleText)
        assertEquals("4/4", changed.repetitionsText)
        summary.repetitions = null
        assertNull(summary.repetitionProgress)
        assertEquals("13/3", summary.getFormattedCount())
        assertTrue(summary.isGoalMet())
        summary.goal = 0
        assertEquals("13", summary.getFormattedCount())
        assertFalse(summary.isGoalMet())
        assertEquals(13, summary.lastIntervalCount)
        assertEquals(13, summary.totalCount)
    }

    @Test
    fun missingOrNonPositiveSettingsDisableRepetitions() {
        for (goal in listOf(0, -1)) assertNull(counter(7, goal).repetitionProgress)
        for (times in listOf(null, 0, -1)) {
            val summary = counter(7, repetitions = times)
            assertNull(summary.repetitionProgress)
            assertEquals("7/5", summary.getFormattedCount())
            assertTrue(summary.isGoalMet())
        }
    }

    @Test
    fun cyclesUseTheSelectedIntervalAndLeaveTheLifetimeTotalAlone() {
        val summary = CounterSummary("A", Interval.DAY, 5, CounterColor(0), 6, 65, null, null, 12)
        val progress = requireNotNull(summary.repetitionProgress)
        assertEquals("1/5", progress.cycleText)
        assertEquals("1/12", progress.repetitionsText)
        assertEquals(65, summary.totalCount)
    }

    @Test
    fun totalTargetDoesNotOverflow() {
        val progress = requireNotNull(counter(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE).repetitionProgress)
        assertEquals(4_611_686_014_132_420_609L, progress.totalTarget)
        assertTrue(progress.cycleComplete)
        assertFalse(progress.repetitionsComplete)
    }

    @Test
    fun aSingleIncrementCanCompleteBothGoals() {
        val progress = requireNotNull(counter(1, 1, 1).repetitionProgress)
        assertTrue(progress.cycleComplete)
        assertTrue(progress.repetitionsComplete)
    }
}
