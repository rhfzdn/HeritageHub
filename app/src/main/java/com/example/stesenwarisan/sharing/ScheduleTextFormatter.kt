package com.example.stesenwarisan.sharing

import com.example.stesenwarisan.logic.RotationScheduler
import com.example.stesenwarisan.model.ScheduleResult
import com.example.stesenwarisan.model.SessionStatus
import java.util.Locale

// The Android adapter supplies resources. Local tests can use the same English templates.
data class ScheduleLabels(
    val app: String, val title: String, val summary: String,
    val groups: String, val stations: String, val rounds: String,
    val start: String, val finish: String, val visit: String, val transition: String,
    val required: String, val available: String, val minutes: String,
    val remainingOne: String, val remainingMany: String, val exact: String,
    val extraOne: String, val extraMany: String,
    val exhibits: String, val timetable: String, val round: String,
    val group: String, val footer: String
)

class ScheduleTextFormatter(
    private val labels: ScheduleLabels,
    private val allowedStations: List<String>
) {
    private fun String.fill(value: Any) = format(Locale.ENGLISH, value)

    private fun status(result: ScheduleResult): String = with(labels) {
        val margin = result.timeMargin
        when (result.status) {
            SessionStatus.FITS -> {
                val template = if (margin == 1L) remainingOne else remainingMany
                "✅ ${template.fill(margin)}"
            }
            SessionStatus.EXACT_FIT -> "✅ $exact"
            SessionStatus.EXCEEDS_TIME -> {
                val template = if (margin == -1L) extraOne else extraMany
                "⚠️ ${template.fill(-margin)}"
            }
        }
    }

    fun format(result: ScheduleResult): String {
        val input = result.input
        // Only known exhibition labels may appear as dynamic text in an export.
        require(input.stationNames.all { it in allowedStations })
        val time = RotationScheduler::formatTime
        return buildString {
            appendLine("🏛️ ${labels.app.uppercase(Locale.ENGLISH)}")
            appendLine(labels.title)
            appendLine()
            appendLine("📋 ${labels.summary}")
            appendLine()
            appendLine("${labels.groups}: ${input.groupCount}")
            appendLine("${labels.stations}: ${input.stationNames.size}")
            appendLine("${labels.rounds}: ${result.totalRounds}")
            appendLine("${labels.start}: ${time(result.rounds.first().startMinutes)}")
            appendLine("${labels.finish}: ${time(result.finishMinutes)}")
            appendLine("${labels.visit}: ${labels.minutes.fill(input.visitMinutes)}")
            appendLine("${labels.transition}: ${labels.minutes.fill(input.transitionMinutes)}")
            appendLine("${labels.required}: ${labels.minutes.fill(result.requiredMinutes)}")
            appendLine("${labels.available}: ${labels.minutes.fill(input.availableMinutes)}")
            appendLine()
            appendLine(status(result))
            appendLine()
            appendLine("📍 ${labels.exhibits.uppercase(Locale.ENGLISH)}")
            appendLine()
            input.stationNames.forEachIndexed { index, name -> appendLine("${index + 1}. $name") }
            appendLine()
            appendLine("🗓️ ${labels.timetable}")
            for (round in result.rounds) {
                appendLine()
                val heading = labels.round.fill(round.roundNumber).uppercase(Locale.ENGLISH)
                appendLine("$heading | ${time(round.startMinutes)} – ${time(round.endMinutes)}")
                appendLine()
                for (assignment in round.assignments) {
                    require(assignment.stationName in input.stationNames)
                    appendLine("${labels.group.fill(assignment.groupNumber)} → ${assignment.stationName}")
                }
            }
            appendLine()
            append(labels.footer.fill(labels.app))
        }
    }
}
