package com.nexbook.admin.data.tools

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class AdminSpreadsheetExporter(private val context: Context) {

    private fun exportsDir(): File = File(context.cacheDir, "exports").apply { mkdirs() }

    private fun sanitizeFilePrefix(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").replace(Regex("_+"), "_").trim('_').ifBlank { "maxbook_export" }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    fun exportCsv(filePrefix: String, headers: List<String>, rows: List<List<String>>): File {
        val out = File(exportsDir(), "${sanitizeFilePrefix(filePrefix)}_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(headers.joinToString(",") { escapeCsv(it) })
        rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        out.writeText(sb.toString(), Charsets.UTF_8)
        return out
    }

    fun exportXlsx(filePrefix: String, sheets: List<Pair<String, List<List<String>>>>): File {
        val normalizedSheets = if (sheets.isEmpty()) {
            listOf("Sheet1" to listOf(listOf("No Data")))
        } else {
            val used = mutableSetOf<String>()
            sheets.mapIndexed { idx, (rawName, rows) ->
                val base = rawName.replace(Regex("[\\\\/?*\\[\\]:]"), " ")
                    .trim()
                    .take(28)
                    .ifBlank { "Sheet${idx + 1}" }
                var candidate = base
                var suffix = 2
                while (!used.add(candidate.lowercase())) {
                    candidate = "${base.take(25)}_$suffix"
                    suffix++
                }
                candidate to rows
            }
        }

        val out = File(exportsDir(), "${sanitizeFilePrefix(filePrefix)}_${System.currentTimeMillis()}.xlsx")
        ZipOutputStream(FileOutputStream(out)).use { zip ->
            fun putXml(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val sheetOverrides = normalizedSheets.indices.joinToString("\n") { i ->
                """  <Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            putXml(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$sheetOverrides
</Types>"""
            )

            putXml(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            val sheetEntries = normalizedSheets.mapIndexed { i, (name, _) ->
                """    <sheet name="${escapeXml(name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("\n")
            putXml(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheetEntries
  </sheets>
</workbook>"""
            )

            val wbRels = normalizedSheets.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            }
            putXml(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$wbRels
  <Relationship Id="rId${normalizedSheets.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            putXml(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF5A0C14"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
            )

            normalizedSheets.forEachIndexed { idx, (_, rows) ->
                putXml("xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(rows))
            }
        }
        return out
    }

    private fun buildWorksheetXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, cellVal ->
                val ref = "${colLetters(cIdx)}$rNum"
                val styleAttr = if (rIdx == 0) """ s="1"""" else ""
                val num = if (rIdx > 0) cellVal.trim().toDoubleOrNull() else null
                if (num != null && !cellVal.trim().startsWith("+") && !(cellVal.trim().startsWith("0") && cellVal.trim().length > 1 && !cellVal.trim().startsWith("0."))) {
                    sb.append("""<c r="$ref"$styleAttr><v>$num</v></c>""")
                } else {
                    sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t>${escapeXml(cellVal)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetters(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    private fun escapeXml(raw: String): String = buildString(raw.length) {
        raw.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') append(ch)
            }
        }
    }
}
