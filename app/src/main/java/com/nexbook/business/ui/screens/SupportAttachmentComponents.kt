package com.nexbook.business.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nexbook.business.domain.model.AttachmentScanStatus
import com.nexbook.business.domain.model.SupportAttachment
import com.nexbook.business.domain.model.TicketPriority
import com.nexbook.business.domain.model.TicketStatus
import com.nexbook.business.ui.components.NexbookStatusPill
import com.nexbook.business.ui.theme.LocalNexbookColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SupportStatusPill(status: TicketStatus, modifier: Modifier = Modifier) {
    val sem = LocalNexbookColors.current
    val (bg, fg) = supportStatusColors(status, sem)
    NexbookStatusPill(
        text = status.label,
        containerColor = bg,
        contentColor = fg,
        modifier = modifier
    )
}

@Composable
internal fun SupportPriorityPill(priority: TicketPriority, modifier: Modifier = Modifier) {
    val sem = LocalNexbookColors.current
    val (bg, fg) = when (priority) {
        TicketPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        TicketPriority.MEDIUM -> sem.infoContainer to sem.onInfoContainer
        TicketPriority.HIGH -> sem.warningContainer to sem.onWarningContainer
        TicketPriority.URGENT -> sem.errorContainer to sem.onErrorContainer
    }
    NexbookStatusPill(
        text = priority.label,
        containerColor = bg,
        contentColor = fg,
        modifier = modifier
    )
}

@Composable
internal fun StagedAttachmentsTray(
    attachments: List<SupportAttachment>,
    errorMessage: String?,
    isSubmitting: Boolean,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (attachments.isEmpty() && errorMessage.isNullOrBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        if (!errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("support_attachment_error_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        attachments.forEach { att ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LocalNexbookColors.current.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staged_attachment_${att.id}")
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = when {
                                att.isImage -> Icons.Filled.Image
                                att.isPdf -> Icons.Filled.PictureAsPdf
                                else -> Icons.Filled.Description
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = att.fileName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${att.extension.uppercase()} • ${att.formattedSize} • ${att.scanStatus.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isSubmitting) {
                            IconButton(
                                onClick = { onRemove(att.id) },
                                modifier = Modifier.testTag("remove_staged_attachment_${att.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove ${att.fileName}",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (isSubmitting && att.uploadProgress in 0.01f..0.99f) {
                        LinearProgressIndicator(
                            progress = { att.uploadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AttachmentGallery(
    attachments: List<SupportAttachment>,
    onRenderPdfPreview: suspend (SupportAttachment) -> Bitmap?,
    onOpenExternally: (SupportAttachment) -> Unit,
    modifier: Modifier = Modifier
) {
    if (attachments.isEmpty()) return
    var fullscreenImageAttachment by remember { mutableStateOf<SupportAttachment?>(null) }

    fullscreenImageAttachment?.let { target ->
        SupportImagePreviewDialog(
            attachment = target,
            onOpenExternal = { onOpenExternally(target) },
            onDismiss = { fullscreenImageAttachment = null }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        attachments.forEach { att ->
            AttachmentItemCard(
                attachment = att,
                onRenderPdfPreview = onRenderPdfPreview,
                onPreviewImage = { fullscreenImageAttachment = att },
                onOpenExternally = { onOpenExternally(att) }
            )
        }
    }
}

@Composable
private fun AttachmentItemCard(
    attachment: SupportAttachment,
    onRenderPdfPreview: suspend (SupportAttachment) -> Bitmap?,
    onPreviewImage: () -> Unit,
    onOpenExternally: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexbookColors.current
    var pdfBitmap by remember(attachment.id, attachment.downloadUrl, attachment.localCachePath) {
        mutableStateOf<Bitmap?>(null)
    }
    var pdfLoading by remember(attachment.id) { mutableStateOf(false) }

    LaunchedEffect(attachment.id, attachment.downloadUrl, attachment.localCachePath) {
        if (attachment.isPdf) {
            pdfLoading = true
            pdfBitmap = onRenderPdfPreview(attachment)
            pdfLoading = false
        }
    }

    val imageModel: Any? = remember(attachment.localCachePath, attachment.downloadUrl) {
        val local = attachment.localCachePath.takeIf { it.isNotBlank() }?.let { File(it) }
        when {
            local != null && local.exists() -> local
            attachment.downloadUrl.startsWith("file://") -> Uri.parse(attachment.downloadUrl)
            attachment.downloadUrl.isNotBlank() -> attachment.downloadUrl
            else -> null
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, sem.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("support_attachment_card_${attachment.id}")
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (attachment.isImage && imageModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = attachment.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = "Preview ${attachment.fileName}", onClick = onPreviewImage)
                )
            } else if (attachment.isPdf) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClickLabel = "Open ${attachment.fileName}", onClick = onOpenExternally)
                ) {
                    val bmp = pdfBitmap
                    when {
                        bmp != null -> {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "First page of ${attachment.fileName}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        }
                        pdfLoading -> CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                            Text("Tap Open to view PDF", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = when {
                        attachment.isImage -> Icons.Filled.Image
                        attachment.isPdf -> Icons.Filled.PictureAsPdf
                        else -> Icons.Filled.Description
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = attachment.fileName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${attachment.extension.uppercase()} • ${attachment.formattedSize}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (attachment.scanStatus == AttachmentScanStatus.PENDING_SERVER_SCAN) {
                        Text(
                            text = attachment.scanStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onOpenExternally,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_attachment_${attachment.id}")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open")
                }
            }
        }
    }
}

@Composable
private fun SupportImagePreviewDialog(
    attachment: SupportAttachment,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val model: Any? = remember(attachment.localCachePath, attachment.downloadUrl) {
        val local = attachment.localCachePath.takeIf { it.isNotBlank() }?.let { File(it) }
        when {
            local != null && local.exists() -> local
            attachment.downloadUrl.startsWith("file://") -> Uri.parse(attachment.downloadUrl)
            else -> attachment.downloadUrl
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.94f),
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                ) {
                    Text(
                        text = attachment.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenExternal,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open App", color = Color.White)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp)) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(model).crossfade(true).build(),
                        contentDescription = attachment.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

internal fun formatSupportTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date(epochMs))
}
