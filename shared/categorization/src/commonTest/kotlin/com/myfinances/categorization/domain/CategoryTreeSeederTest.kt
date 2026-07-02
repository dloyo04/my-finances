package com.myfinances.categorization.domain

import com.myfinances.categorization.usecase.FakeCategoryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CategoryTreeSeederTest {

    @Test
    fun `seeding an empty repository inserts the full default tree`() = runTest {
        val repository = FakeCategoryRepository()
        val seeder = CategoryTreeSeeder(repository)

        seeder.seedIfEmpty()

        val seeded = repository.getAll().first()
        assertEquals(DefaultCategoryTree.categories().size, seeded.size)
    }

    @Test
    fun `seeding twice does not duplicate categories`() = runTest {
        val repository = FakeCategoryRepository()
        val seeder = CategoryTreeSeeder(repository)

        seeder.seedIfEmpty()
        seeder.seedIfEmpty()

        assertEquals(DefaultCategoryTree.categories().size, repository.getAll().first().size)
    }

    @Test
    fun `seeding a repository that already has a category does nothing`() = runTest {
        val repository = FakeCategoryRepository(
            listOf(Category(id = "cat-custom", name = "Custom", kind = CategoryKind.EXPENSE)),
        )
        val seeder = CategoryTreeSeeder(repository)

        seeder.seedIfEmpty()

        assertEquals(1, repository.getAll().first().size)
    }

    @Test
    fun `the default tree satisfies every CategoryTreeService invariant`() {
        val service = CategoryTreeService()
        val categories = DefaultCategoryTree.categories()
        val inserted = mutableListOf<Category>()

        for (category in categories) {
            val result = service.validateCreate(
                existing = inserted,
                name = category.name,
                parentId = category.parentId,
            )
            assertTrue(result is CategoryTreeResult.Valid, "Category '${category.name}' failed validation: $result")
            inserted += category
        }
    }
}
