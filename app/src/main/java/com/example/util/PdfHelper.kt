package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "PdfHelper"
private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN_H = 40f
private const val FOOTER_HEIGHT = 36f

data class GeneratedPdfResult(
    val fileName: String,
    val uri: Uri
)

object PdfHelper {

    suspend fun createStudyPdf(
        context: Context,
        title: String,
        studentName: String,
        bodyText: String,
        attachedImage: Bitmap? = null
    ): GeneratedPdfResult? = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val safeTitle = title.trim().ifEmpty { "Future Vision Study Notes" }
            val cleanBody = sanitizeMarkdownForPdf(bodyText).ifEmpty { "Study Notes" }
            val contentWidth = (PAGE_WIDTH - MARGIN_H * 2).toInt()

            val headerBgPaint = Paint().apply {
                color = Color.parseColor("#1545C2")
                style = Paint.Style.FILL
            }
            val goldAccentPaint = Paint().apply {
                color = Color.parseColor("#F59E0B")
                style = Paint.Style.FILL
            }
            val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E8F0FE")
                textSize = 11f
            }
            val docTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D2C80")
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 11.5f
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 9.5f
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var currentY = drawFirstPageHeader(
                canvas = canvas,
                studentName = studentName.ifBlank { "Student" },
                headerBgPaint = headerBgPaint,
                goldAccentPaint = goldAccentPaint,
                headerTitlePaint = headerTitlePaint,
                headerSubPaint = headerSubPaint
            )

            // Document Title
            val titleLayout = StaticLayout.Builder
                .obtain(safeTitle, 0, safeTitle.length, docTitlePaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(MARGIN_H, currentY)
            titleLayout.draw(canvas)
            canvas.restore()
            currentY += titleLayout.height + 14f

            // Optional embedded image (e.g., generated diagram or question photo)
            if (attachedImage != null) {
                val maxImgWidth = contentWidth.toFloat()
                val maxImgHeight = 250f
                val scale = minOf(
                    maxImgWidth / attachedImage.width.coerceAtLeast(1),
                    maxImgHeight / attachedImage.height.coerceAtLeast(1),
                    1f
                )
                val drawW = attachedImage.width * scale
                val drawH = attachedImage.height * scale
                if (currentY + drawH > PAGE_HEIGHT - FOOTER_HEIGHT - 20f) {
                    drawFooter(canvas, pageNumber, footerPaint)
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = 42f
                }
                val left = MARGIN_H + (maxImgWidth - drawW) / 2f
                val destRect = RectF(left, currentY, left + drawW, currentY + drawH)
                canvas.drawBitmap(attachedImage, null, destRect, null)
                currentY += drawH + 16f
            }

            // Full body layout paginated cleanly line-by-line
            val fullBodyLayout = StaticLayout.Builder
                .obtain(cleanBody, 0, cleanBody.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(3f, 1.25f)
                .build()

            val maxContentBottom = PAGE_HEIGHT - FOOTER_HEIGHT - 24f
            for (lineIndex in 0 until fullBodyLayout.lineCount) {
                val lineTop = fullBodyLayout.getLineTop(lineIndex)
                val lineBottom = fullBodyLayout.getLineBottom(lineIndex)
                val lineHeight = (lineBottom - lineTop).toFloat()

                if (currentY + lineHeight > maxContentBottom) {
                    drawFooter(canvas, pageNumber, footerPaint)
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = 42f
                }

                val lineStart = fullBodyLayout.getLineStart(lineIndex)
                val lineEnd = fullBodyLayout.getLineEnd(lineIndex)
                val lineText = cleanBody.substring(lineStart, lineEnd).trimEnd('\n', '\r')
                val baselineOffset = (fullBodyLayout.getLineBaseline(lineIndex) - lineTop).toFloat()
                canvas.drawText(lineText, MARGIN_H, currentY + baselineOffset, bodyPaint)
                currentY += lineHeight
            }

            drawFooter(canvas, pageNumber, footerPaint)
            document.finishPage(page)

            val pdfDir = File(context.cacheDir, "tutor_pdfs").apply { mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "FutureVision_Notes_$timestamp.pdf"
            val outFile = File(pdfDir, fileName)
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            GeneratedPdfResult(fileName = fileName, uri = uri)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate PDF", e)
            null
        } finally {
            document.close()
        }
    }

    private fun drawFirstPageHeader(
        canvas: Canvas,
        studentName: String,
        headerBgPaint: Paint,
        goldAccentPaint: Paint,
        headerTitlePaint: Paint,
        headerSubPaint: Paint
    ): Float {
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, headerBgPaint)
        canvas.drawRect(0f, 76f, PAGE_WIDTH.toFloat(), 80f, goldAccentPaint)
        canvas.drawText("FUTURE VISION CLASSES", MARGIN_H, 34f, headerTitlePaint)
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        canvas.drawText(
            "Future Vision AI Tutor  •  Student: $studentName  •  $dateStr",
            MARGIN_H,
            56f,
            headerSubPaint
        )
        return 104f
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, footerPaint: Paint) {
        val y = PAGE_HEIGHT - 18f
        canvas.drawText("FUTURE VISION CLASSES AI SYSTEM", MARGIN_H, y, footerPaint)
        val pageLabel = "Page $pageNumber"
        val labelWidth = footerPaint.measureText(pageLabel)
        canvas.drawText(pageLabel, PAGE_WIDTH - MARGIN_H - labelWidth, y, footerPaint)
    }

    private fun sanitizeMarkdownForPdf(input: String): String {
        return input
            .replace(Regex("^#{1,3}\\s*", RegexOption.MULTILINE), "")
            .replace("**", "")
            .replace("__", "")
            .replace("```", "")
            .replace("`", "")
            .replace(Regex("^\\s*[-*]\\s+", RegexOption.MULTILINE), "• ")
            .trim()
    }
}
