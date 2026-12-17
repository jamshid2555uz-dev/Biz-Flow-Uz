package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionType
import com.example.data.preferences.UserPrefs
import com.example.data.repository.BizFlowRepository
import com.example.data.sync.SyncStatus
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BizFlowViewModel(
    private val repository: BizFlowRepository,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String
) : ViewModel() {

    private val listenerJobs: List<Job>

    val profile: StateFlow<UserProfileEntity?> = repository.observeProfile(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val customers: StateFlow<List<CustomerEntity>> = repository.observeCustomers(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val products: StateFlow<List<ProductEntity>> = repository.observeProducts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val orders: StateFlow<List<OrderEntity>> = repository.observeOrders(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.observeTransactions(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.observeTasks(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val documents: StateFlow<List<DocumentEntity>> = repository.observeDocuments(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val prefs: StateFlow<UserPrefs> = repository.userPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPrefs())

    val syncStatus: StateFlow<SyncStatus> = repository.syncStatus

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        listenerJobs = repository.startRealtimeSync(currentUserId, viewModelScope)
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName, initialEmail)
            repository.syncNow(currentUserId)
        }
    }

    override fun onCleared() {
        super.onCleared()
        listenerJobs.forEach { it.cancel() }
    }

    fun syncNow() {
        viewModelScope.launch {
            repository.syncNow(currentUserId)
        }
    }

    fun saveProfile(
        businessName: String,
        ownerName: String,
        phone: String,
        currency: CurrencyCode,
        language: AppLanguage,
        themeMode: ThemeMode,
        successMsg: String
    ) {
        viewModelScope.launch {
            repository.saveUserProfile(
                userId = currentUserId,
                businessName = businessName,
                ownerName = ownerName,
                phone = phone,
                currency = currency,
                language = language,
                themeMode = themeMode
            ).onSuccess { _events.tryEmit(successMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Error") }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguageOnly(currentUserId, language) }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch { repository.setThemeOnly(currentUserId, themeMode) }
    }

    // --- CUSTOMERS ---
    fun saveCustomer(
        id: String?,
        name: String,
        phone: String,
        email: String,
        company: String,
        address: String,
        notes: String,
        debtBalance: Double,
        successMsg: String
    ) {
        viewModelScope.launch {
            repository.upsertCustomer(
                currentUserId, id, name, phone, email, company, address, notes, debtBalance
            ).onSuccess { _events.tryEmit(successMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Error") }
        }
    }

    fun deleteCustomer(id: String, deletedMsg: String) {
        viewModelScope.launch {
            repository.deleteCustomer(currentUserId, id)
                .onSuccess { _events.tryEmit(deletedMsg) }
        }
    }

    // --- PRODUCTS ---
    fun saveProduct(
        id: String?,
        name: String,
        sku: String,
        category: String,
        unit: String,
        costPrice: Double,
        sellPrice: Double,
        stockQty: Long,
        lowStockThreshold: Long,
        successMsg: String
    ) {
        viewModelScope.launch {
            repository.upsertProduct(
                currentUserId, id, name, sku, category, unit, costPrice, sellPrice, stockQty, lowStockThreshold
            ).onSuccess { _events.tryEmit(successMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Error") }
        }
    }

    fun adjustStock(productId: String, delta: Long) {
        viewModelScope.launch { repository.adjustStock(currentUserId, productId, delta) }
    }

    fun deleteProduct(id: String, deletedMsg: String) {
        viewModelScope.launch {
            repository.deleteProduct(currentUserId, id)
                .onSuccess { _events.tryEmit(deletedMsg) }
        }
    }

    // --- ORDERS ---
    fun saveOrder(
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
        dueDateMillis: Long,
        successMsg: String
    ) {
        viewModelScope.launch {
            repository.upsertOrder(
                currentUserId, id, orderNumber, customerId, customerName,
                itemsSummary, lineItems, totalAmount, paidAmount, status, notes, dueDateMillis
            ).onSuccess { _events.tryEmit(successMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Error") }
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(currentUserId, orderId, status)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Error") }
        }
    }

    fun recordOrderPayment(orderId: String, amount: Double, method: PaymentMethod, successMsg: String) {
        viewModelScope.launch {
            repository.recordOrderPayment(currentUserId, orderId, amount, method)
                .onSuccess { _events.tryEmit(successMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Error") }
        }
    }

    fun deleteOrder(id: String, deletedMsg: String) {
        viewModelScope.launch {
            repository.deleteOrder(currentUserId, id)
                .onSuccess { _events.tryEmit(deletedMsg) }
        }
    }

    // --- TRANSACTIONS ---
    fun saveTransaction(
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
        transactionDateMillis: Long,
        successMsg: String
    ) {
        viewModelScope.launch {
            repository.upsertTransaction(
                currentUserId, id, type, category, title, amount,
                paymentMethod, customerId, customerName, settled, notes, transactionDateMillis
            ).onSuccess { _events.tryEmit(successMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Error") }
        }
    }

    fun settleDebt(txId: String, successMsg: String) {
        viewModelScope.launch {
            repository.settleDebt(currentUserId, txId)
                .onSuccess { _events.tryEmit(successMsg) }
        }
    }

    fun deleteTransaction(id: String, deletedMsg: String) {
        viewModelScope.launch {
            repository.deleteTransaction(currentUserId, id)
                .onSuccess { _events.tryEmit(deletedMsg) }
        }
    }

    // --- TASKS ---
    fun saveTask(
        context: Context,
        id: String?,
        title: String,
        description: String,
        priority: TaskPriority,
        status: TaskStatus,
        dueAtMillis: Long,
        reminderEnabled: Boolean,
        relatedCustomerName: String,
        successMsg: String
    ) {
        viewModelScope.launch {
            repository.upsertTask(
                currentUserId, id, title, description, priority, status, dueAtMillis, reminderEnabled, relatedCustomerName
            ).onSuccess { entity ->
                NotificationHelper.scheduleTaskReminder(context, entity)
                _events.tryEmit(successMsg)
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Error")
            }
        }
    }

    fun toggleTaskCompleted(context: Context, taskId: String) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(currentUserId, taskId)
                .onSuccess {
                    NotificationHelper.cancelTaskReminder(context, taskId)
                }
        }
    }

    fun deleteTask(context: Context, id: String, deletedMsg: String) {
        viewModelScope.launch {
            NotificationHelper.cancelTaskReminder(context, id)
            repository.deleteTask(currentUserId, id)
                .onSuccess { _events.tryEmit(deletedMsg) }
        }
    }

    // --- DOCUMENTS & BACKUP ---
    fun uploadDocument(
        uri: Uri,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        category: DocumentCategory,
        uploadedMsg: String,
        savedLocalMsg: String
    ) {
        viewModelScope.launch {
            repository.addDocument(currentUserId, uri, fileName, mimeType, sizeBytes, category)
                .onSuccess { doc ->
                    _events.tryEmit(if (doc.uploaded) uploadedMsg else savedLocalMsg)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Error") }
        }
    }

    fun deleteDocument(id: String, deletedMsg: String) {
        viewModelScope.launch {
            repository.deleteDocument(currentUserId, id)
                .onSuccess { _events.tryEmit(deletedMsg) }
        }
    }

    suspend fun generateBackupJson(): String = repository.exportBackupJson(currentUserId)

    fun restoreBackupJson(rawJson: String, restoredMsg: String) {
        viewModelScope.launch {
            repository.restoreBackupJson(currentUserId, rawJson)
                .onSuccess { _events.tryEmit(restoredMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Restore error") }
        }
    }
}
