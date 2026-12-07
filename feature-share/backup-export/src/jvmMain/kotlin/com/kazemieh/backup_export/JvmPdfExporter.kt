package com.kazemieh.backup_export

import com.kazemieh.common.model.Transaction
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.awt.Font
import java.awt.font.FontRenderContext
import java.awt.font.TextLayout
import java.awt.geom.PathIterator
import java.util.Locale

class JvmPdfExporter {
    private val reportFont by lazy {
        val path = "/composeResources/fintrack.core.designsystem.generated.resources/font/vazirmatn_regular.ttf"
        requireNotNull(javaClass.getResourceAsStream(path)) { "Bundled report font is missing" }
            .use { Font.createFont(Font.TRUETYPE_FONT, it).deriveFont(11f) }
    }

    fun exportTransactions(transactions: List<Transaction>, outputStream: OutputStream) {
        val lines = buildList {
            add("FinTrack - Transactions Report")
            add("Total transactions: ${transactions.size}")
            add("------------------------------------------------------------")
            if (transactions.isEmpty()) {
                add("No transactions found in the selected range.")
            } else {
                transactions.forEach { tx ->
                    val desc = tx.description.orEmpty().ifBlank { "-" }
                    add("#${tx.id} | ${tx.type.name} | ${tx.amount} | ${tx.timeStamp} | $desc")
                }
            }
        }
        val pageChunks = lines.chunked(38).ifEmpty { listOf(listOf("FinTrack - Transactions Report")) }
        val pdfBytes = buildPdfDocument(pageChunks)
        outputStream.write(pdfBytes)
        outputStream.flush()
    }

    private fun buildPdfDocument(pages: List<List<String>>): ByteArray {
        val out = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()

        fun writeAscii(text: String) {
            out.write(text.toByteArray(StandardCharsets.US_ASCII))
        }

        writeAscii("%PDF-1.4\n")

        val catalogObjNum = 1
        val pagesObjNum = 2
        val fontObjNum = 3
        val firstPageObjNum = 4
        val pageObjNums = pages.indices.map { firstPageObjNum + it * 2 }

        // 1: Catalog
        offsets += out.size()
        writeAscii("$catalogObjNum 0 obj\n<< /Type /Catalog /Pages $pagesObjNum 0 R >>\nendobj\n")

        // 2: Pages
        offsets += out.size()
        val kids = pageObjNums.joinToString(" ") { "$it 0 R" }
        writeAscii("$pagesObjNum 0 obj\n<< /Type /Pages /Kids [ $kids ] /Count ${pageObjNums.size} >>\nendobj\n")

        // 3: Standard Type1 Font
        offsets += out.size()
        writeAscii("$fontObjNum 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")

        // Page + Content pairs
        pages.forEachIndexed { pageIndex, pageLines ->
            val pageObjNum = firstPageObjNum + pageIndex * 2
            val contentObjNum = pageObjNum + 1
            val contentStream = buildPageContentStream(pageLines)
            val contentBytes = contentStream.toByteArray(StandardCharsets.US_ASCII)

            offsets += out.size()
            writeAscii(
                "$pageObjNum 0 obj\n" +
                    "<< /Type /Page /Parent $pagesObjNum 0 R /MediaBox [0 0 595 842] " +
                    "/Resources << /Font << /F1 $fontObjNum 0 R >> >> " +
                    "/Contents $contentObjNum 0 R >>\n" +
                    "endobj\n"
            )

            offsets += out.size()
            writeAscii("$contentObjNum 0 obj\n<< /Length ${contentBytes.size} >>\nstream\n")
            out.write(contentBytes)
            writeAscii("\nendstream\nendobj\n")
        }

        val xrefOffset = out.size()
        val totalObjects = offsets.size + 1
        writeAscii("xref\n0 $totalObjects\n")
        writeAscii("0000000000 65535 f \n")
        offsets.forEach { offset ->
            writeAscii(offset.toString().padStart(10, '0') + " 00000 n \n")
        }
        writeAscii(
            "trailer\n<< /Size $totalObjects /Root $catalogObjNum 0 R >>\n" +
                "startxref\n$xrefOffset\n%%EOF\n"
        )
        return out.toByteArray()
    }

    private fun buildPageContentStream(lines: List<String>): String {
        val sb = StringBuilder()
        sb.append("BT\n/F1 11 Tf\n40 800 Td\n18 TL\n")
        lines.forEachIndexed { idx, line ->
            if (line.any { it.code > 255 && !it.isDigit() }) {
                sb.append("ET\n")
                sb.append(outlinedText(line, 40.0, 800.0 - idx * 18.0))
                sb.append("BT\n/F1 11 Tf\n40 ${800 - idx * 18} Td\n18 TL\n")
                return@forEachIndexed
            }
            val escaped = escapePdfText(toPdfAsciiSafe(line))
            if (idx == 0) {
                sb.append("($escaped) Tj\n")
            } else {
                sb.append("T* ($escaped) Tj\n")
            }
        }
        sb.append("ET")
        return sb.toString()
    }

    /** Embed shaped glyph outlines, with original Unicode ActualText for accessible extraction. */
    private fun outlinedText(text: String, x: Double, y: Double): String = buildString {
        fun n(value: Double) = String.format(Locale.ROOT, "%.4f", value)
        val unicode = text.toByteArray(StandardCharsets.UTF_16BE).joinToString("") { "%02X".format(it.toInt() and 255) }
        append("/Span << /ActualText <FEFF$unicode> >> BDC\nq 1 0 0 -1 ${n(x)} ${n(y)} cm\n")
        val layout = TextLayout(text, reportFont, FontRenderContext(null, true, true))
        val iterator = layout.getOutline(null).getPathIterator(null)
        val c = DoubleArray(6)
        var px = 0.0; var py = 0.0
        while (!iterator.isDone) {
            when (iterator.currentSegment(c)) {
                PathIterator.SEG_MOVETO -> { append("${n(c[0])} ${n(c[1])} m\n"); px = c[0]; py = c[1] }
                PathIterator.SEG_LINETO -> { append("${n(c[0])} ${n(c[1])} l\n"); px = c[0]; py = c[1] }
                PathIterator.SEG_QUADTO -> {
                    append("${n(px + (c[0] - px) * 2 / 3)} ${n(py + (c[1] - py) * 2 / 3)} " +
                        "${n(c[2] + (c[0] - c[2]) * 2 / 3)} ${n(c[3] + (c[1] - c[3]) * 2 / 3)} ${n(c[2])} ${n(c[3])} c\n")
                    px = c[2]; py = c[3]
                }
                PathIterator.SEG_CUBICTO -> { append((0..5).joinToString(" ") { n(c[it]) } + " c\n"); px = c[4]; py = c[5] }
                PathIterator.SEG_CLOSE -> append("h\n")
            }
            iterator.next()
        }
        append("f\nQ\nEMC\n")
    }

    private fun toPdfAsciiSafe(text: String): String {
        val sb = StringBuilder(text.length)
        text.forEach { ch ->
            when {
                ch in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                ch in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                ch.code in 32..126 -> sb.append(ch)
                ch == '\n' || ch == '\r' || ch == '\t' -> sb.append(' ')
                else -> sb.append('?')
            }
        }
        return sb.toString()
    }

    private fun escapePdfText(text: String): String {
        return text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
    }
}
