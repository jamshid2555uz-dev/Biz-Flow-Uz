package com.example.data.sync

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.BizFlowDatabase
import com.example.data.local.CustomerEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.AppLanguage
import com.example.data.model.BackupCustomer
import com.example.data.model.BackupOrder
import com.example.data.model.BackupProduct
import com.example.data.model.BackupTask
import com.example.data.model.BackupTransaction
import com.example.data.model.BizFlowBackupPayload
import com.example.data.model.CurrencyCode
import com.example.data.model.CustomerDto
import com.example.data.model.DocumentDto
import com.example.data.model.OrderDto
import com.example.data.model.ProductDto
import com.example.data.model.SyncState
import com.example.data.model.TaskDto
import com.example.data.model.TransactionDto
import com.example.data.model.UserProfileDto
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.toCreateMap
import com.example.data.remote.toEntity
import com.example.data.remote.toUpdateMap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val timestampMillis: Long) : SyncStatus
    data object OfflineQueued : SyncStatus
    data class Error(val message: String) : SyncStatus
}

class SyncCoordinator(
    private val context: Context,
    private val db: BizFlowDatabase,
    private val firestore: FirebaseFirestore,
    private val prefs: UserPreferencesRepository
) {
    private val pushMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    fun enqueueBackgroundSync(userId: String) {
        if (userId.isBlank()) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(SyncWorker.KEY_USER_ID to userId))
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("bizflow_sync_$userId", ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun pushPending(userId: String): Result<Unit> = pushMutex.withLock {
        val currentUid = Firebase.auth.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != userId) {
            return@withLock Result.failure(IllegalStateException("User not signed in"))
        }
        _syncStatus.value = SyncStatus.Syncing
        return@withLock try {
            val userDocRef = firestore.collection("users").document(userId)

            // 1. User Profile
            db.userProfileDao().getPendingUpsert(userId)?.let { profile ->
                upsertDoc(
                    docRef = userDocRef,
                    syncedToCloud = profile.syncedToCloud,
                    createMap = profile.toCreateMap(),
                    updateMap = profile.toUpdateMap(),
                    path = userDocRef.path
                )
                db.userProfileDao().upsert(
                    profile.copy(syncState = SyncState.SYNCED.name, syncedToCloud = true)
                )
            }

            // 2. Customers
            for (c in db.customerDao().getPendingUpserts(userId)) {
                val ref = userDocRef.collection("customers").document(c.id)
                upsertDoc(ref, c.syncedToCloud, c.toCreateMap(), c.toUpdateMap(), ref.path)
                db.customerDao().upsert(c.copy(syncState = SyncState.SYNCED.name, syncedToCloud = true))
            }
            for (c in db.customerDao().getPendingDeletes(userId)) {
                val ref = userDocRef.collection("customers").document(c.id)
                deleteDoc(ref, ref.path)
                db.customerDao().deleteById(c.id)
            }

            // 3. Products
            for (p in db.productDao().getPendingUpserts(userId)) {
                val ref = userDocRef.collection("products").document(p.id)
                upsertDoc(ref, p.syncedToCloud, p.toCreateMap(), p.toUpdateMap(), ref.path)
                db.productDao().upsert(p.copy(syncState = SyncState.SYNCED.name, syncedToCloud = true))
            }
            for (p in db.productDao().getPendingDeletes(userId)) {
                val ref = userDocRef.collection("products").document(p.id)
                deleteDoc(ref, ref.path)
                db.productDao().deleteById(p.id)
            }

            // 4. Orders
            for (o in db.orderDao().getPendingUpserts(userId)) {
                val ref = userDocRef.collection("orders").document(o.id)
                upsertDoc(ref, o.syncedToCloud, o.toCreateMap(), o.toUpdateMap(), ref.path)
                db.orderDao().upsert(o.copy(syncState = SyncState.SYNCED.name, syncedToCloud = true))
            }
            for (o in db.orderDao().getPendingDeletes(userId)) {
                val ref = userDocRef.collection("orders").document(o.id)
                deleteDoc(ref, ref.path)
                db.orderDao().deleteById(o.id)
            }

            // 5. Transactions
            for (t in db.transactionDao().getPendingUpserts(userId)) {
                val ref = userDocRef.collection("transactions").document(t.id)
                upsertDoc(ref, t.syncedToCloud, t.toCreateMap(), t.toUpdateMap(), ref.path)
                db.transactionDao().upsert(t.copy(syncState = SyncState.SYNCED.name, syncedToCloud = true))
            }
            for (t in db.transactionDao().getPendingDeletes(userId)) {
                val ref = userDocRef.collection("transactions").document(t.id)
                deleteDoc(ref, ref.path)
                db.transactionDao().deleteById(t.id)
            }

            // 6. Tasks
            for (t in db.taskDao().getPendingUpserts(userId)) {
                val ref = userDocRef.collection("tasks").document(t.id)
                upsertDoc(ref, t.syncedToCloud, t.toCreateMap(), t.toUpdateMap(), ref.path)
                db.taskDao().upsert(t.copy(syncState = SyncState.SYNCED.name, syncedToCloud = true))
            }
            for (t in db.taskDao().getPendingDeletes(userId)) {
                val ref = userDocRef.collection("tasks").document(t.id)
                deleteDoc(ref, ref.path)
                db.taskDao().deleteById(t.id)
            }

            // 7. Documents
            for (d in db.documentDao().getPendingUpserts(userId)) {
                val ref = userDocRef.collection("documents").document(d.id)
                upsertDoc(ref, d.syncedToCloud, d.toCreateMap(), d.toUpdateMap(), ref.path)
                db.documentDao().upsert(d.copy(syncState = SyncState.SYNCED.name, syncedToCloud = true))
            }
            for (d in db.documentDao().getPendingDeletes(userId)) {
                val ref = userDocRef.collection("documents").document(d.id)
                deleteDoc(ref, ref.path)
                db.documentDao().deleteById(d.id)
            }

            val now = System.currentTimeMillis()
            prefs.setLastSyncedAt(now)
            _syncStatus.value = SyncStatus.Synced(now)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreErr = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreErr?.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                _syncStatus.value = SyncStatus.OfflineQueued
                enqueueBackgroundSync(userId)
            } else {
                _syncStatus.value = SyncStatus.Error(e.localizedMessage ?: "Sync error")
            }
            Result.failure(e)
        }
    }

    private suspend fun upsertDoc(
        docRef: com.google.firebase.firestore.DocumentReference,
        syncedToCloud: Boolean,
        createMap: Map<String, Any>,
        updateMap: Map<String, Any>,
        path: String
    ) {
        try {
            if (!syncedToCloud) {
                docRef.set(createMap).await()
            } else {
                try {
                    docRef.update(updateMap).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(createMap).await()
                    } else {
                        throw e
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (syncedToCloud) OperationType.UPDATE else OperationType.CREATE,
                path
            )
            throw e
        }
    }

    private suspend fun deleteDoc(
        docRef: com.google.firebase.firestore.DocumentReference,
        path: String
    ) {
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    fun startRealtimeListeners(userId: String, scope: CoroutineScope): List<Job> {
        if (userId.isBlank()) return emptyList()
        val userRef = firestore.collection("users").document(userId)

        val jobs = mutableListOf<Job>()

        // Profile listener
        jobs += scope.launch {
            userRef.snapshots()
                .catch { error -> handleListenerError(error, userId, userRef.path) }
                .collectLatest { snap ->
                    if (snap.exists()) {
                        val dto = snap.toObject(UserProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        if (dto != null) {
                            val local = db.userProfileDao().getProfileOnce(userId)
                            if (local == null || local.syncState == SyncState.SYNCED.name) {
                                val entity = dto.toEntity()
                                db.userProfileDao().upsert(entity)
                                prefs.setCurrency(CurrencyCode.fromRaw(entity.currency))
                                prefs.setLanguage(AppLanguage.fromCode(entity.language))
                            }
                        }
                    }
                }
        }

        // Customers listener
        jobs += scope.launch {
            val col = userRef.collection("customers")
            col.snapshots()
                .catch { error -> handleListenerError(error, userId, col.path) }
                .collectLatest { snap ->
                    val cloud = snap.toObjects(CustomerDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                    mergeCollection(
                        cloudItems = cloud,
                        getId = { it.id },
                        getUpdatedAt = { it.localUpdatedAtMillis },
                        getLocalAll = { db.customerDao().getAllIncludingPendingOnce(userId) },
                        getLocalSyncState = { it.syncState },
                        getLocalUpdatedAt = { it.localUpdatedAtMillis },
                        upsertAll = { db.customerDao().upsertAll(it) },
                        deleteById = { db.customerDao().deleteById(it) }
                    )
                }
        }

        // Products listener
        jobs += scope.launch {
            val col = userRef.collection("products")
            col.snapshots()
                .catch { error -> handleListenerError(error, userId, col.path) }
                .collectLatest { snap ->
                    val cloud = snap.toObjects(ProductDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                    mergeCollection(
                        cloudItems = cloud,
                        getId = { it.id },
                        getUpdatedAt = { it.localUpdatedAtMillis },
                        getLocalAll = { db.productDao().getAllIncludingPendingOnce(userId) },
                        getLocalSyncState = { it.syncState },
                        getLocalUpdatedAt = { it.localUpdatedAtMillis },
                        upsertAll = { db.productDao().upsertAll(it) },
                        deleteById = { db.productDao().deleteById(it) }
                    )
                }
        }

        // Orders listener
        jobs += scope.launch {
            val col = userRef.collection("orders")
            col.snapshots()
                .catch { error -> handleListenerError(error, userId, col.path) }
                .collectLatest { snap ->
                    val cloud = snap.toObjects(OrderDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                    mergeCollection(
                        cloudItems = cloud,
                        getId = { it.id },
                        getUpdatedAt = { it.localUpdatedAtMillis },
                        getLocalAll = { db.orderDao().getAllIncludingPendingOnce(userId) },
                        getLocalSyncState = { it.syncState },
                        getLocalUpdatedAt = { it.localUpdatedAtMillis },
                        upsertAll = { db.orderDao().upsertAll(it) },
                        deleteById = { db.orderDao().deleteById(it) }
                    )
                }
        }

        // Transactions listener
        jobs += scope.launch {
            val col = userRef.collection("transactions")
            col.snapshots()
                .catch { error -> handleListenerError(error, userId, col.path) }
                .collectLatest { snap ->
                    val cloud = snap.toObjects(TransactionDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                    mergeCollection(
                        cloudItems = cloud,
                        getId = { it.id },
                        getUpdatedAt = { it.localUpdatedAtMillis },
                        getLocalAll = { db.transactionDao().getAllIncludingPendingOnce(userId) },
                        getLocalSyncState = { it.syncState },
                        getLocalUpdatedAt = { it.localUpdatedAtMillis },
                        upsertAll = { db.transactionDao().upsertAll(it) },
                        deleteById = { db.transactionDao().deleteById(it) }
                    )
                }
        }

        // Tasks listener
        jobs += scope.launch {
            val col = userRef.collection("tasks")
            col.snapshots()
                .catch { error -> handleListenerError(error, userId, col.path) }
                .collectLatest { snap ->
                    val cloud = snap.toObjects(TaskDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                    mergeCollection(
                        cloudItems = cloud,
                        getId = { it.id },
                        getUpdatedAt = { it.localUpdatedAtMillis },
                        getLocalAll = { db.taskDao().getAllIncludingPendingOnce(userId) },
                        getLocalSyncState = { it.syncState },
                        getLocalUpdatedAt = { it.localUpdatedAtMillis },
                        upsertAll = { db.taskDao().upsertAll(it) },
                        deleteById = { db.taskDao().deleteById(it) }
                    )
                }
        }

        // Documents listener
        jobs += scope.launch {
            val col = userRef.collection("documents")
            col.snapshots()
                .catch { error -> handleListenerError(error, userId, col.path) }
                .collectLatest { snap ->
                    val cloud = snap.toObjects(DocumentDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                    mergeCollection(
                        cloudItems = cloud,
                        getId = { it.id },
                        getUpdatedAt = { it.localUpdatedAtMillis },
                        getLocalAll = { db.documentDao().getAllIncludingPendingOnce(userId) },
                        getLocalSyncState = { it.syncState },
                        getLocalUpdatedAt = { it.localUpdatedAtMillis },
                        upsertAll = { db.documentDao().upsertAll(it) },
                        deleteById = { db.documentDao().deleteById(it) }
                    )
                }
        }

        return jobs
    }

    private fun handleListenerError(error: Throwable, userId: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && Firebase.auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            _syncStatus.value = SyncStatus.Error(exceptionToLog.localizedMessage ?: "Cloud sync listener error")
        }
    }

    private suspend fun <T> mergeCollection(
        cloudItems: List<T>,
        getId: (T) -> String,
        getUpdatedAt: (T) -> Long,
        getLocalAll: suspend () -> List<T>,
        getLocalSyncState: (T) -> String,
        getLocalUpdatedAt: (T) -> Long,
        upsertAll: suspend (List<T>) -> Unit,
        deleteById: suspend (String) -> Unit
    ) {
        val localItems = getLocalAll()
        val localMap = localItems.associateBy(getId)
        val cloudIds = cloudItems.map(getId).toSet()

        val toUpsert = mutableListOf<T>()
        for (remote in cloudItems) {
            val id = getId(remote)
            val local = localMap[id]
            if (local == null) {
                toUpsert += remote
            } else if (getLocalSyncState(local) == SyncState.SYNCED.name ||
                getUpdatedAt(remote) > getLocalUpdatedAt(local)
            ) {
                toUpsert += remote
            }
        }
        if (toUpsert.isNotEmpty()) {
            upsertAll(toUpsert)
        }
        for (local in localItems) {
            val id = getId(local)
            if (getLocalSyncState(local) == SyncState.SYNCED.name && id !in cloudIds) {
                deleteById(id)
            }
        }
    }

    suspend fun uploadToFirebaseStorage(
        userId: String,
        document: DocumentEntity,
        fileUri: Uri
    ): DocumentEntity {
        val storagePath = "users/$userId/documents/${document.id}/${document.fileName}"
        return try {
            val ref = Firebase.storage.reference.child(storagePath)
            ref.putFile(fileUri).await()
            val url = ref.downloadUrl.await().toString()
            document.copy(
                storagePath = storagePath,
                downloadUrl = url,
                uploaded = true,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = System.currentTimeMillis()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("SyncCoordinator", "Firebase Storage upload skipped/failed: ${e.message}")
            document.copy(
                storagePath = storagePath,
                uploaded = false,
                syncState = SyncState.PENDING_UPSERT.name,
                localUpdatedAtMillis = System.currentTimeMillis()
            )
        }
    }

    suspend fun exportBackupJson(userId: String): String {
        val profile = db.userProfileDao().getProfileOnce(userId)
        val payload = BizFlowBackupPayload(
            businessName = profile?.businessName ?: "Biz Flow",
            ownerName = profile?.ownerName ?: "",
            currency = profile?.currency ?: CurrencyCode.UZS.name,
            customers = db.customerDao().getAllActiveOnce(userId).map {
                BackupCustomer(
                    id = it.id,
                    name = it.name,
                    phone = it.phone,
                    email = it.email,
                    company = it.company,
                    address = it.address,
                    notes = it.notes,
                    totalSpent = it.totalSpent,
                    debtBalance = it.debtBalance,
                    ordersCount = it.ordersCount
                )
            },
            products = db.productDao().getAllActiveOnce(userId).map {
                BackupProduct(
                    id = it.id,
                    name = it.name,
                    sku = it.sku,
                    category = it.category,
                    unit = it.unit,
                    costPrice = it.costPrice,
                    sellPrice = it.sellPrice,
                    stockQty = it.stockQty,
                    lowStockThreshold = it.lowStockThreshold
                )
            },
            orders = db.orderDao().getAllActiveOnce(userId).map {
                BackupOrder(
                    id = it.id,
                    orderNumber = it.orderNumber,
                    customerId = it.customerId,
                    customerName = it.customerName,
                    itemsSummary = it.itemsSummary,
                    itemsJson = it.itemsJson,
                    totalAmount = it.totalAmount,
                    paidAmount = it.paidAmount,
                    status = it.status,
                    notes = it.notes,
                    dueDateMillis = it.dueDateMillis
                )
            },
            transactions = db.transactionDao().getAllActiveOnce(userId).map {
                BackupTransaction(
                    id = it.id,
                    type = it.type,
                    category = it.category,
                    title = it.title,
                    amount = it.amount,
                    paymentMethod = it.paymentMethod,
                    customerId = it.customerId,
                    customerName = it.customerName,
                    orderId = it.orderId,
                    settled = it.settled,
                    notes = it.notes,
                    transactionDateMillis = it.transactionDateMillis
                )
            },
            tasks = db.taskDao().getAllActiveOnce(userId).map {
                BackupTask(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    priority = it.priority,
                    status = it.status,
                    completed = it.completed,
                    dueAtMillis = it.dueAtMillis,
                    reminderEnabled = it.reminderEnabled,
                    relatedCustomerName = it.relatedCustomerName
                )
            }
        )
        return json.encodeToString(BizFlowBackupPayload.serializer(), payload)
    }

    suspend fun restoreBackupJson(userId: String, rawJson: String): Result<Unit> = try {
        val payload = json.decodeFromString(BizFlowBackupPayload.serializer(), rawJson)
        val now = System.currentTimeMillis()
        if (payload.customers.isNotEmpty()) {
            db.customerDao().upsertAll(payload.customers.map {
                CustomerEntity(
                    id = it.id,
                    userId = userId,
                    name = it.name,
                    phone = it.phone,
                    email = it.email,
                    company = it.company,
                    address = it.address,
                    notes = it.notes,
                    totalSpent = it.totalSpent,
                    debtBalance = it.debtBalance,
                    ordersCount = it.ordersCount,
                    syncState = SyncState.PENDING_UPSERT.name,
                    syncedToCloud = false,
                    localUpdatedAtMillis = now
                )
            })
        }
        if (payload.products.isNotEmpty()) {
            db.productDao().upsertAll(payload.products.map {
                ProductEntity(
                    id = it.id,
                    userId = userId,
                    name = it.name,
                    sku = it.sku,
                    category = it.category,
                    unit = it.unit,
                    costPrice = it.costPrice,
                    sellPrice = it.sellPrice,
                    stockQty = it.stockQty,
                    lowStockThreshold = it.lowStockThreshold,
                    syncState = SyncState.PENDING_UPSERT.name,
                    syncedToCloud = false,
                    localUpdatedAtMillis = now
                )
            })
        }
        if (payload.orders.isNotEmpty()) {
            db.orderDao().upsertAll(payload.orders.map {
                OrderEntity(
                    id = it.id,
                    userId = userId,
                    orderNumber = it.orderNumber,
                    customerId = it.customerId,
                    customerName = it.customerName,
                    itemsSummary = it.itemsSummary,
                    itemsJson = it.itemsJson,
                    totalAmount = it.totalAmount,
                    paidAmount = it.paidAmount,
                    status = it.status,
                    notes = it.notes,
                    dueDateMillis = it.dueDateMillis,
                    syncState = SyncState.PENDING_UPSERT.name,
                    syncedToCloud = false,
                    localUpdatedAtMillis = now
                )
            })
        }
        if (payload.transactions.isNotEmpty()) {
            db.transactionDao().upsertAll(payload.transactions.map {
                TransactionEntity(
                    id = it.id,
                    userId = userId,
                    type = it.type,
                    category = it.category,
                    title = it.title,
                    amount = it.amount,
                    paymentMethod = it.paymentMethod,
                    customerId = it.customerId,
                    customerName = it.customerName,
                    orderId = it.orderId,
                    settled = it.settled,
                    notes = it.notes,
                    transactionDateMillis = it.transactionDateMillis,
                    syncState = SyncState.PENDING_UPSERT.name,
                    syncedToCloud = false,
                    localUpdatedAtMillis = now
                )
            })
        }
        if (payload.tasks.isNotEmpty()) {
            db.taskDao().upsertAll(payload.tasks.map {
                TaskEntity(
                    id = it.id,
                    userId = userId,
                    title = it.title,
                    description = it.description,
                    priority = it.priority,
                    status = it.status,
                    completed = it.completed,
                    dueAtMillis = it.dueAtMillis,
                    reminderEnabled = it.reminderEnabled,
                    relatedCustomerName = it.relatedCustomerName,
                    syncState = SyncState.PENDING_UPSERT.name,
                    syncedToCloud = false,
                    localUpdatedAtMillis = now
                )
            })
        }
        pushPending(userId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
