package com.kazemieh.backup_export

import com.kazemieh.backup_export.di.platformBackupExportModule
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.koin.dsl.koinApplication
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class JvmPlatformExporterTest {

    private lateinit var tempDir: File

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("fintrack_backup_export_test").toFile()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun exportToExcel_writesValidXlsxArchive() = runBlocking {
        val opened = mutableListOf<File>()
        val exporter = JvmPlatformExporter(
            excelExporter = JvmExcelExporter(),
            pdfExporter = JvmPdfExporter(),
            exportsDir = tempDir,
            desktopOpener = { opened += it }
        )

        val transactions = listOf(
            Transaction(
                id = 1L,
                amount = 150_000L,
                description = "Grocery shopping",
                timeStamp = 1_760_000_000_000L,
                type = TransactionType.EXPENSE,
                sourceId = 1L,
                categoryId = 2L
            ),
            Transaction(
                id = 2L,
                amount = 2_000_000L,
                description = "Salary",
                timeStamp = 1_760_086_400_000L,
                type = TransactionType.INCOME,
                sourceId = 1L,
                categoryId = 3L
            )
        )

        val path = exporter.exportToExcel(transactions)
        assertNotNull(path)
        val file = File(path)
        assertTrue(file.exists(), "Excel export file should exist")
        assertTrue(file.length() > 0L, "Excel export file should not be empty")

        ZipFile(file).use { zip ->
            val sheetEntry = zip.getEntry("xl/worksheets/sheet1.xml")
            assertNotNull(sheetEntry, "Generated .xlsx must contain xl/worksheets/sheet1.xml")
            val xml = zip.getInputStream(sheetEntry).bufferedReader().readText()
            assertTrue(xml.contains("Grocery shopping") || xml.contains("sharedStrings") || xml.contains("row"))
        }

        exporter.shareFile(path)
        assertEquals(listOf(file), opened)
    }

    @Test
    fun exportToPdf_writesValidMultiPagePdfDocument() = runBlocking {
        val exporter = JvmPlatformExporter(
            excelExporter = JvmExcelExporter(),
            pdfExporter = JvmPdfExporter(),
            exportsDir = tempDir,
            desktopOpener = {}
        )

        val transactions = (1..45).map { idx ->
            Transaction(
                id = idx.toLong(),
                amount = idx * 10_000L,
                description = "Item $idx (\u06F1\u06F2\u06F3)",
                timeStamp = 1_760_000_000_000L + idx * 1000L,
                type = if (idx % 2 == 0) TransactionType.INCOME else TransactionType.EXPENSE,
                sourceId = 1L,
                categoryId = 1L
            )
        }

        val path = exporter.exportToPdf(transactions)
        assertNotNull(path)
        val file = File(path)
        assertTrue(file.exists())
        val content = file.readText(Charsets.US_ASCII)
        assertTrue(content.startsWith("%PDF-1.4\n"), "PDF must start with %PDF-1.4 header")
        assertTrue(content.contains("/Count 2"), "45 transactions should span 2 pages")
        assertTrue(content.contains("Item 1 \\(123\\)"), "Persian digits should normalize cleanly")
        assertTrue(content.contains("xref\n"))
        assertTrue(content.trimEnd().endsWith("%%EOF"))
    }

    @Test
    fun pdfPreservesPersianDescriptionWithShapedGlyphsAndUnicodeActualText() {
        val description = "خرید نان"
        val output = java.io.ByteArrayOutputStream()
        JvmPdfExporter().exportTransactions(listOf(Transaction(id = 7, amount = 5000,
            description = description, timeStamp = 0, type = TransactionType.EXPENSE,
            sourceId = 1, categoryId = 1)), output)
        val pdf = output.toString(Charsets.US_ASCII)
        File("build/reports/tests/persian-export-sample.pdf").apply { parentFile.mkdirs(); writeBytes(output.toByteArray()) }
        val unicode = description.toByteArray(Charsets.UTF_16BE).joinToString("") { "%02X".format(it.toInt() and 255) }
        assertTrue(pdf.contains(unicode), "Original Persian text must survive in ActualText")
        assertTrue(pdf.contains("/ActualText <FEFF"))
        assertTrue(pdf.contains(" c\n"), "Bundled-font glyph outlines must be drawn")
        assertTrue(!pdf.contains("????"), "Descriptions must not become question marks")
    }

    @Test
    fun shareText_savesJsonAndCsvByTitleAndHandlesOpenerFailure() {
        val opened = mutableListOf<File>()
        val exporter = JvmPlatformExporter(
            excelExporter = JvmExcelExporter(),
            pdfExporter = JvmPdfExporter(),
            exportsDir = tempDir,
            desktopOpener = { file ->
                opened += file
                throw IllegalStateException("Headless environment")
            }
        )

        exporter.shareText("""{"ok":true}""", "FinTrack Backup JSON")
        exporter.shareText("ID,Amount\n1,500\n", "FinTrack Export CSV")

        val jsonFile = File(tempDir, "fintrack_backup.json")
        val csvFile = File(tempDir, "fintrack_export.csv")
        assertTrue(jsonFile.exists())
        assertTrue(csvFile.exists())
        assertEquals("""{"ok":true}""", jsonFile.readText())
        assertEquals("ID,Amount\n1,500\n", csvFile.readText())
        assertEquals(listOf(jsonFile, csvFile), opened)
    }

    @Test
    fun koinPlatformBackupExportModule_resolvesPlatformExporter() {
        val koin = koinApplication {
            modules(platformBackupExportModule)
        }.koin
        val exporter = koin.get<PlatformExporter>()
        assertTrue(exporter is JvmPlatformExporter)
        koin.close()
    }
}
