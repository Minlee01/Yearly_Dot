package com.example.yearlydot

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.example.yearlydot.data.backup.BackupRepository
import com.example.yearlydot.data.calendar.DeviceCalendar
import com.example.yearlydot.data.db.ALL_MIGRATIONS
import com.example.yearlydot.data.db.AppDatabase
import com.example.yearlydot.data.prefs.AppPrefs
import com.example.yearlydot.data.prefs.appDataStore
import com.example.yearlydot.data.repository.CalendarRepository
import com.example.yearlydot.data.prefs.ThemePrefs
import com.example.yearlydot.data.prefs.themeDataStore
import com.example.yearlydot.data.repository.DayRepository
import com.example.yearlydot.data.repository.ThemeRepository
import com.example.yearlydot.widget.GlanceWidgetUpdater
import com.example.yearlydot.widget.MidnightUpdateWorker
import com.example.yearlydot.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class YearDotsApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        MidnightUpdateWorker.schedule(this)
    }
}

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy {
        // 버전이 바뀌어도 기록이 남도록 변환 코드를 등록한다. 빠진 변환이 있으면 데이터를 지우지 않고 실패한다
        Room.databaseBuilder(appContext, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(*ALL_MIGRATIONS)
            .build()
    }

    // 화면이 사라져도 끝까지 실행돼야 하는 저장 작업용
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val widgetUpdater: WidgetUpdater = GlanceWidgetUpdater(appContext)

    private val deviceCalendar = DeviceCalendar(appContext)

    private val appPrefs = AppPrefs(appContext.appDataStore)

    val dayRepository: DayRepository by lazy {
        DayRepository(database.dayEntryDao(), database.specialDayDao(), widgetUpdater, deviceCalendar)
    }

    val calendarRepository: CalendarRepository by lazy {
        CalendarRepository(database.dayEntryDao(), database.specialDayDao(), deviceCalendar, appPrefs)
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(database.dayEntryDao(), database.specialDayDao(), appPrefs, widgetUpdater)
    }

    val themeRepository: ThemeRepository by lazy {
        ThemeRepository(ThemePrefs(appContext.themeDataStore), widgetUpdater)
    }
}
