package com.example.stesenwarisan.model

/** Times are minutes since midnight on the starting day, even after midnight. */
data class ScheduleRound(
    val roundNumber: Int,
    val startMinutes: Long,
    val endMinutes: Long,
    val assignments: List<GroupAssignment>
)
