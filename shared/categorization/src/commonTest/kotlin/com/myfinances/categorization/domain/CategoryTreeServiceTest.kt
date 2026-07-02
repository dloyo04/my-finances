package com.myfinances.categorization.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryTreeServiceTest {

    private val service = CategoryTreeService()

    private fun category(
        id: String,
        name: String,
        parentId: String? = null,
        archivedAt: kotlinx.datetime.Instant? = null,
    ) = Category(id = id, name = name, parentId = parentId, kind = CategoryKind.EXPENSE, archivedAt = archivedAt)

    // --- happy path -----------------------------------------------------

    @Test
    fun `a root category with a unique name is valid`() {
        val existing = listOf(category(id = "cat-food", name = "Food"))

        val result = service.validateCreate(
            existing = existing,
            name = "Housing",
            parentId = null,
        )

        assertEquals(CategoryTreeResult.Valid, result)
    }

    @Test
    fun `a child under a root category is valid`() {
        val existing = listOf(category(id = "cat-food", name = "Food"))

        val result = service.validateCreate(
            existing = existing,
            name = "Groceries",
            parentId = "cat-food",
        )

        assertEquals(CategoryTreeResult.Valid, result)
    }

    @Test
    fun `a grandchild under a child category is valid because it is still level 3`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
        )

        val result = service.validateCreate(
            existing = existing,
            name = "Organic",
            parentId = "cat-food-groceries",
        )

        assertEquals(CategoryTreeResult.Valid, result)
    }

    // --- max depth --------------------------------------------------------

    @Test
    fun `a category whose parent is already at level 3 is rejected for exceeding max depth`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
            category(id = "cat-food-groceries-organic", name = "Organic", parentId = "cat-food-groceries"),
        )

        val result = service.validateCreate(
            existing = existing,
            name = "Too Deep",
            parentId = "cat-food-groceries-organic",
        )

        assertEquals(CategoryTreeResult.MaxDepthExceeded, result)
    }

    // --- unique sibling name ----------------------------------------------

    @Test
    fun `two root categories cannot share a name`() {
        val existing = listOf(category(id = "cat-food", name = "Food"))

        val result = service.validateCreate(
            existing = existing,
            name = "food",
            parentId = null,
        )

        assertEquals(CategoryTreeResult.DuplicateSiblingName, result)
    }

    @Test
    fun `sibling name comparison is case-insensitive and trims whitespace`() {
        val existing = listOf(category(id = "cat-food", name = "Food"))

        val result = service.validateCreate(
            existing = existing,
            name = "  FOOD  ",
            parentId = null,
        )

        assertEquals(CategoryTreeResult.DuplicateSiblingName, result)
    }

    @Test
    fun `two categories with the same name under different parents are both valid`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-transport", name = "Transportation"),
            category(id = "cat-food-other", name = "Other", parentId = "cat-food"),
        )

        val result = service.validateCreate(
            existing = existing,
            name = "Other",
            parentId = "cat-transport",
        )

        assertEquals(CategoryTreeResult.Valid, result)
    }

    @Test
    fun `an archived sibling does not block reusing its name`() {
        val archivedFood = category(id = "cat-food", name = "Food", archivedAt = kotlinx.datetime.Instant.DISTANT_PAST)
        val existing = listOf(archivedFood)

        val result = service.validateCreate(
            existing = existing,
            name = "Food",
            parentId = null,
        )

        assertEquals(CategoryTreeResult.Valid, result)
    }

    // --- parent existence ---------------------------------------------------

    @Test
    fun `creating under a nonexistent parent is rejected`() {
        val result = service.validateCreate(
            existing = emptyList(),
            name = "Groceries",
            parentId = "missing-parent",
        )

        assertEquals(CategoryTreeResult.ParentNotFound, result)
    }

    // --- move / reparent: cycles ---------------------------------------------

    @Test
    fun `moving a category under its own descendant is rejected as a cycle`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
        )

        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-food",
            newParentId = "cat-food-groceries",
        )

        assertEquals(CategoryTreeResult.CyclicParent, result)
    }

    @Test
    fun `moving a category to be its own parent is rejected as a cycle`() {
        val existing = listOf(category(id = "cat-food", name = "Food"))

        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-food",
            newParentId = "cat-food",
        )

        assertEquals(CategoryTreeResult.CyclicParent, result)
    }

    @Test
    fun `moving a category to a valid new parent is accepted`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-transport", name = "Transportation"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
        )

        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-food-groceries",
            newParentId = "cat-transport",
        )

        assertEquals(CategoryTreeResult.Valid, result)
    }

    @Test
    fun `moving a category to root is accepted`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
        )

        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-food-groceries",
            newParentId = null,
        )

        assertEquals(CategoryTreeResult.Valid, result)
    }

    @Test
    fun `moving a category under one of its own descendants is rejected as a cycle before depth`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
            category(id = "cat-food-groceries-organic", name = "Organic", parentId = "cat-food-groceries"),
        )

        // the new parent ("Organic") is a descendant of the moved category, so the cycle
        // guard fires first
        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-food-groceries",
            newParentId = "cat-food-groceries-organic",
        )

        assertEquals(CategoryTreeResult.CyclicParent, result)
    }

    @Test
    fun `moving a subtree under a deeper parent that would push a descendant past max depth is rejected`() {
        val existing = listOf(
            // subtree rooted at "Food": Food(1) -> Groceries(2) -> Organic(3), height 3
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
            category(id = "cat-food-groceries-organic", name = "Organic", parentId = "cat-food-groceries"),
            // an unrelated child under a separate root, sitting at level 2
            category(id = "cat-transport", name = "Transportation"),
            category(id = "cat-transport-fuel", name = "Fuel", parentId = "cat-transport"),
        )

        // moving "Food" (subtree height 3) under "Fuel" (level 2) would land "Organic" at
        // level 5 — not a cycle, but a depth violation the naive check missed
        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-food",
            newParentId = "cat-transport-fuel",
        )

        assertEquals(CategoryTreeResult.MaxDepthExceeded, result)
    }

    @Test
    fun `moving a leaf under a level-2 parent is still valid`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
            category(id = "cat-transport", name = "Transportation"),
        )

        // "Transportation" is a leaf (height 1); nesting it under "Groceries" (level 2)
        // lands it at level 3 — exactly at the limit, so still valid
        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-transport",
            newParentId = "cat-food-groceries",
        )

        assertEquals(CategoryTreeResult.Valid, result)
    }

    // --- blank name -------------------------------------------------------

    @Test
    fun `creating a blank name is rejected`() {
        val result = service.validateCreate(existing = emptyList(), name = "   ", parentId = null)

        assertEquals(CategoryTreeResult.BlankName, result)
    }

    @Test
    fun `moving with a blank new name is rejected`() {
        val existing = listOf(category(id = "cat-food", name = "Food"))

        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-food",
            newParentId = null,
            name = "  ",
        )

        assertEquals(CategoryTreeResult.BlankName, result)
    }

    // --- archived parent --------------------------------------------------

    @Test
    fun `creating under an archived parent is rejected`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food", archivedAt = kotlinx.datetime.Instant.DISTANT_PAST),
        )

        val result = service.validateCreate(existing, name = "Groceries", parentId = "cat-food")

        assertEquals(CategoryTreeResult.ArchivedParent, result)
    }

    @Test
    fun `moving under an archived parent is rejected`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food", archivedAt = kotlinx.datetime.Instant.DISTANT_PAST),
            category(id = "cat-transport", name = "Transportation"),
        )

        val result = service.validateMove(existing, categoryId = "cat-transport", newParentId = "cat-food")

        assertEquals(CategoryTreeResult.ArchivedParent, result)
    }

    // --- move: sibling-name at destination --------------------------------

    @Test
    fun `moving into a parent whose active child already has the name is rejected`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-other", name = "Other", parentId = "cat-food"),
            category(id = "cat-transport", name = "Transportation"),
            category(id = "cat-transport-other", name = "Other", parentId = "cat-transport"),
        )

        // moving "Other" out of Transportation into Food, which already has an active "Other"
        val result = service.validateMove(existing, categoryId = "cat-transport-other", newParentId = "cat-food")

        assertEquals(CategoryTreeResult.DuplicateSiblingName, result)
    }

    @Test
    fun `moving into a parent whose only same-name child is archived is valid`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-other", name = "Other", parentId = "cat-food", archivedAt = kotlinx.datetime.Instant.DISTANT_PAST),
            category(id = "cat-transport", name = "Transportation"),
            category(id = "cat-transport-other", name = "Other", parentId = "cat-transport"),
        )

        val result = service.validateMove(existing, categoryId = "cat-transport-other", newParentId = "cat-food")

        assertEquals(CategoryTreeResult.Valid, result)
    }

    @Test
    fun `renaming while moving validates the new name against the destination siblings`() {
        val existing = listOf(
            category(id = "cat-food", name = "Food"),
            category(id = "cat-food-groceries", name = "Groceries", parentId = "cat-food"),
            category(id = "cat-transport", name = "Transportation"),
            category(id = "cat-transport-fuel", name = "Fuel", parentId = "cat-transport"),
        )

        // move "Fuel" under "Food" AND rename it to "Groceries" — collides with Food's child
        val result = service.validateMove(
            existing = existing,
            categoryId = "cat-transport-fuel",
            newParentId = "cat-food",
            name = "Groceries",
        )

        assertEquals(CategoryTreeResult.DuplicateSiblingName, result)
    }
}
