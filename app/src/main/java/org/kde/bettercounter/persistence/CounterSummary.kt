package org.kde.bettercounter.persistence

import java.util.Calendar
import java.util.Date

class CounterSummary(
    var name: String,
    var interval: Interval,
    var goal: Int,
    var color: CounterColor,
    val lastIntervalCount: Int,
    val totalCount: Int,
    val leastRecent: Date?,
    val mostRecent: Date?,
    var repetitions: Int? = null,
) {
    val repetitionProgress: RepetitionProgress?
        get() {
            val cycles = repetitions?.takeIf { it > 0 && goal > 0 } ?: return null
            return RepetitionProgress(lastIntervalCount, goal, cycles)
        }

    fun latestBetweenNowAndMostRecentEntry(now: Date = Calendar.getInstance().time): Date {
        val lastEntry = mostRecent
        return if (lastEntry != null && lastEntry > now) lastEntry else now
    }

    fun hasGoal(): Boolean {
        return goal > 0
    }

    fun isGoalMet(): Boolean {
        return goal in 1..lastIntervalCount
    }

    fun getFormattedCount(): CharSequence = buildString {
        append(lastIntervalCount)
        if (hasGoal()) {
            append('/')
            append(goal)
        }
    }
}

class RepetitionProgress internal constructor(count: Int, goal: Int, val repetitions: Int) {
    val cycleProgress = count % goal
    val completedRepetitions = count / goal
    val totalTarget = goal.toLong() * repetitions
    val cycleComplete = count > 0 && cycleProgress == 0
    val repetitionsComplete = count >= totalTarget
    val cycleText = "$cycleProgress/$goal"
    val repetitionsText = "$completedRepetitions/$repetitions"
}
