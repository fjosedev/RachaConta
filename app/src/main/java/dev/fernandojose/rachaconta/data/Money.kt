package dev.fernandojose.rachaconta.data

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

private val amountPattern = Regex("[0-9]+([,.][0-9]{1,2})?")
private val amountInputPattern = Regex("(?:[0-9]+(?:[,.][0-9]{0,2})?)?")

fun isAmountInputAllowed(input: String): Boolean {
    if (input.length > 20 || !amountInputPattern.matches(input)) return false
    if (input.isEmpty()) return true
    val number = input.replace(',', '.').trimEnd('.')
    return BigDecimal(number).movePointRight(2) <= BigDecimal.valueOf(Long.MAX_VALUE)
}

fun parseAmountInCents(input: String): Long? {
    val value = input.trim()
    if (!amountPattern.matches(value)) return null
    val parts = value.replace(',', '.').split('.')
    val reais = parts[0].toLongOrNull() ?: return null
    val cents = parts.getOrNull(1)?.padEnd(2, '0')?.toLong() ?: 0L
    return try {
        Math.addExact(Math.multiplyExact(reais, 100L), cents).takeIf { it > 0 }
    } catch (_: ArithmeticException) {
        null
    }
}

fun formatAmountInReais(amountCents: Long): String =
    NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))
        .format(BigDecimal.valueOf(amountCents, 2))
