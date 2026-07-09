package com.myfinances.backup.data.mapper

import com.myfinances.sources.domain.IncomeSource
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SourcesMappersTest {

    @Test
    fun `archived income source round-trips with archivedAt intact`() {
        val original = IncomeSource(
            id = "src-1",
            name = "Freelance clients",
            isSeparateContext = true,
            sortOrder = 2,
            icon = "briefcase",
            color = "#123456",
            archivedAt = Instant.parse("2026-02-01T00:00:00Z"),
        )

        val restored = original.toDto().toDomain()

        assertEquals(original, restored)
        assertNotNull(restored.archivedAt)
    }
}
