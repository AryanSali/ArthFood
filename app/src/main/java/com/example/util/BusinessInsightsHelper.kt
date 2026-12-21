package com.example.util

import com.example.data.model.CustomerKhataEntry
import com.example.data.model.CustomerKhataLedger
import com.example.data.model.CustomerPayment
import com.example.data.model.CustomerSummary
import com.example.data.model.DateRangePreset
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProfitOrderScope
import com.example.data.model.ProfitTrendBucket
import com.example.data.model.TopItemInsight
import java.util.Calendar

object BusinessInsightsHelper {

    fun customerKeyFor(name: String, phone: String): String {
        val p = phone.filter { it.isDigit() }.takeLast(10)
        return if (p.length >= 7) "P:$p" else "N:${name.trim().lowercase()}"
    }

    fun customerKeyForOrder(order: OrderRecord): String =
        customerKeyFor(order.customerName, order.customerPhone)

    fun filterOrdersForScope(
        orders: List<OrderRecord>,
        startMs: Long,
        endMs: Long,
        scope: ProfitOrderScope
    ): List<OrderRecord> {
        return orders.filter { o ->
            o.status != OrderStatus.CANCELLED &&
                o.createdAt in startMs..endMs &&
                when (scope) {
                    ProfitOrderScope.ALL_ACTIVE -> true
                    ProfitOrderScope.SENT_ONLY -> o.isSent
                    ProfitOrderScope.PAID_ONLY -> o.paymentStatus == PaymentStatus.PAID
                }
        }
    }

    fun computeProfitTrend(
        orders: List<OrderRecord>,
        startMs: Long,
        endMs: Long,
        preset: DateRangePreset,
        scope: ProfitOrderScope = ProfitOrderScope.ALL_ACTIVE
    ): List<ProfitTrendBucket> {
        val filtered = filterOrdersForScope(orders, startMs, endMs, scope)
            .sortedBy { it.createdAt }
        if (filtered.isEmpty()) return emptyList()

        return when (preset) {
            DateRangePreset.TODAY -> {
                val cal = Calendar.getInstance()
                val slotGrouped = linkedMapOf<Int, MutableList<OrderRecord>>()
                filtered.forEach { o ->
                    cal.timeInMillis = o.createdAt
                    val slot = (cal.get(Calendar.HOUR_OF_DAY) / 4) // 0..5 (4h windows)
                    slotGrouped.getOrPut(slot) { mutableListOf() }.add(o)
                }
                val minSlot = slotGrouped.keys.min()
                val maxSlot = slotGrouped.keys.max()
                (minSlot..maxSlot).map { slot ->
                    val label = when (slot) {
                        0 -> "12a–4a"
                        1 -> "4a–8a"
                        2 -> "8a–12p"
                        3 -> "12p–4p"
                        4 -> "4p–8p"
                        else -> "8p–12a"
                    }
                    buildBucket(
                        key = "H$slot",
                        label = label,
                        bucketOrders = slotGrouped[slot].orEmpty()
                    )
                }
            }

            else -> {
                val minTs = filtered.first().createdAt
                val maxTs = filtered.last().createdAt
                val spanDays = ((maxTs - minTs) / 86_400_000L).coerceAtLeast(0L)

                when {
                    spanDays <= 14L -> {
                        // Daily buckets (contiguous across range when <= 10 days, otherwise active days)
                        val byDay = linkedMapOf<String, MutableList<OrderRecord>>()
                        filtered.forEach { o ->
                            val k = Formatters.formatFileDateStamp(o.createdAt)
                            byDay.getOrPut(k) { mutableListOf() }.add(o)
                        }
                        if (spanDays <= 9L && byDay.size > 1) {
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = minTs
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            val endCal = Calendar.getInstance().apply {
                                timeInMillis = maxTs
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            val out = mutableListOf<ProfitTrendBucket>()
                            while (!cal.after(endCal)) {
                                val ms = cal.timeInMillis
                                val k = Formatters.formatFileDateStamp(ms)
                                out.add(buildBucket(k, Formatters.formatDayMonth(ms), byDay[k].orEmpty()))
                                cal.add(Calendar.DAY_OF_YEAR, 1)
                            }
                            out
                        } else {
                            byDay.entries.map { (k, list) ->
                                buildBucket(k, Formatters.formatDayMonth(list.first().createdAt), list)
                            }
                        }
                    }

                    spanDays <= 60L -> {
                        // Weekly buckets (start of week)
                        val byWeek = linkedMapOf<String, MutableList<OrderRecord>>()
                        val weekLabelByKey = linkedMapOf<String, String>()
                        val cal = Calendar.getInstance()
                        filtered.forEach { o ->
                            cal.timeInMillis = o.createdAt
                            cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                            cal.set(Calendar.HOUR_OF_DAY, 0)
                            cal.set(Calendar.MINUTE, 0)
                            cal.set(Calendar.SECOND, 0)
                            cal.set(Calendar.MILLISECOND, 0)
                            val wkMs = cal.timeInMillis
                            val k = Formatters.formatFileDateStamp(wkMs)
                            weekLabelByKey.putIfAbsent(k, Formatters.formatDayMonth(wkMs))
                            byWeek.getOrPut(k) { mutableListOf() }.add(o)
                        }
                        byWeek.entries.map { (k, list) ->
                            buildBucket(k, weekLabelByKey[k] ?: k, list)
                        }
                    }

                    else -> {
                        // Monthly buckets
                        val byMonth = linkedMapOf<String, MutableList<OrderRecord>>()
                        val labelByKey = linkedMapOf<String, String>()
                        filtered.forEach { o ->
                            val k = Formatters.formatMonthKey(o.createdAt)
                            labelByKey.putIfAbsent(k, Formatters.formatMonthYear(o.createdAt))
                            byMonth.getOrPut(k) { mutableListOf() }.add(o)
                        }
                        byMonth.entries.map { (k, list) ->
                            buildBucket(k, labelByKey[k] ?: k, list)
                        }
                    }
                }
            }
        }
    }

    private fun buildBucket(
        key: String,
        label: String,
        bucketOrders: List<OrderRecord>
    ): ProfitTrendBucket {
        val sales = Formatters.round2(bucketOrders.sumOf { it.grandTotal })
        val cost = Formatters.round2(bucketOrders.sumOf { it.totalVendorCost })
        val net = Formatters.round2(sales - cost)
        val margin = if (sales > 0.0) Formatters.round2((net / sales) * 100.0) else 0.0
        return ProfitTrendBucket(
            key = key,
            label = label,
            sales = sales,
            vendorCost = cost,
            netProfit = net,
            marginPercent = margin,
            orderCount = bucketOrders.size
        )
    }

    fun computeTopItemInsights(
        orders: List<OrderRecord>,
        startMs: Long,
        endMs: Long,
        scope: ProfitOrderScope = ProfitOrderScope.ALL_ACTIVE,
        limit: Int = 5
    ): List<TopItemInsight> {
        val filtered = filterOrdersForScope(orders, startMs, endMs, scope)
        if (filtered.isEmpty()) return emptyList()

        data class Accum(
            val displayName: String,
            var packs: Int = 0,
            var grams: Int = 0,
            var sales: Double = 0.0,
            var cost: Double = 0.0
        )

        val map = linkedMapOf<String, Accum>()
        filtered.forEach { order ->
            order.items.forEach { li ->
                val cleanName = li.itemName.trim().ifBlank { "Item" }
                val key = cleanName.lowercase()
                val acc = map.getOrPut(key) { Accum(cleanName) }
                acc.packs += li.quantity.coerceAtLeast(0)
                acc.grams += li.totalGrams.coerceAtLeast(0)
                acc.sales += li.lineSaleTotal
                acc.cost += li.lineCostTotal
            }
        }

        val totalItemSales = map.values.sumOf { it.sales }
        return map.values
            .map { acc ->
                val salesR = Formatters.round2(acc.sales)
                val costR = Formatters.round2(acc.cost)
                val profitR = Formatters.round2(salesR - costR)
                val margin = if (salesR > 0.0) Formatters.round2((profitR / salesR) * 100.0) else 0.0
                val share = if (totalItemSales > 0.0) Formatters.round2((salesR / totalItemSales) * 100.0) else 0.0
                TopItemInsight(
                    itemName = acc.displayName,
                    totalPacks = acc.packs,
                    totalGrams = acc.grams,
                    totalSales = salesR,
                    totalCost = costR,
                    netProfit = profitR,
                    marginPercent = margin,
                    salesSharePercent = share
                )
            }
            .sortedWith(compareByDescending<TopItemInsight> { it.totalSales }.thenByDescending { it.totalPacks })
            .take(limit.coerceAtLeast(1))
    }

    fun buildCustomerKhataLedger(
        customer: CustomerSummary,
        orders: List<OrderRecord>,
        payments: List<CustomerPayment>
    ): CustomerKhataLedger {
        val custOrders = orders
            .filter { it.status != OrderStatus.CANCELLED && customerKeyForOrder(it) == customer.key }
            .sortedByDescending { it.createdAt }
        val invNumbers = custOrders.map { it.invoiceNumber }.filter { it.isNotBlank() }.toSet()

        val custPayments = payments
            .filter { it.customerKey == customer.key || (it.invoiceNumber.isNotBlank() && it.invoiceNumber in invNumbers) }
            .sortedByDescending { it.paymentDate }

        val timeline = (
            custOrders.map { CustomerKhataEntry.OrderEntry(it, it.createdAt) } +
                custPayments.map { CustomerKhataEntry.PaymentEntry(it, it.paymentDate) }
            ).sortedByDescending { it.timestamp }

        val openOrders = custOrders
            .filter { it.balanceDue > 0.0 }
            .sortedBy { it.createdAt }

        return CustomerKhataLedger(
            customer = customer,
            openOrders = openOrders,
            allOrders = custOrders,
            payments = custPayments,
            timeline = timeline
        )
    }
}
