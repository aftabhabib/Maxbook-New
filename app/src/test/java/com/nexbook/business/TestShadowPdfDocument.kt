package com.nexbook.business

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.util.ReflectionHelpers
import java.io.OutputStream

@Implements(PdfDocument::class)
class TestShadowPdfDocument {

    @RealObject
    private lateinit var realPdf: PdfDocument

    private var closed = false
    val recordedPages = mutableListOf<Pair<Int, Int>>()

    @Implementation
    fun __constructor__() {
        // Bypass nativeCreateDocument() which returns 0 in headless JVM
        ReflectionHelpers.setField(realPdf, "mNativeDocument", 1L)
    }

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo?): PdfDocument.Page {
        check(!closed) { "document is closed!" }
        val info = requireNotNull(pageInfo)
        recordedPages += info.pageWidth to info.pageHeight
        val canvas = Canvas(Bitmap.createBitmap(info.pageWidth.coerceAtLeast(1), info.pageHeight.coerceAtLeast(1), Bitmap.Config.ARGB_8888))
        return ReflectionHelpers.callConstructor(
            PdfDocument.Page::class.java,
            ReflectionHelpers.ClassParameter.from(Canvas::class.java, canvas),
            ReflectionHelpers.ClassParameter.from(PdfDocument.PageInfo::class.java, info)
        )
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page?) {
        // No-op in headless test shadow
    }

    @Implementation
    fun writeTo(out: OutputStream?) {
        check(!closed) { "document is closed!" }
        val stream = requireNotNull(out)
        val payload = buildString {
            appendLine("%PDF-1.4")
            appendLine("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj")
            appendLine("2 0 obj << /Type /Pages /Count ${recordedPages.size} >> endobj")
            recordedPages.forEachIndexed { idx, (w, h) ->
                appendLine("${idx + 3} 0 obj << /Type /Page /MediaBox [0 0 $w $h] >> endobj")
            }
            appendLine("%%EOF")
        }
        stream.write(payload.toByteArray(Charsets.UTF_8))
    }

    @Implementation
    fun close() {
        closed = true
    }
}
