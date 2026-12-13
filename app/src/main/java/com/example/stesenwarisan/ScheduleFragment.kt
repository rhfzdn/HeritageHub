package com.example.stesenwarisan

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.example.stesenwarisan.logic.RotationScheduler
import com.example.stesenwarisan.logic.ScheduleOutcome
import com.example.stesenwarisan.model.ScheduleInput
import com.example.stesenwarisan.model.ScheduleResult
import com.example.stesenwarisan.sharing.ScheduleShareHelper

class ScheduleFragment : Fragment(R.layout.fragment_schedule) {
    private var generated: ScheduleResult? = null

    companion object {
        fun create(result: ScheduleResult) = ScheduleFragment().apply {
            generated = result
            // Only the validated inputs need to travel through Android's saved state.
            val input = result.input
            arguments = Bundle().apply {
                putStringArray("stations", input.stationNames.toTypedArray())
                putIntArray("numbers", intArrayOf(input.groupCount, input.visitMinutes,
                    input.transitionMinutes, input.availableMinutes, input.startHour, input.startMinute))
            }
        }
    }

    private fun restoreResult(): ScheduleResult {
        val numbers = requireNotNull(requireArguments().getIntArray("numbers"))
        val stations = requireNotNull(requireArguments().getStringArray("stations"))
        val input = ScheduleInput(numbers[0], stations.toList(), numbers[1], numbers[2],
            numbers[3], numbers[4], numbers[5])
        return (RotationScheduler.calculate(input) as ScheduleOutcome.Success).result
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val result = generated ?: restoreResult()
        ScheduleRenderer(view).render(result)
        ScheduleShareHelper.bind(view, result)
        view.findViewById<View>(R.id.edit).setOnClickListener { parentFragmentManager.popBackStack() }
    }
}
