package com.example.stesenwarisan.storage

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.stesenwarisan.R
import com.example.stesenwarisan.logic.RotationScheduler
import com.example.stesenwarisan.logic.ScheduleOutcome
import com.example.stesenwarisan.model.ScheduleInput
import com.example.stesenwarisan.model.SessionStatus
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class SchedulePreferencesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = "schedule_test_" + UUID.randomUUID()
    private val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
    private val store = SchedulePreferences(context, file)
    private val stations = context.resources.getStringArray(R.array.station_names).toList()
    private val reference = ScheduleInput(3, stations.take(3), 8, 2, 30, 9, 0)

    @After fun cleanTestFile() {
        context.deleteSharedPreferences(file)
    }

    private fun result(input: ScheduleInput) =
        (RotationScheduler.calculate(input) as ScheduleOutcome.Success).result

    private fun read() = SchedulePreferences(context, file).getSavedSchedule() as SavedPlan.Available

    @Test fun emptyAndDeleteOnlyOneKey() {
        assertEquals(SavedPlan.Empty, store.getSavedSchedule())
        assertFalse(store.hasSavedSchedule())
        prefs.edit().putBoolean("other", true).commit()
        assertTrue(store.saveSchedule(result(reference)))
        assertTrue(store.hasSavedSchedule())
        assertTrue(store.deleteSavedSchedule())
        assertTrue(prefs.getBoolean("other", false))
        assertEquals(SavedPlan.Empty, store.getSavedSchedule())
    }

    @Test fun referenceAndTimestampSurviveReads() {
        val before = System.currentTimeMillis()
        assertTrue(store.saveSchedule(result(reference)))
        val plan = read()
        assertTrue(plan.savedAt in before..System.currentTimeMillis())
        assertEquals(28L, plan.result.requiredMinutes)
        assertEquals(2L, plan.result.timeMargin)
        assertEquals("09:28", RotationScheduler.formatTime(plan.result.finishMinutes))
        assertEquals(result(reference), plan.result)
        assertEquals(plan, read())
    }

    @Test fun replaceWithNineStations() {
        assertTrue(store.saveSchedule(result(reference)))
        val all = reference.copy(groupCount = 9, stationNames = stations, availableMinutes = 90)
        assertTrue(store.saveSchedule(result(all)))
        val restored = read().result
        assertEquals(9, restored.totalRounds)
        assertEquals(81, restored.rounds.sumOf { it.assignments.size })
        assertEquals(88L, restored.requiredMinutes)
        assertEquals(all, restored.input)
        assertEquals(1, prefs.all.size)
    }

    @Test fun exactAndOvertime() {
        assertTrue(store.saveSchedule(result(reference.copy(availableMinutes = 28))))
        assertEquals(SessionStatus.EXACT_FIT, read().result.status)
        assertTrue(store.saveSchedule(result(reference.copy(availableMinutes = 25))))
        val restored = read().result
        assertEquals(SessionStatus.EXCEEDS_TIME, restored.status)
        assertEquals(-3L, restored.timeMargin)
        assertEquals(3, restored.totalRounds)
    }

    @Test fun midnightAndStationOrder() {
        val input = reference.copy(startHour = 23, startMinute = 50,
            stationNames = reference.stationNames.reversed())
        assertTrue(store.saveSchedule(result(input)))
        assertEquals(input, read().result.input)
        assertEquals("00:18 (next day)", RotationScheduler.formatTime(read().result.finishMinutes))
    }

    @Test fun invalidReplacementDoesNotOverwriteRecord() {
        val valid = result(reference)
        assertTrue(store.saveSchedule(valid))
        val original = read()
        assertFalse(store.saveSchedule(valid.copy(input = reference.copy(groupCount = 5))))
        assertEquals(original, read())
    }

    @Test fun corruptUnsupportedAndInconsistentRecordsAreRetained() {
        assertTrue(store.saveSchedule(result(reference)))
        val key = SchedulePreferences.RECORD
        val json = prefs.getString(key, null)!!
        val cases = listOf("{", "{}", json + "garbage",
            JSONObject(json).put("version", 99).toString(),
            JSONObject(json).put("groups", 1.5).toString(),
            JSONObject(json).put("finish", 0).toString(),
            JSONObject(json).apply { remove("margin") }.toString())
        for (value in cases) {
            assertTrue(prefs.edit().putString(key, value).commit())
            assertEquals(SavedPlan.Unreadable, store.getSavedSchedule())
            assertEquals(value, prefs.getString(key, null))
        }
    }
}
