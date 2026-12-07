package com.kazemieh.backup_export

import com.kazemieh.common.model.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.awt.GraphicsEnvironment
import java.io.File
import java.io.FileOutputStream

class JvmPlatformExporter(
    private val excelExporter: JvmExcelExporter,
    private val pdfExporter: JvmPdfExporter,
    private val exportsDir: File = defaultExportsDir(),
    private val desktopOpener: (File) -> Unit = ::defaultDesktopOpen
) : PlatformExporter {

    override suspend fun exportToExcel(transactions: List<Transaction>): String? = withContext(Dispatchers.IO) {
        runCatching {
            exportsDir.mkdirs()
            val file = File(exportsDir, "fintrack_export.xlsx")
            FileOutputStream(file).use { outputStream ->
                excelExporter.exportTransactions(transactions, outputStream)
            }
            file.absolutePath
        }.getOrNull()
    }

    override suspend fun exportToPdf(transactions: List<Transaction>): String? = withContext(Dispatchers.IO) {
        runCatching {
            exportsDir.mkdirs()
            val file = File(exportsDir, "fintrack_report.pdf")
            FileOutputStream(file).use { outputStream ->
                pdfExporter.exportTransactions(transactions, outputStream)
            }
            file.absolutePath
        }.getOrNull()
    }

    override fun shareFile(path: String) {
        val file = File(path)
        if (!file.exists()) return
        runCatching {
            desktopOpener(file)
        }
    }

    override fun shareText(content: String, title: String) {
        exportsDir.mkdirs()
        val fileName = if (title.contains("csv", ignoreCase = true)) {
            "fintrack_export.csv"
        } else {
            "fintrack_backup.json"
        }
        val file = File(exportsDir, fileName)
        file.writeText(content)
        shareFile(file.absolutePath)
    }

    companion object {
        fun defaultExportsDir(): File = File(System.getProperty("user.home"), ".fintrack/exports")

        private fun defaultDesktopOpen(file: File) {
            if (GraphicsEnvironment.isHeadless() || !Desktop.isDesktopSupported()) return
            val desktop = Desktop.getDesktop()
            if (desktop.isSupported(Desktop.Action.OPEN)) {
                runCatching { desktop.open(file) }
                    .onFailure {
                        file.parentFile?.let { parent ->
                            runCatching { desktop.open(parent) }
                        }
                    }
            }
        }
    }
}
