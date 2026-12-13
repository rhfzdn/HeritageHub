package com.example.stesenwarisan.logic

import com.example.stesenwarisan.model.*
import org.junit.Assert.*
import org.junit.Test

class RotationSchedulerTest {
    private val stations = listOf("Batik", "Pasar Payang", "Kampung Cina")
    private val reference = ScheduleInput(3, stations, 8, 2, 30, 9, 0)

    private fun schedule(input: ScheduleInput = reference): ScheduleResult {
        return (RotationScheduler.calculate(input) as ScheduleOutcome.Success).result
    }

    private fun errors(input: ScheduleInput): List<ValidationError> {
        return (RotationScheduler.calculate(input) as ScheduleOutcome.Invalid).errors
    }

    private fun checkInvalid(input: ScheduleInput, field: InputField) {
        assertEquals(listOf(field), errors(input).map { it.field })
    }

    @Test fun referenceSchedule() {
        val result = schedule()
        assertEquals(reference, result.input)
        assertEquals(3, result.totalRounds)
        assertEquals(24L, result.totalVisitMinutes)
        assertEquals(4L, result.totalTransitionMinutes)
        assertEquals(28L, result.requiredMinutes)
        assertEquals("09:28", RotationScheduler.formatTime(result.finishMinutes))
        assertEquals(2L, result.timeMargin)
        assertEquals(SessionStatus.FITS, result.status)

        val expected = listOf(
            listOf("Batik", "Pasar Payang", "Kampung Cina"),
            listOf("Pasar Payang", "Kampung Cina", "Batik"),
            listOf("Kampung Cina", "Batik", "Pasar Payang")
        )
        result.rounds.forEachIndexed { index, round ->
            assertEquals(index + 1, round.roundNumber)
            assertEquals(listOf(540L, 550L, 560L)[index], round.startMinutes)
            assertEquals(listOf(548L, 558L, 568L)[index], round.endMinutes)
            assertEquals(listOf(1, 2, 3), round.assignments.map { it.groupNumber })
            assertEquals(expected[index], round.assignments.map { it.stationName })
        }
    }

    @Test fun exactFit() {
        val result = schedule(reference.copy(availableMinutes = 28))
        assertEquals(SessionStatus.EXACT_FIT, result.status)
        assertEquals(0L, result.timeMargin)
    }

    @Test fun overtimeKeepsAllRounds() {
        val result = schedule(reference.copy(availableMinutes = 25))
        assertEquals(SessionStatus.EXCEEDS_TIME, result.status)
        assertEquals(-3L, result.timeMargin)
        assertEquals(schedule().rounds, result.rounds)
    }

    @Test fun tooManyGroups() {
        checkInvalid(reference.copy(groupCount = 4), InputField.GROUP_COUNT)
    }

    @Test fun zeroGroups() {
        checkInvalid(reference.copy(groupCount = 0), InputField.GROUP_COUNT)
    }

    @Test fun noStations() {
        checkInvalid(reference.copy(stationNames = emptyList()), InputField.STATIONS)
    }

    @Test fun noTransitions() {
        val result = schedule(reference.copy(transitionMinutes = 0))
        assertEquals(24L, result.requiredMinutes)
        assertEquals("09:24", RotationScheduler.formatTime(result.finishMinutes))
        assertEquals(result.rounds.first().endMinutes, result.rounds[1].startMinutes)
    }

    @Test fun oneStation() {
        val result = schedule(reference.copy(groupCount = 1, stationNames = listOf("Batik")))
        assertEquals(8L, result.requiredMinutes)
        assertEquals(0L, result.totalTransitionMinutes)
        assertEquals(listOf(GroupAssignment(1, "Batik")), result.rounds.single().assignments)
    }

    @Test fun fewerGroupsThanStations() {
        val result = schedule(reference.copy(groupCount = 2))
        assertEquals(3, result.totalRounds)
        result.rounds.forEach {
            assertEquals(2, it.assignments.size)
            assertEquals(2, it.assignments.map { a -> a.stationName }.distinct().size)
        }
    }

    @Test fun negativeVisit() {
        checkInvalid(reference.copy(visitMinutes = -1), InputField.VISIT_MINUTES)
    }

    @Test fun crossesMidnight() {
        val result = schedule(reference.copy(startHour = 23, startMinute = 50))
        assertEquals(1458L, result.finishMinutes)
        assertEquals("00:18 (next day)", RotationScheduler.formatTime(result.finishMinutes))
        assertEquals(1440L, result.rounds[1].startMinutes)
    }

    @Test fun negativeTransition() {
        checkInvalid(reference.copy(transitionMinutes = -1), InputField.TRANSITION_MINUTES)
    }

    @Test fun invalidClock() {
        for ((hour, minute) in listOf(24 to 60, -1 to -1)) {
            val issues = errors(reference.copy(startHour = hour, startMinute = minute))
            assertEquals(setOf(InputField.START_HOUR, InputField.START_MINUTE),
                issues.map { it.field }.toSet())
        }
    }

    @Test fun zeroAvailableTime() {
        checkInvalid(reference.copy(availableMinutes = 0), InputField.AVAILABLE_MINUTES)
    }

    @Test fun eachGroupVisitsEveryStationOnce() {
        for (count in 1..3) {
            val rounds = schedule(reference.copy(groupCount = count)).rounds
            for (group in 1..count) {
                val visits = rounds.map { round ->
                    round.assignments.single { it.groupNumber == group }.stationName
                }
                assertEquals(stations.sorted(), visits.sorted())
            }
        }
    }

    @Test fun noStationConflicts() {
        for (round in schedule().rounds) {
            val occupied = round.assignments.map { it.stationName }
            assertEquals(3, occupied.size)
            assertEquals(occupied.size, occupied.distinct().size)
        }
    }

    @Test fun repeatable() {
        assertEquals(schedule(), schedule())
    }

    @Test fun preservesSelectionOrderAndSnapshot() {
        val selection = stations.reversed().toMutableList()
        val result = schedule(reference.copy(stationNames = selection))
        selection.clear()
        assertEquals(stations.reversed(), result.input.stationNames)
        assertEquals(stations.reversed(), result.rounds.first().assignments.map { it.stationName })
    }

    @Test fun blankAndDuplicateNames() {
        val issues = errors(reference.copy(stationNames = listOf(" Batik", " ", "bATIK ")))
        assertEquals(listOf(1, 2), issues.map { it.stationIndex })
        assertTrue(issues.all { it.field == InputField.STATIONS })
    }

    @Test fun largeDurationsUseLongArithmetic() {
        val result = schedule(reference.copy(visitMinutes = Int.MAX_VALUE,
            transitionMinutes = Int.MAX_VALUE, availableMinutes = Int.MAX_VALUE))
        assertEquals(6_442_450_941L, result.totalVisitMinutes)
        assertEquals(4_294_967_294L, result.totalTransitionMinutes)
        assertEquals(10_737_418_235L, result.requiredMinutes)
        assertEquals(-8_589_934_588L, result.timeMargin)
        assertEquals(10_737_418_775L, result.finishMinutes)
        assertEquals(result.finishMinutes, result.rounds.last().endMinutes)
    }

    @Test fun missingMalformedAndOversizedNumbers() {
        val issues = mutableListOf<ValidationError>()
        val field = InputField.GROUP_COUNT
        for (text in listOf(null, " ", "3.5", "2147483648")) {
            assertNull(ScheduleValidator.parseNumber(text, field, issues))
        }
        assertEquals(3, ScheduleValidator.parseNumber(" 3 ", field, issues))
        assertEquals(List(4) { field }, issues.map { it.field })
    }

    @Test fun zeroVisit() {
        checkInvalid(reference.copy(visitMinutes = 0), InputField.VISIT_MINUTES)
    }

    @Test fun multipleDays() {
        assertEquals("00:05 (+2 days)", RotationScheduler.formatTime(2885L))
    }
}
