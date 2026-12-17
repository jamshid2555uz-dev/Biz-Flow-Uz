package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyCode
import com.example.data.model.DocumentCategory
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.SyncState
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionType

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val businessName: String,
    val ownerName: String,
    val email: String = "",
    val phone: String = "",
    val currency: String = CurrencyCode.UZS.name,
    val language: String = AppLanguage.UZ.code,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val fcmToken: String? = null,
    val syncState: String = SyncState.PENDING_UPSERT.name,
    val syncedToCloud: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val localUpdatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val company: String = "",
    val address: String = "",
    val notes: String = "",
    val totalSpent: Double = 0.0,
    val debtBalance: Double = 0.0,
    val ordersCount: Long = 0L,
    val syncState: String = SyncState.PENDING_UPSERT.name,
    val syncedToCloud: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val localUpdatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val sku: String = "",
    val category: String = "",
    val unit: String = "pcs",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val stockQty: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val syncState: String = SyncState.PENDING_UPSERT.name,
    val syncedToCloud: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val localUpdatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val orderNumber: String,
    val customerId: String = "",
    val customerName: String,
    val itemsSummary: String,
    val itemsJson: String = "",
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val status: String = OrderStatus.NEW.name,
    val notes: String = "",
    val dueDateMillis: Long = 0L,
    val syncState: String = SyncState.PENDING_UPSERT.name,
    val syncedToCloud: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val localUpdatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String = TransactionType.INCOME.name,
    val category: String = "Sales",
    val title: String,
    val amount: Double,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val customerId: String = "",
    val customerName: String = "",
    val orderId: String = "",
    val settled: Boolean = true,
    val notes: String = "",
    val transactionDateMillis: Long = System.currentTimeMillis(),
    val syncState: String = SyncState.PENDING_UPSERT.name,
    val syncedToCloud: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val localUpdatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.TODO.name,
    val completed: Boolean = false,
    val dueAtMillis: Long = System.currentTimeMillis(),
    val reminderEnabled: Boolean = false,
    val relatedCustomerName: String = "",
    val syncState: String = SyncState.PENDING_UPSERT.name,
    val syncedToCloud: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val localUpdatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val localUri: String = "",
    val category: String = DocumentCategory.RECEIPT.name,
    val uploaded: Boolean = false,
    val syncState: String = SyncState.PENDING_UPSERT.name,
    val syncedToCloud: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val localUpdatedAtMillis: Long = System.currentTimeMillis()
)
