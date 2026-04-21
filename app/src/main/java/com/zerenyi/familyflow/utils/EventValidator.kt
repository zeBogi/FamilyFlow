package com.zerenyi.familyflow.utils

object EventValidator {

    fun isEndTimeAfterStart(start: String, end: String): Boolean {
        val startMin = TimeUtils.timeToMinutes(start)
        val endMin = TimeUtils.timeToMinutes(end)

        if (startMin == -1 || endMin == -1) return false

        return endMin > startMin
    }
}