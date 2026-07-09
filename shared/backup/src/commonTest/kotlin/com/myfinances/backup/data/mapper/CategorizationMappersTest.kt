package com.myfinances.backup.data.mapper

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CategorizationMappersTest {

    @Test
    fun `archived category round-trips with archivedAt and parentId intact`() {
        val original = Category(
            id = "cat-1",
            name = "Groceries",
            parentId = "cat-root",
            kind = CategoryKind.EXPENSE,
            isSystemDefault = true,
            sortOrder = 3,
            icon = "cart",
            color = "#00FF00",
            archivedAt = Instant.parse("2026-01-01T00:00:00Z"),
        )

        val restored = original.toDto().toDomain()

        assertEquals(original, restored)
        assertNotNull(restored.archivedAt)
    }
}
