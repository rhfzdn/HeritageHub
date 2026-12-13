package com.example.stesenwarisan

import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.stesenwarisan.logic.RotationScheduler
import com.example.stesenwarisan.model.ScheduleResult
import com.example.stesenwarisan.model.SessionStatus
import com.google.android.material.card.MaterialCardView

class ScheduleRenderer(private val view: View) {
    private val context = view.context
    private val resources = view.resources
    private val layoutInflater = LayoutInflater.from(context)

    // A null set keeps the generated Schedule fully open. Saved Plan tracks open rounds.
    fun render(result: ScheduleResult, expanded: MutableSet<Int>? = null) {
        view.findViewById<LinearLayout>(R.id.details).removeAllViews()
        showSummary(view, result)
        val list = view.findViewById<LinearLayout>(R.id.roundList)
        list.removeAllViews()
        for (round in result.rounds) {
            val card = layoutInflater.inflate(R.layout.round_card, list, false)
            card.findViewById<TextView>(R.id.roundNumber).text = context.getString(R.string.round, round.roundNumber)
            card.findViewById<TextView>(R.id.interval).text = context.getString(
                R.string.interval, RotationScheduler.formatTime(round.startMinutes),
                RotationScheduler.formatTime(round.endMinutes)
            )
            val rows = card.findViewById<LinearLayout>(R.id.assignments)
            for (assignment in round.assignments) {
                if (rows.childCount > 0) {
                    val divider = View(context)
                    divider.setBackgroundResource(R.color.divider)
                    rows.addView(divider, LinearLayout.LayoutParams.MATCH_PARENT, resources.displayMetrics.density.toInt())
                }
                addRow(rows, context.getString(R.string.group, assignment.groupNumber), assignment.stationName, true)
            }
            if (expanded != null) {
                val number = round.roundNumber
                val header = card.findViewById<View>(R.id.roundHeader)
                val arrow = card.findViewById<View>(R.id.arrow)
                arrow.isVisible = true
                header.isFocusable = true
                fun update() {
                    rows.isVisible = number in expanded
                    arrow.rotation = if (rows.isVisible) 180f else 0f
                    val action = if (rows.isVisible) R.string.collapse else R.string.expand
                    header.contentDescription = context.getString(action, number,
                        card.findViewById<TextView>(R.id.interval).text)
                }
                update()
                header.setOnClickListener {
                    TransitionManager.beginDelayedTransition(list, AutoTransition().setDuration(140))
                    if (!expanded.add(number)) expanded.remove(number)
                    update()
                }
            }
            list.addView(card)
        }
    }

    private fun minutes(resource: Int, count: Long): String {
        // Plural selection accepts Int, but the displayed duration can exceed Int.MAX_VALUE.
        val quantity = if (count == 1L) 1 else 2
        return resources.getQuantityString(resource, quantity, count)
    }

    private fun showSummary(view: View, result: ScheduleResult) {
        val (message, background, foreground) = when (result.status) {
            SessionStatus.FITS -> Triple(minutes(R.plurals.remaining, result.timeMargin),
                R.color.success_bg, R.color.success)
            SessionStatus.EXACT_FIT -> Triple(context.getString(R.string.exact), R.color.warning_bg, R.color.warning)
            SessionStatus.EXCEEDS_TIME -> Triple(minutes(R.plurals.extra, -result.timeMargin),
                R.color.error_bg, R.color.error_text)
        }
        view.findViewById<MaterialCardView>(R.id.summary).setCardBackgroundColor(context.getColor(background))
        view.findViewById<TextView>(R.id.status).apply {
            text = message
            setTextColor(context.getColor(foreground))
        }
        val details = view.findViewById<LinearLayout>(R.id.details)
        val input = result.input
        addRow(details, context.getString(R.string.required), minutes(R.plurals.minutes, result.requiredMinutes))
        addRow(details, context.getString(R.string.start), RotationScheduler.formatTime(result.rounds.first().startMinutes))
        addRow(details, context.getString(R.string.finish), RotationScheduler.formatTime(result.finishMinutes))
        addRow(details, context.getString(R.string.groups), input.groupCount.toString())
        addRow(details, context.getString(R.string.station_count), input.stationNames.size.toString())
        addRow(details, context.getString(R.string.rounds), result.totalRounds.toString())
        addRow(details, context.getString(R.string.duration), minutes(R.plurals.minutes, input.availableMinutes.toLong()))
    }

    private fun addRow(parent: LinearLayout, label: String, value: String, assignment: Boolean = false) {
        val row = layoutInflater.inflate(R.layout.detail_row, parent, false)
        val keyText = row.findViewById<TextView>(R.id.keyText)
        val valueText = row.findViewById<TextView>(R.id.valueText)
        keyText.text = label
        valueText.text = value
        if (assignment) {
            row.minimumHeight = resources.getDimensionPixelSize(R.dimen.touch)
            (keyText.layoutParams as LinearLayout.LayoutParams).weight = 1f
            valueText.gravity = Gravity.START
        }
        parent.addView(row)
    }
}
