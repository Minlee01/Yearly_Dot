package com.example.yearlydot.data.calendar

/** 앱 데이터 → 휴대폰 캘린더 일정 제목·설명 */
internal object CalendarEventText {
    private const val MAX_TITLE = 40

    /** 기록은 첫 줄을 제목으로, 전체를 설명으로 넣는다 */
    fun memoTitle(memo: String): String {
        val firstLine = memo.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
        return if (firstLine.length > MAX_TITLE) firstLine.take(MAX_TITLE - 1) + "…" else firstLine
    }
}
