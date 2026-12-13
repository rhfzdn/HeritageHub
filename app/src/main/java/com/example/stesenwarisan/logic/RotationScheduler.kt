package com.example.stesenwarisan.logic

import com.example.stesenwarisan.model.GroupAssignment
import com.example.stesenwarisan.model.ScheduleInput
import com.example.stesenwarisan.model.ScheduleResult
import com.example.stesenwarisan.model.ScheduleRound
import com.example.stesenwarisan.model.SessionStatus
import java.util.Locale

sealed class ScheduleOutcome {
    data class Success(val result: ScheduleResult) : ScheduleOutcome()
    data class Invalid(val errors: List<ValidationError>) : ScheduleOutcome()
}

object RotationScheduler {
    fun calculate(input: ScheduleInput): ScheduleOutcome {
        val errors = ScheduleValidator.validate(input)
        if (errors.isNotEmpty()) return ScheduleOutcome.Invalid(errors)

        // Snapshot the selection so later edits cannot change the timetable.
        val stations = input.stationNames.toList()
        val stationCount = stations.size
        val sessionStart = input.startHour * 60L + input.startMinute
        // Convert before adding or multiplying, since even one cycle can exceed Int.MAX_VALUE.
        val visit = input.visitMinutes.toLong()
        val transition = input.transitionMinutes.toLong()
        val totalVisits = stationCount * visit
        val totalTransitions = (stationCount - 1) * transition
        val required = totalVisits + totalTransitions
        val margin = input.availableMinutes - required
        val status = when {
            margin > 0 -> SessionStatus.FITS
            margin == 0L -> SessionStatus.EXACT_FIT
            else -> SessionStatus.EXCEEDS_TIME
        }

        val rounds = List(stationCount) { roundIndex ->
            val start = sessionStart + roundIndex * (visit + transition)
            val assignments = List(input.groupCount) { groupIndex ->
                // Wrap back to station zero when the group reaches the end.
                val stationIndex = ((groupIndex.toLong() + roundIndex) % stationCount).toInt()
                GroupAssignment(groupIndex + 1, stations[stationIndex])
            }
            ScheduleRound(roundIndex + 1, start, start + visit, assignments)
        }

        return ScheduleOutcome.Success(
            ScheduleResult(
                input = input.copy(stationNames = stations),
                rounds = rounds,
                totalVisitMinutes = totalVisits,
                totalTransitionMinutes = totalTransitions,
                requiredMinutes = required,
                finishMinutes = sessionStart + required,
                timeMargin = margin,
                status = status
            )
        )
    }

    /** Format minutes since the starting midnight without losing the day offset. */
    fun formatTime(minutes: Long): String {
        val days = minutes / 1440
        val clock = String.format(Locale.ROOT, "%02d:%02d", minutes / 60 % 24, minutes % 60)
        return when (days) {
            0L -> clock
            1L -> "$clock (next day)"
            else -> "$clock (+$days days)"
        }
    }
}
