package pl.fakturydn.app.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import pl.fakturydn.app.data.local.InvoiceEntity
import pl.fakturydn.app.data.local.InvoiceItemEntity
import pl.fakturydn.app.data.local.InvoiceWithItems
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.domain.AmountInWordsPl
import pl.fakturydn.app.domain.PolishFormatters
import java.io.File
import java.io.FileOutputStream

object PdfInvoiceGenerator {
    private const val PAGE_WIDTH = 595 // A4 width in pt (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in pt (72 dpi)
    private const val MARGIN_H = 38f
    private const val MARGIN_TOP = 38f
    private const val MARGIN_BOTTOM = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_H * 2)

    private val accentColor = Color.rgb(15, 82, 87) // #0F5257 deep teal
    private val accentLight = Color.rgb(235, 244, 245)
    private val borderGray = Color.rgb(210, 218, 222)
    private val textPrimary = Color.rgb(24, 32, 38)
    private val textSecondary = Color.rgb(92, 106, 118)
    private val tableHeaderBg = Color.rgb(243, 246, 248)

    fun generatePdf(context: Context, data: InvoiceWithItems): File {
        val dir = File(context.cacheDir, "documents").apply { mkdirs() }
        val safeNumber = data.invoice.number.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val prefix = if (data.invoice.type == DocumentType.INVOICE) "Faktura" else "Rachunek"
        val file = File(dir, "${prefix}_${safeNumber}.pdf")

        val pdf = PdfDocument()
        try {
            val pages = mutableListOf<PdfDocument.Page>()
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = pdf.startPage(pageInfo)
            var canvas = page.canvas
            var y = MARGIN_TOP

            fun startNewPage() {
                pdf.finishPage(page)
                pages.add(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN_TOP
                drawContinuationHeader(canvas, data.invoice, pageNumber)
                y += 28f
            }

            y = drawHeader(canvas, data.invoice, y)
            y += 14f
            y = drawParties(canvas, data.invoice, y)
            y += 18f

            val items = data.sortedItems
            y = drawTableHeader(canvas, y)

            for (item in items) {
                val rowHeight = measureItemRowHeight(item)
                if (y + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM - 20f) {
                    startNewPage()
                    y = drawTableHeader(canvas, y)
                }
                y = drawItemRow(canvas, item, y, rowHeight)
            }

            val summaryHeight = measureSummaryHeight(data.invoice)
            if (y + summaryHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }

            y += 14f
            y = drawSummary(canvas, data.invoice, y)

            // Draw signatures near bottom if enough space, else right below summary
            val sigBlockHeight = 56f
            val targetSigY = maxOf(y + 24f, PAGE_HEIGHT - MARGIN_BOTTOM - sigBlockHeight)
            if (targetSigY + sigBlockHeight <= PAGE_HEIGHT - 16f) {
                drawSignatures(canvas, targetSigY)
            }

            drawPageNumber(canvas, pageNumber)
            pdf.finishPage(page)

            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }

        return file
    }

    fun renderPreviewPages(file: File, maxPages: Int = 3): List<Bitmap> {
        val result = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = minOf(renderer.pageCount, maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val scale = 2
                        val bmp = Bitmap.createBitmap(
                            page.width * scale,
                            page.height * scale,
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(bmp)
                    }
                }
            }
        }
        return result
    }

    private fun drawContinuationHeader(canvas: Canvas, invoice: InvoiceEntity, pageNum: Int) {
        val paint = textPaint(9f, textSecondary)
        canvas.drawText(
            "${invoice.type.labelPl} nr ${invoice.number} — ciąg dalszy (str. $pageNum)",
            MARGIN_H,
            MARGIN_TOP + 10f,
            paint
        )
        val linePaint = Paint().apply {
            color = borderGray
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_H, MARGIN_TOP + 16f, PAGE_WIDTH - MARGIN_H, MARGIN_TOP + 16f, linePaint)
    }

    private fun drawHeader(canvas: Canvas, invoice: InvoiceEntity, startY: Float): Float {
        var y = startY
        // Top accent bar
        val barPaint = Paint().apply { color = accentColor }
        canvas.drawRect(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + 4f, barPaint)
        y += 18f

        val titlePaint = textPaint(19f, accentColor, bold = true)
        val docTitle = when (invoice.type) {
            DocumentType.INVOICE -> "FAKTURA"
            DocumentType.BILL -> "RACHUNEK"
        }
        canvas.drawText(docTitle, MARGIN_H, y + 14f, titlePaint)

        val numberPaint = textPaint(13f, textPrimary, bold = true)
        canvas.drawText("Nr: ${invoice.number}", MARGIN_H, y + 34f, numberPaint)

        // Status watermark badge if draft or cancelled
        if (invoice.status == DocumentStatus.DRAFT || invoice.status == DocumentStatus.CANCELLED) {
            val badgePaint = textPaint(10f, Color.rgb(180, 40, 40), bold = true)
            canvas.drawText("[${invoice.status.labelPl.uppercase()}]", MARGIN_H, y + 50f, badgePaint)
        } else if (invoice.status == DocumentStatus.PAID) {
            val badgePaint = textPaint(10f, accentColor, bold = true)
            canvas.drawText("STATUS: OPŁACONA", MARGIN_H, y + 50f, badgePaint)
        }

        // Right-aligned dates
        val rightX = PAGE_WIDTH - MARGIN_H
        val labelPaint = textPaint(8.5f, textSecondary, align = Paint.Align.RIGHT)
        val valPaint = textPaint(9.5f, textPrimary, bold = true, align = Paint.Align.RIGHT)

        var dy = y + 4f
        if (invoice.issueCity.isNotBlank()) {
            canvas.drawText("Miejsce wystawienia: ${invoice.issueCity}", rightX, dy, labelPaint)
            dy += 14f
        }
        canvas.drawText("Data wystawienia:", rightX - 68f, dy, labelPaint)
        canvas.drawText(PolishFormatters.formatDate(invoice.issueDateEpochDay), rightX, dy, valPaint)
        dy += 14f

        canvas.drawText("Data sprzedaży:", rightX - 68f, dy, labelPaint)
        canvas.drawText(PolishFormatters.formatDate(invoice.saleDateEpochDay), rightX, dy, valPaint)
        dy += 14f

        canvas.drawText("Termin płatności:", rightX - 68f, dy, labelPaint)
        canvas.drawText(PolishFormatters.formatDate(invoice.dueDateEpochDay), rightX, dy, valPaint)

        return maxOf(y + 56f, dy + 8f)
    }

    private fun drawParties(canvas: Canvas, invoice: InvoiceEntity, startY: Float): Float {
        val gap = 14f
        val boxWidth = (CONTENT_WIDTH - gap) / 2f
        val leftX = MARGIN_H
        val rightX = MARGIN_H + boxWidth + gap

        val sellerText = buildString {
            append(invoice.sellerName)
            if (invoice.sellerAlias.isNotBlank()) {
                append("\n${invoice.sellerAlias}")
            }
            if (invoice.sellerAddress.isNotBlank()) {
                append("\n${invoice.sellerAddress}")
            }
            if (invoice.sellerNipOrPesel.isNotBlank()) {
                append("\nNIP/PESEL: ${invoice.sellerNipOrPesel}")
            }
            if (invoice.sellerPhone.isNotBlank()) {
                append("\nTel.: ${invoice.sellerPhone}")
            }
            if (invoice.sellerEmail.isNotBlank()) {
                append("\nE-mail: ${invoice.sellerEmail}")
            }
            append("\n(Działalność nierejestrowana)")
        }

        val buyerText = buildString {
            append(invoice.buyerName)
            if (invoice.buyerAddress.isNotBlank()) {
                append("\n${invoice.buyerAddress}")
            }
            if (invoice.buyerNip.isNotBlank()) {
                append("\nNIP: ${invoice.buyerNip}")
            }
        }

        val innerWidth = (boxWidth - 18f).toInt()
        val sellerLayout = buildStaticLayout(sellerText, 9f, textPrimary, innerWidth)
        val buyerLayout = buildStaticLayout(buyerText, 9f, textPrimary, innerWidth)
        val boxHeight = maxOf(sellerLayout.height, buyerLayout.height) + 32f

        val bgPaint = Paint().apply { color = Color.rgb(250, 251, 252) }
        val strokePaint = Paint().apply {
            color = borderGray
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val leftRect = RectF(leftX, startY, leftX + boxWidth, startY + boxHeight)
        val rightRect = RectF(rightX, startY, rightX + boxWidth, startY + boxHeight)
        canvas.drawRoundRect(leftRect, 4f, 4f, bgPaint)
        canvas.drawRoundRect(leftRect, 4f, 4f, strokePaint)
        canvas.drawRoundRect(rightRect, 4f, 4f, bgPaint)
        canvas.drawRoundRect(rightRect, 4f, 4f, strokePaint)

        val sectionPaint = textPaint(8f, accentColor, bold = true)
        canvas.drawText("SPRZEDAWCA", leftX + 9f, startY + 15f, sectionPaint)
        canvas.drawText("NABYWCA", rightX + 9f, startY + 15f, sectionPaint)

        canvas.save()
        canvas.translate(leftX + 9f, startY + 22f)
        sellerLayout.draw(canvas)
        canvas.restore()

        canvas.save()
        canvas.translate(rightX + 9f, startY + 22f)
        buyerLayout.draw(canvas)
        canvas.restore()

        return startY + boxHeight
    }

    // Column widths summing to CONTENT_WIDTH (519f)
    private val colLp = 28f
    private val colName = 247f
    private val colUnit = 42f
    private val colQty = 52f
    private val colPrice = 74f
    private val colTotal = 76f

    private fun drawTableHeader(canvas: Canvas, startY: Float): Float {
        val h = 24f
        val bgPaint = Paint().apply { color = tableHeaderBg }
        val linePaint = Paint().apply {
            color = borderGray
            strokeWidth = 0.8f
        }
        canvas.drawRect(MARGIN_H, startY, PAGE_WIDTH - MARGIN_H, startY + h, bgPaint)
        canvas.drawLine(MARGIN_H, startY, PAGE_WIDTH - MARGIN_H, startY, linePaint)
        canvas.drawLine(MARGIN_H, startY + h, PAGE_WIDTH - MARGIN_H, startY + h, linePaint)

        val pLeft = textPaint(8.5f, textPrimary, bold = true)
        val pRight = textPaint(8.5f, textPrimary, bold = true, align = Paint.Align.RIGHT)
        val pCenter = textPaint(8.5f, textPrimary, bold = true, align = Paint.Align.CENTER)

        val textY = startY + 15f
        var x = MARGIN_H
        canvas.drawText("Lp.", x + colLp / 2f, textY, pCenter)
        x += colLp
        canvas.drawText("Nazwa towaru lub usługi", x + 6f, textY, pLeft)
        x += colName
        canvas.drawText("J.m.", x + colUnit / 2f, textY, pCenter)
        x += colUnit
        canvas.drawText("Ilość", x + colQty - 6f, textY, pRight)
        x += colQty
        canvas.drawText("Cena jedn.", x + colPrice - 6f, textY, pRight)
        x += colPrice
        canvas.drawText("Wartość", x + colTotal - 6f, textY, pRight)

        return startY + h
    }

    private fun measureItemRowHeight(item: InvoiceItemEntity): Float {
        val layout = buildStaticLayout(item.name, 9f, textPrimary, (colName - 12f).toInt())
        return maxOf(24f, layout.height + 12f)
    }

    private fun drawItemRow(
        canvas: Canvas,
        item: InvoiceItemEntity,
        startY: Float,
        rowHeight: Float
    ): Float {
        val linePaint = Paint().apply {
            color = borderGray
            strokeWidth = 0.6f
        }
        val pLeft = textPaint(9f, textPrimary)
        val pCenter = textPaint(9f, textSecondary, align = Paint.Align.CENTER)
        val pRight = textPaint(9f, textPrimary, align = Paint.Align.RIGHT)
        val pRightBold = textPaint(9f, textPrimary, bold = true, align = Paint.Align.RIGHT)

        val singleLineY = startY + 15f
        var x = MARGIN_H
        canvas.drawText(item.position.toString(), x + colLp / 2f, singleLineY, pCenter)
        x += colLp

        val nameLayout = buildStaticLayout(item.name, 9f, textPrimary, (colName - 12f).toInt())
        canvas.save()
        canvas.translate(x + 6f, startY + 6f)
        nameLayout.draw(canvas)
        canvas.restore()
        x += colName

        canvas.drawText(item.unit, x + colUnit / 2f, singleLineY, pCenter)
        x += colUnit
        canvas.drawText(PolishFormatters.formatQuantity(item.quantity), x + colQty - 6f, singleLineY, pRight)
        x += colQty
        canvas.drawText(PolishFormatters.formatGrosze(item.unitPriceGrosze, withCurrency = false), x + colPrice - 6f, singleLineY, pRight)
        x += colPrice
        canvas.drawText(PolishFormatters.formatGrosze(item.totalGrosze, withCurrency = false), x + colTotal - 6f, singleLineY, pRightBold)

        canvas.drawLine(MARGIN_H, startY + rowHeight, PAGE_WIDTH - MARGIN_H, startY + rowHeight, linePaint)
        return startY + rowHeight
    }

    private fun measureSummaryHeight(invoice: InvoiceEntity): Float {
        var h = 115f
        if (invoice.sellerBankAccount.isNotBlank()) h += 24f
        if (invoice.vatExemptionBasis.isNotBlank()) h += 28f
        if (invoice.notes.isNotBlank()) h += 32f
        return h
    }

    private fun drawSummary(canvas: Canvas, invoice: InvoiceEntity, startY: Float): Float {
        var y = startY

        // Total box on the right
        val totalBoxWidth = 230f
        val totalBoxX = PAGE_WIDTH - MARGIN_H - totalBoxWidth
        val totalBoxRect = RectF(totalBoxX, y, PAGE_WIDTH - MARGIN_H, y + 36f)
        val fillPaint = Paint().apply { color = accentLight }
        val strokePaint = Paint().apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(totalBoxRect, 4f, 4f, fillPaint)
        canvas.drawRoundRect(totalBoxRect, 4f, 4f, strokePaint)

        canvas.drawText("RAZEM DO ZAPŁATY", totalBoxX + 10f, y + 22f, textPaint(9.5f, accentColor, bold = true))
        canvas.drawText(
            PolishFormatters.formatGrosze(invoice.totalGrosze),
            PAGE_WIDTH - MARGIN_H - 10f,
            y + 23f,
            textPaint(13f, accentColor, bold = true, align = Paint.Align.RIGHT)
        )

        // Left side: payment method & amount in words
        val leftMaxW = (totalBoxX - MARGIN_H - 14f).toInt()
        val labelPaint = textPaint(8.5f, textSecondary)
        val valPaint = textPaint(9f, textPrimary, bold = true)
        canvas.drawText("Sposób płatności: ", MARGIN_H, y + 14f, labelPaint)
        canvas.drawText(invoice.paymentMethod.labelPl, MARGIN_H + 80f, y + 14f, valPaint)

        val words = AmountInWordsPl.toWords(invoice.totalGrosze)
        val wordsLayout = buildStaticLayout("Słownie: $words", 8.5f, textSecondary, leftMaxW)
        canvas.save()
        canvas.translate(MARGIN_H, y + 22f)
        wordsLayout.draw(canvas)
        canvas.restore()

        y += maxOf(46f, 24f + wordsLayout.height + 10f)

        if (invoice.sellerBankAccount.isNotBlank()) {
            val bankText = buildString {
                append("Nr konta do przelewu: ${invoice.sellerBankAccount}")
                if (invoice.sellerBankName.isNotBlank()) append(" (${invoice.sellerBankName})")
            }
            canvas.drawText(bankText, MARGIN_H, y + 12f, textPaint(9f, textPrimary, bold = true))
            y += 20f
        }

        if (invoice.vatExemptionBasis.isNotBlank()) {
            val vatLayout = buildStaticLayout(
                "Podstawa zwolnienia z VAT: ${invoice.vatExemptionBasis}",
                8.5f,
                textSecondary,
                CONTENT_WIDTH.toInt()
            )
            canvas.save()
            canvas.translate(MARGIN_H, y + 4f)
            vatLayout.draw(canvas)
            canvas.restore()
            y += vatLayout.height + 10f
        }

        val dnNote = "Dokument wystawiony w ramach działalności nierejestrowanej (art. 5 ustawy Prawo przedsiębiorców) – bez wpisu do CEIDG oraz numeru REGON."
        val dnLayout = buildStaticLayout(dnNote, 8f, textSecondary, CONTENT_WIDTH.toInt())
        canvas.save()
        canvas.translate(MARGIN_H, y + 2f)
        dnLayout.draw(canvas)
        canvas.restore()
        y += dnLayout.height + 10f

        if (invoice.notes.isNotBlank()) {
            val notesLayout = buildStaticLayout("Uwagi: ${invoice.notes}", 8.5f, textPrimary, CONTENT_WIDTH.toInt())
            canvas.save()
            canvas.translate(MARGIN_H, y + 2f)
            notesLayout.draw(canvas)
            canvas.restore()
            y += notesLayout.height + 8f
        }

        return y
    }

    private fun drawSignatures(canvas: Canvas, startY: Float) {
        val linePaint = Paint().apply {
            color = borderGray
            strokeWidth = 0.8f
        }
        val sigWidth = 185f
        val leftStart = MARGIN_H
        val rightStart = PAGE_WIDTH - MARGIN_H - sigWidth

        canvas.drawLine(leftStart, startY + 26f, leftStart + sigWidth, startY + 26f, linePaint)
        canvas.drawLine(rightStart, startY + 26f, rightStart + sigWidth, startY + 26f, linePaint)

        val sigPaint = textPaint(7.5f, textSecondary, align = Paint.Align.CENTER)
        canvas.drawText(
            "Podpis osoby upoważnionej do wystawienia",
            leftStart + sigWidth / 2f,
            startY + 38f,
            sigPaint
        )
        canvas.drawText(
            "Podpis osoby upoważnionej do odbioru",
            rightStart + sigWidth / 2f,
            startY + 38f,
            sigPaint
        )
    }

    private fun drawPageNumber(canvas: Canvas, pageNum: Int) {
        val paint = textPaint(8f, textSecondary, align = Paint.Align.RIGHT)
        canvas.drawText("Strona $pageNum", PAGE_WIDTH - MARGIN_H, PAGE_HEIGHT - 20f, paint)
    }

    private fun textPaint(
        sizeSp: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizeSp
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align
        }
    }

    private fun buildStaticLayout(
        text: String,
        sizeSp: Float,
        color: Int,
        width: Int
    ): StaticLayout {
        val paint = textPaint(sizeSp, color)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1f)
            .setIncludePad(false)
            .build()
    }
}
