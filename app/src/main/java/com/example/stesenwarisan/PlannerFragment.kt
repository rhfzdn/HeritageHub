package com.example.stesenwarisan

import android.app.TimePickerDialog
import android.os.Bundle
import android.text.InputType
import android.text.method.TextKeyListener
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.stesenwarisan.logic.InputField
import com.example.stesenwarisan.logic.PlannerForm
import com.example.stesenwarisan.logic.RotationScheduler
import com.example.stesenwarisan.logic.ScheduleOutcome
import com.example.stesenwarisan.model.ScheduleInput
import com.example.stesenwarisan.storage.SchedulePreferences
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout

class PlannerFragment : Fragment(R.layout.fragment_planner) {
    private lateinit var scroll: ScrollView
    private lateinit var stations: List<String>
    private lateinit var choices: List<MaterialCheckBox>
    private lateinit var boxes: Map<InputField, TextInputLayout>
    private var hour = 9
    private var minute = 0
    private var showErrors = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        scroll = view as ScrollView
        stations = resources.getStringArray(R.array.station_names).toList()
        boxes = mapOf(
            InputField.GROUP_COUNT to view.findViewById(R.id.groupsBox),
            InputField.VISIT_MINUTES to view.findViewById(R.id.visitBox),
            InputField.TRANSITION_MINUTES to view.findViewById(R.id.transitionBox),
            InputField.AVAILABLE_MINUTES to view.findViewById(R.id.availableBox)
        )
        hour = savedInstanceState?.getInt("hour") ?: 9
        minute = savedInstanceState?.getInt("minute") ?: 0
        showErrors = false
        val selected = savedInstanceState?.getIntArray("selected") ?: intArrayOf()
        val container = view.findViewById<LinearLayout>(R.id.choices)
        choices = stations.mapIndexed { index, name ->
            val box = layoutInflater.inflate(R.layout.station, container, false) as MaterialCheckBox
            box.text = name
            box.isChecked = index in selected
            container.addView(box)
            box
        }
        choices.forEach { it.setOnCheckedChangeListener { _, _ -> updateSelection() } }
        view.findViewById<View>(R.id.selectAll).setOnClickListener { selectAll(true) }
        view.findViewById<View>(R.id.clearAll).setOnClickListener { selectAll(false) }
        updateSelection()

        boxes.values.forEach { box ->
            val input = requireNotNull(box.editText)
            // Keep the numeric keyboard, but never silently turn pasted "1.5" into "15".
            input.keyListener = TextKeyListener.getInstance()
            input.setRawInputType(InputType.TYPE_CLASS_NUMBER)
            input.doAfterTextChanged { if (showErrors) validate() }
        }
        updateTime()
        view.findViewById<TextView>(R.id.startInput).apply {
            keyListener = null
            isFocusable = true
            isFocusableInTouchMode = false
            isClickable = true
            setOnClickListener {
                hideKeyboard()
                TimePickerDialog(requireContext(), { _, h, m ->
                    hour = h
                    minute = m
                    updateTime()
                }, hour, minute, true).show()
            }
        }
        view.findViewById<View>(R.id.generate).setOnClickListener { generate() }
        view.findViewById<View>(R.id.reset).setOnClickListener {
            hideKeyboard()
            if (form() == PlannerForm()) reset()
            else MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.reset_title)
                .setMessage(R.string.reset_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.reset) { _, _ -> reset() }
                .show()
        }
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        showErrors = savedInstanceState?.getBoolean("errors") ?: false
        if (showErrors) validate()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("hour", hour)
        outState.putInt("minute", minute)
        outState.putBoolean("errors", showErrors)
        outState.putIntArray("selected", form().selected.toIntArray())
    }

    private fun updateTime() {
        scroll.findViewById<TextView>(R.id.startInput).text =
            RotationScheduler.formatTime(hour * 60L + minute)
    }

    private fun selectAll(checked: Boolean) {
        choices.forEach { it.isChecked = checked }
    }

    private fun updateSelection() {
        scroll.findViewById<TextView>(R.id.counter).text =
            getString(R.string.counter, choices.count { it.isChecked }, choices.size)
        if (showErrors) validate()
    }

    private fun form(): PlannerForm {
        fun text(field: InputField) = boxes.getValue(field).editText?.text.toString()
        return PlannerForm(
            text(InputField.GROUP_COUNT), text(InputField.VISIT_MINUTES),
            text(InputField.TRANSITION_MINUTES), text(InputField.AVAILABLE_MINUTES),
            hour, minute, choices.indices.filter { choices[it].isChecked }.toSet()
        )
    }

    private fun errorText(field: InputField, rawText: String): Int {
        val text = rawText.trim()
        if (text.isBlank()) {
            return if (field == InputField.GROUP_COUNT) R.string.missing_groups else R.string.missing
        }
        val number = text.toIntOrNull()
        if (number == null) {
            return if (text.all { it.isDigit() }) R.string.too_large else R.string.whole
        }
        return when (field) {
            InputField.GROUP_COUNT -> if (number < 1) R.string.positive_groups else R.string.too_many
            InputField.VISIT_MINUTES -> R.string.positive_visit
            InputField.TRANSITION_MINUTES -> R.string.positive_transition
            else -> R.string.positive_available
        }
    }

    private fun validate(): Set<InputField> {
        val invalid = form().invalidFields(stations)
        boxes.forEach { (field, box) ->
            box.error = if (field in invalid) getString(errorText(field, box.editText?.text.toString())) else null
        }
        scroll.findViewById<TextView>(R.id.stationError).isVisible = InputField.STATIONS in invalid
        return invalid
    }

    private fun generate() {
        hideKeyboard()
        showErrors = true
        val invalid = validate()
        if (invalid.isNotEmpty()) {
            val first = invalid.first()
            val target = boxes[first] ?: scroll.findViewById<View>(R.id.stationError)
            boxes[first]?.editText?.requestFocus()
            scroll.post {
                val bounds = android.graphics.Rect()
                target.getDrawingRect(bounds)
                scroll.offsetDescendantRectToMyCoords(target, bounds)
                scroll.smoothScrollTo(0, bounds.top - scroll.height / 4)
            }
            return
        }
        val outcome = RotationScheduler.calculate(form().input(stations))
        if (outcome is ScheduleOutcome.Success && !isHidden) {
            showErrors = false
            SchedulePreferences(requireContext()).runAsync({ saveSchedule(outcome.result) }) { saved ->
                val message = if (saved) R.string.save_success else R.string.save_failure
                (activity as? MainActivity)?.notifyUser(message)
            }
            parentFragmentManager.beginTransaction()
                .hide(this)
                .add(R.id.content, ScheduleFragment.create(outcome.result))
                .addToBackStack(null)
                .commit()
        }
    }

    fun needsConfirmation(input: ScheduleInput) = form().needsConfirmation(input, stations)

    fun loadPlan(input: ScheduleInput) {
        reset()
        boxes.getValue(InputField.GROUP_COUNT).editText?.setText(input.groupCount.toString())
        boxes.getValue(InputField.VISIT_MINUTES).editText?.setText(input.visitMinutes.toString())
        boxes.getValue(InputField.TRANSITION_MINUTES).editText?.setText(input.transitionMinutes.toString())
        boxes.getValue(InputField.AVAILABLE_MINUTES).editText?.setText(input.availableMinutes.toString())
        hour = input.startHour
        minute = input.startMinute
        updateTime()
        choices.forEachIndexed { index, box -> box.isChecked = stations[index] in input.stationNames }
        updateSelection()
    }

    private fun hideKeyboard() {
        WindowInsetsControllerCompat(requireActivity().window, scroll).hide(WindowInsetsCompat.Type.ime())
        scroll.getChildAt(0).requestFocus()
    }

    private fun reset() {
        showErrors = false
        boxes.values.forEach {
            it.editText?.text?.clear()
            it.error = null
            it.isErrorEnabled = false
        }
        selectAll(false)
        hour = 9
        minute = 0
        updateTime()
        scroll.findViewById<View>(R.id.stationError).isVisible = false
        scroll.post {
            scroll.getChildAt(0).requestFocus()
            scroll.scrollTo(0, 0)
        }
    }
}
