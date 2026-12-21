package com.example.util

import com.example.data.model.AppLanguage
import com.example.data.model.BusinessProfile
import com.example.data.model.CustomerSummary
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.export.QrCodeGenerator
import com.example.i18n.AppStrings
import com.example.i18n.StringsRepo

data class PackingPackEntry(
    val packGrams: Int,
    val quantity: Int,
    val totalGrams: Int
)

data class PackingItemGroup(
    val itemName: String,
    val totalPacks: Int,
    val totalGrams: Int,
    val packs: List<PackingPackEntry>
)

data class DailyPackingSummary(
    val orderCount: Int,
    val totalPacks: Int,
    val sentCount: Int,
    val inProcessCount: Int,
    val paidCount: Int,
    val unpaidCount: Int,
    val totalSales: Double,
    val totalCollected: Double,
    val totalDue: Double,
    val itemGroups: List<PackingItemGroup>
) {
    val sentFraction: Float get() = if (orderCount <= 0) 0f else (sentCount.toFloat() / orderCount).coerceIn(0f, 1f)
    val collectedFraction: Float get() = if (totalSales <= 0.0) 0f else (totalCollected / totalSales).toFloat().coerceIn(0f, 1f)
}

/**
 * Pure, unit-testable helper for the Orders daily packing & dispatch summary sheet
 * and WhatsApp payment reminder copy.
 */
object OrderPackingHelper {

    fun buildPackingSummary(orders: List<OrderRecord>): DailyPackingSummary {
        val active = orders.filter { it.status != OrderStatus.CANCELLED }
        if (active.isEmpty()) {
            return DailyPackingSummary(
                orderCount = 0,
                totalPacks = 0,
                sentCount = 0,
                inProcessCount = 0,
                paidCount = 0,
                unpaidCount = 0,
                totalSales = 0.0,
                totalCollected = 0.0,
                totalDue = 0.0,
                itemGroups = emptyList()
            )
        }

        val itemMap = linkedMapOf<String, MutableMap<Int, Int>>()
        var totalPacks = 0

        active.forEach { order ->
            order.items.forEach { line ->
                val cleanName = line.itemName.trim().ifBlank { "Item" }
                val packMap = itemMap.getOrPut(cleanName) { linkedMapOf() }
                val qty = line.quantity.coerceAtLeast(0)
                if (qty > 0) {
                    packMap[line.packGrams] = (packMap[line.packGrams] ?: 0) + qty
                    totalPacks += qty
                }
            }
        }

        val groups = itemMap.entries.map { (name, packsByGrams) ->
            val sortedPacks = packsByGrams.entries
                .sortedBy { it.key }
                .map { (grams, qty) ->
                    PackingPackEntry(
                        packGrams = grams,
                        quantity = qty,
                        totalGrams = grams * qty
                    )
                }
            PackingItemGroup(
                itemName = name,
                totalPacks = sortedPacks.sumOf { it.quantity },
                totalGrams = sortedPacks.sumOf { it.totalGrams },
                packs = sortedPacks
            )
        }.sortedWith(compareByDescending<PackingItemGroup> { it.totalPacks }.thenBy { it.itemName.lowercase() })

        val sentCount = active.count { it.isSent }
        val paidCount = active.count { it.paymentStatus == PaymentStatus.PAID }
        val totalSales = Formatters.round2(active.sumOf { it.grandTotal })
        val totalCollected = Formatters.round2(active.sumOf { it.effectivePaidAmount })
        val totalDue = Formatters.round2(active.sumOf { it.balanceDue })

        return DailyPackingSummary(
            orderCount = active.size,
            totalPacks = totalPacks,
            sentCount = sentCount,
            inProcessCount = active.size - sentCount,
            paidCount = paidCount,
            unpaidCount = active.size - paidCount,
            totalSales = totalSales,
            totalCollected = totalCollected,
            totalDue = totalDue,
            itemGroups = groups
        )
    }

    fun formatPackingListText(
        summary: DailyPackingSummary,
        businessName: String,
        dateRangeLabel: String
    ): String = buildString {
        appendLine("${businessName.ifBlank { "ArthFood Kitchen" }} — Packing List")
        appendLine("Period: $dateRangeLabel")
        appendLine("Orders: ${summary.orderCount} (${summary.inProcessCount} to send, ${summary.sentCount} sent)")
        appendLine("Total Packs: ${summary.totalPacks}")
        if (summary.itemGroups.isNotEmpty()) {
            appendLine()
            appendLine("Item Breakdown:")
            summary.itemGroups.forEach { group ->
                val packParts = group.packs.joinToString(", ") { entry ->
                    "${Formatters.formatGrams(entry.packGrams)} × ${entry.quantity}"
                }
                appendLine("• ${group.itemName}: $packParts (${Formatters.formatGrams(group.totalGrams)})")
            }
        }
        appendLine()
        append("Sales: ${Formatters.formatINR(summary.totalSales)} | Due: ${Formatters.formatINR(summary.totalDue)}")
    }

    fun buildPaymentReminderMessage(
        order: OrderRecord,
        profile: BusinessProfile,
        strings: AppStrings? = null
    ): String {
        val s = strings ?: StringsRepo.get(AppLanguage.EN)
        val ik = s.insightsAndKhata
        val greetingName = order.customerName.trim().ifBlank { s.common.walkInCustomer }
        val biz = profile.businessName.trim().ifBlank { "ArthFood Kitchen" }
        val cleanUpi = profile.upiId.trim()
        val upiPart = if (cleanUpi.isNotBlank()) {
            val upiLink = QrCodeGenerator.buildUpiPaymentUri(
                upiId = cleanUpi,
                payeeName = biz,
                amount = order.balanceDue,
                note = order.invoiceNumber
            )
            ik.reminderUpiSuffix(cleanUpi, upiLink)
        } else {
            ""
        }
        return ik.orderReminderTemplate(
            greetingName,
            biz,
            order.invoiceNumber,
            Formatters.formatINR(order.balanceDue),
            upiPart
        )
    }

    fun buildCustomerDueReminderMessage(
        customer: CustomerSummary,
        profile: BusinessProfile,
        strings: AppStrings? = null
    ): String {
        val s = strings ?: StringsRepo.get(AppLanguage.EN)
        val ik = s.insightsAndKhata
        val greetingName = customer.name.trim().ifBlank { s.common.walkInCustomer }
        val biz = profile.businessName.trim().ifBlank { "ArthFood Kitchen" }
        val cleanUpi = profile.upiId.trim()
        val upiPart = if (cleanUpi.isNotBlank()) {
            val upiLink = QrCodeGenerator.buildUpiPaymentUri(
                upiId = cleanUpi,
                payeeName = biz,
                amount = customer.pendingDue,
                note = greetingName
            )
            ik.reminderUpiSuffix(cleanUpi, upiLink)
        } else {
            ""
        }
        return ik.customerReminderTemplate(
            greetingName,
            biz,
            Formatters.formatINR(customer.pendingDue),
            upiPart
        )
    }
}
