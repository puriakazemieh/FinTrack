package com.kazemieh.backup_export

import com.kazemieh.common.model.Transaction
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

class JvmPdfExporter {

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
