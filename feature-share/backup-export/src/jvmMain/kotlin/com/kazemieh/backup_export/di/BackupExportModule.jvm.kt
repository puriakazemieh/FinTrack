package com.kazemieh.backup_export.di

import com.kazemieh.backup_export.JvmExcelExporter
import com.kazemieh.backup_export.JvmPdfExporter
import com.kazemieh.backup_export.JvmPlatformExporter
import com.kazemieh.backup_export.PlatformExporter
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformBackupExportModule: Module = module {
    single { JvmExcelExporter() }
    single { JvmPdfExporter() }
    single<PlatformExporter> { JvmPlatformExporter(get(), get()) }
}
