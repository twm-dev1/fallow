package com.fallow.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import kotlin.concurrent.thread

class FastWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext
        thread(name = "fallow-milestone", isDaemon = true) {
            MilestoneSync.refresh(app)
        }
    }

    companion object {
        fun render(context: Context, active: FastRecord?) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FastWidget::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val views = views(context, active)
            for (id in ids) manager.updateAppWidget(id, views)
        }

        private fun views(context: Context, active: FastRecord?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.fast_widget)
            val open = PendingIntent.getActivity(
                context,
                3,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            if (active == null) {
                views.setViewVisibility(R.id.widget_label, View.GONE)
                views.setViewVisibility(R.id.widget_elapsed, View.GONE)
                views.setViewVisibility(R.id.widget_stage, View.GONE)
                views.setViewVisibility(R.id.widget_idle, View.VISIBLE)
                views.setChronometer(R.id.widget_elapsed, SystemClock.elapsedRealtime(), null, false)
            } else {
                val elapsed = FastMath.elapsedMillis(active.startedAt, System.currentTimeMillis())
                views.setViewVisibility(R.id.widget_idle, View.GONE)
                views.setViewVisibility(R.id.widget_label, View.VISIBLE)
                views.setViewVisibility(R.id.widget_elapsed, View.VISIBLE)
                views.setViewVisibility(R.id.widget_stage, View.VISIBLE)
                views.setChronometer(
                    R.id.widget_elapsed,
                    SystemClock.elapsedRealtime() - elapsed,
                    null,
                    true,
                )
                views.setTextViewText(
                    R.id.widget_stage,
                    context.getString(StageText.title(FastMath.stage(elapsed))),
                )
            }
            return views
        }
    }
}
