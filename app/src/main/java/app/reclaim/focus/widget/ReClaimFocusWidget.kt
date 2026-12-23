package app.reclaim.focus.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.reclaim.focus.MainActivity
import app.reclaim.focus.R
import app.reclaim.focus.ui.components.formatMinutes

class ReClaimFocusWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ReClaimFocusWidget::class.java))
            ids.forEach { id -> updateWidget(context, manager, id) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences("reclaim_local_store", Context.MODE_PRIVATE)
            val focusedMin = prefs.getInt("focused_minutes_today", 0)
            val goalHours = prefs.getInt("daily_goal_hours", 3)
            val streak = prefs.getInt("streak_days", 1)

            val mascotRes = when {
                focusedMin >= goalHours * 60 -> R.drawable.mascot_happy
                focusedMin > 0 -> R.drawable.mascot_calm
                else -> R.drawable.mascot_hero
            }
            val views = RemoteViews(context.packageName, R.layout.widget_focus).apply {
                setTextViewText(R.id.widget_focus_value, formatMinutes(focusedMin))
                setTextViewText(R.id.widget_focus_goal, "Goal ${goalHours}h · ${streak}d streak")
                setImageViewResource(R.id.widget_mascot_img, mascotRes)
                val intent = Intent(context, MainActivity::class.java)
                val pi = PendingIntent.getActivity(
                    context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                setOnClickPendingIntent(R.id.widget_root, pi)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
