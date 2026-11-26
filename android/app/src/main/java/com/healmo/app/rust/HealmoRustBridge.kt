package com.healmo.app.rust

import com.healmo.app.data.CustomizedOffer
import com.healmo.app.data.HealmoJson
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import java.util.Locale

object HealmoRustBridge {
    @Volatile
    var isNativeLoaded: Boolean = false
        private set

    init {
        isNativeLoaded = try {
            System.loadLibrary("healmo_core")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    external fun formatPersianDigits(input: String): String

    external fun formatToman(amount: Int, suffix: String): String

    external fun normalizeOtpCode(input: String): String

    external fun validateEmail(email: String): Boolean

    external fun scoreCustomizedOffers(
        preferredSportsJson: String,
        city: String,
        preferredTime: String,
        itemsJson: String,
    ): String

    fun toPersian(input: Any?): String {
        val raw = input?.toString() ?: return ""
        return if (isNativeLoaded) {
            formatPersianDigits(raw)
        } else {
            fallbackPersianDigits(raw)
        }
    }

    fun toPersianDecimal(value: Double, fractionDigits: Int = 1): String {
        val formatted = String.format(Locale.US, "%.${fractionDigits}f", value).replace(".", "٫")
        return toPersian(formatted)
    }

    fun formatTomanLabel(amount: Int, suffix: String = ""): String {
        return if (isNativeLoaded) {
            formatToman(amount, suffix)
        } else {
            if (amount <= 0) "رایگان" else "${fallbackPersianDigits(formatWithThousands(amount))} تومان$suffix"
        }
    }

    fun formatCompactTomanLabel(amount: Int, suffix: String = ""): String {
        if (amount <= 0) return "رایگان"
        val full = formatTomanLabel(amount, "")
        val numberPart = full.removeSuffix(" تومان").trim()
        return "$numberPart ت$suffix"
    }

    fun normalizeOtp(input: String): String {
        return if (isNativeLoaded) {
            normalizeOtpCode(input)
        } else {
            fallbackNormalizeOtp(input)
        }
    }

    fun isEmailValid(email: String): Boolean {
        return if (isNativeLoaded) {
            validateEmail(email)
        } else {
            val trimmed = email.trim()
            trimmed.isNotEmpty() && !trimmed.contains(' ') && Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$").matches(trimmed)
        }
    }

    fun rankOffers(
        preferredSports: List<String>,
        city: String,
        preferredTime: String,
        offers: List<CustomizedOffer>,
    ): List<CustomizedOffer> {
        if (offers.isEmpty()) return offers
        if (!isNativeLoaded) {
            return offers.sortedByDescending { it.effectiveMatchPercent }
        }
        return try {
            val sportsJson = HealmoJson.encodeToString(ListSerializer(String.serializer()), preferredSports)
            val itemsJson = HealmoJson.encodeToString(ListSerializer(CustomizedOffer.serializer()), offers)
            val scoredJson = scoreCustomizedOffers(sportsJson, city, preferredTime, itemsJson)
            HealmoJson.decodeFromString(ListSerializer(CustomizedOffer.serializer()), scoredJson)
        } catch (_: Throwable) {
            offers.sortedByDescending { it.effectiveMatchPercent }
        }
    }

    fun normalizePersianText(input: String): String {
        return input
            .trim()
            .replace('\u064A', '\u06CC')
            .replace('\u0643', '\u06A9')
    }

    private fun formatWithThousands(amount: Int): String {
        val raw = amount.toString()
        val sb = StringBuilder(raw.length + raw.length / 3)
        for (i in raw.indices) {
            if (i > 0 && (raw.length - i) % 3 == 0) {
                sb.append('٬')
            }
            sb.append(raw[i])
        }
        return sb.toString()
    }

    private fun fallbackPersianDigits(input: String): String {
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                in '\u0660'..'\u0669' -> sb.append(persianDigits[ch.code - 0x0660])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun fallbackNormalizeOtp(input: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            val mapped = when (ch) {
                in '0'..'9' -> ch
                in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - 0x06F0)).toChar()
                in '\u0660'..'\u0669' -> ('0'.code + (ch.code - 0x0660)).toChar()
                else -> null
            }
            if (mapped != null) {
                sb.append(mapped)
                if (sb.length == 4) break
            }
        }
        return sb.toString()
    }
}
