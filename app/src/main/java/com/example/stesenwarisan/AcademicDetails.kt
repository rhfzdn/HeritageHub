package com.example.stesenwarisan

import java.io.IOException
import java.io.InputStream
import java.util.Properties

// Only About reads this optional asset. Keep the ID as text to preserve leading zeros.
internal class AcademicDetails(val fullName: String, val studentId: String, val group: String) {
    companion object {
        fun read(open: () -> InputStream): AcademicDetails? {
            val properties = Properties()
            try {
                open().bufferedReader(Charsets.UTF_8).use { reader ->
                    if (reader.markSupported()) {
                        reader.mark(1)
                        if (reader.read() != 0xFEFF) reader.reset()
                    }
                    properties.load(reader)
                }
            } catch (_: IOException) {
                return null
            } catch (_: IllegalArgumentException) {
                return null
            }
            fun field(key: String) = properties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
            return AcademicDetails(
                field("fullName") ?: return null,
                field("studentId") ?: return null,
                field("group") ?: return null
            )
        }
    }
}
