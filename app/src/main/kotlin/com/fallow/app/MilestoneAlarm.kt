package com.fallow.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * One inexact alarm for the next stage boundary or fast goal, on the elapsed-time clock.
 * Android may deliver it late while the phone is idle.
 */
object MilestoneAlarm {
    const val ACTION = "com.fallow.app.MILESTONE"
    const val EXTRA_KIND = "kind"
    private const val REQUEST = 41

    fun sync(context: Context, active: FastRecord?) {
        val app = context.applicationContext
        val alarm = app.getSystemService(AlarmManager::class.java)
        val next = active?.let { fast ->
            val elapsed = FastMath.elapsedMillis(fast.startedAt, System.currentTimeMillis())
            FastMath.nextAlarm(elapsed, fast.goalMillis)
        }
        if (next == null) {
            alarm.cancel(pending(app, AlarmKind.Stage))
            return
        }
        alarm.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + next.delayMillis,
            pending(app, next.kind),
        )
    }

    private fun pending(context: Context, kind: AlarmKind): PendingIntent {
        val intent = Intent(context, MilestoneReceiver::class.java)
            .setAction(ACTION)
            .putExtra(EXTRA_KIND, kind.name)
        return PendingIntent.getBroadcast(
            context,
            REQUEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
