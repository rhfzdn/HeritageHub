package com.example.stesenwarisan.model

data class ScheduleInput(
    val groupCount: Int,
    val stationNames: List<String>,
    val visitMinutes: Int,
    val transitionMinutes: Int,
    val availableMinutes: Int,
    val startHour: Int,
    val startMinute: Int
)
