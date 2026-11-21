package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.KinshipDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Lightweight, zero-dependency Android Home Screen Widget backed directly by local Room DB.
 * Displays live pending tasks, pending groceries, and top 3 upcoming household chores.
 */
class KinshipAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgetsAsync(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, KinshipAppWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                updateWidgetsAsync(context, manager, ids)
            }
        }
    }

    private fun updateWidgetsAsync(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = KinshipDatabase.getDatabase(context)
                val allChores = db.choreDao().getAllChoresOnce()
                val allGroceries = db.groceryDao().getAllGroceriesOnce()

                val pendingChores = allChores.filter { !it.isCompleted }
                val pendingGroceriesCount = allGroceries.count { !it.isCompleted }

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openAppPendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val refreshIntent = Intent(context, KinshipAppWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WIDGET
                }
                val refreshPendingIntent = PendingIntent.getBroadcast(
                    context,
                    1,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_kinship_hub)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
                    views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)

                    views.setTextViewText(
                        R.id.widget_summary_tasks,
                        context.getString(R.string.widget_tasks_pending_fmt, pendingChores.size)
                    )
                    views.setTextViewText(
                        R.id.widget_summary_groceries,
                        "🛒 " + context.getString(R.string.widget_groceries_needed_fmt, pendingGroceriesCount)
                    )

                    val lineIds = listOf(R.id.widget_task_1, R.id.widget_task_2, R.id.widget_task_3)
                    if (pendingChores.isEmpty()) {
                        views.setTextViewText(
                            R.id.widget_task_1,
                            "✨ " + context.getString(R.string.widget_all_complete)
                        )
                        views.setViewVisibility(R.id.widget_task_1, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_task_2, View.GONE)
                        views.setViewVisibility(R.id.widget_task_3, View.GONE)
                    } else {
                        lineIds.forEachIndexed { idx, viewId ->
                            val chore = pendingChores.getOrNull(idx)
                            if (chore != null) {
                                val streakSuffix = if (chore.streakCount > 0) " 🔥${chore.streakCount}" else ""
                                val recurPrefix = when (chore.recurrence) {
                                    "DAILY" -> "🔁 "
                                    "WEEKLY" -> "📅 "
                                    else -> "• "
                                }
                                views.setTextViewText(
                                    viewId,
                                    "$recurPrefix${chore.title} (${chore.assignedTo})$streakSuffix"
                                )
                                views.setViewVisibility(viewId, View.VISIBLE)
                            } else {
                                views.setViewVisibility(viewId, View.GONE)
                            }
                        }
                    }

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: Exception) {
                Log.e("KinshipAppWidget", "Failed to update Kinship home widget", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_KINSHIP_WIDGET"

        fun requestWidgetUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, KinshipAppWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, KinshipAppWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }
    }
}
