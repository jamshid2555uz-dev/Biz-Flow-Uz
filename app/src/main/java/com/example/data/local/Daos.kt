package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileOnce(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("SELECT * FROM user_profiles WHERE userId = :userId AND syncState = 'PENDING_UPSERT' LIMIT 1")
    suspend fun getPendingUpsert(userId: String): UserProfileEntity?
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE userId = :userId AND syncState != 'PENDING_DELETE' ORDER BY localUpdatedAtMillis DESC")
    fun observeAll(userId: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE userId = :userId AND syncState != 'PENDING_DELETE'")
    suspend fun getAllActiveOnce(userId: String): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE userId = :userId")
    suspend fun getAllIncludingPendingOnce(userId: String): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CustomerEntity>)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM customers WHERE userId = :userId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(userId: String): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE userId = :userId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(userId: String): List<CustomerEntity>
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE userId = :userId AND syncState != 'PENDING_DELETE' ORDER BY name ASC")
    fun observeAll(userId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE userId = :userId AND syncState != 'PENDING_DELETE'")
    suspend fun getAllActiveOnce(userId: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE userId = :userId")
    suspend fun getAllIncludingPendingOnce(userId: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM products WHERE userId = :userId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(userId: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE userId = :userId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(userId: String): List<ProductEntity>
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders WHERE userId = :userId AND syncState != 'PENDING_DELETE' ORDER BY createdAtMillis DESC")
    fun observeAll(userId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE userId = :userId AND syncState != 'PENDING_DELETE'")
    suspend fun getAllActiveOnce(userId: String): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE userId = :userId")
    suspend fun getAllIncludingPendingOnce(userId: String): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<OrderEntity>)

    @Query("DELETE FROM orders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM orders WHERE userId = :userId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(userId: String): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE userId = :userId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(userId: String): List<OrderEntity>
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE userId = :userId AND syncState != 'PENDING_DELETE' ORDER BY transactionDateMillis DESC")
    fun observeAll(userId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE userId = :userId AND syncState != 'PENDING_DELETE'")
    suspend fun getAllActiveOnce(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE userId = :userId")
    suspend fun getAllIncludingPendingOnce(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM transactions WHERE userId = :userId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE userId = :userId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(userId: String): List<TransactionEntity>
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE userId = :userId AND syncState != 'PENDING_DELETE' ORDER BY completed ASC, dueAtMillis ASC")
    fun observeAll(userId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE userId = :userId AND syncState != 'PENDING_DELETE'")
    suspend fun getAllActiveOnce(userId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE userId = :userId")
    suspend fun getAllIncludingPendingOnce(userId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM tasks WHERE userId = :userId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(userId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE userId = :userId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(userId: String): List<TaskEntity>
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE userId = :userId AND syncState != 'PENDING_DELETE' ORDER BY createdAtMillis DESC")
    fun observeAll(userId: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE userId = :userId")
    suspend fun getAllIncludingPendingOnce(userId: String): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DocumentEntity>)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM documents WHERE userId = :userId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(userId: String): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE userId = :userId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(userId: String): List<DocumentEntity>
}
