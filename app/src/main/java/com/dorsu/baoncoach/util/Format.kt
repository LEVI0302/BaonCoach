package com.dorsu.baoncoach.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Philippine peso formatting, e.g. ₱1,234.50. Pure Kotlin (unit-testable). */
fun money(amount: Double): String {
    val value = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return "₱" + String.format(Locale.US, "%,.2f", value)
}

fun moneyShort(amount: Double): String {
    val value = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return if (value == value.toLong().toDouble()) {
        "₱" + String.format(Locale.US, "%,d", value.toLong())
    } else {
        money(value)
    }
}

fun formatDate(millis: Long): String =
    SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(millis))

fun isToday(millis: Long): Boolean {
    val today = Calendar.getInstance()
    val thatDay = Calendar.getInstance().apply { timeInMillis = millis }
    return today.get(Calendar.YEAR) == thatDay.get(Calendar.YEAR) &&
        today.get(Calendar.DAY_OF_YEAR) == thatDay.get(Calendar.DAY_OF_YEAR)
}

fun isYesterday(millis: Long): Boolean {
    val yesterday = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -1)
    }
    val thatDay = Calendar.getInstance().apply { timeInMillis = millis }
    return yesterday.get(Calendar.YEAR) == thatDay.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == thatDay.get(Calendar.DAY_OF_YEAR)
}

fun relativeDayLabel(millis: Long): String = when {
    isToday(millis) -> "Today"
    isYesterday(millis) -> "Yesterday"
    else -> formatDate(millis)
}

/** Local midnight of the given day — used by the date stepper on the
 *  Add Expense screen so back-dated demo entries land on the right day. */
fun startOfDay(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}
