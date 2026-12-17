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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.i18n.LocalStrings
import com.example.i18n.formatMoney
import com.example.i18n.formatShortDate
import com.example.i18n.paymentMethodLabel
import com.example.i18n.transactionTypeLabel
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureInfo
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.EmeraldProfit

@Composable
fun FinanceScreen(
    transactions: List<TransactionEntity>,
    customers: List<CustomerEntity>,
    currency: CurrencyCode,
    onSaveTransaction: (
        id: String?,
        type: TransactionType,
        category: String,
        title: String,
        amount: Double,
        paymentMethod: PaymentMethod,
        customerId: String,
        customerName: String,
        settled: Boolean,
        notes: String,
        dateMillis: Long
    ) -> Unit,
    onSettleDebt: (String) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val strings = LocalStrings.current
    var selectedType by remember { mutableStateOf<TransactionType?>(null) }
    var showForm by remember { mutableStateOf(false) }

    val income = remember(transactions) {
        transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    }
    val expense = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
    }
    val openDebts = remember(transactions) {
        transactions.filter {
            (it.type == TransactionType.DEBT_GIVEN.name || it.type == TransactionType.DEBT_RECEIVED.name) && !it.settled
        }.sumOf { it.amount }
    }

    val filtered = remember(transactions, selectedType) {
        if (selectedType == null) transactions
        else transactions.filter { it.type == selectedType!!.name }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = ChampagneGold,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_transaction_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.newTransaction)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = strings.income,
                    value = formatMoney(income, currency),
                    icon = Icons.Rounded.TrendingUp,
                    accentColor = EmeraldProfit,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = strings.expenses,
                    value = formatMoney(expense, currency),
                    icon = Icons.Rounded.TrendingDown,
                    accentColor = CrimsonExpense,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            KpiMetricCard(
                title = "${strings.netProfit}  •  ${strings.unpaidLabel}: ${formatMoney(openDebts, currency)}",
                value = formatMoney(income - expense, currency),
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = ChampagneGold,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        label = { Text(strings.all) }
                    )
                }
                items(TransactionType.entries) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(strings.transactionTypeLabel(type)) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyModuleState(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = strings.noFinanceTitle,
                    subtitle = strings.noFinanceHint
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { tx ->
                        val type = TransactionType.fromRaw(tx.type)
                        val color = when (type) {
                            TransactionType.INCOME -> EmeraldProfit
                            TransactionType.EXPENSE -> CrimsonExpense
                            TransactionType.DEBT_GIVEN -> AzureInfo
                            TransactionType.DEBT_RECEIVED -> AmberWarning
                        }
                        val isDebt = type == TransactionType.DEBT_GIVEN || type == TransactionType.DEBT_RECEIVED

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${tx.category} • ${strings.paymentMethodLabel(PaymentMethod.fromRaw(tx.paymentMethod))} • ${formatShortDate(tx.transactionDateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = (if (type == TransactionType.EXPENSE) "-" else "+") + formatMoney(tx.amount, currency),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = color,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusPill(strings.transactionTypeLabel(type), color)
                                        if (isDebt) {
                                            StatusPill(
                                                label = if (tx.settled) strings.settledLabel else strings.unpaidLabel,
                                                color = if (tx.settled) EmeraldProfit else CrimsonExpense
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isDebt && !tx.settled) {
                                            OutlinedButton(onClick = { onSettleDebt(tx.id) }) {
                                                Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.settleDebt)
                                            }
                                        }
                                        IconButton(onClick = { onDeleteTransaction(tx.id) }) {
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
        var type by remember { mutableStateOf(TransactionType.INCOME) }
        var category by remember { mutableStateOf("Sales") }
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var customerName by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(strings.newTransaction) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TransactionType.entries) { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = {
                                    type = t
                                    category = when (t) {
                                        TransactionType.INCOME -> "Sales"
                                        TransactionType.EXPENSE -> "Operations"
                                        TransactionType.DEBT_GIVEN, TransactionType.DEBT_RECEIVED -> "Debt"
                                    }
                                },
                                label = { Text(strings.transactionTypeLabel(t)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; error = null },
                        label = { Text("${strings.titleLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tx_title_input")
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; error = null },
                        label = { Text("${strings.amountLabel} *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(strings.categoryLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PaymentMethod.entries) { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(strings.paymentMethodLabel(m)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text(strings.customerName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        when {
                            title.isBlank() -> error = strings.validationRequired
                            amt <= 0.0 -> error = strings.validationPositiveAmount
                            else -> {
                                val matchedCustomer = customers.firstOrNull {
                                    it.name.equals(customerName.trim(), ignoreCase = true)
                                }
                                onSaveTransaction(
                                    null, type, category, title, amt, method,
                                    matchedCustomer?.id ?: "", customerName,
                                    type == TransactionType.INCOME || type == TransactionType.EXPENSE,
                                    notes, System.currentTimeMillis()
                                )
                                showForm = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_transaction_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text(strings.cancel) }
            }
        )
    }
}
