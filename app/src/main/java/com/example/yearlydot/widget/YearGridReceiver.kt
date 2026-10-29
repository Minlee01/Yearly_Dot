package com.example.yearlydot.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class YearGridReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = YearGridWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            // 기기 시간·시간대 변경 시 칸과 자정 예약을 다시 맞춘다(NFR-02)
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> MidnightUpdateWorker.runNow(context)
        }
    }

    // 부팅 후·하루 주기(updatePeriodMillis) 갱신 때도 자정 예약이 살아 있는지 확인한다
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        MidnightUpdateWorker.schedule(context)
    }

    override fun onDisabled(context: Context?) {
        super.onDisabled(context)
        context?.let(MidnightUpdateWorker::cancel)
    }
}
