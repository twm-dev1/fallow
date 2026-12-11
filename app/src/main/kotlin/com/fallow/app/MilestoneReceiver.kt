package com.fallow.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Posts the stage notification, then arms the following boundary. No service is left running. */
class MilestoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != MilestoneAlarm.ACTION) return
        val app = context.applicationContext
        val db = FallowDb(app)
        try {
            val loaded = db.load()
            val active = loaded.active
            MilestoneAlarm.sync(app, active)
            FastWidget.render(app, active, loaded.dry)
            if (active != null && !AppVisibility.foreground) {
                MilestoneNotice.show(app, active)
            }
        } finally {
            db.close()
        }
    }
}
