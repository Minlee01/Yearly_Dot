package com.example.yearlydot.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/*
 * DB 버전별 변환 코드. 앱을 업데이트해도 기존 기록이 그대로 남도록,
 * 엔티티(테이블·컬럼)를 바꿀 때마다 여기에 Migration을 추가하고 ALL_MIGRATIONS에 등록한다.
 * fallbackToDestructiveMigration()은 데이터를 지우므로 쓰지 않는다.
 * 각 버전의 스키마는 app/schemas/에 JSON으로 남고, MigrationTest(androidTest)가 변환을 검증한다.
 */

/** v1 → v2: 휴대폰 캘린더 내보내기용 일정 ID 컬럼 추가 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE day_entry ADD COLUMN calendarEventId INTEGER")
        db.execSQL("ALTER TABLE special_day ADD COLUMN calendarEventId INTEGER")
    }
}

val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
