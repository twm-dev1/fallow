package com.fallow.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

object MilestoneNotice {
    private const val CHANNEL = "milestones"
    private const val ID = 7

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL,
            context.getString(R.string.milestone_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        channel.description = context.getString(R.string.milestone_channel_detail)
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, fast: FastRecord, kind: AlarmKind = AlarmKind.Stage) {
        if (!canPost(context)) return
        ensureChannel(context)
        val elapsed = FastMath.elapsedMillis(fast.startedAt, System.currentTimeMillis())
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val isGoalHit = kind == AlarmKind.Goal && fast.goalMillis > 0L && elapsed >= fast.goalMillis
        val title: String
        val body: String
        if (isGoalHit) {
            val goalText = FastMath.formatHoursMinutes(fast.goalMillis)
            title = context.getString(R.string.goal_reached_title, goalText)
            body = context.getString(R.string.goal_reached_body)
        } else {
            val stage = FastMath.stage(elapsed)
            title = context.getString(StageText.title(stage))
            body = context.getString(StageText.body(stage))
        }
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_fast)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(ID, notification)
    }

    private fun canPost(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < 33) return true
        return context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
}
