package com.example.yearlydot

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.example.yearlydot.data.db.AppDatabase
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
        Room.databaseBuilder(appContext, AppDatabase::class.java, AppDatabase.NAME).build()
    }

    // 화면이 사라져도 끝까지 실행돼야 하는 저장 작업용
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val widgetUpdater: WidgetUpdater = GlanceWidgetUpdater(appContext)

    val dayRepository: DayRepository by lazy {
        DayRepository(database.dayEntryDao(), database.specialDayDao(), widgetUpdater)
    }

    val themeRepository: ThemeRepository by lazy {
        ThemeRepository(ThemePrefs(appContext.themeDataStore), widgetUpdater)
    }
}
