package com.nexbook.business.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.nexbook.business.data.tools.PdfDocumentGenerator
import com.nexbook.business.domain.model.PdfOrientation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

@Composable
fun PdfPreviewDialog(
    pdfFile: File,
    title: String,
    orientation: PdfOrientation? = null,
    onOrientationChange: ((PdfOrientation) -> Unit)? = null,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pages by remember(pdfFile) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var totalPageCount by remember(pdfFile) { mutableIntStateOf(0) }
    var loading by remember(pdfFile) { mutableStateOf(true) }
    var busyAction by remember { mutableStateOf(false) }
    var zoom by remember(pdfFile) { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()

    val currentPageIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex + 1 }
    }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busyAction = true
                val res = withContext(Dispatchers.IO) {
                    PdfDocumentGenerator.writePdfToUri(context, pdfFile, uri)
                }
                busyAction = false
                onMessage(
                    if (res.isSuccess) "Saved PDF to selected location."
                    else "Save failed: ${res.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    LaunchedEffect(pdfFile) {
        loading = true
        val loaded = withContext(Dispatchers.IO) {
            val count = PdfDocumentGenerator.getPdfPageCount(pdfFile)
            val rendered = runCatching { PdfDocumentGenerator.renderPdfPreviewPages(pdfFile) }.getOrDefault(emptyList())
            count to rendered
        }
        totalPageCount = loaded.first.coerceAtLeast(loaded.second.size)
        pages = loaded.second
        loading = false
    }

    val hostSafePadding = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDir = LocalLayoutDirection.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
        }

        val dialogSafePadding = WindowInsets.safeDrawing.asPaddingValues()
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val safeTop = maxOf(dialogSafePadding.calculateTopPadding(), hostSafePadding.calculateTopPadding())
        val safeBottom = maxOf(dialogSafePadding.calculateBottomPadding(), hostSafePadding.calculateBottomPadding())
        val safeStart = maxOf(dialogSafePadding.calculateStartPadding(layoutDir), hostSafePadding.calculateStartPadding(layoutDir))
        val safeEnd = maxOf(dialogSafePadding.calculateEndPadding(layoutDir), hostSafePadding.calculateEndPadding(layoutDir))
        val effectiveBottom = maxOf(safeBottom, imeBottom)

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxSize()
                .testTag("pdf_preview_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = safeStart,
                        top = safeTop,
                        end = safeEnd,
                        bottom = effectiveBottom
                    )
            ) {
                // Header bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val pageSubtitle = when {
                                loading -> "Rendering document preview..."
                                totalPageCount > pages.size && pages.isNotEmpty() ->
                                    "${pdfFile.name} • Showing ${pages.size} of $totalPageCount pages"
                                else ->
                                    "${pdfFile.name} • ${max(1, totalPageCount)} page(s)"
                            }
                            Text(
                                text = pageSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (orientation != null && onOrientationChange != null) {
                            val nextOri = when (orientation) {
                                PdfOrientation.AUTO -> PdfOrientation.LANDSCAPE
                                PdfOrientation.LANDSCAPE -> PdfOrientation.PORTRAIT
                                PdfOrientation.PORTRAIT -> PdfOrientation.AUTO
                            }
                            FilterChip(
                                selected = true,
                                onClick = { onOrientationChange(nextOri) },
                                label = { Text(orientation.name, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("pdf_orientation_toggle")
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("pdf_preview_close")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close PDF preview")
                        }
                    }
                }

                // Zoom & Page Navigation Toolbar
                if (!loading && pages.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.75f) },
                                    enabled = zoom > 0.76f,
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("pdf_zoom_out_button")
                                ) {
                                    Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
                                }
                                TextButton(
                                    onClick = { zoom = 1f },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_zoom_reset_button")
                                ) {
                                    Text("${(zoom * 100).toInt()}%", fontWeight = FontWeight.SemiBold)
                                }
                                IconButton(
                                    onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.75f) },
                                    enabled = zoom < 2.74f,
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("pdf_zoom_in_button")
                                ) {
                                    Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
                                }
                            }

                            if (pages.size > 1) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val target = (currentPageIndex - 2).coerceAtLeast(0)
                                            scope.launch { listState.animateScrollToItem(target) }
                                        },
                                        enabled = currentPageIndex > 1,
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous page")
                                    }
                                    Text(
                                        text = "Page $currentPageIndex / ${pages.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = {
                                            val target = currentPageIndex.coerceAtMost(pages.lastIndex)
                                            scope.launch { listState.animateScrollToItem(target) }
                                        },
                                        enabled = currentPageIndex < pages.size,
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next page")
                                    }
                                }
                            }
                        }
                    }
                }

                if (loading || busyAction) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                // Centered responsive page viewport
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoomFactor = event.calculateZoom()
                                        if (zoomFactor != 1f) {
                                            zoom = (zoom * zoomFactor).coerceIn(0.75f, 2.75f)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    zoom = if (zoom > 1.15f) 1f else 1.85f
                                }
                            )
                        }
                ) {
                    val viewportW = maxWidth
                    val maxThermalBaseW = min(viewportW.value - 24f, 360f).coerceAtLeast(180f).dp
                    val maxStandardBaseW = min(viewportW.value - 16f, 860f).coerceAtLeast(240f).dp

                    if (!loading && pages.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                        ) {
                            Icon(
                                Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "PDF ready (${(pdfFile.length() / 1024).coerceAtLeast(1)} KB). Inline preview is unavailable on this runtime; use Open, Print, Share, or Download below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val contentWidth = maxOf(viewportW, maxStandardBaseW * zoom)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(horizontalScrollState, enabled = zoom > 1.02f)
                        ) {
                            LazyColumn(
                                state = listState,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .width(contentWidth)
                                    .fillMaxHeight()
                            ) {
                                itemsIndexed(pages) { idx, bmp ->
                                    val isThermal = bmp.width < bmp.height * 0.52f
                                    val basePageWidth = if (isThermal) maxThermalBaseW else maxStandardBaseW
                                    val pageWidth = basePageWidth * zoom
                                    val aspectRatio = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.18f, 2.5f)

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.width(pageWidth)
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "PDF Page ${idx + 1}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(aspectRatio)
                                            )
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "Page ${idx + 1} of ${pages.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = if (isThermal) "Thermal Receipt" else if (aspectRatio > 1.05f) "A4 Landscape" else "A4 Portrait",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom action bar safe above system navigation bar
                HorizontalDivider()
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    PdfActionBottomBar(
                        onDownload = {
                            scope.launch {
                                busyAction = true
                                val res = withContext(Dispatchers.IO) {
                                    PdfDocumentGenerator.saveToDownloadsMediaStore(context, pdfFile)
                                }
                                busyAction = false
                                res.onSuccess { path -> onMessage("Saved to $path") }
                                    .onFailure { err -> onMessage("Download error: ${err.localizedMessage}") }
                            }
                        },
                        onSaveAs = { saveAsLauncher.launch(pdfFile.name) },
                        onShare = { PdfDocumentGenerator.sharePdf(context, pdfFile, title) },
                        onPrint = { PdfDocumentGenerator.printPdf(context, pdfFile, title) },
                        onOpen = { PdfDocumentGenerator.openPdfExternal(context, pdfFile) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PdfActionBottomBar(
    onDownload: () -> Unit,
    onSaveAs: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onOpen: () -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Button(
            onClick = onDownload,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("pdf_download_button")
        ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Download")
        }
        FilledTonalButton(
            onClick = onSaveAs,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("pdf_save_as_button")
        ) {
            Icon(Icons.Filled.SaveAs, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save As")
        }
        FilledTonalButton(
            onClick = onShare,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("pdf_share_button")
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Share")
        }
        OutlinedButton(
            onClick = onPrint,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("pdf_print_button")
        ) {
            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Print")
        }
        OutlinedButton(
            onClick = onOpen,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("pdf_open_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open")
        }
    }
}

