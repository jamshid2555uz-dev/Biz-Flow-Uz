package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.serialization.Serializable

@Serializable
data class OrderLineItem(
    val productId: String = "",
    val productName: String = "",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class UserProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val businessName: String = "",
    val ownerName: String = "",
    val email: String = "",
    val phone: String = "",
    val currency: String = CurrencyCode.UZS.name,
    val language: String = AppLanguage.UZ.code,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val fcmToken: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val company: String = "",
    val address: String = "",
    val notes: String = "",
    val totalSpent: Double = 0.0,
    val debtBalance: Double = 0.0,
    val ordersCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sku: String = "",
    val category: String = "",
    val unit: String = "pcs",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val stockQty: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val itemsSummary: String = "",
    val itemsJson: String = "",
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val status: String = OrderStatus.NEW.name,
    val notes: String = "",
    val dueDateMillis: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.INCOME.name,
    val category: String = "Sales",
    val title: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val customerId: String = "",
    val customerName: String = "",
    val orderId: String = "",
    val settled: Boolean = true,
    val notes: String = "",
    val transactionDateMillis: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.TODO.name,
    val completed: Boolean = false,
    val dueAtMillis: Long = 0L,
    val reminderEnabled: Boolean = false,
    val relatedCustomerName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DocumentDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val category: String = DocumentCategory.RECEIPT.name,
    val uploaded: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Serializable
data class BizFlowBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val businessName: String = "",
    val ownerName: String = "",
    val currency: String = CurrencyCode.UZS.name,
    val customers: List<BackupCustomer> = emptyList(),
    val products: List<BackupProduct> = emptyList(),
    val orders: List<BackupOrder> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val tasks: List<BackupTask> = emptyList()
)

@Serializable
data class BackupCustomer(
    val id: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val company: String = "",
    val address: String = "",
    val notes: String = "",
    val totalSpent: Double = 0.0,
    val debtBalance: Double = 0.0,
    val ordersCount: Long = 0L
)

@Serializable
data class BackupProduct(
    val id: String,
    val name: String,
    val sku: String = "",
    val category: String = "",
    val unit: String = "pcs",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val stockQty: Long = 0L,
    val lowStockThreshold: Long = 5L
)

@Serializable
data class BackupOrder(
    val id: String,
    val orderNumber: String,
    val customerId: String = "",
    val customerName: String,
    val itemsSummary: String,
    val itemsJson: String = "",
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val status: String = OrderStatus.NEW.name,
    val notes: String = "",
    val dueDateMillis: Long = 0L
)

@Serializable
data class BackupTransaction(
    val id: String,
    val type: String,
    val category: String,
    val title: String,
    val amount: Double,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val customerId: String = "",
    val customerName: String = "",
    val orderId: String = "",
    val settled: Boolean = true,
    val notes: String = "",
    val transactionDateMillis: Long = System.currentTimeMillis()
)

@Serializable
data class BackupTask(
    val id: String,
    val title: String,
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.TODO.name,
    val completed: Boolean = false,
    val dueAtMillis: Long = 0L,
    val reminderEnabled: Boolean = false,
    val relatedCustomerName: String = ""
)
