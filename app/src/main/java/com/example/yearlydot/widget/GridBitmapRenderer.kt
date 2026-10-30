package com.example.yearlydot.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.domain.YearGridCalculator
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.min

/**
 * 위젯용 연간 그리드 비트맵. RemoteViews에 칸 365개를 뷰로 둘 수 없어서 한 장으로 그린다(SPEC 2.3).
 * 오늘은 원형, 특별한 날은 테두리로 구분한다(NFR-07).
 */
object GridBitmapRenderer {

    private const val MIN_COLUMNS = 14
    private const val MAX_COLUMNS = 40
    private const val GAP_RATIO = 0.35f
    private const val BORDER_RATIO = 0.15f

    // 위젯 크기별 레이아웃마다 비트맵이 하나씩 생기므로 RemoteViews 비트맵 한도를 넘지 않게 제한한다
    private const val MAX_SIDE_PX = 600

    /** [widthPx]×[heightPx] 영역을 꽉 채우는 그리드를 그린다. 열 수는 칸이 가장 크게 들어가는 값으로 고른다. */
    fun render(
        today: LocalDate,
        colors: ThemeColors,
        specialBorders: Map<LocalDate, Int>,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val year = today.year
        val days = YearGridCalculator.daysInYear(year)
        val scale = min(1f, MAX_SIDE_PX.toFloat() / maxOf(widthPx, heightPx, 1))
        val width = maxOf(1f, widthPx * scale)
        val height = maxOf(1f, heightPx * scale)

        val columns = bestColumns(days, width, height)
        val rows = ceil(days / columns.toFloat()).toInt()
        // 칸을 정사각형에 가깝게 고른 뒤, 남는 공간 없이 영역 전체를 채우도록 가로·세로를 따로 늘린다
        val gap = min(width / columns, height / rows) * GAP_RATIO
        val cellWidth = (width - (columns - 1) * gap) / columns
        val cellHeight = (height - (rows - 1) * gap) / rows
        val cell = min(cellWidth, cellHeight)

        val bitmap = Bitmap.createBitmap(width.toInt(), height.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = cell * BORDER_RATIO
        }
        val corner = cell * 0.15f
        val rect = RectF()
        val todayIndex = YearGridCalculator.indexOf(today)

        for (index in 0 until days) {
            val left = (index % columns) * (cellWidth + gap)
            val top = (index / columns) * (cellHeight + gap)
            rect.set(left, top, left + cellWidth, top + cellHeight)
            val isToday = index == todayIndex

            fill.color = when {
                isToday -> colors.today
                index < todayIndex -> colors.filled
                else -> colors.empty
            }
            drawCell(canvas, rect, isToday, corner, fill)

            specialBorders[YearGridCalculator.dateAt(year, index)]?.let { border ->
                stroke.color = border
                val inset = stroke.strokeWidth / 2
                rect.inset(inset, inset)
                drawCell(canvas, rect, isToday, corner, stroke)
            }
        }
        return bitmap
    }

    private fun drawCell(canvas: Canvas, rect: RectF, isToday: Boolean, corner: Float, paint: Paint) {
         canvas.drawRoundRect(rect, corner, corner, paint)
    }

    private fun bestColumns(days: Int, width: Float, height: Float): Int =
        (MIN_COLUMNS..MAX_COLUMNS).maxBy { columns ->
            min(width / columns, height / ceil(days / columns.toFloat()))
        }
}
