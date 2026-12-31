package com.example.yearlydot.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app")

/** 캘린더 연동·백업 관련 설정 */
class AppPrefs(private val dataStore: DataStore<Preferences>) {

    private val data = dataStore.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    /** 달력 탭에 휴대폰 캘린더 일정을 함께 보여 줄지 */
    val showDeviceEvents: Flow<Boolean> = data.map { it[SHOW_DEVICE_EVENTS] ?: false }.distinctUntilChanged()

    suspend fun setShowDeviceEvents(show: Boolean) {
        dataStore.edit { it[SHOW_DEVICE_EVENTS] = show }
    }

    /** 마지막으로 내보낸 캘린더(다음 내보내기에서 먼저 골라 둔다) */
    suspend fun exportCalendarId(): Long? = data.first()[EXPORT_CALENDAR_ID]

    suspend fun setExportCalendarId(id: Long) {
        dataStore.edit { it[EXPORT_CALENDAR_ID] = id }
    }

    /** 마지막 백업 파일을 만든 시각(epoch millis) */
    val lastBackupAt: Flow<Long?> = data.map { it[LAST_BACKUP_AT] }.distinctUntilChanged()

    suspend fun lastBackupAtOnce(): Long? = data.first()[LAST_BACKUP_AT]

    suspend fun setLastBackupAt(millis: Long) {
        dataStore.edit { it[LAST_BACKUP_AT] = millis }
    }

    suspend fun backupReminderShownAt(): Long? = data.first()[BACKUP_REMINDER_SHOWN_AT]

    suspend fun setBackupReminderShownAt(millis: Long) {
        dataStore.edit { it[BACKUP_REMINDER_SHOWN_AT] = millis }
    }

    private companion object {
        val SHOW_DEVICE_EVENTS = booleanPreferencesKey("show_device_events")
        val EXPORT_CALENDAR_ID = longPreferencesKey("export_calendar_id")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val BACKUP_REMINDER_SHOWN_AT = longPreferencesKey("backup_reminder_shown_at")
    }
}
