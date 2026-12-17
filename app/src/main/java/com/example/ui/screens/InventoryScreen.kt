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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.local.ProductEntity
import com.example.data.model.CurrencyCode
import com.example.i18n.LocalStrings
import com.example.i18n.formatMoney
import com.example.ui.components.BizSearchBar
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.EmeraldProfit

@Composable
fun InventoryScreen(
    products: List<ProductEntity>,
    currency: CurrencyCode,
    onSaveProduct: (
        id: String?,
        name: String,
        sku: String,
        category: String,
        unit: String,
        costPrice: Double,
        sellPrice: Double,
        stockQty: Long,
        lowStockThreshold: Long
    ) -> Unit,
    onAdjustStock: (String, Long) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    val strings = LocalStrings.current
    var search by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProductEntity?>(null) }

    val filtered = remember(products, search) {
        if (search.isBlank()) products
        else products.filter {
            it.name.contains(search, ignoreCase = true) ||
                it.sku.contains(search, ignoreCase = true) ||
                it.category.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showForm = true
                },
                containerColor = ChampagneGold,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.newProduct)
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
                modifier = Modifier.testTag("inventory_search")
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyModuleState(
                    icon = Icons.Rounded.Inventory2,
                    title = strings.noInventoryTitle,
                    subtitle = strings.noInventoryHint
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        val lowStock = prod.stockQty <= prod.lowStockThreshold
                        val margin = (prod.sellPrice - prod.costPrice).coerceAtLeast(0.0)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (lowStock) AmberWarning.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val meta = listOf(prod.sku, prod.category)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (lowStock) {
                                        StatusPill(strings.lowStockBadge, AmberWarning)
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "${strings.sellPriceLabel}: ${formatMoney(prod.sellPrice, currency)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${strings.costPriceLabel}: ${formatMoney(prod.costPrice, currency)} • ${strings.marginLabel}: ${formatMoney(margin, currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldProfit
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onAdjustStock(prod.id, -1L) }) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "-")
                                        }
                                        Text(
                                            text = "${prod.stockQty} ${prod.unit}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        IconButton(onClick = { onAdjustStock(prod.id, 1L) }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "+")
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editing = prod
                                            showForm = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                        }
                                        IconButton(onClick = { onDeleteProduct(prod.id) }) {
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
        var name by remember { mutableStateOf(editing?.name ?: "") }
        var sku by remember { mutableStateOf(editing?.sku ?: "") }
        var category by remember { mutableStateOf(editing?.category ?: "") }
        var unit by remember { mutableStateOf(editing?.unit ?: "pcs") }
        var costText by remember { mutableStateOf(if ((editing?.costPrice ?: 0.0) > 0) editing?.costPrice.toString() else "") }
        var sellText by remember { mutableStateOf(if ((editing?.sellPrice ?: 0.0) > 0) editing?.sellPrice.toString() else "") }
        var qtyText by remember { mutableStateOf(editing?.stockQty?.toString() ?: "0") }
        var thresholdText by remember { mutableStateOf(editing?.lowStockThreshold?.toString() ?: "5") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) strings.newProduct else strings.edit) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        label = { Text("${strings.nameLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sku,
                            onValueChange = { sku = it },
                            label = { Text(strings.skuLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text(strings.unitLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(strings.categoryLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = costText,
                            onValueChange = { costText = it },
                            label = { Text(strings.costPriceLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sellText,
                            onValueChange = { sellText = it },
                            label = { Text(strings.sellPriceLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_sell_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text(strings.stockQtyLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = thresholdText,
                            onValueChange = { thresholdText = it },
                            label = { Text(strings.lowStockThresholdLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            error = strings.validationRequired
                        } else {
                            onSaveProduct(
                                editing?.id, name, sku, category, unit.ifBlank { "pcs" },
                                costText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                sellText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                qtyText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                                thresholdText.toLongOrNull()?.coerceAtLeast(0L) ?: 5L
                            )
                            showForm = false
                        }
                    },
                    modifier = Modifier.testTag("save_product_button")
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text(strings.cancel) }
            }
        )
    }
}
