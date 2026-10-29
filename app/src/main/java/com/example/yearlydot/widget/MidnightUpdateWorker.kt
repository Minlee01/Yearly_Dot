package com.example.yearlydot.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.ZonedDateTime

/**
 * 자정이 지나면 위젯을 갱신하고 다음 자정으로 다시 예약한다(SPEC 3.5-4).
 * exact alarm 없이 WorkManager를 써서 Doze로 몇 분 늦어질 수 있다(NFR-03).
 */
class MidnightUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        YearGridWidget().updateAll(applicationContext)
        // 실행 중인 자기 자신을 REPLACE로 취소하지 않도록 뒤에 이어 붙인다
        enqueue(applicationContext, untilNextMidnight(), ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "midnight_widget_update"

        /** 앱 시작·위젯 추가 시 호출. 이미 예약돼 있으면 그대로 둔다. */
        fun schedule(context: Context) {
            enqueue(context, untilNextMidnight(), ExistingWorkPolicy.KEEP)
        }

        /** 기기 시간·시간대가 바뀌었을 때 호출. 바로 갱신하고 새 자정 기준으로 다시 예약한다. */
        fun runNow(context: Context) {
            enqueue(context, Duration.ZERO, ExistingWorkPolicy.REPLACE)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun enqueue(context: Context, delay: Duration, policy: ExistingWorkPolicy) {
            val request = OneTimeWorkRequestBuilder<MidnightUpdateWorker>()
                .setInitialDelay(delay)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
        }

        private fun untilNextMidnight(): Duration {
            val now = ZonedDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            return Duration.between(now, nextMidnight)
        }
    }
}
