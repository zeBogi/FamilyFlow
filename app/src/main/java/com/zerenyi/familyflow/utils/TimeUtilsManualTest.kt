package com.zerenyi.familyflow.utils

import android.util.Log

object TimeUtilsManualTest {

    private const val TAG = "TimeUtilsTest"

    fun runTests() {
        Log.d(TAG, "Teszt indul")

        test("10:00", 600)
        test("00:00", 0)
        test("23:59", 1439)
        test("abc", -1)
        test("10", -1)
        test("10:xx", -1)

        Log.d(TAG, "Teszt vége")
    }

    private fun test(input: String, expected: Int) {
        val result = TimeUtils.timeToMinutes(input)

        if (result == expected) {
            Log.d(TAG, "OK: $input -> $result")
        } else {
            Log.e(TAG, "HIBA: $input -> $result (várt: $expected)")
        }
    }
}