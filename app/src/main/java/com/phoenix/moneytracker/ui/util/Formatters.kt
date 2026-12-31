package com.phoenix.moneytracker.ui.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val indianNumberFormat: NumberFormat
    get() = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

fun formatPaise(paise: Long): String {
    val prefix = if (paise < 0) "-₹" else "₹"
    return prefix + indianNumberFormat.format(abs(paise) / 100.0)
}

fun monthBounds(ym: YearMonth): Pair<Long, Long> {
    val zone = ZoneId.systemDefault()
    val start = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    return start to end
}

fun timestampToLocalDate(ts: Long): LocalDate =
    Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()

fun formatDateHeader(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("dd MMM yyyy (EEE)", Locale.ENGLISH))

fun formatTime(ts: Long): String =
    Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))

fun formatYearMonth(ym: YearMonth): String =
    ym.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))

/** Evaluates expressions like "120+45.5×2" into paise (Long), or null if invalid. */
fun evaluateToPaise(raw: String): Long? {
    val expr = raw.replace("×", "*").replace("÷", "/").trim()
    if (expr.isEmpty()) return null
    val tokens = mutableListOf<String>()
    var i = 0
    while (i < expr.length) {
        val c = expr[i]
        when {
            c.isDigit() || c == '.' -> {
                val sb = StringBuilder()
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                    sb.append(expr[i++])
                }
                tokens.add(sb.toString())
            }
            c in listOf('+', '-', '*', '/') -> {
                tokens.add(c.toString())
                i++
            }
            else -> i++
        }
    }
    if (tokens.isEmpty()) return null
    if (tokens.last() in listOf("+", "-", "*", "/")) tokens.removeAt(tokens.lastIndex)
    if (tokens.isEmpty()) return null

    // First pass: * and /
    val nums = mutableListOf<Double>()
    val ops = mutableListOf<String>()
    var idx = 0
    val first = tokens[idx++].toDoubleOrNull() ?: return null
    nums.add(first)

    while (idx + 1 < tokens.size) {
        val op = tokens[idx++]
        val next = tokens[idx++].toDoubleOrNull() ?: return null
        when (op) {
            "*" -> nums[nums.lastIndex] = nums.last() * next
            "/" -> {
                if (next == 0.0) return null
                nums[nums.lastIndex] = nums.last() / next
            }
            "+", "-" -> {
                ops.add(op)
                nums.add(next)
            }
        }
    }

    // Second pass: + and -
    var result = nums[0]
    for (k in ops.indices) {
        result = if (ops[k] == "+") result + nums[k + 1] else result - nums[k + 1]
    }
    if (result.isNaN() || result.isInfinite() || result <= 0.0) return null
    return (result * 100.0).roundToLong()
}
