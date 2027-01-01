package com.nexbook.business.domain.model

import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale

data class CountryOption(
    val isoCode: String,
    val dialCode: String,
    val name: String,
    val flagEmoji: String = isoToFlagEmoji(isoCode)
) {
    companion object {
        fun isoToFlagEmoji(iso: String): String {
            val upper = iso.trim().uppercase(Locale.US)
            if (upper.length != 2) return "\uD83C\uDF10"
            val first = Character.codePointAt(upper, 0) - 0x41 + 0x1F1E6
            val second = Character.codePointAt(upper, 1) - 0x41 + 0x1F1E6
            return String(Character.toChars(first)) + String(Character.toChars(second))
        }
    }
}

object PhoneNumberHelper {
    private val phoneUtil: PhoneNumberUtil by lazy { PhoneNumberUtil.getInstance() }

    val SUPPORTED_COUNTRIES = listOf(
        CountryOption("PK", "+92", "Pakistan"),
        CountryOption("AE", "+971", "United Arab Emirates"),
        CountryOption("SA", "+966", "Saudi Arabia"),
        CountryOption("QA", "+974", "Qatar"),
        CountryOption("KW", "+965", "Kuwait"),
        CountryOption("BH", "+973", "Bahrain"),
        CountryOption("OM", "+968", "Oman"),
        CountryOption("US", "+1", "United States"),
        CountryOption("GB", "+44", "United Kingdom"),
        CountryOption("CA", "+1", "Canada"),
        CountryOption("AU", "+61", "Australia"),
        CountryOption("NZ", "+64", "New Zealand"),
        CountryOption("DE", "+49", "Germany"),
        CountryOption("FR", "+33", "France"),
        CountryOption("IT", "+39", "Italy"),
        CountryOption("ES", "+34", "Spain"),
        CountryOption("NL", "+31", "Netherlands"),
        CountryOption("CH", "+41", "Switzerland"),
        CountryOption("SE", "+46", "Sweden"),
        CountryOption("NO", "+47", "Norway"),
        CountryOption("DK", "+45", "Denmark"),
        CountryOption("IE", "+353", "Ireland"),
        CountryOption("PT", "+351", "Portugal"),
        CountryOption("PL", "+48", "Poland"),
        CountryOption("TR", "+90", "Turkey"),
        CountryOption("EG", "+20", "Egypt"),
        CountryOption("JO", "+962", "Jordan"),
        CountryOption("IN", "+91", "India"),
        CountryOption("BD", "+880", "Bangladesh"),
        CountryOption("LK", "+94", "Sri Lanka"),
        CountryOption("NP", "+977", "Nepal"),
        CountryOption("MY", "+60", "Malaysia"),
        CountryOption("SG", "+65", "Singapore"),
        CountryOption("ID", "+62", "Indonesia"),
        CountryOption("TH", "+66", "Thailand"),
        CountryOption("VN", "+84", "Vietnam"),
        CountryOption("PH", "+63", "Philippines"),
        CountryOption("JP", "+81", "Japan"),
        CountryOption("KR", "+82", "South Korea"),
        CountryOption("CN", "+86", "China"),
        CountryOption("NG", "+234", "Nigeria"),
        CountryOption("KE", "+254", "Kenya"),
        CountryOption("ZA", "+27", "South Africa"),
        CountryOption("BR", "+55", "Brazil"),
        CountryOption("MX", "+52", "Mexico")
    )

    fun defaultCountry(preferredIsoOrName: String? = null): CountryOption {
        if (!preferredIsoOrName.isNullOrBlank()) {
            val q = preferredIsoOrName.trim()
            SUPPORTED_COUNTRIES.firstOrNull {
                it.isoCode.equals(q, ignoreCase = true) || it.name.equals(q, ignoreCase = true)
            }?.let { return it }
        }
        val localeCountry = Locale.getDefault().country
        return SUPPORTED_COUNTRIES.firstOrNull { it.isoCode.equals(localeCountry, ignoreCase = true) }
            ?: SUPPORTED_COUNTRIES.first()
    }

    fun detectCountryFromPhone(raw: String?, fallbackIso: String = "PK"): CountryOption {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.startsWith("+")) {
            val detectedRegion = runCatching {
                val parsed = phoneUtil.parse(trimmed, fallbackIso.uppercase(Locale.US))
                phoneUtil.getRegionCodeForNumber(parsed)
            }.getOrNull()
            if (!detectedRegion.isNullOrBlank()) {
                SUPPORTED_COUNTRIES.firstOrNull { it.isoCode.equals(detectedRegion, true) }?.let { return it }
            }
            val matchedByPrefix = SUPPORTED_COUNTRIES
                .sortedByDescending { it.dialCode.length }
                .firstOrNull { trimmed.startsWith(it.dialCode) }
            if (matchedByPrefix != null) return matchedByPrefix
        }
        return defaultCountry(fallbackIso)
    }

    fun extractEditableLocalInput(raw: String?, country: CountryOption): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith(country.dialCode)) {
            trimmed.removePrefix(country.dialCode).trimStart('-', ' ')
        } else if (trimmed.startsWith("+")) {
            runCatching {
                val parsed = phoneUtil.parse(trimmed, country.isoCode.uppercase(Locale.US))
                parsed.nationalNumber.toString()
            }.getOrDefault(trimmed.removePrefix("+"))
        } else {
            trimmed
        }
    }

    fun filterCountries(query: String): List<CountryOption> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) return SUPPORTED_COUNTRIES
        return SUPPORTED_COUNTRIES.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.isoCode.lowercase(Locale.US).contains(q) ||
                it.dialCode.contains(q)
        }
    }

    fun normalizeToE164(raw: String?, defaultRegion: String = "PK"): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        return runCatching {
            val parsed = phoneUtil.parse(trimmed, defaultRegion.uppercase(Locale.US))
            if (phoneUtil.isPossibleNumber(parsed) || phoneUtil.isValidNumber(parsed)) {
                phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
                    .takeIf { it.length <= 20 }
            } else null
        }.getOrNull()
    }

    fun isValidPhone(raw: String?, defaultRegion: String = "PK"): Boolean {
        if (raw.isNullOrBlank()) return false
        return runCatching {
            val parsed = phoneUtil.parse(raw.trim(), defaultRegion.uppercase(Locale.US))
            phoneUtil.isValidNumber(parsed) || phoneUtil.isPossibleNumber(parsed)
        }.getOrDefault(false)
    }

    fun formatForDisplay(raw: String?, defaultRegion: String = "PK"): String {
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            val parsed = phoneUtil.parse(raw.trim(), defaultRegion.uppercase(Locale.US))
            phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL)
        }.getOrDefault(raw.trim())
    }

    fun formatForWhatsAppDigits(raw: String?, defaultRegion: String = "PK"): String? {
        val e164 = normalizeToE164(raw, defaultRegion) ?: return null
        return e164.filter { it.isDigit() }.takeIf { it.length >= 7 }
    }

    fun exampleNationalNumber(regionIso: String): String {
        return runCatching {
            val example = phoneUtil.getExampleNumber(regionIso.uppercase(Locale.US))
            if (example != null) phoneUtil.format(example, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
            else "300 1234567"
        }.getOrDefault("300 1234567")
    }
}
