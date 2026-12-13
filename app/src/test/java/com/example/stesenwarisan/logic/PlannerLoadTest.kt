package com.example.stesenwarisan.logic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerLoadTest {
    private val stations = listOf("Drawbridge Terengganu", "Pasar Payang", "Kampung Cina")
    private val form = PlannerForm("2", "8", "2", "30", 23, 50, setOf(0, 2))
    private val input = form.input(stations)

    @Test fun emptyOrMatchingFormCanLoadDirectly() {
        assertFalse(PlannerForm().needsConfirmation(input, stations))
        assertFalse(form.needsConfirmation(input, stations))
    }

    @Test fun partialOrInvalidEditsRequireConfirmation() {
        assertTrue(PlannerForm(groups = "3").needsConfirmation(input, stations))
        assertTrue(form.copy(visit = "1.5").needsConfirmation(input, stations))
    }

    @Test fun changedTimeOrSelectionRequiresConfirmation() {
        assertTrue(form.copy(hour = 9).needsConfirmation(input, stations))
        assertTrue(form.copy(selected = setOf(1, 2)).needsConfirmation(input, stations))
    }
}
