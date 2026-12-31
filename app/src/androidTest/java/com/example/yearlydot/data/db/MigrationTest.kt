package com.example.yearlydot.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * DB 버전을 올릴 때마다 이전 버전 데이터가 그대로 남는지 확인한다(기기/에뮬레이터에서 실행).
 * 새 Migration을 추가하면 여기에도 그 버전용 테스트를 추가한다.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrate1To2_keepsRecordsAndSpecialDays() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL("INSERT INTO day_entry (date, memo, updatedAt) VALUES (20000, '산책', 1)")
            db.execSQL("INSERT INTO special_day (date, title, colorArgb, repeatYearly) VALUES (20000, '생일', NULL, 1)")
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2)

        db.query("SELECT memo, calendarEventId FROM day_entry").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("산책", c.getString(0))
            assertTrue(c.isNull(1))
        }
        db.query("SELECT title, repeatYearly, calendarEventId FROM special_day").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("생일", c.getString(0))
            assertEquals(1, c.getInt(1))
            assertTrue(c.isNull(2))
        }
    }

    /** 가장 오래된 버전에서 최신 버전까지, 앱이 실제로 쓰는 ALL_MIGRATIONS로 열린다 */
    @Test
    fun allMigrations_openFromVersion1() {
        helper.createDatabase(TEST_DB, 1).close()
        Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java,
            TEST_DB
        ).addMigrations(*ALL_MIGRATIONS).build().apply {
            openHelper.writableDatabase.close()
            close()
        }
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
