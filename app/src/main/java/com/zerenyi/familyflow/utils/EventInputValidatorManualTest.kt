package com.zerenyi.familyflow.utils

import android.util.Log

object EventInputValidatorManualTest {

    private const val TAG = "EventInputValidatorTest"

    fun runTests() {
        Log.d(TAG, "Teszt indul")

        test(
            title = "Családi vacsora",
            date = "2026.4.16",
            start = "18:30",
            end = "19:30",
            expected = true
        )

        test(
            title = "",
            date = "2026.4.16",
            start = "18:30",
            end = "19:30",
            expected = false
        )

        test(
            title = "Csokis",
            date = "",
            start = "18:30",
            end = "19:30",
            expected = false
        )

        test(
            title = "Csokis",
            date = "2026.4.16",
            start = "",
            end = "19:30",
            expected = false
        )

        test(
            title = "Csokis",
            date = "2026.4.16",
            start = "18:30",
            end = "",
            expected = false
        )

        test(
            title = "   ",
            date = "2026.4.16",
            start = "18:30",
            end = "19:30",
            expected = false
        )

        Log.d(TAG, "Teszt vége")
    }

    private fun test(
        title: String,
        date: String,
        start: String,
        end: String,
        expected: Boolean
    ) {
        val result = EventInputValidator.hasRequiredFields(title, date, start, end)

        if (result == expected) {
            Log.d(
                TAG,
                "OK: title='$title', date='$date', start='$start', end='$end' -> $result"
            )
        } else {
            Log.e(
                TAG,
                "HIBA: title='$title', date='$date', start='$start', end='$end' -> $result (várt: $expected)"
            )
        }
    }
}