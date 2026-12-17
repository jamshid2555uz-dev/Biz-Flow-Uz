package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DocumentEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.DocumentCategory
import com.example.data.model.TransactionType
import com.example.export.ReportExporter
import com.example.i18n.LocalStrings
import com.example.i18n.documentCategoryLabel
import com.example.i18n.formatMoney
import com.example.i18n.formatShortDate
import com.example.ui.components.CashflowBarChart
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DailyBarPoint
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.ProfitTrendChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureInfo
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.EmeraldProfit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ReportPeriod { DAYS_7, DAYS_30, ALL }

@Composable
fun ReportsScreen(
    businessName: String,
    currency: CurrencyCode,
    orders: List<OrderEntity>,
    transactions: List<TransactionEntity>,
    products: List<ProductEntity>,
    documents: List<DocumentEntity>,
    onUploadDocument: (Uri, String, String, Long, DocumentCategory) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var period by remember { mutableStateOf(ReportPeriod.DAYS_30) }
    var docCategory by remember { mutableStateOf(DocumentCategory.RECEIPT) }

    val cutoffMillis = remember(period) {
        val now = System.currentTimeMillis()
        when (period) {
            ReportPeriod.DAYS_7 -> now - 7L * 86_400_000L
            ReportPeriod.DAYS_30 -> now - 30L * 86_400_000L
            ReportPeriod.ALL -> 0L
        }
    }

    val scopedTx = remember(transactions, cutoffMillis) {
        transactions.filter { it.transactionDateMillis >= cutoffMillis }
    }
    val scopedOrders = remember(orders, cutoffMillis) {
        orders.filter { it.createdAtMillis >= cutoffMillis }
    }

    val income = remember(scopedTx) { scopedTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount } }
    val expense = remember(scopedTx) { scopedTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount } }
    val profit = income - expense
    val marginPct = if (income > 0.0) ((profit / income) * 100).toInt() else 0

    val categorySlices = remember(scopedTx) {
        scopedTx.groupBy { it.category.ifBlank { "General" } }
            .map { (cat, list) -> cat to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
            .take(5)
    }

    val chartPoints = remember(scopedTx) {
        val dayFmt = SimpleDateFormat("dd", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        (0..6).map {
            val start = cal.timeInMillis
            val end = start + 86_400_000L
            val inc = scopedTx.filter { t -> t.type == TransactionType.INCOME.name && t.transactionDateMillis in start until end }.sumOf { t -> t.amount }.toFloat()
            val exp = scopedTx.filter { t -> t.type == TransactionType.EXPENSE.name && t.transactionDateMillis in start until end }.sumOf { t -> t.amount }.toFloat()
            val label = dayFmt.format(Date(start))
            cal.add(Calendar.DAY_OF_YEAR, 1)
            DailyBarPoint(label, inc, exp)
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(ReportExporter.generateCsvContent(scopedOrders, scopedTx, products).toByteArray(Charsets.UTF_8))
                }
                onNotify(strings.exportSuccess)
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ReportExporter.writePdfReport(out, businessName, currency, strings, scopedOrders, scopedTx, products)
                }
                onNotify(strings.exportSuccess)
            }
        }
    }

    val pickDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            var name = "document_${System.currentTimeMillis()}"
            var size = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
            onUploadDocument(uri, name, mime, size, docCategory)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = period == ReportPeriod.DAYS_7,
                    onClick = { period = ReportPeriod.DAYS_7 },
                    label = { Text(strings.period7D) }
                )
                FilterChip(
                    selected = period == ReportPeriod.DAYS_30,
                    onClick = { period = ReportPeriod.DAYS_30 },
                    label = { Text(strings.period30D) }
                )
                FilterChip(
                    selected = period == ReportPeriod.ALL,
                    onClick = { period = ReportPeriod.ALL },
                    label = { Text(strings.periodAll) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = strings.netProfit,
                    value = formatMoney(profit, currency),
                    icon = Icons.Rounded.TableChart,
                    accentColor = ChampagneGold,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = strings.profitMargin,
                    value = "$marginPct%",
                    icon = Icons.Rounded.PictureAsPdf,
                    accentColor = if (marginPct >= 0) EmeraldProfit else CrimsonExpense,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.cashflow7Days, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    CashflowBarChart(points = chartPoints)
                    Spacer(Modifier.height(14.dp))
                    Text(strings.netProfit, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    ProfitTrendChart(values = chartPoints.map { it.income - it.expense })
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.categoryBreakdown, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))
                    CategoryDonutChart(
                        slices = categorySlices,
                        colors = listOf(ChampagneGold, EmeraldProfit, AzureInfo, AmberWarning, CrimsonExpense)
                    )
                }
            }
        }

        // Export Actions (CSV + PDF + Share)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { saveCsvLauncher.launch("bizflow_report.csv") },
                    modifier = Modifier.weight(1f).testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.exportCsv)
                }
                Button(
                    onClick = { savePdfLauncher.launch("bizflow_report.pdf") },
                    modifier = Modifier.weight(1f).testTag("export_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.exportPdf)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    ReportExporter.shareExportFile(context, "bizflow_report.pdf", "application/pdf") { out ->
                        ReportExporter.writePdfReport(out, businessName, currency, strings, scopedOrders, scopedTx, products)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("share_report_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.shareReport)
            }
        }

        // Cloud Documents Vault (Firebase Storage)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.cloudDocumentsVault, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DocumentCategory.entries) { cat ->
                            FilterChip(
                                selected = docCategory == cat,
                                onClick = { docCategory = cat },
                                label = { Text(strings.documentCategoryLabel(cat)) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { pickDocumentLauncher.launch(arrayOf("image/*", "application/pdf", "text/*")) },
                        modifier = Modifier.fillMaxWidth().testTag("upload_document_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.uploadDocument)
                    }
                    if (documents.isEmpty()) {
                        Text(
                            text = strings.noDocumentsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(documents, key = { it.id }) { doc ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = ChampagneGold)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.fileName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${strings.documentCategoryLabel(DocumentCategory.fromRaw(doc.category))} • ${formatShortDate(doc.createdAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (doc.uploaded) {
                        StatusPill("Cloud", EmeraldProfit)
                        Spacer(Modifier.width(4.dp))
                    } else {
                        StatusPill("Local", AmberWarning)
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(onClick = { onDeleteDocument(doc.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = CrimsonExpense)
                    }
                }
            }
        }
    }
}
