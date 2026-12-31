package com.example.yearlydot.print

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import com.example.yearlydot.domain.PrintPage
import java.io.FileOutputStream
import java.io.IOException

/** 시스템 인쇄 화면(프린터 또는 PDF로 저장)에 출력물을 넘긴다. 기본 용지는 가로 A4. */
class DiaryPrintAdapter(
    private val context: Context,
    private val jobName: String,
    private val pages: List<PrintPage>,
    private val renderer: DiaryPageRenderer
) : PrintDocumentAdapter() {

    private var attributes: PrintAttributes? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        attributes = newAttributes
        val info = PrintDocumentInfo.Builder("$jobName.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pages.size)
            .build()
        callback.onLayoutFinished(info, newAttributes != oldAttributes)
    }

    override fun onWrite(
        pageRanges: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback
    ) {
        val pdf = PrintedPdfDocument(context, checkNotNull(attributes))
        try {
            pages.forEachIndexed { index, page ->
                if (cancellationSignal.isCanceled) {
                    callback.onWriteCancelled()
                    return
                }
                val pdfPage = pdf.startPage(index)
                renderer.draw(
                    canvas = pdfPage.canvas,
                    pageWidth = pdfPage.info.pageWidth.toFloat(),
                    pageHeight = pdfPage.info.pageHeight.toFloat(),
                    page = page,
                    pageNumber = index + 1,
                    pageCount = pages.size
                )
                pdf.finishPage(pdfPage)
            }
            FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
            // 모든 쪽을 썼으므로 고른 쪽만 남기는 일은 시스템 인쇄 화면이 맡는다
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
        } finally {
            pdf.close()
        }
    }

    companion object {
        fun print(context: Context, jobName: String, pages: List<PrintPage>, renderer: DiaryPageRenderer) {
            val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val defaults = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
                .build()
            manager.print(jobName, DiaryPrintAdapter(context, jobName, pages, renderer), defaults)
        }
    }
}
