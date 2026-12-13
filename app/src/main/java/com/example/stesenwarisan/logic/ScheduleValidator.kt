package com.example.stesenwarisan.logic

import com.example.stesenwarisan.model.ScheduleInput
import java.util.TreeSet

enum class InputField {
    GROUP_COUNT, STATIONS, VISIT_MINUTES, TRANSITION_MINUTES,
    AVAILABLE_MINUTES, START_HOUR, START_MINUTE
}

data class ValidationError(
    val field: InputField,
    val message: String,
    val stationIndex: Int? = null
)

object ScheduleValidator {
    /** Collect parsing errors before constructing a ScheduleInput from text fields. */
    fun parseNumber(text: String?, field: InputField, errors: MutableList<ValidationError>): Int? {
        val value = text?.trim().orEmpty()
        val number = value.toIntOrNull()
        if (number == null) {
            val message = if (value.isEmpty()) "Required field."
                else "Enter a whole number within the 32-bit integer range."
            errors.add(ValidationError(field, message))
        }
        return number
    }

    fun validate(input: ScheduleInput): List<ValidationError> = buildList {
        if (input.groupCount < 1) {
            add(ValidationError(InputField.GROUP_COUNT, "Enter at least one group."))
        }
        if (input.stationNames.isEmpty()) {
            add(ValidationError(InputField.STATIONS, "Select at least one station."))
        } else if (input.groupCount > input.stationNames.size) {
            add(ValidationError(InputField.GROUP_COUNT, "Groups cannot exceed stations."))
        }

        val seen = TreeSet(String.CASE_INSENSITIVE_ORDER)
        input.stationNames.forEachIndexed { index, name ->
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                add(ValidationError(InputField.STATIONS, "Enter a station name.", index))
            } else if (!seen.add(trimmed)) {
                add(ValidationError(InputField.STATIONS, "Duplicate station name.", index))
            }
        }

        if (input.visitMinutes <= 0) {
            add(ValidationError(InputField.VISIT_MINUTES, "Visit time must be positive."))
        }
        if (input.transitionMinutes < 0) {
            add(ValidationError(InputField.TRANSITION_MINUTES, "Transition time cannot be negative."))
        }
        if (input.availableMinutes <= 0) {
            add(ValidationError(InputField.AVAILABLE_MINUTES, "Available time must be positive."))
        }
        if (input.startHour !in 0..23) {
            add(ValidationError(InputField.START_HOUR, "Enter an hour from 0 to 23."))
        }
        if (input.startMinute !in 0..59) {
            add(ValidationError(InputField.START_MINUTE, "Enter a minute from 0 to 59."))
        }
    }
}
