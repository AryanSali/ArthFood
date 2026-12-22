package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.round

object Formatters {
    private val inLocale = Locale("en", "IN")

    private fun threadLocalDateFormat(pattern: String, locale: Locale = Locale.ENGLISH): ThreadLocal<SimpleDateFormat> =
        object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat(pattern, locale)
        }

    // SimpleDateFormat and DecimalFormat are not thread-safe, so each thread gets its own cached instance.
    private val dateFormat = threadLocalDateFormat("dd MMM yyyy")
    private val dateTimeFormat = threadLocalDateFormat("dd MMM yyyy, hh:mm a")
    private val dayMonthFormat = threadLocalDateFormat("dd MMM")
    private val monthYearFormat = threadLocalDateFormat("MMM yy")
    private val fileDateStampFormat = threadLocalDateFormat("yyyy-MM-dd")
    private val monthKeyFormat = threadLocalDateFormat("yyyy-MM")
    private val isoUtcFormat: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    private val localizedDateFormat: ThreadLocal<Pair<Locale, SimpleDateFormat>> = ThreadLocal()

    private val compactNumberFormat: ThreadLocal<DecimalFormat> = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat = DecimalFormat("#,##0.##")
    }

    fun round2(value: Double): Double = round(value * 100.0) / 100.0

    fun formatINR(amount: Double): String {
        val safe = round2(amount)
        val isNegative = safe < 0.0
        val absVal = kotlin.math.abs(safe)
        val totalPaise = kotlin.math.round(absVal * 100.0).toLong()
        val rupees = totalPaise / 100L
        val paise = (totalPaise % 100L).toInt()
        val rupeesFormatted = formatIndianInteger(rupees)
        val paiseStr = paise.toString().padStart(2, '0')
        return if (isNegative) "-₹$rupeesFormatted.$paiseStr" else "₹$rupeesFormatted.$paiseStr"
    }

    private fun formatIndianInteger(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    fun formatCompactNumber(value: Double): String = compactNumberFormat.get()!!.format(value)

    fun formatDate(millis: Long): String = dateFormat.get()!!.format(Date(millis))

    fun formatDateLocalized(millis: Long): String {
        val currentLocale = Locale.getDefault()
        val cached = localizedDateFormat.get()
        val formatter = if (cached != null && cached.first == currentLocale) {
            cached.second
        } else {
            SimpleDateFormat("dd MMM yyyy", currentLocale).also {
                localizedDateFormat.set(currentLocale to it)
            }
        }
        return formatter.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String = dateTimeFormat.get()!!.format(Date(millis))

    fun formatDayMonth(millis: Long): String = dayMonthFormat.get()!!.format(Date(millis))

    fun formatMonthYear(millis: Long): String = monthYearFormat.get()!!.format(Date(millis))

    fun formatFileDateStamp(millis: Long = System.currentTimeMillis()): String =
        fileDateStampFormat.get()!!.format(Date(millis))

    fun formatMonthKey(millis: Long): String = monthKeyFormat.get()!!.format(Date(millis))

    fun formatIsoUtc(millis: Long): String = isoUtcFormat.get()!!.format(Date(millis))

    fun formatGrams(grams: Int): String {
        return if (grams >= 1000 && grams % 1000 == 0) {
            "${grams / 1000} kg"
        } else if (grams >= 1000) {
            String.format(inLocale, "%.2f kg", grams / 1000.0)
        } else {
            "$grams g"
        }
    }
}
