package com.example.stesenwarisan

import java.io.FileNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AcademicDetailsTest {
    @Test fun missingFileIsOptional() {
        assertNull(AcademicDetails.read { throw FileNotFoundException() })
    }

    @Test fun blankIncompleteOrMalformedDetailsStayHidden() {
        for (text in listOf("", "fullName=Sample", "fullName=Sample\nstudentId=123\ngroup= ", "group=\\uXYZ")) {
            assertNull(AcademicDetails.read { text.byteInputStream() })
        }
    }

    @Test fun preservesUtf8AndLeadingZeros() {
        val text = "\uFEFFfullName=Éxample Student\nstudentId=00123\ngroup=Sample A"
        val details = requireNotNull(AcademicDetails.read { text.byteInputStream() })
        assertEquals("Éxample Student", details.fullName)
        assertEquals("00123", details.studentId)
        assertEquals("Sample A", details.group)
    }
}
