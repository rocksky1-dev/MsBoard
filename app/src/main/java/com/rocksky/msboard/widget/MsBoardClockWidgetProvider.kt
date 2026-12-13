package com.rocksky.msboard.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import com.rocksky.msboard.MainActivity
import com.rocksky.msboard.R
import java.util.Calendar
import kotlin.math.min

class MsBoardClockWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_MINUTE_TICK = "com.rocksky.msboard.ACTION_CLOCK_WIDGET_TICK"
        private const val FRAME_ASPECT = 960f / 462f

        fun scheduleNextMinuteTick(context: Context) {
            runCatching {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val intent = Intent(context, MsBoardClockWidgetProvider::class.java).apply {
                    action = ACTION_MINUTE_TICK
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    9041,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val cal = Calendar.getInstance().apply {
                    add(Calendar.MINUTE, 1)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 50)
                }
                am.set(AlarmManager.RTC, cal.timeInMillis, pi)
            }
        }

        fun cancelMinuteTick(context: Context) {
            runCatching {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val intent = Intent(context, MsBoardClockWidgetProvider::class.java).apply {
                    action = ACTION_MINUTE_TICK
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    9041,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) am.cancel(pi)
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            animateFlip: Boolean = false
        ) {
            runCatching {
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val availW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280).coerceAtLeast(110).toFloat()
                val availH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 135).coerceAtLeast(54).toFloat()

                // Compute exact aspect-locked 960:462 fit box so AnalogClock & text never drift on resize
                val fitW = min(availW, availH * FRAME_ASPECT)
                val fitH = fitW / FRAME_ASPECT
                val density = context.resources.displayMetrics.density.coerceIn(1f, 4f)
                val padHPx = (((availW - fitW) * 0.5f).coerceAtLeast(0f) * density).toInt()
                val padVPx = (((availH - fitH) * 0.5f).coerceAtLeast(0f) * density).toInt()

                // Scale text sizes proportionally to the exact fitted box (base = 280dp x 135dp)
                val scale = (fitW / 280f).coerceIn(0.42f, 2.80f)
                val timeSp = (42f * scale).coerceIn(16f, 112f)
                val colonSp = (40f * scale).coerceIn(15f, 108f)
                val ampmSp = (12.5f * scale).coerceIn(6.5f, 32f)
                val dateSp = (13.5f * scale).coerceIn(7f, 34f)

                val views = RemoteViews(context.packageName, R.layout.widget_ms_clock)
                views.setViewPadding(R.id.widget_clock_frame_box, padHPx, padVPx, padHPx, padVPx)

                views.setTextViewTextSize(R.id.widget_hour_a, TypedValue.COMPLEX_UNIT_SP, timeSp)
                views.setTextViewTextSize(R.id.widget_colon_a, TypedValue.COMPLEX_UNIT_SP, colonSp)
                views.setTextViewTextSize(R.id.widget_min_a, TypedValue.COMPLEX_UNIT_SP, timeSp)

                views.setTextViewTextSize(R.id.widget_hour_b, TypedValue.COMPLEX_UNIT_SP, timeSp)
                views.setTextViewTextSize(R.id.widget_colon_b, TypedValue.COMPLEX_UNIT_SP, colonSp)
                views.setTextViewTextSize(R.id.widget_min_b, TypedValue.COMPLEX_UNIT_SP, timeSp)

                views.setTextViewTextSize(R.id.widget_ampm_text, TypedValue.COMPLEX_UNIT_SP, ampmSp)
                views.setTextViewTextSize(R.id.widget_date_text, TypedValue.COMPLEX_UNIT_SP, dateSp)

                if (animateFlip) {
                    views.showNext(R.id.widget_time_flipper)
                }

                // Tapping widget opens MsBoard
                val launchIntent = Intent(context, MainActivity::class.java)
                val launchPi = PendingIntent.getActivity(
                    context,
                    appWidgetId,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_clock_root, launchPi)

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id, animateFlip = false)
        }
        scheduleNextMinuteTick(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, appWidgetManager, appWidgetId, animateFlip = false)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleNextMinuteTick(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelMinuteTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val act = intent.action ?: return
        if (act == ACTION_MINUTE_TICK || act == Intent.ACTION_TIME_CHANGED || act == Intent.ACTION_TIMEZONE_CHANGED) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, MsBoardClockWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateWidget(context, mgr, id, animateFlip = (act == ACTION_MINUTE_TICK))
                }
                scheduleNextMinuteTick(context)
            }
        }
    }
}
