package com.example.stesenwarisan.model

enum class SessionStatus { FITS, EXACT_FIT, EXCEEDS_TIME }

data class ScheduleResult(
    val input: ScheduleInput,
    val rounds: List<ScheduleRound>,
    val totalVisitMinutes: Long,
    val totalTransitionMinutes: Long,
    val requiredMinutes: Long,
    val finishMinutes: Long,
    val timeMargin: Long,
    val status: SessionStatus
) {
    val totalRounds: Int get() = rounds.size
}
