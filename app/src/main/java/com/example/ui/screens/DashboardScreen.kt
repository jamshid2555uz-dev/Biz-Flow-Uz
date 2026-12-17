package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.OrderStatus
import com.example.data.model.TransactionType
import com.example.data.sync.SyncStatus
import com.example.i18n.LocalStrings
import com.example.i18n.formatMoney
import com.example.i18n.formatShortDate
import com.example.i18n.orderStatusLabel
import com.example.ui.components.CashflowBarChart
import com.example.ui.components.DailyBarPoint
import com.example.ui.components.HeroProfitCard
import com.example.ui.components.KpiMetricCard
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

@Composable
fun DashboardScreen(
    businessName: String,
    currency: CurrencyCode,
    syncStatus: SyncStatus,
    orders: List<OrderEntity>,
    transactions: List<TransactionEntity>,
    products: List<ProductEntity>,
    customers: List<CustomerEntity>,
    tasks: List<TaskEntity>,
    onSyncClick: () -> Unit,
    onNavigateOrders: () -> Unit,
    onNavigateFinance: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onNavigateInventory: () -> Unit,
    onNavigateTasks: () -> Unit,
    onNavigateReports: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    val strings = LocalStrings.current

    val totalIncome = remember(transactions) {
        transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    }
    val totalExpense = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
    }
    val netProfit = totalIncome - totalExpense
    val activeOrdersCount = remember(orders) {
        orders.count { it.status == OrderStatus.NEW.name || it.status == OrderStatus.IN_PROGRESS.name }
    }
    val receivableDebt = remember(transactions) {
        transactions.filter { it.type == TransactionType.DEBT_GIVEN.name && !it.settled }.sumOf { it.amount }
    }
    val lowStockCount = remember(products) {
        products.count { it.stockQty <= it.lowStockThreshold }
    }
    val openTasksCount = remember(tasks) {
        tasks.count { !it.completed }
    }

    val last7Days = remember(transactions) {
        val dayFormat = SimpleDateFormat("dd", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        (0..6).map { offset ->
            val start = cal.timeInMillis
            val end = start + 86_400_000L
            val inc = transactions.filter {
                it.type == TransactionType.INCOME.name && it.transactionDateMillis in start until end
            }.sumOf { it.amount }.toFloat()
            val exp = transactions.filter {
                it.type == TransactionType.EXPENSE.name && it.transactionDateMillis in start until end
            }.sumOf { it.amount }.toFloat()
            val label = dayFormat.format(Date(start))
            cal.add(Calendar.DAY_OF_YEAR, 1)
            DailyBarPoint(label = label, income = inc, expense = exp)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HeroProfitCard(
                businessName = businessName,
                profitText = formatMoney(netProfit, currency),
                incomeText = formatMoney(totalIncome, currency),
                expenseText = formatMoney(totalExpense, currency),
                syncStatus = syncStatus,
                onSyncClick = onSyncClick
            )
        }

        // KPI Grid (2 rows x 2 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        title = strings.activeOrders,
                        value = activeOrdersCount.toString(),
                        subtitle = "${orders.size} ${strings.all.lowercase()}",
                        icon = Icons.Rounded.ReceiptLong,
                        accentColor = ChampagneGold,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateOrders)
                            .testTag("kpi_orders")
                    )
                    KpiMetricCard(
                        title = strings.receivableDebt,
                        value = formatMoney(receivableDebt, currency),
                        subtitle = "${customers.size} ${strings.navCustomers.lowercase()}",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accentColor = AzureInfo,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateFinance)
                            .testTag("kpi_debt")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        title = strings.lowStockAlerts,
                        value = lowStockCount.toString(),
                        subtitle = "${products.size} ${strings.navInventory.lowercase()}",
                        icon = Icons.Rounded.WarningAmber,
                        accentColor = if (lowStockCount > 0) AmberWarning else EmeraldProfit,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateInventory)
                            .testTag("kpi_inventory")
                    )
                    KpiMetricCard(
                        title = strings.upcomingTasks,
                        value = openTasksCount.toString(),
                        subtitle = "${tasks.size} ${strings.navTasks.lowercase()}",
                        icon = Icons.Rounded.TaskAlt,
                        accentColor = EmeraldProfit,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateTasks)
                            .testTag("kpi_tasks")
                    )
                }
            }
        }

        // Quick Actions strip across modules
        item {
            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickModuleChip(Icons.Rounded.AddShoppingCart, strings.navOrders, ChampagneGold, onNavigateOrders, "quick_orders")
                }
                item {
                    QuickModuleChip(Icons.Rounded.PersonAdd, strings.navCustomers, AzureInfo, onNavigateCustomers, "quick_customers")
                }
                item {
                    QuickModuleChip(Icons.Rounded.Inventory2, strings.navInventory, EmeraldProfit, onNavigateInventory, "quick_inventory")
                }
                item {
                    QuickModuleChip(Icons.Rounded.AddTask, strings.navTasks, AmberWarning, onNavigateTasks, "quick_tasks")
                }
                item {
                    QuickModuleChip(Icons.Rounded.Assessment, strings.navReports, ChampagneGold, onNavigateReports, "quick_reports")
                }
                item {
                    QuickModuleChip(Icons.Rounded.Settings, strings.navSettings, MaterialTheme.colorScheme.onSurfaceVariant, onNavigateSettings, "quick_settings")
                }
            }
        }

        // 7-Day Cashflow Chart
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.cashflow7Days,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    CashflowBarChart(points = last7Days)
                }
            }
        }

        // Recent Orders preview
        if (orders.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentOrders,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        onClick = onNavigateOrders,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = strings.all,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            items(orders.take(4), key = { it.id }) { order ->
                val status = OrderStatus.fromRaw(order.status)
                val statusColor = when (status) {
                    OrderStatus.NEW -> AzureInfo
                    OrderStatus.IN_PROGRESS -> AmberWarning
                    OrderStatus.COMPLETED -> EmeraldProfit
                    OrderStatus.CANCELLED -> CrimsonExpense
                }
                Card(
                    onClick = onNavigateOrders,
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${order.orderNumber} • ${order.customerName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${order.itemsSummary} • ${formatShortDate(order.createdAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatMoney(order.totalAmount, currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPill(label = strings.orderStatusLabel(status), color = statusColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickModuleChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
