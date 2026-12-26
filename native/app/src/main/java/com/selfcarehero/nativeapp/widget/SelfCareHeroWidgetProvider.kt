package com.selfcarehero.nativeapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.selfcarehero.nativeapp.MainActivity
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SelfCareHeroWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return
        super.onReceive(context, intent)
        if (action == ACTION_WIDGET_UPDATE) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val ids: IntArray? = mgr.getAppWidgetIds(ComponentName(context, SelfCareHeroWidgetProvider::class.java))
            if (ids != null && ids.isNotEmpty()) {
                onUpdate(context, mgr, ids)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext ?: context
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SanctuaryRepository(appContext)
                val state = repo.getCurrentAppStateSync()
                val today = DateTimeUtils.todayStr()
                val prog = XpAndStreakEngine.computeProgression(state.ev)
                val habits = XpAndStreakEngine.getVisibleHabitsForMode(state)
                val habitCountsToday = mutableMapOf<String, Int>()
                state.ev.forEach { ev ->
                    if (ev.d == today) {
                        habitCountsToday[ev.n] = (habitCountsToday[ev.n] ?: 0) + ev.c
                    }
                }
                val doneCount = habits.count { h ->
                    (habitCountsToday[h.id] ?: 0) >= h.g.coerceAtLeast(1)
                }
                val totalCount = habits.size.coerceAtLeast(1)

                val launchIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val launchPending = PendingIntent.getActivity(
                    appContext,
                    901,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(appContext.packageName, R.layout.widget_self_care_hero)
                    val locked = state.pinLockEnabled
                    views.setTextViewText(
                        R.id.widget_title,
                        if (locked) "Cairn • Locked" else "Cairn • Lvl ${prog.level}"
                    )
                    views.setTextViewText(
                        R.id.widget_stats,
                        if (locked) "Open Cairn and unlock to view your progress."
                        else "Habits: $doneCount/$totalCount • Streak: ${state.dailyThreeStreak.cur}d • ${state.coins} 🪙"
                    )
                    views.setTextViewText(
                        R.id.widget_xp,
                        if (locked) "Private — PIN protected" else "${prog.currentXp}/100 XP (${prog.rankTitle})"
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, launchPending)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: Exception) {
                // Keep previous widget snapshot on transient storage/database errors.
                Log.w(TAG, "Widget update skipped: ${e::class.java.simpleName}")
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    companion object {
        private const val TAG = "SelfCareHeroWidget"
        const val ACTION_WIDGET_UPDATE = "com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE"
        private val SUPPORTED_ACTIONS = setOf(
            ACTION_WIDGET_UPDATE,
            AppWidgetManager.ACTION_APPWIDGET_UPDATE,
            AppWidgetManager.ACTION_APPWIDGET_ENABLED,
            AppWidgetManager.ACTION_APPWIDGET_DISABLED,
            AppWidgetManager.ACTION_APPWIDGET_DELETED,
            AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED
        )
    }
}
