package org.kde.bettercounter.persistence

import android.content.SharedPreferences

internal fun repetitionsKey(name: String) = "repetitions.$name"

internal fun SharedPreferences.getRepetitions(name: String, goal: Int): Int? =
    getInt(repetitionsKey(name), 0).takeIf { goal > 0 && it > 0 }

internal fun SharedPreferences.Editor.putRepetitions(counter: CounterMetadata) {
    val key = repetitionsKey(counter.name)
    val repetitions = counter.repetitions
    if (counter.goal > 0 && repetitions != null && repetitions > 0) {
        putInt(key, repetitions)
    } else {
        remove(key)
    }
}
