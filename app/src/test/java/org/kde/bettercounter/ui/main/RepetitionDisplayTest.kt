package org.kde.bettercounter.ui.main

import org.junit.Assert.assertEquals
import org.junit.Test
import org.kde.bettercounter.R
import org.kde.bettercounter.persistence.RepetitionProgress

class RepetitionDisplayTest {
    @Test
    fun completingOneCycleKeepsTheRepeatIconUntilTheOverallGoal() {
        for (count in listOf(0, 5, 59)) {
            val progress = RepetitionProgress(count, goal = 5, repetitions = 12)
            assertEquals(R.drawable.ic_repeat, progress.iconRes)
            assertEquals(R.string.repetitions_progress, progress.descriptionRes)
        }
    }

    @Test
    fun smallCheckAndCompletionAnnouncementPersistBeyondTheGoal() {
        for (count in listOf(60, 61, 65)) {
            val progress = RepetitionProgress(count, goal = 5, repetitions = 12)
            assertEquals(R.drawable.ic_check_repetitions, progress.iconRes)
            assertEquals(R.string.repetitions_complete, progress.descriptionRes)
        }
    }
}
