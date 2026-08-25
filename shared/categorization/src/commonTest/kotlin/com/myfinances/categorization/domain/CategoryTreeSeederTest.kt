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

    /**
     * The exact shape of a real install seeded before the tree was translated:
     * the right ids, the old copy, and nothing styled.
     */
    private fun staleSystemTree(): List<Category> = listOf(
        Category(
            id = "cat-housing",
            name = "Housing",
            kind = CategoryKind.EXPENSE,
            isSystemDefault = true,
        ),
        Category(
            id = "cat-housing-rent",
            name = "Rent",
            parentId = "cat-housing",
            kind = CategoryKind.EXPENSE,
            isSystemDefault = true,
        ),
    )

    /**
     * A system category cannot be renamed, so a divergent name can only be copy
     * the install predates. Asserted on the Spanish name rather than on "the
     * name changed": half a reconciliation that wrote some other string would
     * also change it.
     */
    @Test
    fun `reconciling restores the canonical name of a system category`() = runTest {
        val repository = FakeCategoryRepository(staleSystemTree())
        val seeder = CategoryTreeSeeder(repository)

        seeder.reconcileSystemCategories()

        val byId = repository.getAll().first().associateBy { it.id }
        assertEquals("Vivienda", byId.getValue("cat-housing").name)
        assertEquals("Alquiler", byId.getValue("cat-housing-rent").name)
    }

    @Test
    fun `reconciling fills in an icon and colour that were never set`() = runTest {
        val repository = FakeCategoryRepository(staleSystemTree())
        val seeder = CategoryTreeSeeder(repository)

        seeder.reconcileSystemCategories()

        val housing = repository.getAll().first().first { it.id == "cat-housing" }
        assertEquals("house", housing.icon)
        assertEquals("amber", housing.color)
    }

    /**
     * Restyling a system category is explicitly allowed, so a reconciliation
     * that overwrote the style would silently undo a choice the user was invited
     * to make. This is the assertion that separates "fill in" from "overwrite" —
     * the name test above passes either way.
     */
    @Test
    fun `reconciling never overwrites a style the user chose`() = runTest {
        val repository = FakeCategoryRepository(
            staleSystemTree().map { it.copy(icon = "paw-print", color = "teal") },
        )
        val seeder = CategoryTreeSeeder(repository)

        seeder.reconcileSystemCategories()

        val housing = repository.getAll().first().first { it.id == "cat-housing" }
        assertEquals("paw-print", housing.icon)
        assertEquals("teal", housing.color)
        assertEquals("Vivienda", housing.name)
    }

    @Test
    fun `reconciling leaves a category the user created alone`() = runTest {
        val mine = Category(
            id = "cat-housing",
            name = "Mi vivienda",
            kind = CategoryKind.EXPENSE,
            isSystemDefault = false,
        )
        val repository = FakeCategoryRepository(listOf(mine))
        val seeder = CategoryTreeSeeder(repository)

        seeder.reconcileSystemCategories()

        assertEquals(mine, repository.getAll().first().single())
    }

    /**
     * A system row the canonical tree no longer knows about can only be one an
     * earlier version shipped. Ledger entries may still point at it, so rewriting
     * or dropping it to match a newer catalogue would edit history.
     */
    @Test
    fun `reconciling leaves a system category the tree no longer ships`() = runTest {
        val retired = Category(
            id = "cat-retired",
            name = "Retired",
            kind = CategoryKind.EXPENSE,
            isSystemDefault = true,
        )
        val repository = FakeCategoryRepository(listOf(retired))
        val seeder = CategoryTreeSeeder(repository)

        seeder.reconcileSystemCategories()

        assertEquals(retired, repository.getAll().first().single())
    }
}
