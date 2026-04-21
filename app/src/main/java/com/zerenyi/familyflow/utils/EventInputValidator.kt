package com.zerenyi.familyflow.utils

object EventInputValidator {

    fun hasRequiredFields(
        title: String,
        selectedDate: String,
        selectedStartTime: String,
        selectedEndTime: String
    ): Boolean {
        return title.trim().isNotEmpty() &&
                selectedDate.isNotEmpty() &&
                selectedStartTime.isNotEmpty() &&
                selectedEndTime.isNotEmpty()
    }
}