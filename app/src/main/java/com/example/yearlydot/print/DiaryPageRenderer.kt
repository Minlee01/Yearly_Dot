package com.example.yearlydot.print

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.domain.DiaryPrintPlanner
import com.example.yearlydot.domain.PrintPage
import com.example.yearlydot.domain.PrintRange
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** 출력에 필요한 기록. 범위 밖 날짜는 들어 있지 않다. */
data class DiaryPrintData(
    val range: PrintRange,
    val firstDayOfWeek: DayOfWeek,
    val memos: Map<LocalDate, String>,
    val specialDays: Map<LocalDate, List<SpecialDay>>
)

/**
 * 출력 쪽을 Canvas(PDF, 단위는 pt = 1/72인치)에 표 형식으로 그린다.
 * 다이어리 디자인은 나중에 이 클래스만 바꾸면 되도록, 쪽 구성(DiaryPrintPlanner)과 그리기를 나눴다.
 */
class DiaryPageRenderer(
    private val data: DiaryPrintData,
    private val monthTitle: (YearMonth) -> String,
    private val locale: Locale = Locale.getDefault()
) {

    private val ink = Color.rgb(0x22, 0x22, 0x22)
    private val muted = Color.rgb(0x8A, 0x8A, 0x8A)
    private val faint = Color.rgb(0xC4, 0xC4, 0xC4)
    private val rule = Color.rgb(0xB0, 0xB0, 0xB0)
    private val headerFill = Color.rgb(0xF1, 0xF1, 0xF1)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.6f
        color = rule
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
    }

    private fun text(size: Float, bold: Boolean = false, color: Int = ink) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    fun draw(canvas: Canvas, pageWidth: Float, pageHeight: Float, page: PrintPage, pageNumber: Int, pageCount: Int) {
        val content = RectF(MARGIN, MARGIN, pageWidth - MARGIN, pageHeight - MARGIN)
        val footer = text(7f, color = muted)
        val label = "$pageNumber / $pageCount"
        canvas.drawText(label, content.right - footer.measureText(label), content.bottom, footer)
        content.bottom -= FOOTER_HEIGHT

        when (page) {
            is PrintPage.MonthOverview -> drawMonth(canvas, content, page.month)
            is PrintPage.WeekSpread -> drawSpread(canvas, content, page)
        }
    }

    // ── 월간 전체 쪽: 7열 달력 표, 칸마다 특별한 날과 메모 앞부분 ─────────────────────────

    private fun drawMonth(canvas: Canvas, area: RectF, month: YearMonth) {
        val title = text(16f, bold = true)
        canvas.drawText(monthTitle(month), area.left, area.top + 16f, title)
        val top = area.top + 28f

        val days = DiaryPrintPlanner.monthGrid(month, data.firstDayOfWeek)
        val weeks = days.chunked(7)
        val colWidth = area.width() / 7
        val headerHeight = 16f
        val rowHeight = (area.bottom - top - headerHeight) / weeks.size

        // 요일 머리줄
        fillPaint.color = headerFill
        canvas.drawRect(area.left, top, area.right, top + headerHeight, fillPaint)
        val weekday = text(7.5f, bold = true, color = muted)
        days.take(7).forEachIndexed { i, date ->
            val name = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            canvas.drawText(name, area.left + i * colWidth + 4f, top + 11f, weekday)
        }

        val number = text(9f, bold = true)
        val numberOut = text(9f, color = faint)
        weeks.forEachIndexed { row, week ->
            week.forEachIndexed { col, date ->
                val cell = RectF(
                    area.left + col * colWidth,
                    top + headerHeight + row * rowHeight,
                    area.left + (col + 1) * colWidth,
                    top + headerHeight + (row + 1) * rowHeight
                )
                val inMonth = YearMonth.from(date) == month
                canvas.drawText(date.dayOfMonth.toString(), cell.left + 4f, cell.top + 11f, if (inMonth) number else numberOut)
                if (inMonth && date in data.range) {
                    drawDayBody(canvas, RectF(cell.left + 4f, cell.top + 15f, cell.right - 4f, cell.bottom - 3f), date, 6.8f)
                }
            }
        }
        drawGrid(canvas, area.left, top, area.right, area.bottom, cols = 7, rows = weeks.size, headerHeight = headerHeight)
    }

    // ── 주간 쪽: 가로 2단, 1단 = 1주(7줄) ─────────────────────────────────────────────

    private fun drawSpread(canvas: Canvas, area: RectF, page: PrintPage.WeekSpread) {
        val columnWidth = (area.width() - GUTTER) / 2
        drawWeek(canvas, RectF(area.left, area.top, area.left + columnWidth, area.bottom), page.left)
        page.right?.let {
            drawWeek(canvas, RectF(area.right - columnWidth, area.top, area.right, area.bottom), it)
        }
    }

    private fun drawWeek(canvas: Canvas, area: RectF, start: LocalDate) {
        val end = start.plusDays(6)
        val title = text(11f, bold = true)
        canvas.drawText(weekTitle(start, end), area.left, area.top + 11f, title)
        val top = area.top + 20f

        val rowHeight = (area.bottom - top) / 7
        val dateWidth = 46f
        val dayNumber = text(14f, bold = true)
        val dayName = text(7.5f, color = muted)
        val dayNumberOut = text(14f, bold = true, color = faint)
        val dayNameOut = text(7.5f, color = faint)

        fillPaint.color = headerFill
        canvas.drawRect(area.left, top, area.left + dateWidth, area.bottom, fillPaint)

        (0 until 7).forEach { i ->
            val date = start.plusDays(i.toLong())
            val rowTop = top + i * rowHeight
            val inRange = date in data.range
            val number = date.dayOfMonth.toString()
            canvas.drawText(number, area.left + 6f, rowTop + 17f, if (inRange) dayNumber else dayNumberOut)
            canvas.drawText(
                date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                area.left + 6f,
                rowTop + 28f,
                if (inRange) dayName else dayNameOut
            )
            if (inRange) {
                drawDayBody(
                    canvas,
                    RectF(area.left + dateWidth + 6f, rowTop + 5f, area.right - 6f, rowTop + rowHeight - 4f),
                    date,
                    8.5f
                )
            }
        }

        // 표 테두리와 줄
        canvas.drawRect(area.left, top, area.right, area.bottom, linePaint)
        canvas.drawLine(area.left + dateWidth, top, area.left + dateWidth, area.bottom, linePaint)
        (1 until 7).forEach { i ->
            val y = top + i * rowHeight
            canvas.drawLine(area.left, y, area.right, y, linePaint)
        }
    }

    // ── 칸 안: 특별한 날(색 테두리 원 + 이름) → 메모. 넘치면 …로 줄인다 ──────────────────

    private fun drawDayBody(canvas: Canvas, box: RectF, date: LocalDate, size: Float) {
        var y = box.top
        val special = text(size, bold = true)
        data.specialDays[date].orEmpty().forEach { day ->
            if (y + size > box.bottom) return
            ringPaint.color = day.colorArgb ?: DEFAULT_SPECIAL_BORDER_COLOR
            val r = size * 0.32f
            canvas.drawCircle(box.left + r, y + size * 0.55f, r, ringPaint)
            val name = TextUtils.ellipsize(day.title, special, box.width() - r * 2 - 4f, TextUtils.TruncateAt.END)
            canvas.drawText(name.toString(), box.left + r * 2 + 4f, y + size * 0.9f, special)
            y += size * 1.35f
        }
        val memo = data.memos[date]?.trim().orEmpty()
        if (memo.isEmpty() || y >= box.bottom) return
        drawWrapped(canvas, memo, RectF(box.left, y, box.right, box.bottom), text(size))
    }

    private fun drawWrapped(canvas: Canvas, value: String, box: RectF, paint: TextPaint) {
        val width = box.width().toInt().coerceAtLeast(1)
        fun build(maxLines: Int) = StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

        val full = build(Int.MAX_VALUE)
        var fits = 0
        while (fits < full.lineCount && full.getLineBottom(fits) <= box.height()) fits++
        if (fits == 0) return
        val layout = if (fits < full.lineCount) build(fits) else full
        canvas.save()
        canvas.translate(box.left, box.top)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawGrid(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, cols: Int, rows: Int, headerHeight: Float) {
        canvas.drawRect(left, top, right, bottom, linePaint)
        val colWidth = (right - left) / cols
        (1 until cols).forEach { canvas.drawLine(left + it * colWidth, top, left + it * colWidth, bottom, linePaint) }
        canvas.drawLine(left, top + headerHeight, right, top + headerHeight, linePaint)
        val rowHeight = (bottom - top - headerHeight) / rows
        (1 until rows).forEach {
            val y = top + headerHeight + it * rowHeight
            canvas.drawLine(left, y, right, y, linePaint)
        }
    }

    private fun weekTitle(start: LocalDate, end: LocalDate) =
        "${start.year}. ${start.monthValue}. ${start.dayOfMonth} – " +
            (if (end.year != start.year) "${end.year}. " else "") + "${end.monthValue}. ${end.dayOfMonth}"

    private companion object {
        const val MARGIN = 28f
        const val GUTTER = 22f
        const val FOOTER_HEIGHT = 12f
    }
}
