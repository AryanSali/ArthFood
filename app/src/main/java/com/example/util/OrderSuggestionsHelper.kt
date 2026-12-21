package com.example.util

import com.example.data.model.CatalogItem
import com.example.data.model.CustomerAutofillSuggestion
import com.example.data.model.CustomerSummary
import com.example.data.model.FrequentCatalogItem
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus

/**
 * Pure-Kotlin derivation and filtering helpers for:
 * - Returning customer & latest address autofill suggestions (#40, #41)
 * - Most-frequently ordered catalog items and default pack sizes for Quick Add (#67, #68)
 */
object OrderSuggestionsHelper {

    private fun customerGroupKey(phone: String, name: String): String {
        val digits = phone.filter { it.isDigit() }.takeLast(10)
        return if (digits.length >= 7) "P:$digits" else "N:${name.trim().lowercase()}"
    }

    fun buildCustomerAutofillSuggestions(
        orders: List<OrderRecord>,
        customerSummaries: List<CustomerSummary>
    ): List<CustomerAutofillSuggestion> {
        val summaryByKey = customerSummaries.associateBy { it.key }
        val ordersByKey = orders
            .filter { it.status != OrderStatus.CANCELLED }
            .groupBy { customerGroupKey(it.customerPhone, it.customerName) }

        val allKeys = (ordersByKey.keys + summaryByKey.keys).distinct()

        return allKeys.mapNotNull { key ->
            val groupOrders = ordersByKey[key].orEmpty().sortedByDescending { it.createdAt }
            val summary = summaryByKey[key]

            val latestName = groupOrders.firstOrNull { it.customerName.isNotBlank() }?.customerName?.trim()
                ?: summary?.name?.trim().orEmpty()
            val latestPhone = groupOrders.firstOrNull { it.customerPhone.isNotBlank() }?.customerPhone?.trim()
                ?: summary?.phone?.trim().orEmpty()
            val latestAddress = groupOrders.firstOrNull { it.customerAddress.isNotBlank() }?.customerAddress?.trim().orEmpty()

            if (latestName.isBlank() && latestPhone.isBlank()) return@mapNotNull null

            val orderCount = maxOf(groupOrders.size, summary?.orderCount ?: 0)
            val lastOrderAt = maxOf(
                groupOrders.firstOrNull()?.createdAt ?: 0L,
                summary?.lastOrderAt ?: 0L
            )

            CustomerAutofillSuggestion(
                name = latestName,
                phone = latestPhone,
                latestAddress = latestAddress,
                orderCount = orderCount,
                lastOrderAt = lastOrderAt
            )
        }.sortedWith(
            compareByDescending<CustomerAutofillSuggestion> { it.lastOrderAt }
                .thenByDescending { it.orderCount }
                .thenBy { it.name.lowercase() }
        )
    }

    fun filterCustomerSuggestions(
        query: String,
        suggestions: List<CustomerAutofillSuggestion>,
        limit: Int = 4
    ): List<CustomerAutofillSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || suggestions.isEmpty() || limit <= 0) return emptyList()

        val qLower = trimmed.lowercase()
        val qDigits = trimmed.filter { it.isDigit() }
        val isPhoneQuery = qDigits.isNotEmpty() && trimmed.all { it.isDigit() || it in "+- ()" }

        val ranked = suggestions.mapNotNull { s ->
            val nameLower = s.name.lowercase()
            val phoneDigits = s.phone.filter { it.isDigit() }

            val rank = when {
                isPhoneQuery && phoneDigits.startsWith(qDigits) -> 0
                isPhoneQuery && phoneDigits.contains(qDigits) -> 1
                !isPhoneQuery && nameLower.startsWith(qLower) -> 0
                !isPhoneQuery && nameLower.contains(qLower) -> 1
                SearchMatcher.matchesFuzzy(trimmed, listOf(s.name, s.phone)) -> 2
                else -> return@mapNotNull null
            }
            rank to s
        }

        return ranked
            .sortedWith(
                compareBy<Pair<Int, CustomerAutofillSuggestion>> { it.first }
                    .thenByDescending { it.second.lastOrderAt }
                    .thenByDescending { it.second.orderCount }
            )
            .map { it.second }
            .take(limit)
    }

    fun buildFrequentCatalogItems(
        catalogItems: List<CatalogItem>,
        orders: List<OrderRecord>,
        packSizes: List<Int>,
        maxCount: Int = 6
    ): List<FrequentCatalogItem> {
        if (catalogItems.isEmpty() || maxCount <= 0) return emptyList()

        val activeCatalog = catalogItems.filter { it.isActive }.ifEmpty { catalogItems }
        val defaultFallbackPack = packSizes.firstOrNull { it == 250 }
            ?: packSizes.firstOrNull()
            ?: 250

        val byId = activeCatalog.associateBy { it.id }
        val byName = activeCatalog.associateBy { it.name.trim().lowercase() }

        val freqByItemId = mutableMapOf<Long, Int>()
        val lastSeenByItemId = mutableMapOf<Long, Long>()
        val packCountsByItemId = mutableMapOf<Long, MutableMap<Int, Int>>()
        val packLatestByItemId = mutableMapOf<Long, MutableMap<Int, Long>>()

        orders
            .asSequence()
            .filter { it.status != OrderStatus.CANCELLED }
            .sortedByDescending { it.createdAt }
            .forEach { order ->
                order.items.forEach { line ->
                    val matched = line.catalogItemId?.let { byId[it] }
                        ?: byName[line.itemName.trim().lowercase()]
                        ?: return@forEach

                    freqByItemId[matched.id] = (freqByItemId[matched.id] ?: 0) + 1
                    val prevLast = lastSeenByItemId[matched.id] ?: 0L
                    if (order.createdAt > prevLast) {
                        lastSeenByItemId[matched.id] = order.createdAt
                    }

                    if (line.packGrams > 0) {
                        val counts = packCountsByItemId.getOrPut(matched.id) { mutableMapOf() }
                        counts[line.packGrams] = (counts[line.packGrams] ?: 0) + maxOf(1, line.quantity)
                        val latestMap = packLatestByItemId.getOrPut(matched.id) { mutableMapOf() }
                        val prevPackTs = latestMap[line.packGrams] ?: 0L
                        if (order.createdAt > prevPackTs) {
                            latestMap[line.packGrams] = order.createdAt
                        }
                    }
                }
            }

        return activeCatalog
            .map { item ->
                val count = freqByItemId[item.id] ?: 0
                val lastSeen = lastSeenByItemId[item.id] ?: 0L
                val packCounts = packCountsByItemId[item.id]
                val packLatest = packLatestByItemId[item.id]
                val bestPack = packCounts
                    ?.entries
                    ?.sortedWith(
                        compareByDescending<Map.Entry<Int, Int>> { it.value }
                            .thenByDescending { packLatest?.get(it.key) ?: 0L }
                            .thenBy { kotlin.math.abs(it.key - defaultFallbackPack) }
                    )
                    ?.firstOrNull()
                    ?.key
                    ?: defaultFallbackPack

                Triple(
                    FrequentCatalogItem(
                        item = item,
                        defaultPackGrams = bestPack,
                        orderFrequency = count
                    ),
                    lastSeen,
                    item.name.lowercase()
                )
            }
            .sortedWith(
                compareByDescending<Triple<FrequentCatalogItem, Long, String>> { it.first.orderFrequency }
                    .thenByDescending { it.second }
                    .thenBy { it.third }
            )
            .take(maxCount)
            .map { it.first }
    }
}
