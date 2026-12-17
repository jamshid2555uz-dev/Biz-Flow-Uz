package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.i18n.LocalStrings
import com.example.i18n.formatMoney
import com.example.i18n.formatShortDate
import com.example.i18n.orderStatusLabel
import com.example.i18n.paymentMethodLabel
import com.example.ui.components.BizSearchBar
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureInfo
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.EmeraldProfit

@Composable
fun OrdersScreen(
    orders: List<OrderEntity>,
    customers: List<CustomerEntity>,
    products: List<ProductEntity>,
    currency: CurrencyCode,
    onSaveOrder: (
        id: String?,
        orderNumber: String,
        customerId: String,
        customerName: String,
        itemsSummary: String,
        lineItems: List<OrderLineItem>,
        totalAmount: Double,
        paidAmount: Double,
        status: OrderStatus,
        notes: String,
        dueDateMillis: Long
    ) -> Unit,
    onUpdateStatus: (String, OrderStatus) -> Unit,
    onRecordPayment: (String, Double, PaymentMethod) -> Unit,
    onDeleteOrder: (String) -> Unit
) {
    val strings = LocalStrings.current
    var search by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<OrderStatus?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var paymentTarget by remember { mutableStateOf<OrderEntity?>(null) }

    val filtered = remember(orders, search, selectedStatus) {
        orders.filter { ord ->
            val matchesStatus = selectedStatus == null || ord.status == selectedStatus!!.name
            val matchesQuery = search.isBlank() ||
                ord.orderNumber.contains(search, ignoreCase = true) ||
                ord.customerName.contains(search, ignoreCase = true) ||
                ord.itemsSummary.contains(search, ignoreCase = true)
            matchesStatus && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingOrder = null
                    showForm = true
                },
                containerColor = ChampagneGold,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_order_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.newOrder)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            BizSearchBar(
                query = search,
                onQueryChange = { search = it },
                hint = strings.searchHint,
                modifier = Modifier.testTag("orders_search")
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text(strings.all) }
                    )
                }
                items(OrderStatus.entries) { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text(strings.orderStatusLabel(status)) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyModuleState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = strings.noOrdersTitle,
                    subtitle = strings.noOrdersHint
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { order ->
                        val status = OrderStatus.fromRaw(order.status)
                        val isLocked = status == OrderStatus.CANCELLED
                        val statusColor = when (status) {
                            OrderStatus.NEW -> AzureInfo
                            OrderStatus.IN_PROGRESS -> AmberWarning
                            OrderStatus.COMPLETED -> EmeraldProfit
                            OrderStatus.CANCELLED -> CrimsonExpense
                        }
                        val balance = (order.totalAmount - order.paidAmount).coerceAtLeast(0.0)

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("order_card_${order.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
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
                                            text = formatShortDate(order.createdAtMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(strings.orderStatusLabel(status), statusColor)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = order.itemsSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.totalAmount}: ${formatMoney(order.totalAmount, currency)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${strings.paidAmount}: ${formatMoney(order.paidAmount, currency)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldProfit
                                    )
                                }
                                if (balance > 0.0 && !isLocked) {
                                    Text(
                                        text = "${strings.unpaidBalance}: ${formatMoney(balance, currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonExpense
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!isLocked && status != OrderStatus.COMPLETED) {
                                            OutlinedButton(
                                                onClick = {
                                                    val next = if (status == OrderStatus.NEW) OrderStatus.IN_PROGRESS else OrderStatus.COMPLETED
                                                    onUpdateStatus(order.id, next)
                                                }
                                            ) {
                                                Text(
                                                    strings.orderStatusLabel(
                                                        if (status == OrderStatus.NEW) OrderStatus.IN_PROGRESS else OrderStatus.COMPLETED
                                                    )
                                                )
                                            }
                                        }
                                        if (!isLocked && balance > 0.0) {
                                            Button(onClick = { paymentTarget = order }) {
                                                Icon(Icons.Rounded.Payments, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text(strings.recordPayment)
                                            }
                                        }
                                    }
                                    Row {
                                        if (!isLocked) {
                                            IconButton(onClick = {
                                                editingOrder = order
                                                showForm = true
                                            }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                            }
                                        }
                                        IconButton(onClick = { onDeleteOrder(order.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = CrimsonExpense)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        OrderFormDialog(
            initial = editingOrder,
            customers = customers,
            products = products,
            currency = currency,
            onDismiss = { showForm = false },
            onSave = { number, custId, custName, summary, lines, total, paid, status, notes ->
                onSaveOrder(
                    editingOrder?.id, number, custId, custName, summary,
                    lines, total, paid, status, notes, editingOrder?.dueDateMillis ?: 0L
                )
                showForm = false
            }
        )
    }

    paymentTarget?.let { target ->
        val balance = (target.totalAmount - target.paidAmount).coerceAtLeast(0.0)
        var payAmount by remember { mutableStateOf(balance.toString()) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        AlertDialog(
            onDismissRequest = { paymentTarget = null },
            title = { Text("${strings.recordPayment} (${target.orderNumber})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = payAmount,
                        onValueChange = { payAmount = it },
                        label = { Text(strings.amountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PaymentMethod.entries) { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(strings.paymentMethodLabel(m)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = payAmount.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onRecordPayment(target.id, amt, method)
                        paymentTarget = null
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { paymentTarget = null }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderFormDialog(
    initial: OrderEntity?,
    customers: List<CustomerEntity>,
    products: List<ProductEntity>,
    currency: CurrencyCode,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, List<OrderLineItem>, Double, Double, OrderStatus, String) -> Unit
) {
    val strings = LocalStrings.current
    var orderNumber by remember { mutableStateOf(initial?.orderNumber ?: "ORD-${(1000..9999).random()}") }
    var selectedCustomerId by remember { mutableStateOf(initial?.customerId ?: "") }
    var customerName by remember { mutableStateOf(initial?.customerName ?: "") }
    var itemsSummary by remember { mutableStateOf(initial?.itemsSummary ?: "") }
    var totalText by remember { mutableStateOf(if ((initial?.totalAmount ?: 0.0) > 0) initial?.totalAmount.toString() else "") }
    var paidText by remember { mutableStateOf(if ((initial?.paidAmount ?: 0.0) > 0) initial?.paidAmount.toString() else "0") }
    var status by remember { mutableStateOf(OrderStatus.fromRaw(initial?.status)) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    var productMenuExpanded by remember { mutableStateOf(false) }
    val pickedLines = remember { mutableStateListOf<OrderLineItem>() }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.newOrder else strings.edit) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = orderNumber,
                    onValueChange = { orderNumber = it },
                    label = { Text(strings.orderNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (customers.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = customerMenuExpanded,
                        onExpandedChange = { customerMenuExpanded = !customerMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it; selectedCustomerId = ""; error = null },
                            label = { Text("${strings.customerName} *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .fillMaxWidth()
                                .testTag("order_customer_input")
                        )
                        ExposedDropdownMenu(
                            expanded = customerMenuExpanded,
                            onDismissRequest = { customerMenuExpanded = false }
                        ) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} (${c.phone})") },
                                    onClick = {
                                        selectedCustomerId = c.id
                                        customerName = c.name
                                        customerMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it; error = null },
                        label = { Text("${strings.customerName} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("order_customer_input")
                    )
                }

                if (initial == null && products.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = productMenuExpanded,
                        onExpandedChange = { productMenuExpanded = !productMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.addProductItem) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = productMenuExpanded,
                            onDismissRequest = { productMenuExpanded = false }
                        ) {
                            products.forEach { prod ->
                                DropdownMenuItem(
                                    text = { Text("${prod.name} (${formatMoney(prod.sellPrice, currency)} • ${prod.stockQty} ${prod.unit})") },
                                    onClick = {
                                        pickedLines.add(
                                            OrderLineItem(
                                                productId = prod.id,
                                                productName = prod.name,
                                                quantity = 1L,
                                                unitPrice = prod.sellPrice
                                            )
                                        )
                                        itemsSummary = pickedLines.joinToString(", ") { "${it.quantity}x ${it.productName}" }
                                        totalText = pickedLines.sumOf { it.quantity * it.unitPrice }.toString()
                                        productMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = itemsSummary,
                    onValueChange = { itemsSummary = it; error = null },
                    label = { Text("${strings.itemsSummary} *") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("order_items_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalText,
                        onValueChange = { totalText = it },
                        label = { Text(strings.totalAmount) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("order_total_input")
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it },
                        label = { Text(strings.paidAmount) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OrderStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(strings.orderStatusLabel(st)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (customerName.isBlank() || itemsSummary.isBlank()) {
                        error = strings.validationRequired
                    } else {
                        val total = totalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        val paid = paidText.toDoubleOrNull()?.coerceIn(0.0, total) ?: 0.0
                        onSave(orderNumber, selectedCustomerId, customerName, itemsSummary, pickedLines.toList(), total, paid, status, notes)
                    }
                },
                modifier = Modifier.testTag("save_order_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
