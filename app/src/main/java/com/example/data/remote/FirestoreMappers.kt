package com.example.data.remote

import com.example.data.local.CustomerEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyCode
import com.example.data.model.CustomerDto
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentDto
import com.example.data.model.OrderDto
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductDto
import com.example.data.model.SyncState
import com.example.data.model.TaskDto
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionDto
import com.example.data.model.TransactionType
import com.example.data.model.UserProfileDto
import com.google.firebase.firestore.FieldValue

@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.cleanFirestoreMap(): Map<String, Any> =
    filterValues { it != null } as Map<String, Any>

// --- USER PROFILE ---
fun UserProfileEntity.toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "businessName" to businessName.trim().take(80).ifEmpty { "Biz Flow" },
    "ownerName" to ownerName.trim().take(80).ifEmpty { "Owner" },
    "email" to email.trim().take(120),
    "phone" to phone.trim().take(30),
    "currency" to CurrencyCode.fromRaw(currency).name,
    "language" to AppLanguage.fromCode(language).code,
    "themeMode" to ThemeMode.fromRaw(themeMode).name,
    "fcmToken" to fcmToken?.take(512),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun UserProfileEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "businessName" to businessName.trim().take(80).ifEmpty { "Biz Flow" },
    "ownerName" to ownerName.trim().take(80).ifEmpty { "Owner" },
    "email" to email.trim().take(120),
    "phone" to phone.trim().take(30),
    "currency" to CurrencyCode.fromRaw(currency).name,
    "language" to AppLanguage.fromCode(language).code,
    "themeMode" to ThemeMode.fromRaw(themeMode).name,
    "fcmToken" to fcmToken?.take(512),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun UserProfileDto.toEntity(): UserProfileEntity = UserProfileEntity(
    userId = userId.ifBlank { id },
    businessName = businessName,
    ownerName = ownerName,
    email = email,
    phone = phone,
    currency = CurrencyCode.fromRaw(currency).name,
    language = AppLanguage.fromCode(language).code,
    themeMode = ThemeMode.fromRaw(themeMode).name,
    fcmToken = fcmToken,
    syncState = SyncState.SYNCED.name,
    syncedToCloud = true,
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    localUpdatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
)

// --- CUSTOMERS ---
fun CustomerEntity.toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "name" to name.trim().take(100),
    "phone" to phone.trim().take(30),
    "email" to email.trim().take(120),
    "company" to company.trim().take(100),
    "address" to address.trim().take(200),
    "notes" to notes.trim().take(500),
    "totalSpent" to totalSpent.coerceAtLeast(0.0),
    "debtBalance" to debtBalance.coerceAtLeast(0.0),
    "ordersCount" to ordersCount.coerceAtLeast(0L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun CustomerEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "name" to name.trim().take(100),
    "phone" to phone.trim().take(30),
    "email" to email.trim().take(120),
    "company" to company.trim().take(100),
    "address" to address.trim().take(200),
    "notes" to notes.trim().take(500),
    "totalSpent" to totalSpent.coerceAtLeast(0.0),
    "debtBalance" to debtBalance.coerceAtLeast(0.0),
    "ordersCount" to ordersCount.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun CustomerDto.toEntity(): CustomerEntity = CustomerEntity(
    id = id,
    userId = userId,
    name = name,
    phone = phone,
    email = email,
    company = company,
    address = address,
    notes = notes,
    totalSpent = totalSpent,
    debtBalance = debtBalance,
    ordersCount = ordersCount,
    syncState = SyncState.SYNCED.name,
    syncedToCloud = true,
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    localUpdatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
)

// --- PRODUCTS ---
fun ProductEntity.toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "name" to name.trim().take(100),
    "sku" to sku.trim().take(40),
    "category" to category.trim().take(60),
    "unit" to unit.trim().take(20).ifEmpty { "pcs" },
    "costPrice" to costPrice.coerceAtLeast(0.0),
    "sellPrice" to sellPrice.coerceAtLeast(0.0),
    "stockQty" to stockQty.coerceAtLeast(0L),
    "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun ProductEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "name" to name.trim().take(100),
    "sku" to sku.trim().take(40),
    "category" to category.trim().take(60),
    "unit" to unit.trim().take(20).ifEmpty { "pcs" },
    "costPrice" to costPrice.coerceAtLeast(0.0),
    "sellPrice" to sellPrice.coerceAtLeast(0.0),
    "stockQty" to stockQty.coerceAtLeast(0L),
    "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun ProductDto.toEntity(): ProductEntity = ProductEntity(
    id = id,
    userId = userId,
    name = name,
    sku = sku,
    category = category,
    unit = unit,
    costPrice = costPrice,
    sellPrice = sellPrice,
    stockQty = stockQty,
    lowStockThreshold = lowStockThreshold,
    syncState = SyncState.SYNCED.name,
    syncedToCloud = true,
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    localUpdatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
)

// --- ORDERS ---
fun OrderEntity.toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "orderNumber" to orderNumber.trim().take(30),
    "customerId" to customerId.take(128),
    "customerName" to customerName.trim().take(100),
    "itemsSummary" to itemsSummary.trim().take(500),
    "itemsJson" to itemsJson.take(4000),
    "totalAmount" to totalAmount.coerceAtLeast(0.0),
    "paidAmount" to paidAmount.coerceAtLeast(0.0),
    "status" to OrderStatus.fromRaw(status).name,
    "notes" to notes.trim().take(500),
    "dueDateMillis" to dueDateMillis,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun OrderEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "orderNumber" to orderNumber.trim().take(30),
    "customerId" to customerId.take(128),
    "customerName" to customerName.trim().take(100),
    "itemsSummary" to itemsSummary.trim().take(500),
    "itemsJson" to itemsJson.take(4000),
    "totalAmount" to totalAmount.coerceAtLeast(0.0),
    "paidAmount" to paidAmount.coerceAtLeast(0.0),
    "status" to OrderStatus.fromRaw(status).name,
    "notes" to notes.trim().take(500),
    "dueDateMillis" to dueDateMillis,
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun OrderDto.toEntity(): OrderEntity = OrderEntity(
    id = id,
    userId = userId,
    orderNumber = orderNumber,
    customerId = customerId,
    customerName = customerName,
    itemsSummary = itemsSummary,
    itemsJson = itemsJson,
    totalAmount = totalAmount,
    paidAmount = paidAmount,
    status = OrderStatus.fromRaw(status).name,
    notes = notes,
    dueDateMillis = dueDateMillis,
    syncState = SyncState.SYNCED.name,
    syncedToCloud = true,
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    localUpdatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
)

// --- TRANSACTIONS ---
fun TransactionEntity.toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "type" to TransactionType.fromRaw(type).name,
    "category" to category.trim().take(60).ifEmpty { "General" },
    "title" to title.trim().take(120),
    "amount" to amount.coerceAtLeast(0.01),
    "paymentMethod" to PaymentMethod.fromRaw(paymentMethod).name,
    "customerId" to customerId.take(128),
    "customerName" to customerName.trim().take(100),
    "orderId" to orderId.take(128),
    "settled" to settled,
    "notes" to notes.trim().take(500),
    "transactionDateMillis" to transactionDateMillis.coerceAtLeast(0L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun TransactionEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "type" to TransactionType.fromRaw(type).name,
    "category" to category.trim().take(60).ifEmpty { "General" },
    "title" to title.trim().take(120),
    "amount" to amount.coerceAtLeast(0.01),
    "paymentMethod" to PaymentMethod.fromRaw(paymentMethod).name,
    "customerId" to customerId.take(128),
    "customerName" to customerName.trim().take(100),
    "orderId" to orderId.take(128),
    "settled" to settled,
    "notes" to notes.trim().take(500),
    "transactionDateMillis" to transactionDateMillis.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun TransactionDto.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    userId = userId,
    type = TransactionType.fromRaw(type).name,
    category = category,
    title = title,
    amount = amount,
    paymentMethod = PaymentMethod.fromRaw(paymentMethod).name,
    customerId = customerId,
    customerName = customerName,
    orderId = orderId,
    settled = settled,
    notes = notes,
    transactionDateMillis = transactionDateMillis,
    syncState = SyncState.SYNCED.name,
    syncedToCloud = true,
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    localUpdatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
)

// --- TASKS ---
fun TaskEntity.toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "title" to title.trim().take(140),
    "description" to description.trim().take(500),
    "priority" to TaskPriority.fromRaw(priority).name,
    "status" to TaskStatus.fromRaw(status).name,
    "completed" to completed,
    "dueAtMillis" to dueAtMillis.coerceAtLeast(0L),
    "reminderEnabled" to reminderEnabled,
    "relatedCustomerName" to relatedCustomerName.trim().take(100),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun TaskEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "title" to title.trim().take(140),
    "description" to description.trim().take(500),
    "priority" to TaskPriority.fromRaw(priority).name,
    "status" to TaskStatus.fromRaw(status).name,
    "completed" to completed,
    "dueAtMillis" to dueAtMillis.coerceAtLeast(0L),
    "reminderEnabled" to reminderEnabled,
    "relatedCustomerName" to relatedCustomerName.trim().take(100),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun TaskDto.toEntity(): TaskEntity = TaskEntity(
    id = id,
    userId = userId,
    title = title,
    description = description,
    priority = TaskPriority.fromRaw(priority).name,
    status = TaskStatus.fromRaw(status).name,
    completed = completed,
    dueAtMillis = dueAtMillis,
    reminderEnabled = reminderEnabled,
    relatedCustomerName = relatedCustomerName,
    syncState = SyncState.SYNCED.name,
    syncedToCloud = true,
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    localUpdatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
)

// --- DOCUMENTS ---
fun DocumentEntity.toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "fileName" to fileName.trim().take(150),
    "mimeType" to mimeType.trim().take(80).ifEmpty { "application/octet-stream" },
    "sizeBytes" to sizeBytes.coerceAtLeast(0L),
    "storagePath" to storagePath.take(300),
    "downloadUrl" to downloadUrl.take(1000),
    "category" to DocumentCategory.fromRaw(category).name,
    "uploaded" to uploaded,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun DocumentEntity.toUpdateMap(): Map<String, Any> = mapOf(
    "fileName" to fileName.trim().take(150),
    "mimeType" to mimeType.trim().take(80).ifEmpty { "application/octet-stream" },
    "sizeBytes" to sizeBytes.coerceAtLeast(0L),
    "storagePath" to storagePath.take(300),
    "downloadUrl" to downloadUrl.take(1000),
    "category" to DocumentCategory.fromRaw(category).name,
    "uploaded" to uploaded,
    "updatedAt" to FieldValue.serverTimestamp()
).cleanFirestoreMap()

fun DocumentDto.toEntity(): DocumentEntity = DocumentEntity(
    id = id,
    userId = userId,
    fileName = fileName,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    storagePath = storagePath,
    downloadUrl = downloadUrl,
    category = DocumentCategory.fromRaw(category).name,
    uploaded = uploaded,
    syncState = SyncState.SYNCED.name,
    syncedToCloud = true,
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    localUpdatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
)
