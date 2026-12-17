package com.rainsunkist.vouchermaker.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import com.rainsunkist.vouchermaker.ui.UiState
import com.rainsunkist.vouchermaker.util.formatMoney
import com.rainsunkist.vouchermaker.util.formatQty
import com.rainsunkist.vouchermaker.util.parseMoney
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Voucher ကို Android Canvas ဖြင့် တိုက်ရိုက် ပုံဆွဲသည်။
 * ComposeView ကို window မတွဲဘဲ offscreen render လုပ်ရာတွင်
 * "not attached to a window" error ဖြစ်ခဲ့သဖြင့် native Canvas သို့ ပြောင်းထားသည်။
 */
object VoucherImageRenderer {

    private const val WIDTH = 1080
    private const val OUTER = 36f
    private const val CARD_PAD = 36f
    private const val CELL_PAD_H = 8
    private const val CELL_PAD_V = 12

    private const val INK = 0xFF141414.toInt()
    private const val LINE = 0xFFCCCCCC.toInt()
    private const val TOTAL_LINE = 0xFF444444.toInt()

    private data class TableRow(val layouts: List<StaticLayout?>, val height: Int)

    fun render(state: UiState): Bitmap {
        val draft = state.draft
        val theme = parseColor(state.app.themeColor, 0xFFE87524.toInt())
        val wm = state.app.watermark

        val contentLeft = OUTER + CARD_PAD
        val contentRight = WIDTH - OUTER - CARD_PAD
        val contentW = (contentRight - contentLeft).toInt()

        val normal = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        fun textPaint(size: Float, color: Int, isBold: Boolean = false, align: Paint.Align = Paint.Align.LEFT): TextPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = if (isBold) bold else normal
                textAlign = align
            }

        val titlePaint = textPaint(76f, theme, isBold = true)
        val subtitlePaint = textPaint(40f, theme)
        val namePaint = textPaint(38f, INK, isBold = true)
        val infoPaint = textPaint(34f, INK)
        val invPaint = textPaint(36f, INK, isBold = true)
        val tablePaint = textPaint(28f, INK)
        val tableHeaderPaint = textPaint(28f, Color.WHITE, isBold = true)
        val totalPaint = textPaint(30f, INK)
        val totalBoldPaint = textPaint(30f, INK, isBold = true)
        val footerPaint = textPaint(30f, INK)

        // ---------- header / info layouts ----------
        val logoBmp = decodeLogo(state.app.logoBase64)
        val headerHeight = 132f

        val leftW = (contentW * 0.58f).toInt()
        val rightW = contentW - leftW - 16
        val nameLayout = makeLayout("Name: ${draft.name}", namePaint, leftW)
        val phoneLayout = makeLayout("Phone: ${draft.phone}", infoPaint, leftW)
        val dateLayout = makeLayout("Date: ${draft.date}", infoPaint, rightW, Layout.Alignment.ALIGN_OPPOSITE)
        val invLayout = makeLayout("INV: ${draft.invoiceNo}", invPaint, rightW, Layout.Alignment.ALIGN_OPPOSITE)
        val infoGap = 4
        val leftInfoH = (nameLayout?.height ?: 0) + infoGap + (phoneLayout?.height ?: 0)
        val rightInfoH = (dateLayout?.height ?: 0) + infoGap + (invLayout?.height ?: 0)
        val infoRowH = max(max(leftInfoH, rightInfoH), 56)

        // ---------- table layouts ----------
        val dealerMode = draft.mode == "d"
        val noW = 56
        val qtyW = 112
        val priceW = 144
        val amountW = 172
        val fixedW = noW + qtyW + priceW + amountW
        val flexW = contentW - fixedW
        val custW = if (dealerMode) (flexW * 0.8f / 2.2f).toInt() else 0
        val descW = flexW - custW
        val colWidths = if (dealerMode) {
            listOf(noW, custW, descW, qtyW, priceW, amountW)
        } else {
            listOf(noW, descW, qtyW, priceW, amountW)
        }
        val headerLabels = if (dealerMode) {
            listOf("No", "Customer", "Description", "Qty", "Price", "Amount")
        } else {
            listOf("No", "Description", "Qty", "Price", "Amount")
        }
        val headerLayouts = headerLabels.mapIndexed { c, label ->
            makeLayout(label, tableHeaderPaint, colWidths[c] - CELL_PAD_H * 2)
        }
        val headerTextH = headerLayouts.maxOfOrNull { it?.height ?: 0 } ?: 0
        val headerRowH = max(64, headerTextH + CELL_PAD_V * 2)

        val itemRows = mutableListOf<TableRow>()
        draft.items.forEachIndexed { i, item ->
            val show = item.description.isNotBlank() || item.qtyText.isNotBlank() ||
                item.qty != 0.0 || item.amount > 0L || item.customer.isNotBlank()
            if (show || i < 3) {
                val qtyShow = item.qtyText.ifBlank {
                    if (item.qty != 0.0) formatQty(item.qty) else ""
                }
                val cells = mutableListOf<String>()
                cells.add((i + 1).toString())
                if (dealerMode) cells.add(item.customer)
                cells.add(item.description)
                cells.add(qtyShow)
                cells.add(if (item.price == 0L) "" else formatMoney(item.price))
                cells.add(if (item.amount == 0L) "" else formatMoney(item.amount))
                val layouts = cells.mapIndexed { c, text ->
                    makeLayout(text, tablePaint, colWidths[c] - CELL_PAD_H * 2)
                }
                val maxTextH = layouts.maxOfOrNull { it?.height ?: 0 } ?: 0
                val rowH = max(56, maxTextH + CELL_PAD_V * 2)
                itemRows.add(TableRow(layouts, rowH))
            }
        }

        // ---------- totals ----------
        val total = draft.items.sumOf { it.amount }
        val prev = parseMoney(draft.previousDue)
        val nst = parseMoney(draft.nstDue)
        val bal = total + prev - nst
        val totalLabels = listOf("စုစုပေါင်း", "ယခင်ကျန်ငွေ", "NSTမှ ပေးရန်ကျန်ငွေ", "ပေးရန်ကျန်ငွေ")
        val totalValues = listOf(total, prev, nst, bal)
        val boxW = min(660, contentW)
        val boxX = contentRight - boxW
        val boxPadH = 24
        val valueW = min(250, boxW / 3)
        val labelW = boxW - boxPadH * 2 - valueW - 12
        val totalRows = totalLabels.indices.map { idx ->
            val isBold = idx == totalLabels.lastIndex
            val p = if (isBold) totalBoldPaint else totalPaint
            val label = makeLayout(totalLabels[idx], p, labelW)
            val value = makeLayout(formatMoney(totalValues[idx]), p, valueW, Layout.Alignment.ALIGN_OPPOSITE)
            val h = max(44, max(label?.height ?: 0, value?.height ?: 0) + 20)
            Triple(label, value, h)
        }
        val boxH = totalRows.sumOf { it.third } + 12

        // ---------- footer ----------
        val footerLayout = makeLayout(
            "ယုံကြည်စွာ ဝယ်ယူအားပေးမှုအတွက် ကျေးဇူးအထူးတင်ပါသည်။",
            footerPaint,
            contentW
        )
        val footerH = footerLayout?.height ?: 0

        // ---------- total height ----------
        val headerTop = OUTER + CARD_PAD
        var bodyH = headerHeight + 24f
        bodyH += infoRowH + 24f
        bodyH += headerRowH.toFloat()
        bodyH += itemRows.sumOf { it.height }.toFloat()
        bodyH += 26f + boxH + 26f
        bodyH += footerH.toFloat()
        val totalH = ceil(headerTop + bodyH + CARD_PAD + OUTER).toInt().coerceAtLeast(300)

        val bitmap = Bitmap.createBitmap(WIDTH, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        // ---------- watermark (content နောက်ကွယ်မှာ အရင်ဆွဲ) ----------
        if (wm.enabled) {
            val alpha = ((wm.opacity / 100f).coerceIn(0.01f, 0.2f) * 255f).roundToInt()
            val cx = WIDTH / 2f
            val cy = totalH / 2f
            if (wm.type == "text" || logoBmp == null) {
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = parseColor(wm.textColor, theme)
                    textSize = (wm.size * 2.4f).coerceAtLeast(24f)
                    typeface = bold
                    textAlign = Paint.Align.CENTER
                    this.alpha = alpha
                }
                canvas.save()
                if (wm.position == "diagonal") canvas.rotate(-25f, cx, cy)
                canvas.drawText(wm.text, cx, cy + wmPaint.textSize / 3f, wmPaint)
                canvas.restore()
            } else {
                val size = (wm.size * 4 * 2.2f).roundToInt().coerceIn(80, 520)
                val dst = RectF(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f)
                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.alpha = alpha }
                canvas.save()
                if (wm.position == "diagonal") canvas.rotate(-25f, cx, cy)
                canvas.drawBitmap(logoBmp, null, dst, bmpPaint)
                canvas.restore()
            }
        }

        var y = headerTop

        // ---------- header ----------
        val logoSize = 132f
        var titleX = contentLeft
        if (logoBmp != null) {
            val scale = min(logoSize / logoBmp.width, logoSize / logoBmp.height)
            val dw = logoBmp.width * scale
            val dh = logoBmp.height * scale
            val left = contentLeft + (logoSize - dw) / 2f
            val top = y + (headerHeight - dh) / 2f
            canvas.drawBitmap(logoBmp, null, RectF(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG))
            titleX = contentLeft + logoSize + 24f
        }
        canvas.drawText("VOUCHER", titleX, y + 72f, titlePaint)
        canvas.drawText(if (dealerMode) "Dealer Purchase List" else "Customer Voucher", titleX, y + 120f, subtitlePaint)
        y += headerHeight + 24f

        // ---------- name / date ----------
        drawLayout(canvas, nameLayout, contentLeft.toFloat(), y)
        drawLayout(canvas, phoneLayout, contentLeft.toFloat(), y + (nameLayout?.height ?: 0) + infoGap)
        val rightX = (contentLeft + leftW + 16).toFloat()
        drawLayout(canvas, dateLayout, rightX, y)
        drawLayout(canvas, invLayout, rightX, y + (dateLayout?.height ?: 0) + infoGap)
        y += infoRowH + 24f

        // ---------- table ----------
        val tableBg = Paint().apply { color = theme }
        canvas.drawRect(contentLeft, y, contentRight, y + headerRowH, tableBg)
        drawRowCells(canvas, headerLayouts, colWidths, contentLeft, y, headerRowH)
        y += headerRowH
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LINE
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        itemRows.forEach { row ->
            drawRowCells(canvas, row.layouts, colWidths, contentLeft, y, row.height)
            canvas.drawRect(contentLeft.toFloat(), y, contentRight, y + row.height, linePaint)
            y += row.height
        }

        // ---------- totals ----------
        y += 26f
        val totalBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TOTAL_LINE
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(boxX.toFloat(), y, (boxX + boxW).toFloat(), y + boxH), 14f, 14f, totalBoxPaint)
        var ty = y + 6f
        totalRows.forEach { (label, value, h) ->
            drawLayout(canvas, label, (boxX + boxPadH).toFloat(), ty)
            drawLayout(canvas, value, (boxX + boxW - boxPadH - valueW).toFloat(), ty)
            ty += h
        }
        y += boxH + 26f

        // ---------- footer ----------
        drawLayout(canvas, footerLayout, contentLeft.toFloat(), y)

        // ---------- card border ----------
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(
            RectF(OUTER, OUTER, WIDTH - OUTER, totalH - OUTER),
            22f, 22f, borderPaint
        )

        return bitmap
    }

    private fun drawRowCells(
        canvas: Canvas,
        layouts: List<StaticLayout?>,
        colWidths: List<Int>,
        startX: Float,
        top: Float,
        rowHeight: Int
    ) {
        var x = startX
        layouts.forEachIndexed { i, layout ->
            if (layout != null) {
                canvas.save()
                canvas.translate((x + CELL_PAD_H).toFloat(), top + CELL_PAD_V)
                layout.draw(canvas)
                canvas.restore()
            }
            x += colWidths[i]
        }
    }

    private fun drawLayout(canvas: Canvas, layout: StaticLayout?, x: Float, y: Float) {
        if (layout == null) return
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun makeLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout? {
        if (text.isEmpty()) return null
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(align)
            .setIncludePad(false)
            .setLineSpacing(0f, 1.12f)
            .build()
    }

    private fun parseColor(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex.trim()) }.getOrDefault(fallback)

    private fun decodeLogo(base64: String): Bitmap? = runCatching {
        if (base64.isBlank()) return@runCatching null
        val data = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(data, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}
