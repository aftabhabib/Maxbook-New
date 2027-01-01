package com.nexbook.business.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object Money {
    const val MONEY_SCALE = 2
    const val QUANTITY_SCALE = 3
    val ZERO: BigDecimal = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
    val QTY_ZERO: BigDecimal = BigDecimal.ZERO.setScale(QUANTITY_SCALE, RoundingMode.HALF_UP)

    val SUPPORTED_CURRENCIES = listOf(
        "PKR", "USD", "AED", "SAR", "GBP", "EUR", "CAD", "AUD", "JPY", "INR"
    )

    private val symbols = DecimalFormatSymbols(Locale.US)

    fun parse(raw: String?): BigDecimal {
        if (raw.isNullOrBlank()) return ZERO
        val cleaned = raw.trim().replace(",", "")
        return runCatching { BigDecimal(cleaned).setScale(MONEY_SCALE, RoundingMode.HALF_UP) }
            .getOrDefault(ZERO)
    }

    fun parseQty(raw: String?): BigDecimal {
        if (raw.isNullOrBlank()) return QTY_ZERO
        val cleaned = raw.trim().replace(",", "")
        return runCatching { BigDecimal(cleaned).setScale(QUANTITY_SCALE, RoundingMode.HALF_UP) }
            .getOrDefault(QTY_ZERO)
    }

    fun scale(value: BigDecimal): BigDecimal = value.setScale(MONEY_SCALE, RoundingMode.HALF_UP)

    fun scaleQty(value: BigDecimal): BigDecimal = value.setScale(QUANTITY_SCALE, RoundingMode.HALF_UP)

    fun toCanonical(value: BigDecimal): String = scale(value).toPlainString()

    fun toCanonicalQty(value: BigDecimal): String = scaleQty(value).toPlainString()

    fun currencySymbol(currency: String): String = when (currency.uppercase(Locale.US)) {
        "PKR" -> "Rs."
        "USD" -> "$"
        "AED" -> "AED"
        "SAR" -> "SAR"
        "GBP" -> "£"
        "EUR" -> "€"
        "CAD" -> "C$"
        "AUD" -> "A$"
        "JPY" -> "¥"
        "INR" -> "₹"
        else -> currency.uppercase(Locale.US)
    }

    fun format(amount: BigDecimal, currency: String = "PKR"): String {
        val scaled = scale(amount)
        val negative = scaled < BigDecimal.ZERO
        val absVal = scaled.abs()
        val pattern = if (currency.equals("JPY", ignoreCase = true)) "#,##0" else "#,##0.00"
        val df = DecimalFormat(pattern, symbols)
        val sym = currencySymbol(currency)
        val prefix = if (negative) "-$sym " else "$sym "
        return prefix + df.format(absVal)
    }

    fun formatPlain(amount: BigDecimal): String {
        val df = DecimalFormat("#,##0.00", symbols)
        return df.format(scale(amount))
    }

    fun formatQty(qty: BigDecimal): String {
        val scaled = scaleQty(qty).stripTrailingZeros()
        val df = DecimalFormat("#,##0.###", symbols)
        return df.format(if (scaled.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else scaled)
    }
}
