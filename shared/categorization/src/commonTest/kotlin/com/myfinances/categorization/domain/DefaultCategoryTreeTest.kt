package com.myfinances.categorization.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultCategoryTreeTest {

    /**
     * Pins every seeded id together with its name.
     *
     * The tree shipped in English for a long time precisely because nothing
     * asserted what language it was in — the same gap that let the currency
     * catalog drift. Structural tests pass just as happily on "Housing" as on
     * "Vivienda", so the only thing that catches a regression here is spelling
     * the expected copy out.
     *
     * Keyed by id rather than compared as a list because the ids are the other
     * half of the guarantee: renaming the tree in place was only safe because a
     * ledger entry references its category by id, so a future rename that also
     * moved an id would orphan every entry filed under it. Asserting the map
     * fails on either half moving.
     */
    @Test
    fun `every seeded category keeps its id and is named in Spanish`() {
        val namesById = DefaultCategoryTree.categories().associate { it.id to it.name }

        assertEquals(
            mapOf(
                "cat-housing" to "Vivienda",
                "cat-housing-rent" to "Alquiler",
                "cat-housing-utilities" to "Servicios",
                "cat-food" to "Alimentación",
                "cat-food-groceries" to "Supermercado",
                "cat-food-restaurants" to "Restaurantes",
                "cat-transportation" to "Transporte",
                "cat-transportation-fuel" to "Gasolina",
                "cat-transportation-public-transit" to "Transporte público",
                "cat-health" to "Salud",
                "cat-health-medical" to "Consultas médicas",
                "cat-health-pharmacy" to "Farmacia",
                "cat-shopping" to "Compras",
                "cat-shopping-clothing" to "Ropa",
                "cat-shopping-electronics" to "Electrónica",
                "cat-entertainment" to "Entretenimiento",
                "cat-education" to "Educación",
                "cat-fees-charges" to "Comisiones",
                "cat-salary" to "Salario",
                "cat-freelance" to "Freelance",
                "cat-business" to "Negocio",
                "cat-investments" to "Inversiones",
                "cat-gifts" to "Regalos",
                "cat-other-income" to "Otros ingresos",
            ),
            namesById,
        )
    }

    @Test
    fun `every seeded category is a system default`() {
        assertTrue(DefaultCategoryTree.categories().all { it.isSystemDefault })
    }
}
