package com.nexbook.admin.domain

import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale

data class AdminCountryOption(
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

object AdminPhoneHelper {
    private val phoneUtil: PhoneNumberUtil by lazy { PhoneNumberUtil.getInstance() }

    val SUPPORTED_COUNTRIES = listOf(
        AdminCountryOption("PK", "+92", "Pakistan"),
        AdminCountryOption("AE", "+971", "United Arab Emirates"),
        AdminCountryOption("SA", "+966", "Saudi Arabia"),
        AdminCountryOption("QA", "+974", "Qatar"),
        AdminCountryOption("KW", "+965", "Kuwait"),
        AdminCountryOption("BH", "+973", "Bahrain"),
        AdminCountryOption("OM", "+968", "Oman"),
        AdminCountryOption("US", "+1", "United States"),
        AdminCountryOption("GB", "+44", "United Kingdom"),
        AdminCountryOption("CA", "+1", "Canada"),
        AdminCountryOption("AU", "+61", "Australia"),
        AdminCountryOption("NZ", "+64", "New Zealand"),
        AdminCountryOption("DE", "+49", "Germany"),
        AdminCountryOption("FR", "+33", "France"),
        AdminCountryOption("IT", "+39", "Italy"),
        AdminCountryOption("ES", "+34", "Spain"),
        AdminCountryOption("NL", "+31", "Netherlands"),
        AdminCountryOption("CH", "+41", "Switzerland"),
        AdminCountryOption("SE", "+46", "Sweden"),
        AdminCountryOption("NO", "+47", "Norway"),
        AdminCountryOption("DK", "+45", "Denmark"),
        AdminCountryOption("IE", "+353", "Ireland"),
        AdminCountryOption("PT", "+351", "Portugal"),
        AdminCountryOption("PL", "+48", "Poland"),
        AdminCountryOption("TR", "+90", "Turkey"),
        AdminCountryOption("EG", "+20", "Egypt"),
        AdminCountryOption("JO", "+962", "Jordan"),
        AdminCountryOption("IN", "+91", "India"),
        AdminCountryOption("BD", "+880", "Bangladesh"),
        AdminCountryOption("LK", "+94", "Sri Lanka"),
        AdminCountryOption("NP", "+977", "Nepal"),
        AdminCountryOption("MY", "+60", "Malaysia"),
        AdminCountryOption("SG", "+65", "Singapore"),
        AdminCountryOption("ID", "+62", "Indonesia"),
        AdminCountryOption("TH", "+66", "Thailand"),
        AdminCountryOption("VN", "+84", "Vietnam"),
        AdminCountryOption("PH", "+63", "Philippines"),
        AdminCountryOption("JP", "+81", "Japan"),
        AdminCountryOption("KR", "+82", "South Korea"),
        AdminCountryOption("CN", "+86", "China"),
        AdminCountryOption("NG", "+234", "Nigeria"),
        AdminCountryOption("KE", "+254", "Kenya"),
        AdminCountryOption("ZA", "+27", "South Africa"),
        AdminCountryOption("BR", "+55", "Brazil"),
        AdminCountryOption("MX", "+52", "Mexico")
    )

    fun defaultCountry(preferredIsoOrName: String? = null): AdminCountryOption {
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

    fun detectCountryFromPhone(raw: String?, fallbackIso: String = "PK"): AdminCountryOption {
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

    fun extractEditableLocalInput(raw: String?, country: AdminCountryOption): String {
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

    fun filterCountries(query: String): List<AdminCountryOption> {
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
