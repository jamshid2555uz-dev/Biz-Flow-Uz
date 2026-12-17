package com.example.data.model

enum class AppLanguage(val code: String, val displayName: String) {
    UZ("uz", "O'zbekcha"),
    RU("ru", "Русский"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UZ
    }
}

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class CurrencyCode(val symbol: String) {
    UZS("so'm"),
    USD("$"),
    RUB("₽"),
    EUR("€");

    companion object {
        fun fromRaw(raw: String?): CurrencyCode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UZS
    }
}

enum class OrderStatus {
    NEW, IN_PROGRESS, COMPLETED, CANCELLED;

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW
    }
}

enum class TransactionType {
    INCOME, EXPENSE, DEBT_GIVEN, DEBT_RECEIVED;

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INCOME
    }
}

enum class PaymentMethod {
    CASH, CARD, TRANSFER;

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class TaskPriority {
    LOW, MEDIUM, HIGH;

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class TaskStatus {
    TODO, IN_PROGRESS, DONE;

    companion object {
        fun fromRaw(raw: String?): TaskStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TODO
    }
}

enum class DocumentCategory {
    RECEIPT, INVOICE, CONTRACT, REPORT;

    companion object {
        fun fromRaw(raw: String?): DocumentCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RECEIPT
    }
}

enum class SyncState {
    SYNCED, PENDING_UPSERT, PENDING_DELETE
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
