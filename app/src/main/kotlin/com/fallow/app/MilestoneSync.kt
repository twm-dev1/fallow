package com.fallow.app

import android.content.Context

/** Restores the next alarm and the widget after process start, without a boot receiver. */
object MilestoneSync {
    fun refresh(context: Context) {
        val app = context.applicationContext
        val db = FallowDb(app)
        try {
            val active = db.load().active
            MilestoneAlarm.sync(app, active)
            FastWidget.render(app, active)
        } finally {
            db.close()
        }
    }
}
