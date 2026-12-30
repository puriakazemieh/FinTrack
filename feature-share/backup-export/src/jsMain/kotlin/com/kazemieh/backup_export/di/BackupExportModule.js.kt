package com.kazemieh.backup_export.di

import com.kazemieh.backup_export.PlatformExporter
import com.kazemieh.common.model.Transaction
import kotlinx.browser.document
import kotlinx.browser.window
import org.koin.core.module.Module
import org.koin.dsl.module
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob

actual val platformBackupExportModule: Module = module {
    single<PlatformExporter> { BrowserExporter() }
}

private class BrowserExporter : PlatformExporter {
    override suspend fun exportToExcel(transactions: List<Transaction>): String? = null
    override suspend fun exportToPdf(transactions: List<Transaction>): String? = null
    override fun shareFile(path: String): Unit = throw UnsupportedOperationException()

    override fun shareText(content: String, title: String) {
        val url = URL.createObjectURL(Blob(arrayOf(content)))
        val link = document.createElement("a") as HTMLAnchorElement
        try {
            link.href = url
            link.download = if (title.endsWith("CSV")) "FinTrack.csv" else "FinTrack.json"
            document.body?.appendChild(link)
            link.click()
        } finally {
            link.remove()
            window.setTimeout({ URL.revokeObjectURL(url) }, 1000)
        }
    }
}
