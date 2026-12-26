package com.nexbook.business

import com.nexbook.business.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class SupportAttachmentValidatorTest {

    private fun validJpegBytes() = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10)
    private fun validPngBytes() = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00)
    private fun validWebpBytes() = "RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray(Charsets.US_ASCII)
    private fun validPdfBytes() = "%PDF-1.7\n%MAXBOOK\n".toByteArray(Charsets.US_ASCII)

    @Test
    fun `accepts valid JPG PNG WEBP PDF TXT and CSV attachments within size limits`() {
        val jpg = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("receipt.jpg", "image/jpeg", 45_000L, validJpegBytes())
        )
        assertTrue(jpg is AttachmentValidationResult.Valid)
        assertEquals("image/jpeg", (jpg as AttachmentValidationResult.Valid).canonicalMimeType)

        val png = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("screen.png", "image/png", 120_000L, validPngBytes())
        )
        assertTrue(png is AttachmentValidationResult.Valid)

        val webp = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("photo.webp", "image/webp", 64_000L, validWebpBytes())
        )
        assertTrue(webp is AttachmentValidationResult.Valid)

        val pdf = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("invoice.pdf", "application/pdf", 512_000L, validPdfBytes())
        )
        assertTrue(pdf is AttachmentValidationResult.Valid)
        assertEquals("application/pdf", (pdf as AttachmentValidationResult.Valid).canonicalMimeType)

        val txt = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("logs.txt", "text/plain", 1200L, "Error line 1\nLine 2".toByteArray())
        )
        assertTrue(txt is AttachmentValidationResult.Valid)

        val csv = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("ledger.csv", "text/csv", 2400L, "date,amount\n2026-12-17,500".toByteArray())
        )
        assertTrue(csv is AttachmentValidationResult.Valid)
    }

    @Test
    fun `rejects empty files, files over 2 MB, over 5 files, and over 10 MB combined`() {
        val empty = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("empty.txt", "text/plain", 0L, byteArrayOf())
        )
        assertTrue(empty is AttachmentValidationResult.Invalid)

        val oversized = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("huge.pdf", "application/pdf", (2L * 1024L * 1024L) + 1L, validPdfBytes())
        )
        assertTrue(oversized is AttachmentValidationResult.Invalid)
        assertTrue((oversized as AttachmentValidationResult.Invalid).reason.contains("2 MB"))

        val sixthFile = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("sixth.png", "image/png", 1024L, validPngBytes(), existingAttachmentCount = 5)
        )
        assertTrue(sixthFile is AttachmentValidationResult.Invalid)
        assertTrue((sixthFile as AttachmentValidationResult.Invalid).reason.contains("Maximum 5"))

        val overTotal = SupportAttachmentValidator.validate(
            AttachmentValidationRequest(
                "extra.pdf",
                "application/pdf",
                1_500_000L,
                validPdfBytes(),
                existingAttachmentCount = 4,
                existingTotalBytes = 9_500_000L
            )
        )
        assertTrue(overTotal is AttachmentValidationResult.Invalid)
        assertTrue((overTotal as AttachmentValidationResult.Invalid).reason.contains("10 MB"))
    }

    @Test
    fun `sanitizes unsafe filenames and truncates cleanly to 150 characters`() {
        val raw = "../../evil\\path/my very long invoice name " + "a".repeat(180) + ".pdf"
        val sanitized = SupportAttachmentValidator.sanitizeFileName(raw)
        assertFalse(sanitized.contains("/"))
        assertFalse(sanitized.contains("\\"))
        assertTrue(sanitized.length <= SupportAttachmentValidator.MAX_FILENAME_LENGTH)
        assertTrue(sanitized.endsWith(".pdf"))
    }

    @Test
    fun `blocks executable extensions and disguised binary or archive magic headers`() {
        listOf("malware.exe", "installer.apk", "payload.zip", "script.sh", "bundle.js", "dropper.jar").forEach { name ->
            val res = SupportAttachmentValidator.validate(
                AttachmentValidationRequest(name, "application/octet-stream", 1024L, "safe".toByteArray())
            )
            assertTrue("Expected $name to be blocked", res is AttachmentValidationResult.Invalid)
        }

        // Disguised PE/EXE renamed to .jpg
        val disguisedExe = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("photo.jpg", "image/jpeg", 2048L, byteArrayOf(0x4D, 0x5A, 0x90.toByte(), 0x00))
        )
        assertTrue(disguisedExe is AttachmentValidationResult.Invalid)

        // Disguised ELF renamed to .pdf
        val disguisedElf = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("doc.pdf", "application/pdf", 2048L, byteArrayOf(0x7F, 0x45, 0x4C, 0x46))
        )
        assertTrue(disguisedElf is AttachmentValidationResult.Invalid)

        // Disguised ZIP/APK renamed to .png
        val disguisedZip = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("chart.png", "image/png", 2048L, byteArrayOf(0x50, 0x4B, 0x03, 0x04))
        )
        assertTrue(disguisedZip is AttachmentValidationResult.Invalid)

        // Embedded script inside .txt
        val scriptTxt = SupportAttachmentValidator.validate(
            AttachmentValidationRequest("note.txt", "text/plain", 64L, "<script>alert(1)</script>".toByteArray())
        )
        assertTrue(scriptTxt is AttachmentValidationResult.Invalid)
    }

    @Test
    fun `ticket ID generator and status state machine enforce valid format and transitions`() {
        val ids = (1..25).map { SupportTicketIdGenerator.generateTicketId() }
        ids.forEach { id ->
            assertTrue("Invalid ticket id $id", Regex("^TKT-[A-Z0-9]{6}$").matches(id))
        }
        assertTrue(ids.toSet().size >= 20)

        assertTrue(TicketStatusTransitions.canTransition(TicketStatus.OPEN, TicketStatus.CLOSED, isAdmin = false))
        assertFalse(TicketStatusTransitions.canTransition(TicketStatus.OPEN, TicketStatus.RESOLVED, isAdmin = false))
        assertTrue(TicketStatusTransitions.canTransition(TicketStatus.CLOSED, TicketStatus.OPEN, isAdmin = false))
        assertTrue(TicketStatusTransitions.canTransition(TicketStatus.OPEN, TicketStatus.IN_PROGRESS, isAdmin = true))
        assertTrue(TicketStatusTransitions.canTransition(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, isAdmin = true))
    }
}
