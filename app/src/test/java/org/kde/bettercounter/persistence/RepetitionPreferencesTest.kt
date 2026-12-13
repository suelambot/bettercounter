package org.kde.bettercounter.persistence

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.lang.reflect.Proxy

class RepetitionPreferencesTest {
    // Exercise the same integer preferences as the repository without an Android runtime.
    private val values = mutableMapOf<String, Int>()
    private val prefs = Proxy.newProxyInstance(
        javaClass.classLoader,
        arrayOf(SharedPreferences::class.java, SharedPreferences.Editor::class.java)
    ) { proxy, method, args ->
        val arguments = requireNotNull(args)
        val key = arguments[0] as String
        when (method.name) {
            "getInt" -> values[key] ?: arguments[1]
            "putInt" -> {
                values[key] = arguments[1] as Int
                proxy
            }
            "remove" -> {
                values.remove(key)
                proxy
            }
            else -> error("Unexpected preference operation: ${method.name}")
        }
    } as SharedPreferences
    private val editor = prefs as SharedPreferences.Editor
    private val counter = CounterMetadata("Example", Interval.DEFAULT, 5, CounterColor(0))

    @Test
    fun existingCountersAndImportsStartDisabled() {
        assertNull(counter.repetitions)
        assertNull(prefs.getRepetitions(counter.name, counter.goal))
        editor.putRepetitions(counter)
        assertEquals(emptyMap<String, Int>(), values)
    }

    @Test
    fun roundTripIsScopedToCounterAndOverwritesPreviousValue() {
        editor.putRepetitions(counter.copy(repetitions = 12))
        assertEquals(12, prefs.getRepetitions(counter.name, 5))
        assertNull(prefs.getRepetitions("Other", 5))
        editor.putRepetitions(counter.copy(repetitions = 3))
        assertEquals(3, prefs.getRepetitions(counter.name, 5))
    }

    @Test
    fun removingGoalOrDisablingRepetitionsClearsSavedValue() {
        for (updated in listOf(counter, counter.copy(goal = 0, repetitions = 12), counter.copy(repetitions = -1))) {
            editor.putRepetitions(counter.copy(repetitions = 12))
            editor.putRepetitions(updated)
            assertNull(prefs.getRepetitions(counter.name, 5))
        }
    }

    @Test
    fun invalidSavedSettingsAreIgnored() {
        values["repetitions.Example"] = -1
        assertNull(prefs.getRepetitions(counter.name, 5))
        values["repetitions.Example"] = 12
        assertNull(prefs.getRepetitions(counter.name, 0))
    }
}
