package com.nexbook.admin.domain

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.Locale

data class AdminAttachmentValidationRequest(
    val fileName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val headerBytes: ByteArray,
    val existingAttachmentCount: Int = 0,
    val existingTotalBytes: Long = 0L
)

sealed interface AdminAttachmentValidationResult {
    data class Valid(
        val sanitizedFileName: String,
        val canonicalMimeType: String,
        val extension: String,
        val sizeBytes: Long
    ) : AdminAttachmentValidationResult

    data class Invalid(val reason: String) : AdminAttachmentValidationResult
}

object AdminSupportAttachmentValidator {
    const val MAX_FILE_SIZE_BYTES: Long = 2L * 1024L * 1024L
    const val MAX_FILES_PER_MESSAGE: Int = 5
    const val MAX_TOTAL_SIZE_BYTES: Long = 10L * 1024L * 1024L
    const val MAX_FILENAME_LENGTH: Int = 150

    val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "pdf", "txt", "csv")

    val ALLOWED_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "application/pdf",
        "text/plain",
        "text/csv",
        "text/comma-separated-values",
        "application/csv"
    )

    val BLOCKED_EXTENSIONS = setOf(
        "exe", "dll", "msi", "bat", "cmd", "sh", "bash", "ps1", "vbs", "vbe",
        "js", "mjs", "cjs", "jar", "apk", "aab", "dex", "so", "elf", "bin",
        "com", "scr", "hta", "php", "py", "rb", "pl", "zip", "rar", "7z", "tar", "gz", "dmg", "iso"
    )

    fun sanitizeFileName(raw: String): String {
        val base = raw
            .replace('\\', '/')
            .substringAfterLast('/')
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), "")
            .trim()
        val ext = base.substringAfterLast('.', "").lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]"), "")
        val stemRaw = if (ext.isNotEmpty() && base.contains('.')) {
            base.substringBeforeLast('.')
        } else {
            base
        }
        val safeStem = stemRaw
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .replace(Regex("\\s+"), "_")
            .trim('.', '_', ' ')
            .ifBlank { "attachment" }

        return if (ext.isNotEmpty()) {
            val maxStem = (MAX_FILENAME_LENGTH - ext.length - 1).coerceAtLeast(8)
            "${safeStem.take(maxStem)}.$ext"
        } else {
            safeStem.take(MAX_FILENAME_LENGTH)
        }
    }

    fun validate(request: AdminAttachmentValidationRequest): AdminAttachmentValidationResult {
        if (request.existingAttachmentCount >= MAX_FILES_PER_MESSAGE) {
            return AdminAttachmentValidationResult.Invalid(
                "Maximum $MAX_FILES_PER_MESSAGE attachments allowed per message."
            )
        }
        if (request.sizeBytes <= 0L) {
            return AdminAttachmentValidationResult.Invalid("Empty files (0 bytes) cannot be uploaded.")
        }
        if (request.sizeBytes > MAX_FILE_SIZE_BYTES) {
            return AdminAttachmentValidationResult.Invalid("File exceeds the 2 MB per-file limit.")
        }
        if (request.existingTotalBytes + request.sizeBytes > MAX_TOTAL_SIZE_BYTES) {
            return AdminAttachmentValidationResult.Invalid("Combined attachments exceed the 10 MB limit per message.")
        }

        val sanitized = sanitizeFileName(request.fileName)
        if (sanitized.length > MAX_FILENAME_LENGTH) {
            return AdminAttachmentValidationResult.Invalid("Filename exceeds 150 characters.")
        }

        val ext = sanitized.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext in BLOCKED_EXTENSIONS) {
            return AdminAttachmentValidationResult.Invalid(
                "Executable, script, and archive files (.$ext) are blocked for security."
            )
        }
        if (ext !in ALLOWED_EXTENSIONS) {
            return AdminAttachmentValidationResult.Invalid(
                "Unsupported file type '.$ext'. Allowed: JPG, PNG, WEBP, PDF, TXT, CSV."
            )
        }

        val normalizedMime = request.mimeType?.trim()?.lowercase(Locale.US).orEmpty()
        if (normalizedMime.isNotBlank() &&
            normalizedMime != "application/octet-stream" &&
            normalizedMime !in ALLOWED_MIME_TYPES
        ) {
            return AdminAttachmentValidationResult.Invalid("Unsupported MIME type ($normalizedMime).")
        }

        val bytes = request.headerBytes
        if (bytes.isEmpty()) {
            return AdminAttachmentValidationResult.Invalid("Unable to inspect file contents.")
        }

        detectDangerousSignature(bytes)?.let { threat ->
            return AdminAttachmentValidationResult.Invalid(
                "Security check blocked file: disallowed binary/archive header ($threat)."
            )
        }

        val expectedMime = when (ext) {
            "jpg", "jpeg" -> {
                if (!isJpegHeader(bytes)) return AdminAttachmentValidationResult.Invalid("Invalid JPEG image content.")
                "image/jpeg"
            }
            "png" -> {
                if (!isPngHeader(bytes)) return AdminAttachmentValidationResult.Invalid("Invalid PNG image content.")
                "image/png"
            }
            "webp" -> {
                if (!isWebpHeader(bytes)) return AdminAttachmentValidationResult.Invalid("Invalid WEBP image content.")
                "image/webp"
            }
            "pdf" -> {
                if (!isPdfHeader(bytes)) return AdminAttachmentValidationResult.Invalid("Invalid PDF document content.")
                "application/pdf"
            }
            "txt", "csv" -> {
                if (!isSafeUtf8Text(bytes)) return AdminAttachmentValidationResult.Invalid("Unsafe or binary content in .$ext.")
                if (ext == "csv") "text/csv" else "text/plain"
            }
            else -> return AdminAttachmentValidationResult.Invalid("Unsupported file type.")
        }

        return AdminAttachmentValidationResult.Valid(sanitized, expectedMime, ext, request.sizeBytes)
    }

    private fun detectDangerousSignature(bytes: ByteArray): String? {
        if (bytes.size >= 2 && bytes[0] == 0x4D.toByte() && bytes[1] == 0x5A.toByte()) return "PE/EXE/DLL"
        if (bytes.size >= 4 && bytes[0] == 0x7F.toByte() && bytes[1] == 0x45.toByte() &&
            bytes[2] == 0x4C.toByte() && bytes[3] == 0x46.toByte()
        ) return "ELF executable"
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
            ((bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) ||
                (bytes[2] == 0x05.toByte() && bytes[3] == 0x06.toByte()))
        ) return "ZIP/APK/JAR archive"
        if (bytes.size >= 2 && bytes[0] == 0x23.toByte() && bytes[1] == 0x21.toByte()) return "Script shebang"
        return null
    }

    private fun isJpegHeader(bytes: ByteArray): Boolean =
        bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()

    private fun isPngHeader(bytes: ByteArray): Boolean =
        bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() && bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() && bytes[7] == 0x0A.toByte()

    private fun isWebpHeader(bytes: ByteArray): Boolean =
        bytes.size >= 12 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()

    private fun isPdfHeader(bytes: ByteArray): Boolean {
        var idx = 0
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            idx = 3
        }
        while (idx < bytes.size && idx < 16 && (bytes[idx] == ' '.code.toByte() || bytes[idx] == '\n'.code.toByte() || bytes[idx] == '\r'.code.toByte())) {
            idx++
        }
        if (idx + 5 > bytes.size) return false
        return bytes[idx] == '%'.code.toByte() && bytes[idx + 1] == 'P'.code.toByte() &&
            bytes[idx + 2] == 'D'.code.toByte() && bytes[idx + 3] == 'F'.code.toByte() &&
            bytes[idx + 4] == '-'.code.toByte()
    }

    private fun isSafeUtf8Text(bytes: ByteArray): Boolean {
        if (bytes.any { it == 0.toByte() }) return false
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        val decoded = runCatching { decoder.decode(ByteBuffer.wrap(bytes)).toString() }.getOrNull() ?: return false
        val lower = decoded.lowercase(Locale.US)
        return !lower.contains("<script") && !lower.contains("powershell ") && !lower.contains("wscript.shell")
    }
}
