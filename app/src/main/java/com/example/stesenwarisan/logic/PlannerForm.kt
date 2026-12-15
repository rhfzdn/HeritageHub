package com.example.stesenwarisan.logic

import com.example.stesenwarisan.model.ScheduleInput

data class PlannerForm(
    val groups: String = "",
    val visit: String = "",
    val transition: String = "",
    val available: String = "",
    val hour: Int = 9,
    val minute: Int = 0,
    val selected: Set<Int> = emptySet()
) {
    fun needsConfirmation(saved: ScheduleInput, stations: List<String>): Boolean =
        this != PlannerForm() && input(stations) != saved

    fun input(stations: List<String>): ScheduleInput = ScheduleInput(
        groupCount = groups.trim().toIntOrNull() ?: 0,
        stationNames = stations.filterIndexed { index, _ -> index in selected },
        visitMinutes = visit.trim().toIntOrNull() ?: 0,
        transitionMinutes = transition.trim().toIntOrNull() ?: -1,
        availableMinutes = available.trim().toIntOrNull() ?: 0,
        startHour = hour,
        startMinute = minute
    )

    // Invalid text uses out-of-range sentinels so validation can report every field at once.
    fun invalidFields(stations: List<String>): Set<InputField> =
        ScheduleValidator.validate(input(stations)).map { it.field }.toSet()
}
