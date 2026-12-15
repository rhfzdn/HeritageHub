package com.example.stesenwarisan.logic

import com.example.stesenwarisan.model.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class PlannerFormTest {
    private val stations: List<String> = run {
        val file = File("src/main/res/values/strings.xml")
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val arrays = xml.getElementsByTagName("string-array")
        val array = (0 until arrays.length).map { arrays.item(it) as org.w3c.dom.Element }
            .single { it.getAttribute("name") == "station_names" }
        val names = array.getElementsByTagName("item")
        List(names.length) { names.item(it).textContent }
    }
    private val reference = PlannerForm("3", "8", "2", "30", selected = setOf(2, 0, 1))
    private val all = reference.copy(groups = "9", available = "90", selected = stations.indices.toSet())

    private fun schedule(form: PlannerForm) =
        (RotationScheduler.calculate(form.input(stations)) as ScheduleOutcome.Success).result

    private fun checkRotations(form: PlannerForm, expectedCount: Int) {
        val result = schedule(form)
        val assignments = result.rounds.flatMap { it.assignments }
        assertEquals(expectedCount, assignments.size)
        for (round in result.rounds) {
            assertEquals(result.input.groupCount, round.assignments.map { it.stationName }.distinct().size)
        }
        for (group in 1..result.input.groupCount) {
            assertEquals(result.input.stationNames.sorted(),
                assignments.filter { it.groupNumber == group }.map { it.stationName }.sorted())
        }
    }

    @Test fun referenceUsesResourceOrder() {
        val result = schedule(reference)
        assertEquals(24L, result.totalVisitMinutes)
        assertEquals(4L, result.totalTransitionMinutes)
        assertEquals(listOf("Drawbridge Terengganu", "Pasar Payang", "Kampung Cina"), result.input.stationNames)
        assertEquals(3, result.totalRounds)
        assertEquals(28L, result.requiredMinutes)
        assertEquals("09:28", RotationScheduler.formatTime(result.finishMinutes))
        assertEquals(2L, result.timeMargin)
        checkRotations(reference, 9)
    }

    @Test fun allNine() {
        assertEquals(listOf(
            "Drawbridge Terengganu",
            "Pasar Payang",
            "Kampung Cina",
            "Kampung Losong",
            "Masjid Kristal",
            "Pantai Pandak",
            "Pantai Batu Buruk",
            "Muzium Negeri Terengganu",
            "Kompleks Kraf Noor Arfa (NACC)"
        ), stations)
        val result = schedule(all)
        assertEquals(9, result.totalRounds)
        assertEquals(72L, result.totalVisitMinutes)
        assertEquals(16L, result.totalTransitionMinutes)
        assertEquals(88L, result.requiredMinutes)
        assertEquals("10:28", RotationScheduler.formatTime(result.finishMinutes))
        assertEquals(2L, result.timeMargin)
        checkRotations(all, 81)
    }

    @Test fun threeGroupsNineStations() {
        val form = all.copy(groups = "3")
        assertEquals(9, schedule(form).totalRounds)
        assertEquals(88L, schedule(form).requiredMinutes)
        checkRotations(form, 27)
    }

    @Test fun tooManyGroups() {
        assertEquals(setOf(InputField.GROUP_COUNT), reference.copy(groups = "5").invalidFields(stations))
    }

    @Test fun clearedSelection() {
        assertEquals(setOf(InputField.STATIONS), reference.copy(selected = emptySet()).invalidFields(stations))
        val cleared = all.copy(selected = emptySet())
        assertEquals(emptyList<String>(), cleared.input(stations).stationNames)
        assertEquals(setOf(InputField.STATIONS), cleared.invalidFields(stations))
    }

    @Test fun exactFit() {
        assertEquals(SessionStatus.EXACT_FIT, schedule(reference.copy(available = "28")).status)
    }

    @Test fun shortfallKeepsEveryRound() {
        val result = schedule(reference.copy(available = "25"))
        assertEquals(-3L, result.timeMargin)
        assertEquals(SessionStatus.EXCEEDS_TIME, result.status)
        assertEquals(schedule(reference).rounds, result.rounds)
    }

    @Test fun invalidTextReportsAllFields() {
        val bad = PlannerForm("", "1.5", "-2", "2147483648")
        assertEquals(setOf(InputField.GROUP_COUNT, InputField.STATIONS, InputField.VISIT_MINUTES,
            InputField.TRANSITION_MINUTES, InputField.AVAILABLE_MINUTES), bad.invalidFields(stations))
    }

    @Test fun defaultTimeAndZeroTransition() {
        assertEquals(9, PlannerForm().hour)
        assertEquals(0, PlannerForm().minute)
        assertEquals(24L, schedule(reference.copy(transition = "0")).requiredMinutes)
    }

    @Test fun twoGroupsUseFourStations() {
        val form = PlannerForm("2", "10", "3", "60", hour = 10, selected = (0..3).toSet())
        val result = schedule(form)
        assertEquals(4, result.totalRounds)
        assertEquals(40L, result.totalVisitMinutes)
        assertEquals(9L, result.totalTransitionMinutes)
        assertEquals(49L, result.requiredMinutes)
        assertEquals("10:49", RotationScheduler.formatTime(result.finishMinutes))
        assertEquals(11L, result.timeMargin)
        assertEquals(SessionStatus.FITS, result.status)
        checkRotations(form, 8)
    }

    @Test fun fiveStationsFillTheSession() {
        val form = PlannerForm("5", "5", "1", "29", hour = 14, selected = (0..4).toSet())
        val result = schedule(form)
        assertEquals(5, result.totalRounds)
        assertEquals(25L, result.totalVisitMinutes)
        assertEquals(4L, result.totalTransitionMinutes)
        assertEquals(29L, result.requiredMinutes)
        assertEquals("14:29", RotationScheduler.formatTime(result.finishMinutes))
        assertEquals(SessionStatus.EXACT_FIT, result.status)
        checkRotations(form, 25)
    }

    @Test fun oneMinuteSession() {
        val form = PlannerForm("1", "1", "0", "1", hour = 8, selected = setOf(0))
        val result = schedule(form)
        assertEquals(1, result.totalRounds)
        assertEquals(0L, result.totalTransitionMinutes)
        assertEquals(1L, result.requiredMinutes)
        assertEquals("08:01", RotationScheduler.formatTime(result.finishMinutes))
        assertEquals(SessionStatus.EXACT_FIT, result.status)
        checkRotations(form, 1)
    }

    @Test fun outerSpacesAreAllowedButInvalidPastesAreRejected() {
        val padded = reference.copy(groups = " 3 ", visit = "8 ", transition = " 2", available = " 30 ")
        assertEquals(schedule(reference), schedule(padded))
        for (text in listOf(" ", "3.0", "1 2", "two", "-1", "0", "999999999999999")) {
            val form = reference.copy(groups = text, visit = text, available = text)
            assertEquals(setOf(InputField.GROUP_COUNT, InputField.VISIT_MINUTES,
                InputField.AVAILABLE_MINUTES), form.invalidFields(stations))
        }
    }
}
