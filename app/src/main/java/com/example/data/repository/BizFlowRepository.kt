package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.local.BizFlowDatabase
import com.example.data.local.CustomerEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyCode
import com.example.data.model.DocumentCategory
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.SyncState
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionType
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPrefs
import com.example.data.sync.SyncCoordinator
import com.example.data.sync.SyncStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import java.util.UUID

class BizFlowRepository(
    private val context: Context,
    private val db: BizFlowDatabase,
    private val firestore: FirebaseFirestore,
    private val prefs: UserPreferencesRepository
) {
    private val syncCoordinator = SyncCoordinator(context, db, firestore, prefs)
    private val json = Json { ignoreUnknownKeys = true }

    constructor(context: Context) : this(
        context = context.applicationContext,
        db = BizFlowDatabase.getInstance(context.applicationContext),
        firestore = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        prefs = UserPreferencesRepository(context.applicationContext)
    )

    val syncStatus: StateFlow<SyncStatus> = syncCoordinator.syncStatus
    val userPrefs: Flow<UserPrefs> = prefs.prefsFlow

    fun observeProfile(userId: String): Flow<UserProfileEntity?> =
        db.userProfileDao().observeProfile(userId)

    fun observeCustomers(userId: String): Flow<List<CustomerEntity>> =
        db.customerDao().observeAll(userId)

    fun observeProducts(userId: String): Flow<List<ProductEntity>> =
        db.productDao().observeAll(userId)

    fun observeOrders(userId: String): Flow<List<OrderEntity>> =
        db.orderDao().observeAll(userId)

    fun observeTransactions(userId: String): Flow<List<TransactionEntity>> =
        db.transactionDao().observeAll(userId)

    fun observeTasks(userId: String): Flow<List<TaskEntity>> =
        db.taskDao().observeAll(userId)

    fun observeDocuments(userId: String): Flow<List<DocumentEntity>> =
        db.documentDao().observeAll(userId)

    fun startRealtimeSync(userId: String, scope: CoroutineScope): List<Job> =
        syncCoordinator.startRealtimeListeners(userId, scope)

    suspend fun syncNow(userId: String): Result<Unit> =
        syncCoordinator.pushPending(userId)

    private fun requireVerifiedUserId(userId: String): String {
        val authUid = Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")
        check(authUid == userId) { "Authenticated user mismatch." }
        return authUid
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String
    ) {
        val existing = db.userProfileDao().getProfileOnce(userId)
        if (existing == null) {
            val now = System.currentTimeMillis()
            val profile = UserProfileEntity(
                userId = userId,
                businessName = if (displayName.isNotBlank()) "$displayName Biz" else "Biz Flow",
                ownerName = displayName.ifBlank { "Owner" },
                email = email,
                currency = CurrencyCode.UZS.name,
                language = AppLanguage.UZ.code,
                themeMode = ThemeMode.SYSTEM.name,
                syncState = SyncState.PENDING_UPSERT.name,
                syncedToCloud = false,
                createdAtMillis = now,
                localUpdatedAtMillis = now
            )
            db.userProfileDao().upsert(profile)
            syncCoordinator.enqueueBackgroundSync(userId)
            runCatching { syncCoordinator.pushPending(userId) }
        }
    }

    suspend fun saveUserProfile(
        userId: String,
        businessName: String,
        ownerName: String,
        phone: String,
        currency: CurrencyCode,
        language: AppLanguage,
        themeMode: ThemeMode
    ): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.userProfileDao().getProfileOnce(userId)
        val now = System.currentTimeMillis()
        val updated = (existing ?: UserProfileEntity(
            userId = userId,
            businessName = businessName,
            ownerName = ownerName,
            createdAtMillis = now
        )).copy(
            businessName = businessName.trim().take(80).ifEmpty { "Biz Flow" },
            ownerName = ownerName.trim().take(80).ifEmpty { "Owner" },
            phone = phone.trim().take(30),
            currency = currency.name,
            language = language.code,
            themeMode = themeMode.name,
            syncState = SyncState.PENDING_UPSERT.name,
            localUpdatedAtMillis = now
        )
        db.userProfileDao().upsert(updated)
        prefs.setCurrency(currency)
        prefs.setLanguage(language)
        prefs.setThemeMode(themeMode)
        triggerSync(userId)
    }

    suspend fun setLanguageOnly(userId: String, language: AppLanguage) {
        prefs.setLanguage(language)
        val existing = db.userProfileDao().getProfileOnce(userId) ?: return
        db.userProfileDao().upsert(
            existing.copy(
                language = language.code,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = System.currentTimeMillis()
            )
        )
        triggerSync(userId)
    }

    suspend fun setThemeOnly(userId: String, themeMode: ThemeMode) {
        prefs.setThemeMode(themeMode)
        val existing = db.userProfileDao().getProfileOnce(userId) ?: return
        db.userProfileDao().upsert(
            existing.copy(
                themeMode = themeMode.name,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = System.currentTimeMillis()
            )
        )
        triggerSync(userId)
    }

    // --- CUSTOMERS ---
    suspend fun upsertCustomer(
        userId: String,
        id: String?,
        name: String,
        phone: String,
        email: String,
        company: String,
        address: String,
        notes: String,
        debtBalance: Double
    ): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        require(name.isNotBlank()) { "Customer name required" }
        val now = System.currentTimeMillis()
        val existing = if (!id.isNullOrBlank()) db.customerDao().getById(id) else null
        val entity = CustomerEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            name = name.trim().take(100),
            phone = phone.trim().take(30),
            email = email.trim().take(120),
            company = company.trim().take(100),
            address = address.trim().take(200),
            notes = notes.trim().take(500),
            totalSpent = existing?.totalSpent ?: 0.0,
            debtBalance = debtBalance.coerceAtLeast(0.0),
            ordersCount = existing?.ordersCount ?: 0L,
            syncState = SyncState.PENDING_UPSERT.name,
            syncedToCloud = existing?.syncedToCloud ?: false,
            createdAtMillis = existing?.createdAtMillis ?: now,
            localUpdatedAtMillis = now
        )
        db.customerDao().upsert(entity)
        triggerSync(userId)
    }

    suspend fun deleteCustomer(userId: String, id: String): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.customerDao().getById(id) ?: return@safeAction
        if (!existing.syncedToCloud) {
            db.customerDao().deleteById(id)
        } else {
            db.customerDao().upsert(
                existing.copy(syncState = SyncState.PENDING_DELETE.name, localUpdatedAtMillis = System.currentTimeMillis())
            )
            triggerSync(userId)
        }
    }

    // --- PRODUCTS ---
    suspend fun upsertProduct(
        userId: String,
        id: String?,
        name: String,
        sku: String,
        category: String,
        unit: String,
        costPrice: Double,
        sellPrice: Double,
        stockQty: Long,
        lowStockThreshold: Long
    ): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        require(name.isNotBlank()) { "Product name required" }
        val now = System.currentTimeMillis()
        val existing = if (!id.isNullOrBlank()) db.productDao().getById(id) else null
        val entity = ProductEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            name = name.trim().take(100),
            sku = sku.trim().take(40),
            category = category.trim().take(60),
            unit = unit.trim().take(20).ifEmpty { "pcs" },
            costPrice = costPrice.coerceAtLeast(0.0),
            sellPrice = sellPrice.coerceAtLeast(0.0),
            stockQty = stockQty.coerceAtLeast(0L),
            lowStockThreshold = lowStockThreshold.coerceAtLeast(0L),
            syncState = SyncState.PENDING_UPSERT.name,
            syncedToCloud = existing?.syncedToCloud ?: false,
            createdAtMillis = existing?.createdAtMillis ?: now,
            localUpdatedAtMillis = now
        )
        db.productDao().upsert(entity)
        triggerSync(userId)
    }

    suspend fun adjustStock(userId: String, productId: String, delta: Long): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.productDao().getById(productId) ?: return@safeAction
        val newQty = (existing.stockQty + delta).coerceAtLeast(0L)
        db.productDao().upsert(
            existing.copy(
                stockQty = newQty,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = System.currentTimeMillis()
            )
        )
        triggerSync(userId)
    }

    suspend fun deleteProduct(userId: String, id: String): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.productDao().getById(id) ?: return@safeAction
        if (!existing.syncedToCloud) {
            db.productDao().deleteById(id)
        } else {
            db.productDao().upsert(
                existing.copy(syncState = SyncState.PENDING_DELETE.name, localUpdatedAtMillis = System.currentTimeMillis())
            )
            triggerSync(userId)
        }
    }

    // --- ORDERS ---
    suspend fun upsertOrder(
        userId: String,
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
    ): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        require(customerName.isNotBlank() && itemsSummary.isNotBlank()) { "Order customer & items required" }
        val now = System.currentTimeMillis()
        val existing = if (!id.isNullOrBlank()) db.orderDao().getById(id) else null
        if (existing != null && existing.status == OrderStatus.CANCELLED.name) {
            throw IllegalStateException("Cancelled orders cannot be modified")
        }
        val orderId = existing?.id ?: UUID.randomUUID().toString()
        val encodedLines = if (lineItems.isNotEmpty()) {
            json.encodeToString(kotlinx.serialization.builtins.ListSerializer(OrderLineItem.serializer()), lineItems)
        } else existing?.itemsJson ?: ""

        val entity = OrderEntity(
            id = orderId,
            userId = userId,
            orderNumber = orderNumber.trim().take(30).ifEmpty { "ORD-${(1000..9999).random()}" },
            customerId = customerId.take(128),
            customerName = customerName.trim().take(100),
            itemsSummary = itemsSummary.trim().take(500),
            itemsJson = encodedLines.take(4000),
            totalAmount = totalAmount.coerceAtLeast(0.0),
            paidAmount = paidAmount.coerceIn(0.0, totalAmount.coerceAtLeast(0.0)),
            status = status.name,
            notes = notes.trim().take(500),
            dueDateMillis = dueDateMillis.coerceAtLeast(0L),
            syncState = SyncState.PENDING_UPSERT.name,
            syncedToCloud = existing?.syncedToCloud ?: false,
            createdAtMillis = existing?.createdAtMillis ?: now,
            localUpdatedAtMillis = now
        )
        db.orderDao().upsert(entity)

        // When creating a brand-new order: deduct inventory & update customer stats & record initial payment
        if (existing == null) {
            for (line in lineItems) {
                if (line.productId.isNotBlank()) {
                    val product = db.productDao().getById(line.productId)
                    if (product != null) {
                        db.productDao().upsert(
                            product.copy(
                                stockQty = (product.stockQty - line.quantity).coerceAtLeast(0L),
                                syncState = SyncState.PENDING_UPSERT.name,
                                localUpdatedAtMillis = now
                            )
                        )
                    }
                }
            }
            if (customerId.isNotBlank()) {
                val customer = db.customerDao().getById(customerId)
                if (customer != null) {
                    val debtDelta = (entity.totalAmount - entity.paidAmount).coerceAtLeast(0.0)
                    db.customerDao().upsert(
                        customer.copy(
                            ordersCount = customer.ordersCount + 1L,
                            totalSpent = customer.totalSpent + entity.paidAmount,
                            debtBalance = customer.debtBalance + debtDelta,
                            syncState = SyncState.PENDING_UPSERT.name,
                            localUpdatedAtMillis = now
                        )
                    )
                }
            }
            if (entity.paidAmount > 0.0) {
                db.transactionDao().upsert(
                    TransactionEntity(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        type = TransactionType.INCOME.name,
                        category = "Sales",
                        title = "${entity.orderNumber} — ${entity.customerName}".take(120),
                        amount = entity.paidAmount,
                        paymentMethod = PaymentMethod.CASH.name,
                        customerId = customerId,
                        customerName = entity.customerName,
                        orderId = orderId,
                        settled = true,
                        transactionDateMillis = now,
                        syncState = SyncState.PENDING_UPSERT.name,
                        syncedToCloud = false,
                        createdAtMillis = now,
                        localUpdatedAtMillis = now
                    )
                )
            }
        }
        triggerSync(userId)
    }

    suspend fun updateOrderStatus(userId: String, orderId: String, newStatus: OrderStatus): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.orderDao().getById(orderId) ?: return@safeAction
        if (existing.status == OrderStatus.CANCELLED.name) {
            throw IllegalStateException("Cancelled orders cannot be modified")
        }
        db.orderDao().upsert(
            existing.copy(
                status = newStatus.name,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = System.currentTimeMillis()
            )
        )
        triggerSync(userId)
    }

    suspend fun recordOrderPayment(
        userId: String,
        orderId: String,
        paymentAmount: Double,
        method: PaymentMethod
    ): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        require(paymentAmount > 0.0) { "Payment must be positive" }
        val existing = db.orderDao().getById(orderId) ?: return@safeAction
        if (existing.status == OrderStatus.CANCELLED.name) {
            throw IllegalStateException("Cancelled orders cannot be modified")
        }
        val now = System.currentTimeMillis()
        val newPaid = (existing.paidAmount + paymentAmount).coerceAtMost(existing.totalAmount)
        db.orderDao().upsert(
            existing.copy(
                paidAmount = newPaid,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = now
            )
        )
        if (existing.customerId.isNotBlank()) {
            val customer = db.customerDao().getById(existing.customerId)
            if (customer != null) {
                db.customerDao().upsert(
                    customer.copy(
                        totalSpent = customer.totalSpent + paymentAmount,
                        debtBalance = (customer.debtBalance - paymentAmount).coerceAtLeast(0.0),
                        syncState = SyncState.PENDING_UPSERT.name,
                        localUpdatedAtMillis = now
                    )
                )
            }
        }
        db.transactionDao().upsert(
            TransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                type = TransactionType.INCOME.name,
                category = "Sales",
                title = "${existing.orderNumber} (${existing.customerName})".take(120),
                amount = paymentAmount,
                paymentMethod = method.name,
                customerId = existing.customerId,
                customerName = existing.customerName,
                orderId = existing.id,
                settled = true,
                transactionDateMillis = now,
                syncState = SyncState.PENDING_UPSERT.name,
                syncedToCloud = false,
                createdAtMillis = now,
                localUpdatedAtMillis = now
            )
        )
        triggerSync(userId)
    }

    suspend fun deleteOrder(userId: String, id: String): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.orderDao().getById(id) ?: return@safeAction
        if (!existing.syncedToCloud) {
            db.orderDao().deleteById(id)
        } else {
            db.orderDao().upsert(
                existing.copy(syncState = SyncState.PENDING_DELETE.name, localUpdatedAtMillis = System.currentTimeMillis())
            )
            triggerSync(userId)
        }
    }

    // --- FINANCE TRANSACTIONS ---
    suspend fun upsertTransaction(
        userId: String,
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
        transactionDateMillis: Long
    ): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        require(title.isNotBlank() && amount > 0.0) { "Title and positive amount required" }
        val now = System.currentTimeMillis()
        val existing = if (!id.isNullOrBlank()) db.transactionDao().getById(id) else null
        val entity = TransactionEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            type = type.name,
            category = category.trim().take(60).ifEmpty { "General" },
            title = title.trim().take(120),
            amount = amount,
            paymentMethod = paymentMethod.name,
            customerId = customerId.take(128),
            customerName = customerName.trim().take(100),
            orderId = existing?.orderId ?: "",
            settled = if (type == TransactionType.INCOME || type == TransactionType.EXPENSE) true else settled,
            notes = notes.trim().take(500),
            transactionDateMillis = transactionDateMillis.coerceAtLeast(0L),
            syncState = SyncState.PENDING_UPSERT.name,
            syncedToCloud = existing?.syncedToCloud ?: false,
            createdAtMillis = existing?.createdAtMillis ?: now,
            localUpdatedAtMillis = now
        )
        db.transactionDao().upsert(entity)
        triggerSync(userId)
    }

    suspend fun settleDebt(userId: String, txId: String): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.transactionDao().getById(txId) ?: return@safeAction
        val now = System.currentTimeMillis()
        db.transactionDao().upsert(
            existing.copy(
                settled = true,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = now
            )
        )
        // Record matching cashflow entry when debt settles
        val cashflowType = if (existing.type == TransactionType.DEBT_GIVEN.name) {
            TransactionType.INCOME.name
        } else {
            TransactionType.EXPENSE.name
        }
        db.transactionDao().upsert(
            TransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                type = cashflowType,
                category = "Debt Settlement",
                title = existing.title,
                amount = existing.amount,
                paymentMethod = existing.paymentMethod,
                customerId = existing.customerId,
                customerName = existing.customerName,
                settled = true,
                transactionDateMillis = now,
                syncState = SyncState.PENDING_UPSERT.name,
                syncedToCloud = false,
                createdAtMillis = now,
                localUpdatedAtMillis = now
            )
        )
        triggerSync(userId)
    }

    suspend fun deleteTransaction(userId: String, id: String): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.transactionDao().getById(id) ?: return@safeAction
        if (!existing.syncedToCloud) {
            db.transactionDao().deleteById(id)
        } else {
            db.transactionDao().upsert(
                existing.copy(syncState = SyncState.PENDING_DELETE.name, localUpdatedAtMillis = System.currentTimeMillis())
            )
            triggerSync(userId)
        }
    }

    // --- TASKS ---
    suspend fun upsertTask(
        userId: String,
        id: String?,
        title: String,
        description: String,
        priority: TaskPriority,
        status: TaskStatus,
        dueAtMillis: Long,
        reminderEnabled: Boolean,
        relatedCustomerName: String
    ): Result<TaskEntity> {
        return try {
            requireVerifiedUserId(userId)
            require(title.isNotBlank()) { "Task title required" }
            val now = System.currentTimeMillis()
            val existing = if (!id.isNullOrBlank()) db.taskDao().getById(id) else null
            val isDone = status == TaskStatus.DONE
            val entity = TaskEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                userId = userId,
                title = title.trim().take(140),
                description = description.trim().take(500),
                priority = priority.name,
                status = status.name,
                completed = isDone,
                dueAtMillis = dueAtMillis.coerceAtLeast(0L),
                reminderEnabled = reminderEnabled,
                relatedCustomerName = relatedCustomerName.trim().take(100),
                syncState = SyncState.PENDING_UPSERT.name,
                syncedToCloud = existing?.syncedToCloud ?: false,
                createdAtMillis = existing?.createdAtMillis ?: now,
                localUpdatedAtMillis = now
            )
            db.taskDao().upsert(entity)
            triggerSync(userId)
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(userId: String, taskId: String): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.taskDao().getById(taskId) ?: return@safeAction
        val newCompleted = !existing.completed
        db.taskDao().upsert(
            existing.copy(
                completed = newCompleted,
                status = if (newCompleted) TaskStatus.DONE.name else TaskStatus.TODO.name,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = System.currentTimeMillis()
            )
        )
        triggerSync(userId)
    }

    suspend fun deleteTask(userId: String, id: String): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.taskDao().getById(id) ?: return@safeAction
        if (!existing.syncedToCloud) {
            db.taskDao().deleteById(id)
        } else {
            db.taskDao().upsert(
                existing.copy(syncState = SyncState.PENDING_DELETE.name, localUpdatedAtMillis = System.currentTimeMillis())
            )
            triggerSync(userId)
        }
    }

    // --- DOCUMENTS (FIREBASE STORAGE) ---
    suspend fun addDocument(
        userId: String,
        uri: Uri,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        category: DocumentCategory
    ): Result<DocumentEntity> {
        return try {
            requireVerifiedUserId(userId)
            val now = System.currentTimeMillis()
            val initial = DocumentEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                fileName = fileName.trim().take(150).ifEmpty { "document_${now}" },
                mimeType = mimeType.trim().take(80).ifEmpty { "application/octet-stream" },
                sizeBytes = sizeBytes.coerceAtLeast(0L),
                localUri = uri.toString(),
                category = category.name,
                uploaded = false,
                syncState = SyncState.PENDING_UPSERT.name,
                syncedToCloud = false,
                createdAtMillis = now,
                localUpdatedAtMillis = now
            )
            db.documentDao().upsert(initial)
            val uploadedDoc = syncCoordinator.uploadToFirebaseStorage(userId, initial, uri)
            db.documentDao().upsert(uploadedDoc)
            triggerSync(userId)
            Result.success(uploadedDoc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(userId: String, id: String): Result<Unit> = safeAction {
        requireVerifiedUserId(userId)
        val existing = db.documentDao().getById(id) ?: return@safeAction
        if (!existing.syncedToCloud) {
            db.documentDao().deleteById(id)
        } else {
            db.documentDao().upsert(
                existing.copy(syncState = SyncState.PENDING_DELETE.name, localUpdatedAtMillis = System.currentTimeMillis())
            )
            triggerSync(userId)
        }
    }

    suspend fun exportBackupJson(userId: String): String =
        syncCoordinator.exportBackupJson(userId)

    suspend fun restoreBackupJson(userId: String, rawJson: String): Result<Unit> {
        requireVerifiedUserId(userId)
        return syncCoordinator.restoreBackupJson(userId, rawJson)
    }

    private suspend fun triggerSync(userId: String) {
        syncCoordinator.enqueueBackgroundSync(userId)
        runCatching { syncCoordinator.pushPending(userId) }
    }

    private suspend inline fun safeAction(block: () -> Unit): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
