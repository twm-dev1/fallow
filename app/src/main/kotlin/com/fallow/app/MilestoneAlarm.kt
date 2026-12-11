package com.fallow.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * One inexact alarm for the next stage boundary, on the elapsed-time clock.
 * Android may deliver it late while the phone is idle. A deep-ketogenic fast has none.
 */
object MilestoneAlarm {
    const val ACTION = "com.fallow.app.MILESTONE"
    private const val REQUEST = 41

    fun sync(context: Context, active: FastRecord?) {
        val app = context.applicationContext
        val alarm = app.getSystemService(AlarmManager::class.java)
        val pending = pending(app)
        val until = active?.let { fast ->
            val elapsed = FastMath.elapsedMillis(fast.startedAt, System.currentTimeMillis())
            FastMath.millisUntilNextStage(elapsed)
        }
        if (until == null) {
            alarm.cancel(pending)
            return
        }
        alarm.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + until,
            pending,
        )
    }

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, MilestoneReceiver::class.java).setAction(ACTION)
        return PendingIntent.getBroadcast(
            context,
            REQUEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
