package com.fallow.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentCallbacks
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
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
        private val gate = Any()

        @Volatile
        private var listening = false

        @Volatile
        private var lastNight = Configuration.UI_MODE_NIGHT_UNDEFINED

        fun render(context: Context, active: FastRecord?, dry: List<DryInterval>) {
            listen(context)
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FastWidget::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val views = views(context, active, dry)
            for (id in ids) manager.updateAppWidget(id, views)
        }

        private fun listen(context: Context) {
            if (listening) return
            synchronized(gate) {
                if (listening) return
                val app = context.applicationContext
                lastNight = nightMask(app.resources.configuration)
                app.registerComponentCallbacks(object : ComponentCallbacks {
                    override fun onConfigurationChanged(newConfig: Configuration) {
                        val night = nightMask(newConfig)
                        if (night == lastNight) return
                        lastNight = night
                        if (FallowPrefs.themeMode(app) != ThemeMode.System) return
                        val ids = AppWidgetManager.getInstance(app)
                            .getAppWidgetIds(ComponentName(app, FastWidget::class.java))
                        if (ids.isEmpty()) return
                        thread(name = "fallow-milestone", isDaemon = true) {
                            MilestoneSync.refresh(app)
                        }
                    }

                    @Suppress("OVERRIDE_DEPRECATION")
                    override fun onLowMemory() = Unit
                })
                listening = true
            }
        }

        private fun views(context: Context, active: FastRecord?, dry: List<DryInterval>): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.fast_widget)
            val dark = FallowPrefs.themeMode(context).isDark(night(context))
            views.setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (dark) R.drawable.widget_background_dark else R.drawable.widget_background,
            )
            val ink = context.getColor(if (dark) R.color.widget_ink_dark else R.color.widget_ink)
            val muted = context.getColor(if (dark) R.color.widget_muted_dark else R.color.widget_muted)
            views.setTextColor(R.id.widget_label, muted)
            views.setTextColor(R.id.widget_elapsed, ink)
            views.setTextColor(R.id.widget_stage, ink)
            views.setTextColor(R.id.widget_dry_label, muted)
            views.setTextColor(R.id.widget_dry, ink)
            views.setTextColor(R.id.widget_idle, ink)
            val open = PendingIntent.getActivity(
                context,
                3,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            val now = System.currentTimeMillis()
            if (active == null) {
                views.setViewVisibility(R.id.widget_label, View.GONE)
                views.setViewVisibility(R.id.widget_elapsed, View.GONE)
                views.setViewVisibility(R.id.widget_stage, View.GONE)
                views.setViewVisibility(R.id.widget_idle, View.VISIBLE)
                views.setChronometer(R.id.widget_elapsed, SystemClock.elapsedRealtime(), null, false)
                showDry(views, null, now)
            } else {
                val elapsed = FastMath.elapsedMillis(active.startedAt, now)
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
                showDry(views, FastMath.openDryStartedAt(dry), now)
            }
            return views
        }

        private fun showDry(views: RemoteViews, startedAt: Long?, now: Long) {
            if (startedAt == null) {
                views.setViewVisibility(R.id.widget_dry_label, View.GONE)
                views.setViewVisibility(R.id.widget_dry, View.GONE)
                views.setChronometer(R.id.widget_dry, SystemClock.elapsedRealtime(), null, false)
                return
            }
            val elapsed = FastMath.elapsedMillis(startedAt, now)
            views.setViewVisibility(R.id.widget_dry_label, View.VISIBLE)
            views.setViewVisibility(R.id.widget_dry, View.VISIBLE)
            views.setChronometer(
                R.id.widget_dry,
                SystemClock.elapsedRealtime() - elapsed,
                null,
                true,
            )
        }

        private fun night(context: Context): Boolean =
            nightMask(context.resources.configuration) == Configuration.UI_MODE_NIGHT_YES

        private fun nightMask(configuration: Configuration): Int =
            configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    }
}
