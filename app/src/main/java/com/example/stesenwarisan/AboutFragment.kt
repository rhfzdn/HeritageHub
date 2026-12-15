package com.example.stesenwarisan

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.stesenwarisan.storage.ThemePreferences
import com.google.android.material.materialswitch.MaterialSwitch

class AboutFragment : Fragment(R.layout.fragment_about) {
    private val expanded = mutableSetOf<Int>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        savedInstanceState?.getIntArray("expandedHeaders")?.let { expanded.addAll(it.toList()) }
        bindSection(view, R.id.hubHeader, R.id.hubContent, R.id.hubArrow, R.string.app_name)
        bindSection(view, R.id.disclaimerHeader, R.id.disclaimerContent, R.id.disclaimerArrow, R.string.disclaimer_title)
        bindSection(view, R.id.academicHeader, R.id.academicContent, R.id.academicArrow, R.string.academic_details)
        bindInformation(view)
        bindAcademicDetails(view)
        bindTheme(view.findViewById(R.id.darkMode))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putIntArray("expandedHeaders", expanded.toIntArray())
    }

    private fun bindSection(root: View, headerId: Int, contentId: Int, arrowId: Int, title: Int) {
        val header = root.findViewById<View>(headerId)
        val content = root.findViewById<View>(contentId)
        val arrow = root.findViewById<View>(arrowId)
        header.contentDescription = getString(title)
        ViewCompat.setAccessibilityHeading(header, true)

        fun update() {
            val open = headerId in expanded
            content.isVisible = open
            arrow.rotation = if (open) 180f else 0f
            val state = if (open) R.string.expanded else R.string.collapsed
            ViewCompat.setStateDescription(header, getString(state))
        }
        update()
        header.setOnClickListener {
            val page = root.findViewById<ViewGroup>(R.id.aboutPage)
            val transition = AutoTransition().apply {
                ordering = android.transition.TransitionSet.ORDERING_TOGETHER
                duration = 220L
            }
            TransitionManager.beginDelayedTransition(page, transition)
            if (!expanded.add(headerId)) expanded.remove(headerId)
            update()
        }
    }

    private fun bindInformation(view: View) {
        val context = requireContext()
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        view.findViewById<TextView>(R.id.version).text = getString(R.string.version, version)
        val appName = getString(R.string.app_name)
        view.findViewById<TextView>(R.id.purpose).text = getString(R.string.purpose, appName)
        view.findViewById<TextView>(R.id.disclaimer).text = getString(R.string.disclaimer, appName)
        view.findViewById<TextView>(R.id.copyright).text = getString(R.string.copyright, appName)
        val link = view.findViewById<TextView>(R.id.repositoryUrl)
        link.paintFlags = link.paintFlags or Paint.UNDERLINE_TEXT_FLAG
        link.setOnClickListener { openRepository() }
        view.findViewById<View>(R.id.viewRepository).setOnClickListener { openRepository() }
    }

    private fun openRepository() {
        val uri = Uri.parse(getString(R.string.repository_url))
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            (requireActivity() as MainActivity).notifyUser(R.string.repository_unavailable)
        } catch (_: SecurityException) {
            (requireActivity() as MainActivity).notifyUser(R.string.repository_unavailable)
        }
    }

    private fun bindAcademicDetails(view: View) {
        val details = AcademicDetails.read { requireContext().assets.open("academic.properties") } ?: return
        view.findViewById<TextView>(R.id.fullName).text = details.fullName
        view.findViewById<TextView>(R.id.studentId).text = details.studentId
        view.findViewById<TextView>(R.id.academicGroup).text = details.group
        view.findViewById<View>(R.id.personalDetails).isVisible = true
    }

    private fun bindTheme(switch: MaterialSwitch) {
        // Initialise before listening. Android view restoration is disabled for this switch.
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        switch.isChecked = night == Configuration.UI_MODE_NIGHT_YES
        switch.setOnCheckedChangeListener { _, enabled ->
            val settings = ThemePreferences(requireContext())
            settings.saveDarkMode(enabled)
            AppCompatDelegate.setDefaultNightMode(settings.nightMode())
        }
    }
}
