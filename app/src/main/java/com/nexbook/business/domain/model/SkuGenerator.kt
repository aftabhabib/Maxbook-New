package com.nexbook.business.domain.model

import java.util.Locale

/**
 * Generates deterministic, uppercase, human-readable SKUs for catalog items.
 * Example: category="Electronics", brand="Sony", name="Wireless Headphones" -> "ELE-SON-WIR-001"
 */
object SkuGenerator {

    private val NON_ALNUM = Regex("[^A-Za-z0-9]+")

    fun generateSku(
        name: String,
        category: String = "",
        brand: String = "",
        existingSkus: Collection<String> = emptyList(),
        isService: Boolean = false
    ): String {
        val taken = existingSkus
            .map { it.trim().uppercase(Locale.US) }
            .filter { it.isNotBlank() }
            .toSet()

        val catPart = if (isService) "SRV" else tokenPart(category, fallback = "GEN", length = 3)
        val brandPart = tokenPart(brand, fallback = "", length = 3)
        val namePart = tokenPart(name, fallback = if (isService) "JOB" else "ITM", length = 3)

        val prefix = listOf(catPart, brandPart, namePart)
            .filter { it.isNotBlank() }
            .joinToString("-")

        var seq = 1
        while (seq <= 9999) {
            val candidate = "$prefix-${seq.toString().padStart(3, '0')}"
            if (candidate !in taken) return candidate
            seq++
        }

        val fallbackSuffix = (System.currentTimeMillis() % 100000L).toString().padStart(5, '0')
        return "$prefix-$fallbackSuffix"
    }

    private fun tokenPart(raw: String, fallback: String, length: Int): String {
        val cleaned = raw.trim().replace(NON_ALNUM, "").uppercase(Locale.US)
        if (cleaned.isEmpty()) return fallback
        return cleaned.take(length)
    }
}
