package com.example.stesenwarisan.sharing

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import com.example.stesenwarisan.R
import com.example.stesenwarisan.model.ScheduleResult
import com.google.android.material.snackbar.Snackbar

object ScheduleShareHelper {
    fun bind(root: View, result: ScheduleResult) {
        val context = root.context
        // Both actions use the same snapshot, regardless of the open round cards.
        val message by lazy {
            try {
                formatter(context).format(result)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
        root.findViewById<View>(R.id.shareSchedule).setOnClickListener {
            val text = message
            if (text == null) feedback(root, R.string.export_failed) else share(root, text)
        }
        root.findViewById<View>(R.id.copySchedule).setOnClickListener {
            val text = message
            if (text == null) feedback(root, R.string.export_failed) else copy(root, text)
        }
    }

    internal fun formatter(context: Context): ScheduleTextFormatter = with(context.resources) {
        val labels = ScheduleLabels(
            getString(R.string.app_name),
            getString(R.string.share_title),
            getString(R.string.share_summary),
            getString(R.string.share_groups),
            getString(R.string.share_stations),
            getString(R.string.share_rounds),
            getString(R.string.start),
            getString(R.string.share_finish),
            getString(R.string.share_visit),
            getString(R.string.share_transition),
            getString(R.string.share_required),
            getString(R.string.share_available),
            getString(R.string.share_minutes),
            getQuantityString(R.plurals.remaining, 1),
            getQuantityString(R.plurals.remaining, 2),
            getString(R.string.exact),
            getQuantityString(R.plurals.extra, 1),
            getQuantityString(R.plurals.extra, 2),
            getString(R.string.stations),
            getString(R.string.share_timetable),
            getString(R.string.round),
            getString(R.string.group),
            getString(R.string.share_footer)
        )
        ScheduleTextFormatter(labels, getStringArray(R.array.station_names).toList())
    }

    internal fun sendIntent(context: Context, text: String): Intent {
        val subject = context.getString(R.string.share_subject,
            context.getString(R.string.app_name), context.getString(R.string.share_title))
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    private fun share(root: View, text: String) {
        val context = root.context
        val chooser = Intent.createChooser(sendIntent(context, text), context.getString(R.string.share_chooser))
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            feedback(root, R.string.share_failed)
        } catch (_: SecurityException) {
            feedback(root, R.string.share_failed)
        }
    }

    internal fun clip(context: Context, text: String): ClipData {
        val label = context.getString(R.string.clip_label, context.getString(R.string.app_name))
        return ClipData.newPlainText(label, text)
    }

    private fun copy(root: View, text: String) {
        val context = root.context
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        try {
            if (clipboard == null) return feedback(root, R.string.copy_failed)
            clipboard.setPrimaryClip(clip(context, text))
        } catch (_: SecurityException) {
            return feedback(root, R.string.copy_failed)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            feedback(root, R.string.copied)
        }
    }

    private fun feedback(root: View, message: Int) {
        val bar = Snackbar.make(root, message, Snackbar.LENGTH_SHORT)
        val navigation = root.rootView.findViewById<View>(R.id.navigation)
        if (navigation?.isShown == true) bar.setAnchorView(navigation)
        bar.show()
    }
}
