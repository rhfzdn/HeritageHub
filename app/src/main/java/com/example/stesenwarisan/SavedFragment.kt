package com.example.stesenwarisan

import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.stesenwarisan.model.ScheduleInput
import com.example.stesenwarisan.sharing.ScheduleShareHelper
import com.example.stesenwarisan.storage.SavedPlan
import com.example.stesenwarisan.storage.SchedulePreferences
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SavedFragment : Fragment(R.layout.fragment_saved) {
    private val host get() = requireActivity() as MainActivity
    private val storage by lazy { SchedulePreferences(requireContext()) }
    private var displayedAt = 0L
    private val expanded = mutableSetOf<Int>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        displayedAt = savedInstanceState?.getLong("displayedAt") ?: 0L
        savedInstanceState?.getIntArray("expanded")?.let { expanded.addAll(it.toList()) }
        view.findViewById<View>(R.id.go).setOnClickListener { host.goToPlanner() }
        view.findViewById<View>(R.id.deletePlan).setOnClickListener { confirmDelete() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("displayedAt", displayedAt)
        outState.putIntArray("expanded", expanded.toIntArray())
    }

    // A new view needs its data once. Returning from the Sharesheet keeps the same view.
    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        if (!isHidden) refresh()
    }

    // The bottom tabs use hide/show, which does not always call onResume.
    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && view != null) refresh()
    }

    private fun refresh() {
        val root = requireView()
        root.findViewById<View>(R.id.savedContent).isVisible = false
        storage.runAsync({ getSavedSchedule() }) { plan ->
            if (view === root && !isHidden) display(root, plan)
        }
    }

    private fun display(root: View, plan: SavedPlan) {
        val empty = plan is SavedPlan.Empty
        root.findViewById<TextView>(R.id.savedIntro).setText(
            if (empty) R.string.saved_intro else R.string.manage_intro
        )
        root.findViewById<View>(R.id.emptyCard).isVisible = empty
        root.findViewById<View>(R.id.unreadable).isVisible = plan is SavedPlan.Unreadable
        root.findViewById<View>(R.id.deletePlan).isVisible = !empty
        root.findViewById<View>(R.id.savedContent).isVisible = plan is SavedPlan.Available
        if (plan !is SavedPlan.Available) {
            displayedAt = 0L
            root.scrollTo(0, 0)
            return
        }

        if (displayedAt != plan.savedAt) {
            displayedAt = plan.savedAt
            expanded.clear()
            expanded.add(1)
            root.scrollTo(0, 0)
        }
        val date = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.ENGLISH).format(Date(plan.savedAt))
        root.findViewById<TextView>(R.id.timestamp).text = getString(R.string.saved_at, date)
        ScheduleRenderer(root).render(plan.result, expanded)
        ScheduleShareHelper.bind(root, plan.result)
        root.findViewById<TextView>(R.id.status).apply {
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_saved, 0, 0, 0)
            compoundDrawableTintList = textColors
        }
        root.findViewById<View>(R.id.loadPlan).setOnClickListener { load(plan.result.input) }
    }

    private fun load(input: ScheduleInput) {
        val planner = parentFragmentManager.fragments.filterIsInstance<PlannerFragment>().first()
        fun restore() {
            host.goToPlanner()
            planner.loadPlan(input)
            host.notifyUser(R.string.loaded)
        }
        if (!planner.needsConfirmation(input)) {
            restore()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.load_title)
            .setMessage(R.string.load_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.load_confirm) { _, _ -> restore() }
            .show()
    }

    private fun confirmDelete() {
        val root = requireView()
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(R.string.delete_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete_confirm) { _, _ ->
                storage.runAsync({ deleteSavedSchedule() }) { deleted ->
                    if (view === root) {
                        if (deleted) display(root, SavedPlan.Empty)
                        host.notifyUser(if (deleted) R.string.deleted else R.string.delete_failure)
                    }
                }
            }.show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)
            .setTextColor(requireContext().getColor(R.color.error_text))
    }
}
