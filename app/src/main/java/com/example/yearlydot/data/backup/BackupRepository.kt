package com.example.yearlydot.data.backup

import com.example.yearlydot.data.db.DayEntryDao
import com.example.yearlydot.data.db.SpecialDayDao
import com.example.yearlydot.data.model.DayEntry
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.data.prefs.AppPrefs
import com.example.yearlydot.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate

data class RestoreResult(val entries: Int, val specialDays: Int)

/**
 * 기록·특별한 날을 JSON 파일 하나로 내보내고 되돌린다.
 * 앱 삭제·데이터 삭제로 지워지는 기기 안 DB와 달리, 사용자가 고른 곳(내 파일, Google Drive 등)에 남는다.
 * 휴대폰 캘린더 일정 ID는 기기마다 달라 백업하지 않는다.
 */
class BackupRepository(
    private val dayEntryDao: DayEntryDao,
    private val specialDayDao: SpecialDayDao,
    private val appPrefs: AppPrefs,
    private val widgetUpdater: WidgetUpdater
) {
    val lastBackupAt: Flow<Long?> = appPrefs.lastBackupAt

    suspend fun hasData(): Boolean = dayEntryDao.count() > 0 || specialDayDao.count() > 0

    /** 백업 알림 팝업을 띄울 때인지: 기록이 있고, 30일 넘게 백업하지 않았고, 최근 30일 안에 알리지 않았을 때 */
    suspend fun shouldRemindBackup(now: Long = System.currentTimeMillis()): Boolean {
        if (!hasData()) return false
        val lastBackup = appPrefs.lastBackupAtOnce()
        val lastShown = appPrefs.backupReminderShownAt()
        return (lastBackup == null || now - lastBackup > REMIND_INTERVAL) &&
            (lastShown == null || now - lastShown > REMIND_INTERVAL)
    }

    suspend fun markReminderShown(now: Long = System.currentTimeMillis()) = appPrefs.setBackupReminderShownAt(now)

    suspend fun writeBackup(output: OutputStream) = withContext(Dispatchers.IO) {
        val json = JSONObject()
            .put("format", FORMAT)
            .put("version", FORMAT_VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("entries", JSONArray().apply {
                dayEntryDao.getAll().forEach {
                    put(JSONObject().put("date", it.date.toString()).put("memo", it.memo).put("updatedAt", it.updatedAt))
                }
            })
            .put("specialDays", JSONArray().apply {
                specialDayDao.getAll().forEach {
                    put(
                        JSONObject()
                            .put("date", it.date.toString())
                            .put("title", it.title)
                            .put("colorArgb", it.colorArgb ?: JSONObject.NULL)
                            .put("repeatYearly", it.repeatYearly)
                    )
                }
            })
        output.bufferedWriter(Charsets.UTF_8).use { it.write(json.toString(2)) }
        appPrefs.setLastBackupAt(System.currentTimeMillis())
    }

    /**
     * 지금 있는 데이터에 합친다. 같은 날 기록은 더 최근에 고친 쪽을 남기고,
     * 같은 날짜·이름의 특별한 날은 다시 추가하지 않는다.
     * @throws IllegalArgumentException 이 앱의 백업 파일이 아닐 때
     */
    suspend fun restore(input: InputStream): RestoreResult = withContext(Dispatchers.IO) {
        val json = runCatching { JSONObject(input.bufferedReader(Charsets.UTF_8).use { it.readText() }) }
            .getOrElse { throw IllegalArgumentException("not a backup file", it) }
        require(json.optString("format") == FORMAT) { "not a backup file" }

        var entries = 0
        json.optJSONArray("entries")?.let { array ->
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val date = LocalDate.parse(item.getString("date"))
                val memo = item.getString("memo")
                val updatedAt = item.optLong("updatedAt", 0L)
                val existing = dayEntryDao.get(date)
                if (memo.isNotBlank() && (existing == null || existing.updatedAt < updatedAt)) {
                    dayEntryDao.upsert(
                        existing?.copy(memo = memo, updatedAt = updatedAt) ?: DayEntry(date, memo, updatedAt)
                    )
                    entries++
                }
            }
        }

        var specialDays = 0
        val known = specialDayDao.getAll().map { it.date to it.title }.toMutableSet()
        json.optJSONArray("specialDays")?.let { array ->
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val date = LocalDate.parse(item.getString("date"))
                val title = item.getString("title")
                if (known.add(date to title)) {
                    specialDayDao.insert(
                        SpecialDay(
                            date = date,
                            title = title,
                            colorArgb = if (item.isNull("colorArgb")) null else item.getInt("colorArgb"),
                            repeatYearly = item.optBoolean("repeatYearly", false)
                        )
                    )
                    specialDays++
                }
            }
        }
        if (specialDays > 0) widgetUpdater.updateAll()
        RestoreResult(entries, specialDays)
    }

    companion object {
        private const val FORMAT = "dot-the-year-backup"
        private const val FORMAT_VERSION = 1
        private const val REMIND_INTERVAL = 30L * 24 * 60 * 60 * 1000

        fun fileName(today: LocalDate = LocalDate.now()) = "dot-the-year-backup-$today.json"
    }
}
