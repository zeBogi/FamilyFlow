package com.zerenyi.familyflow.utils

import android.util.Log

object EventValidatorManualTest {

    private const val TAG = "EventValidatorTest"

    fun runTests() {
        Log.d(TAG, "Teszt indul")

        test("10:00", "11:00", true)
        test("10:00", "10:30", true)
        test("10:00", "10:00", false)
        test("10:00", "09:59", false)
        test("abc", "11:00", false)
        test("10:00", "xx:yy", false)

        Log.d(TAG, "Teszt vége")
    }

    private fun test(start: String, end: String, expected: Boolean) {
        val result = EventValidator.isEndTimeAfterStart(start, end)

        if (result == expected) {
            Log.d(TAG, "OK: $start - $end -> $result")
        } else {
            Log.e(TAG, "HIBA: $start - $end -> $result (várt: $expected)")
        }
    }
}