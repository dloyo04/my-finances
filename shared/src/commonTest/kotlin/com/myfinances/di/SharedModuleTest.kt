package com.myfinances.di

import com.myfinances.backup.service.BackupValidationService
import com.myfinances.reporting.export.ReportExportService
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Pins that [sharedModules] actually aggregates the capability modules.
 *
 * It shipped as `emptyList()` behind a KDoc promising the opposite, which no consumer
 * could have discovered before wiring it and starting an app with no bindings at all.
 */
class SharedModuleTest {

    @Test
    fun `sharedModules is not empty`() {
        assertTrue(sharedModules.isNotEmpty(), "sharedModules must aggregate the capability modules")
    }

    /**
     * Resolves one dependency-free binding from two different capability modules: proof the
     * list carries real modules rather than a count of placeholders. Bindings that need a
     * database or a platform adapter cannot be resolved here — [sharedModules] deliberately
     * carries only the common-code half of the graph.
     */
    @Test
    fun `sharedModules carries the capability modules' own bindings`() {
        val app = koinApplication { modules(sharedModules) }

        assertNotNull(app.koin.get<ReportExportService>(), "reportingModule must be aggregated")
        assertNotNull(app.koin.get<BackupValidationService>(), "backupModule must be aggregated")

        app.close()
    }
}
