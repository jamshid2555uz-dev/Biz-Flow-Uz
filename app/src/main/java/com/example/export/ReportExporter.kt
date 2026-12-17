package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.TransactionType
import com.example.i18n.Strings
import com.example.i18n.formatMoney
import com.example.i18n.formatShortDate
import java.io.File
import java.io.OutputStream

object ReportExporter {

    fun generateCsvContent(
        orders: List<OrderEntity>,
        transactions: List<TransactionEntity>,
        products: List<ProductEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("=== TRANSACTIONS ===")
        sb.appendLine("Date,Type,Category,Title,Amount,Method,Customer,Settled")
        for (tx in transactions) {
            sb.appendLine(
                listOf(
                    csvCell(formatShortDate(tx.transactionDateMillis)),
                    csvCell(tx.type),
                    csvCell(tx.category),
                    csvCell(tx.title),
                    tx.amount.toString(),
                    csvCell(tx.paymentMethod),
                    csvCell(tx.customerName),
                    tx.settled.toString()
                ).joinToString(",")
            )
        }
        sb.appendLine()
        sb.appendLine("=== ORDERS ===")
        sb.appendLine("OrderNumber,Customer,Items,Total,Paid,Status,Date")
        for (ord in orders) {
            sb.appendLine(
                listOf(
                    csvCell(ord.orderNumber),
                    csvCell(ord.customerName),
                    csvCell(ord.itemsSummary),
                    ord.totalAmount.toString(),
                    ord.paidAmount.toString(),
                    csvCell(ord.status),
                    csvCell(formatShortDate(ord.createdAtMillis))
                ).joinToString(",")
            )
        }
        sb.appendLine()
        sb.appendLine("=== INVENTORY ===")
        sb.appendLine("Name,SKU,Category,Unit,CostPrice,SellPrice,StockQty")
        for (p in products) {
            sb.appendLine(
                listOf(
                    csvCell(p.name),
                    csvCell(p.sku),
                    csvCell(p.category),
                    csvCell(p.unit),
                    p.costPrice.toString(),
                    p.sellPrice.toString(),
                    p.stockQty.toString()
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun writePdfReport(
        outputStream: OutputStream,
        businessName: String,
        currency: CurrencyCode,
        strings: Strings,
        orders: List<OrderEntity>,
        transactions: List<TransactionEntity>,
        products: List<ProductEntity>
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.rgb(11, 19, 43) }
        val goldPaint = Paint().apply {
            color = Color.rgb(212, 175, 55)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val titleWhite = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subWhite = Paint().apply {
            color = Color.rgb(190, 204, 230)
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(11, 19, 43)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 11f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(214, 220, 232)
            strokeWidth = 1f
        }

        // Header banner
        canvas.drawRect(0f, 0f, 595f, 108f, headerBg)
        canvas.drawText(businessName.ifBlank { "Biz Flow" }, 36f, 44f, titleWhite)
        canvas.drawText("BIZ FLOW — ${strings.slogan}", 36f, 66f, goldPaint)
        canvas.drawText(formatShortDate(System.currentTimeMillis()), 36f, 88f, subWhite)

        var y = 140f
        val income = transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val expense = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val profit = income - expense
        val receivable = transactions.filter { it.type == TransactionType.DEBT_GIVEN.name && !it.settled }.sumOf { it.amount }
        val payable = transactions.filter { it.type == TransactionType.DEBT_RECEIVED.name && !it.settled }.sumOf { it.amount }

        canvas.drawText(strings.navReports.uppercase(), 36f, y, sectionPaint)
        y += 22f
        canvas.drawText("${strings.income}: ${formatMoney(income, currency)}", 36f, y, bodyPaint)
        canvas.drawText("${strings.expenses}: ${formatMoney(expense, currency)}", 300f, y, bodyPaint)
        y += 18f
        canvas.drawText("${strings.netProfit}: ${formatMoney(profit, currency)}", 36f, y, bodyPaint)
        canvas.drawText("${strings.navOrders}: ${orders.size}  |  ${strings.navInventory}: ${products.size}", 300f, y, bodyPaint)
        y += 18f
        canvas.drawText("${strings.receivableDebt}: ${formatMoney(receivable, currency)}", 36f, y, bodyPaint)
        canvas.drawText("${strings.payableDebt}: ${formatMoney(payable, currency)}", 300f, y, bodyPaint)

        y += 18f
        canvas.drawLine(36f, y, 559f, y, dividerPaint)
        y += 24f

        canvas.drawText(strings.navFinance.uppercase(), 36f, y, sectionPaint)
        y += 20f
        for (tx in transactions.take(16)) {
            val line = "${formatShortDate(tx.transactionDateMillis)}  •  ${tx.type}  •  ${tx.title.take(28)}  •  ${formatMoney(tx.amount, currency)}"
            canvas.drawText(line, 36f, y, bodyPaint)
            y += 16f
            if (y > 760f) break
        }

        if (y < 700f && orders.isNotEmpty()) {
            y += 12f
            canvas.drawLine(36f, y, 559f, y, dividerPaint)
            y += 22f
            canvas.drawText(strings.navOrders.uppercase(), 36f, y, sectionPaint)
            y += 20f
            for (ord in orders.take(10)) {
                val line = "${ord.orderNumber}  •  ${ord.customerName.take(22)}  •  ${ord.status}  •  ${formatMoney(ord.totalAmount, currency)}"
                canvas.drawText(line, 36f, y, bodyPaint)
                y += 16f
                if (y > 800f) break
            }
        }

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    fun shareExportFile(context: Context, fileName: String, mimeType: String, writer: (OutputStream) -> Unit) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.outputStream().use(writer)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, fileName))
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
