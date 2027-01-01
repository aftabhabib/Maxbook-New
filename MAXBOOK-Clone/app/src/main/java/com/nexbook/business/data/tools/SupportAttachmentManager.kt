package com.nexbook.business.data.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.google.firebase.Firebase
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import com.nexbook.business.domain.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

class SupportAttachmentManager(private val context: Context) {

    private val stagingDir: File
        get() = File(context.filesDir, "support_attachments").apply { mkdirs() }

    suspend fun stageAndValidateUri(
        uri: Uri,
        existingCount: Int,
        existingTotalBytes: Long
    ): Result<SupportAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var resolvedName = ""
            var resolvedSize = -1L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) resolvedName = cursor.getString(nameIdx).orEmpty()
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) resolvedSize = cursor.getLong(sizeIdx)
                    }
                }

            val mimeType = resolver.getType(uri)
            if (resolvedName.isBlank()) {
                val ext = mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }.orEmpty()
                resolvedName = if (ext.isNotBlank()) "attachment_${System.currentTimeMillis()}.$ext"
                else uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
            }

            if (resolvedSize > SupportAttachmentValidator.MAX_FILE_SIZE_BYTES) {
                throw IllegalArgumentException(
                    "File '$resolvedName' exceeds the 2 MB per-file limit."
                )
            }

            val attachmentId = UUID.randomUUID().toString()
            val sanitizedTempName = SupportAttachmentValidator.sanitizeFileName(resolvedName)
            val destFile = File(stagingDir, "${attachmentId}_$sanitizedTempName")
            val digest = MessageDigest.getInstance("SHA-256")
            var totalBytes = 0L
            val headerBuffer = ArrayList<Byte>(8192)

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > SupportAttachmentValidator.MAX_FILE_SIZE_BYTES) {
                            destFile.delete()
                            throw IllegalArgumentException(
                                "File '$resolvedName' exceeds the 2 MB per-file limit."
                            )
                        }
                        if (headerBuffer.size < 8192) {
                            val take = minOf(read, 8192 - headerBuffer.size)
                            for (i in 0 until take) headerBuffer.add(buf[i])
                        }
                        digest.update(buf, 0, read)
                        output.write(buf, 0, read)
                    }
                }
            } ?: throw IllegalStateException("Unable to open selected file.")

            val validation = SupportAttachmentValidator.validate(
                AttachmentValidationRequest(
                    fileName = resolvedName,
                    mimeType = mimeType,
                    sizeBytes = totalBytes,
                    headerBytes = headerBuffer.toByteArray(),
                    existingAttachmentCount = existingCount,
                    existingTotalBytes = existingTotalBytes
                )
            )

            when (validation) {
                is AttachmentValidationResult.Invalid -> {
                    destFile.delete()
                    throw IllegalArgumentException(validation.reason)
                }
                is AttachmentValidationResult.Valid -> {
                    val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
                    SupportAttachment(
                        id = attachmentId,
                        fileName = validation.sanitizedFileName,
                        mimeType = validation.canonicalMimeType,
                        extension = validation.extension,
                        sizeBytes = validation.sizeBytes,
                        localCachePath = destFile.absolutePath,
                        sha256 = sha256,
                        scanStatus = AttachmentScanStatus.PENDING_SERVER_SCAN,
                        uploadProgress = 0f
                    )
                }
            }
        }
    }

    suspend fun uploadAttachment(
        tenantUid: String,
        ticketId: String,
        messageId: String,
        attachment: SupportAttachment,
        isDemo: Boolean,
        onProgress: (Float) -> Unit
    ): SupportAttachment = withContext(Dispatchers.IO) {
        if (attachment.downloadUrl.isNotBlank() && attachment.storagePath.isNotBlank()) {
            onProgress(1f)
            return@withContext attachment.copy(uploadProgress = 1f, uploadError = "")
        }

        val localFile = File(attachment.localCachePath)
        if (!localFile.exists()) {
            throw IllegalStateException("Local staged attachment missing: ${attachment.fileName}")
        }

        if (isDemo || DemoConstants.isDemoUid(tenantUid)) {
            onProgress(1f)
            return@withContext attachment.copy(
                storagePath = "demo_local/$ticketId/$messageId/${attachment.id}_${attachment.fileName}",
                downloadUrl = Uri.fromFile(localFile).toString(),
                uploadProgress = 1f,
                uploadError = ""
            )
        }

        val storagePath = "support_attachments/$tenantUid/$ticketId/$messageId/${attachment.id}_${attachment.fileName}"
        val ref: StorageReference = Firebase.storage.reference.child(storagePath)
        val metadata = storageMetadata {
            contentType = attachment.mimeType
            setCustomMetadata("sha256", attachment.sha256)
            setCustomMetadata("ticketId", ticketId)
            setCustomMetadata("tenantUid", tenantUid)
            setCustomMetadata("scanStatus", AttachmentScanStatus.PENDING_SERVER_SCAN.name)
        }

        try {
            val task = ref.putFile(Uri.fromFile(localFile), metadata)
            task.addOnProgressListener { snap ->
                val total = snap.totalByteCount.coerceAtLeast(1L)
                onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 0.99f))
            }
            task.await()
            val downloadUrl = ref.downloadUrl.await().toString()
            onProgress(1f)
            attachment.copy(
                storagePath = storagePath,
                downloadUrl = downloadUrl,
                uploadProgress = 1f,
                uploadError = "",
                uploadedAtEpochMs = System.currentTimeMillis()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("Upload failed for ${attachment.fileName}: ${e.localizedMessage ?: "Network error"}", e)
        }
    }

    suspend fun ensureLocalFile(attachment: SupportAttachment): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = attachment.localCachePath.takeIf { it.isNotBlank() }?.let { File(it) }
            if (existing != null && existing.exists() && existing.length() > 0L) {
                return@runCatching existing
            }
            val cached = File(stagingDir, "${attachment.id}_${SupportAttachmentValidator.sanitizeFileName(attachment.fileName)}")
            if (cached.exists() && cached.length() > 0L) {
                return@runCatching cached
            }
            when {
                attachment.storagePath.isNotBlank() && !attachment.storagePath.startsWith("demo_local/") -> {
                    val ref = Firebase.storage.reference.child(attachment.storagePath)
                    ref.getFile(cached).await()
                    cached
                }
                attachment.downloadUrl.startsWith("http") -> {
                    val ref = Firebase.storage.getReferenceFromUrl(attachment.downloadUrl)
                    ref.getFile(cached).await()
                    cached
                }
                attachment.downloadUrl.startsWith("file://") -> {
                    val file = File(Uri.parse(attachment.downloadUrl).path.orEmpty())
                    if (file.exists()) file else throw IllegalStateException("Local demo file unavailable.")
                }
                else -> throw IllegalStateException("Attachment source is unavailable offline.")
            }
        }
    }

    suspend fun renderPdfFirstPageBitmap(attachment: SupportAttachment, maxWidthPx: Int = 640): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = ensureLocalFile(attachment).getOrNull() ?: return@runCatching null
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (renderer.pageCount <= 0) return@runCatching null
                        renderer.openPage(0).use { page ->
                            val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceAtMost(2f)
                            val width = (page.width * scale).toInt().coerceAtLeast(120)
                            val height = (page.height * scale).toInt().coerceAtLeast(120)
                            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            }.getOrNull()
        }

    suspend fun openAttachmentExternally(attachment: SupportAttachment): Result<Unit> {
        val fileRes = ensureLocalFile(attachment)
        return fileRes.mapCatching { file ->
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, attachment.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Open ${attachment.fileName}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
