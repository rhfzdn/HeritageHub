package com.example.stesenwarisan.storage

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.stesenwarisan.R
import com.example.stesenwarisan.logic.RotationScheduler
import com.example.stesenwarisan.logic.ScheduleOutcome
import com.example.stesenwarisan.model.ScheduleInput
import com.example.stesenwarisan.model.ScheduleResult
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.concurrent.Executors

sealed class SavedPlan {
    object Empty : SavedPlan()
    object Unreadable : SavedPlan()
    data class Available(val result: ScheduleResult, val savedAt: Long) : SavedPlan()
}

class SchedulePreferences(context: Context, private val fileName: String = FILE_NAME) {
    companion object {
        private const val FILE_NAME = "stesen_warisan_preferences"
        internal const val RECORD = "latest_schedule"
        private const val VERSION = 1
        // Serialize reads and writes across fragments, including during activity recreation.
        private val worker = Executors.newSingleThreadExecutor()
    }

    private val app = context.applicationContext
    private val preferences by lazy { app.getSharedPreferences(fileName, Context.MODE_PRIVATE) }
    private val stations by lazy { app.resources.getStringArray(R.array.station_names).toList() }

    fun <T> runAsync(operation: SchedulePreferences.() -> T, onComplete: (T) -> Unit) {
        worker.execute {
            val result = operation()
            Handler(Looper.getMainLooper()).post { onComplete(result) }
        }
    }

    // Use commit on the worker so the UI only reports success after the disk write.
    fun saveSchedule(result: ScheduleResult): Boolean = try {
        val input = result.input
        require(input.stationNames.size <= stations.size && input.stationNames.all { it in stations })
        require(RotationScheduler.calculate(input) == ScheduleOutcome.Success(result))
        val record = JSONObject()
            .put("version", VERSION)
            .put("savedAt", System.currentTimeMillis())
            .put("groups", input.groupCount)
            .put("stations", JSONArray(input.stationNames))
            .put("visit", input.visitMinutes)
            .put("transition", input.transitionMinutes)
            .put("available", input.availableMinutes)
            .put("hour", input.startHour)
            .put("minute", input.startMinute)
            .put("required", result.requiredMinutes)
            .put("finish", result.finishMinutes)
            .put("status", result.status.name)
            .put("margin", result.timeMargin)
        preferences.edit().putString(RECORD, record.toString()).commit()
    } catch (_: Exception) {
        false
    }

    fun hasSavedSchedule(): Boolean = getSavedSchedule() is SavedPlan.Available

    fun getSavedSchedule(): SavedPlan {
        return try {
            val text = preferences.getString(RECORD, null) ?: return SavedPlan.Empty
            val parser = JSONTokener(text)
            val record = parser.nextValue() as JSONObject
            require(parser.nextClean() == '\u0000')
            require(record.get("version") == VERSION)
            val savedAt = record.integer("savedAt")
            require(savedAt > 0)
            val array = record.getJSONArray("stations")
            require(array.length() in 1..stations.size)
            val names = List(array.length()) { array.get(it) as String }
            require(names.all { it in stations })
            val input = ScheduleInput(
                record.get("groups") as Int, names, record.get("visit") as Int,
                record.get("transition") as Int, record.get("available") as Int,
                record.get("hour") as Int, record.get("minute") as Int
            )
            val outcome = RotationScheduler.calculate(input)
            if (outcome !is ScheduleOutcome.Success) return SavedPlan.Unreadable
            val result = outcome.result
            require(record.integer("required") == result.requiredMinutes)
            require(record.integer("finish") == result.finishMinutes)
            require(record.integer("margin") == result.timeMargin)
            require(record.get("status") == result.status.name)
            SavedPlan.Available(result, savedAt)
        } catch (_: Exception) {
            // Keep the original bytes for recovery or explicit deletion.
            SavedPlan.Unreadable
        }
    }

    // Android JSON represents small whole numbers as Int and larger ones as Long.
    private fun JSONObject.integer(key: String): Long {
        val value = get(key)
        require(value is Int || value is Long)
        return (value as Number).toLong()
    }

    fun deleteSavedSchedule(): Boolean = try {
        preferences.edit().remove(RECORD).commit()
    } catch (_: Exception) {
        false
    }
}
