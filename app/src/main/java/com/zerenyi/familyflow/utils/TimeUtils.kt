package com.zerenyi.familyflow.utils

object TimeUtils {

    fun timeToMinutes(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return -1

        val hour = parts[0].toIntOrNull() ?: return -1
        val minute = parts[1].toIntOrNull() ?: return -1

        return hour * 60 + minute
    }
}