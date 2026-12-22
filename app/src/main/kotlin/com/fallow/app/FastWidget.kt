package com.fallow.app

import android.app.PendingIntent
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentCallbacks
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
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
            val app = context.applicationContext
            val task = Runnable {
                synchronized(gate) {
                    if (listening) return@Runnable
                    lastNight = nightMask(app.resources.configuration)
                    app.registerComponentCallbacks(object : ComponentCallbacks {
                        override fun onConfigurationChanged(newConfig: Configuration) {
                            val night = nightMask(newConfig)
                            if (night == lastNight) return
                            lastNight = night
                            if (FallowPrefs.themeMode(app) != ThemeMode.System) return
                            refreshIfPlaced(app)
                        }

                        @Suppress("OVERRIDE_DEPRECATION")
                        override fun onLowMemory() = Unit
                    })
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        app.getSystemService(WallpaperManager::class.java)
                            ?.addOnColorsChangedListener({ _, _ -> refreshIfPlaced(app) }, Handler(Looper.getMainLooper()))
                    }
                    listening = true
                }
            }
            if (Looper.myLooper() == Looper.getMainLooper()) task.run() else Handler(Looper.getMainLooper()).post(task)
        }

        private fun refreshIfPlaced(context: Context) {
            val ids = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, FastWidget::class.java))
            if (ids.isEmpty()) return
            thread(name = "fallow-milestone", isDaemon = true) {
                MilestoneSync.refresh(context)
            }
        }

        private fun views(context: Context, active: FastRecord?, dry: List<DryInterval>): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.fast_widget)
            val dark = FallowPrefs.themeMode(context).isDark(night(context))
            val colorPalette = FallowPrefs.colorPalette(context)
            val palette = widgetPalette(context, dark, colorPalette)
            views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_root,
                    "setBackgroundTintList",
                    ColorStateList.valueOf(palette.paper),
                )
            } else {
                views.setInt(R.id.widget_root, "setBackgroundColor", palette.paper)
            }
            val ink = palette.ink
            val muted = palette.muted
            views.setTextColor(R.id.widget_label, muted)
            views.setTextColor(R.id.widget_elapsed, ink)
            views.setTextColor(R.id.widget_goal, muted)
            views.setTextColor(R.id.widget_dry_label, muted)
            views.setTextColor(R.id.widget_dry, palette.accent)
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
                views.setViewVisibility(R.id.widget_goal, View.GONE)
                views.setViewVisibility(R.id.widget_idle, View.VISIBLE)
                views.setChronometer(R.id.widget_elapsed, SystemClock.elapsedRealtime(), null, false)
                showDry(views, null, now)
            } else {
                val elapsed = FastMath.elapsedMillis(active.startedAt, now)
                val stage = FastMath.stage(elapsed)
                val stageAccent = if (colorPalette == ColorPalette.Editorial) {
                    StageColors.color(stage, dark).toArgb()
                } else {
                    palette.accent
                }
                views.setViewVisibility(R.id.widget_idle, View.GONE)
                views.setViewVisibility(R.id.widget_label, View.VISIBLE)
                views.setViewVisibility(R.id.widget_elapsed, View.VISIBLE)
                views.setViewVisibility(R.id.widget_stage, View.VISIBLE)
                views.setTextColor(R.id.widget_stage, stageAccent)
                views.setChronometer(
                    R.id.widget_elapsed,
                    SystemClock.elapsedRealtime() - elapsed,
                    null,
                    true,
                )
                views.setTextViewText(
                    R.id.widget_stage,
                    context.getString(StageText.title(stage)),
                )
                if (active.goalMillis > 0L) {
                    val untilGoal = FastMath.millisUntilGoal(elapsed, active.goalMillis) ?: 0L
                    val goalLabel = if (untilGoal > 0L) {
                        context.getString(R.string.goal_of_target, FastMath.formatHoursMinutes(active.goalMillis))
                    } else {
                        context.getString(R.string.goal_reached_badge, FastMath.formatHoursMinutes(active.goalMillis))
                    }
                    views.setTextViewText(R.id.widget_goal, goalLabel)
                    views.setViewVisibility(R.id.widget_goal, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_goal, View.GONE)
                }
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
