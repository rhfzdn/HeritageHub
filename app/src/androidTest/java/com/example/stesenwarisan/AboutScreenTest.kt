package com.example.stesenwarisan

import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.os.PatternMatcher
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.isVisible
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.stesenwarisan.storage.ThemePreferences
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AboutScreenTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test fun themeFollowsSystemUntilExplicitlySaved() {
        val file = "test_theme_" + UUID.randomUUID()
        try {
            val settings = ThemePreferences(context, file)
            assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, settings.nightMode())
            settings.saveDarkMode(true)
            assertEquals(AppCompatDelegate.MODE_NIGHT_YES, ThemePreferences(context, file).nightMode())
            settings.saveDarkMode(false)
            assertEquals(AppCompatDelegate.MODE_NIGHT_NO, ThemePreferences(context, file).nightMode())
        } finally {
            context.deleteSharedPreferences(file)
        }
    }

    @Test fun independentSectionsSurviveRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<BottomNavigationView>(R.id.navigation).selectedItemId = R.id.about
                for (id in listOf(R.id.hubContent, R.id.disclaimerContent, R.id.academicContent)) {
                    assertFalse(activity.findViewById<View>(id).isVisible)
                }
                activity.findViewById<View>(R.id.hubHeader).performClick()
                activity.findViewById<View>(R.id.disclaimerHeader).performClick()
                activity.findViewById<View>(R.id.academicHeader).performClick()
                assertTrue(activity.findViewById<View>(R.id.disclaimerContent).isVisible)
                activity.findViewById<View>(R.id.disclaimerHeader).performClick()
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                assertEquals(R.id.about, activity.findViewById<BottomNavigationView>(R.id.navigation).selectedItemId)
                assertTrue(activity.findViewById<View>(R.id.hubContent).isVisible)
                assertFalse(activity.findViewById<View>(R.id.disclaimerContent).isVisible)
                assertTrue(activity.findViewById<View>(R.id.academicContent).isVisible)
                assertEquals("CDCS270", activity.findViewById<TextView>(R.id.programmeCode).text.toString())
                assertEquals("© 2026 Heritage Hub. All rights reserved.",
                    activity.findViewById<TextView>(R.id.copyright).text.toString())
                val details = AcademicDetails.read { context.assets.open("academic.properties") }
                assertTrue(activity.findViewById<View>(R.id.personalDetails).isVisible == (details != null))
                if (details != null) {
                    // Boolean checks keep personal values out of assertion messages.
                    assertTrue(activity.findViewById<TextView>(R.id.fullName).text.toString() == details.fullName)
                    assertTrue(activity.findViewById<TextView>(R.id.studentId).text.toString() == details.studentId)
                    assertTrue(activity.findViewById<TextView>(R.id.academicGroup).text.toString() == details.group)
                }
            }
        }
    }

    @Test fun bothLinksRequestTheExactRepository() {
        val filter = IntentFilter(Intent.ACTION_VIEW).apply {
            addDataScheme("https")
            addDataAuthority("github.com", null)
            addDataPath("/rhfzdn/HeritageHub", PatternMatcher.PATTERN_LITERAL)
        }
        val monitor = Instrumentation.ActivityMonitor(filter, null, true)
        instrumentation.addMonitor(monitor)
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    activity.findViewById<BottomNavigationView>(R.id.navigation).selectedItemId = R.id.about
                    activity.findViewById<View>(R.id.hubHeader).performClick()
                    activity.findViewById<View>(R.id.repositoryUrl).performClick()
                    assertEquals(1, monitor.hits)
                    activity.findViewById<View>(R.id.viewRepository).performClick()
                    assertEquals(2, monitor.hits)
                }
            }
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }
}
