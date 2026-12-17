package com.example

import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyCode
import com.example.data.model.OrderStatus
import com.example.data.model.TransactionType
import com.example.export.ReportExporter
import com.example.i18n.formatMoney
import com.example.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BizFlowUnitTest {
    @Test
    fun defaultLanguageIsUzbekAndAllThreeLanguagesProvideSlogan() {
        assertEquals(AppLanguage.UZ, AppLanguage.fromCode(null))
        AppLanguage.entries.forEach { lang ->
            val strings = stringsFor(lang)
            assertEquals("Biz Flow", strings.appName)
            assertEquals("Biznesingiz bir joyda.", strings.slogan)
            assertTrue(strings.signInWithGoogle.isNotBlank())
        }
    }

    @Test
    fun currencyFormattingIncludesExpectedSymbols() {
        assertTrue(formatMoney(150000.0, CurrencyCode.UZS).contains("so'm"))
        assertTrue(formatMoney(42.5, CurrencyCode.USD).startsWith("$"))
        assertTrue(formatMoney(1200.0, CurrencyCode.RUB).contains("₽"))
        assertTrue(formatMoney(99.0, CurrencyCode.EUR).startsWith("€"))
    }

    @Test
    fun csvReportIncludesOrdersTransactionsAndInventory() {
        val orders = listOf(
            OrderEntity(
                id = "o1",
                userId = "u1",
                orderNumber = "ORD-101",
                customerName = "Azizbek",
                itemsSummary = "2x Coffee",
                totalAmount = 200.0,
                paidAmount = 200.0,
                status = OrderStatus.COMPLETED.name
            )
        )
        val txs = listOf(
            TransactionEntity(
                id = "t1",
                userId = "u1",
                type = TransactionType.INCOME.name,
                category = "Sales",
                title = "ORD-101",
                amount = 200.0
            )
        )
        val products = listOf(
            ProductEntity(
                id = "p1",
                userId = "u1",
                name = "Coffee",
                sellPrice = 100.0,
                stockQty = 10L
            )
        )
        val csv = ReportExporter.generateCsvContent(orders, txs, products)
        assertTrue(csv.contains("ORD-101"))
        assertTrue(csv.contains("Azizbek"))
        assertTrue(csv.contains("Coffee"))
    }
}
