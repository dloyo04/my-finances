package com.myfinances.categorization.domain

/**
 * The stock category tree offered to every new user.
 *
 * Two levels deep (root + child), well within the tree's max depth, so users can nest
 * further under any of these without hitting the limit right away.
 *
 * The names are the app's language; the ids are not. Ids stay English, stable and
 * human-readable, precisely so the display copy can be rewritten — as it was, from
 * English to Spanish — without moving the rows every ledger entry already points at.
 * Renaming a category is a copy change; renaming its id would orphan history.
 */
object DefaultCategoryTree {

    fun categories(): List<Category> {
        var sortOrder = 0
        fun next() = sortOrder++

        val roots = mutableListOf<Category>()
        val children = mutableListOf<Category>()

        fun root(id: String, name: String, kind: CategoryKind) {
            roots += Category(id = id, name = name, kind = kind, isSystemDefault = true, sortOrder = next())
        }

        fun child(id: String, name: String, parentId: String, kind: CategoryKind) {
            children += Category(id = id, name = name, parentId = parentId, kind = kind, isSystemDefault = true, sortOrder = next())
        }

        root("cat-housing", "Vivienda", CategoryKind.EXPENSE)
        child("cat-housing-rent", "Alquiler", "cat-housing", CategoryKind.EXPENSE)
        child("cat-housing-utilities", "Servicios", "cat-housing", CategoryKind.EXPENSE)

        root("cat-food", "Alimentación", CategoryKind.EXPENSE)
        child("cat-food-groceries", "Supermercado", "cat-food", CategoryKind.EXPENSE)
        child("cat-food-restaurants", "Restaurantes", "cat-food", CategoryKind.EXPENSE)

        root("cat-transportation", "Transporte", CategoryKind.EXPENSE)
        child("cat-transportation-fuel", "Gasolina", "cat-transportation", CategoryKind.EXPENSE)
        child("cat-transportation-public-transit", "Transporte público", "cat-transportation", CategoryKind.EXPENSE)

        root("cat-health", "Salud", CategoryKind.EXPENSE)
        child("cat-health-medical", "Consultas médicas", "cat-health", CategoryKind.EXPENSE)
        child("cat-health-pharmacy", "Farmacia", "cat-health", CategoryKind.EXPENSE)

        root("cat-shopping", "Compras", CategoryKind.EXPENSE)
        child("cat-shopping-clothing", "Ropa", "cat-shopping", CategoryKind.EXPENSE)
        child("cat-shopping-electronics", "Electrónica", "cat-shopping", CategoryKind.EXPENSE)

        root("cat-entertainment", "Entretenimiento", CategoryKind.EXPENSE)
        root("cat-education", "Educación", CategoryKind.EXPENSE)
        root("cat-fees-charges", "Comisiones", CategoryKind.EXPENSE)

        root("cat-salary", "Salario", CategoryKind.INCOME)
        root("cat-freelance", "Freelance", CategoryKind.INCOME)
        root("cat-business", "Negocio", CategoryKind.INCOME)
        root("cat-investments", "Inversiones", CategoryKind.INCOME)
        root("cat-gifts", "Regalos", CategoryKind.INCOME)
        root("cat-other-income", "Otros ingresos", CategoryKind.INCOME)

        return roots + children
    }
}
