package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        CustomerEntity::class,
        ProductEntity::class,
        OrderEntity::class,
        TransactionEntity::class,
        TaskEntity::class,
        DocumentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BizFlowDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun customerDao(): CustomerDao
    abstract fun productDao(): ProductDao
    abstract fun orderDao(): OrderDao
    abstract fun transactionDao(): TransactionDao
    abstract fun taskDao(): TaskDao
    abstract fun documentDao(): DocumentDao

    companion object {
        @Volatile
        private var instance: BizFlowDatabase? = null

        fun getInstance(context: Context): BizFlowDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BizFlowDatabase::class.java,
                    "bizflow_offline.db"
                ).build().also { instance = it }
            }
        }
    }
}
