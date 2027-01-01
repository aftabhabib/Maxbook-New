package com.nexbook.admin.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordSecurity {
    private const val PBKDF2_ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val CHARSET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789@#$"

    fun normalizeUsernameKey(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "")

    fun isValidUsername(raw: String): Boolean {
        val cleaned = normalizeUsernameKey(raw)
        return cleaned.length in 3..40 && cleaned == raw.trim().lowercase()
    }

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        require(password.length >= 6) { "Password must be at least 6 characters." }
        val saltBytes = runCatching { Base64.getDecoder().decode(saltBase64) }
            .getOrElse { saltBase64.toByteArray(Charsets.UTF_8) }
        return runCatching {
            val spec = PBEKeySpec(password.toCharArray(), saltBytes, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val encoded = factory.generateSecret(spec).encoded
            "pbkdf2$" + Base64.getEncoder().encodeToString(encoded)
        }.getOrElse {
            val digest = MessageDigest.getInstance("SHA-256")
            var current = digest.digest("$saltBase64:$password".toByteArray(Charsets.UTF_8))
            repeat(PBKDF2_ITERATIONS) {
                current = digest.digest(current)
            }
            "sha256$" + Base64.getEncoder().encodeToString(current)
        }
    }

    fun verifyPassword(password: String, saltBase64: String, storedHash: String): Boolean {
        if (password.isBlank() || saltBase64.isBlank() || storedHash.isBlank()) return false
        val computed = runCatching {
            if (storedHash.startsWith("sha256$")) {
                val digest = MessageDigest.getInstance("SHA-256")
                var current = digest.digest("$saltBase64:$password".toByteArray(Charsets.UTF_8))
                repeat(PBKDF2_ITERATIONS) {
                    current = digest.digest(current)
                }
                "sha256$" + Base64.getEncoder().encodeToString(current)
            } else {
                hashPassword(password, saltBase64)
            }
        }.getOrNull() ?: return false
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun generateStrongPassword(length: Int = 10): String {
        val rng = SecureRandom()
        return buildString(length) {
            repeat(length) {
                append(CHARSET[rng.nextInt(CHARSET.length)])
            }
        }
    }

    fun generateTenantUid(): String {
        val bytes = ByteArray(8)
        SecureRandom().nextBytes(bytes)
        return "biz_" + bytes.joinToString("") { "%02x".format(it) }
    }
}
