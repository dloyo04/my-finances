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
 *
 * Every entry arrives dressed — with an icon key and a colour key — because a
 * tree that seeds itself blank renders as two dozen identical grey rows, and a
 * first-run user has no way to tell that the app is waiting on them rather than
 * broken. The keys are the same plain strings any user-created category stores;
 * the design system is what turns them into a glyph and a tint, and nothing in
 * this module knows or cares how that is done.
 *
 * Income roots all share one colour on purpose. Colour here marks a branch, not
 * a rank, so spreading six hues across the income side would promise a
 * distinction that does not exist — while the shared green says the one true
 * thing they have in common.
 */
object DefaultCategoryTree {

    fun categories(): List<Category> {
        var sortOrder = 0
        fun next() = sortOrder++

        val roots = mutableListOf<Category>()
        val children = mutableListOf<Category>()

        fun root(id: String, name: String, kind: CategoryKind, icon: String, color: String) {
            roots += Category(
                id = id,
                name = name,
                kind = kind,
                isSystemDefault = true,
                sortOrder = next(),
                icon = icon,
                color = color,
            )
        }

        // A child takes its parent's colour rather than one of its own. The
        // colour marks WHICH branch a row belongs to, which is the only thing a
        // collapsed tree cannot show on its own; giving a child its own hue
        // would make it read as a root that happens to be indented.
        fun child(id: String, name: String, parentId: String, kind: CategoryKind, icon: String, color: String) {
            children += Category(
                id = id,
                name = name,
                parentId = parentId,
                kind = kind,
                isSystemDefault = true,
                sortOrder = next(),
                icon = icon,
                color = color,
            )
        }

        root("cat-housing", "Vivienda", CategoryKind.EXPENSE, icon = "house", color = "amber")
        child("cat-housing-rent", "Alquiler", "cat-housing", CategoryKind.EXPENSE, icon = "receipt", color = "amber")
        child("cat-housing-utilities", "Servicios", "cat-housing", CategoryKind.EXPENSE, icon = "lightning", color = "amber")

        root("cat-food", "Alimentación", CategoryKind.EXPENSE, icon = "fork-knife", color = "green")
        child("cat-food-groceries", "Supermercado", "cat-food", CategoryKind.EXPENSE, icon = "shopping-cart", color = "green")
        child("cat-food-restaurants", "Restaurantes", "cat-food", CategoryKind.EXPENSE, icon = "bowl-food", color = "green")

        root("cat-transportation", "Transporte", CategoryKind.EXPENSE, icon = "car", color = "blue")
        child("cat-transportation-fuel", "Gasolina", "cat-transportation", CategoryKind.EXPENSE, icon = "gas-pump", color = "blue")
        child("cat-transportation-public-transit", "Transporte público", "cat-transportation", CategoryKind.EXPENSE, icon = "bus", color = "blue")

        root("cat-health", "Salud", CategoryKind.EXPENSE, icon = "first-aid-kit", color = "pink")
        child("cat-health-medical", "Consultas médicas", "cat-health", CategoryKind.EXPENSE, icon = "stethoscope", color = "pink")
        child("cat-health-pharmacy", "Farmacia", "cat-health", CategoryKind.EXPENSE, icon = "pill", color = "pink")

        root("cat-shopping", "Compras", CategoryKind.EXPENSE, icon = "shopping-bag", color = "orange")
        child("cat-shopping-clothing", "Ropa", "cat-shopping", CategoryKind.EXPENSE, icon = "t-shirt", color = "orange")
        child("cat-shopping-electronics", "Electrónica", "cat-shopping", CategoryKind.EXPENSE, icon = "device-mobile", color = "orange")

        root("cat-entertainment", "Entretenimiento", CategoryKind.EXPENSE, icon = "confetti", color = "purple")
        root("cat-education", "Educación", CategoryKind.EXPENSE, icon = "graduation-cap", color = "teal")
        root("cat-fees-charges", "Comisiones", CategoryKind.EXPENSE, icon = "percent", color = "red")

        root("cat-salary", "Salario", CategoryKind.INCOME, icon = "briefcase", color = "green")
        root("cat-freelance", "Freelance", CategoryKind.INCOME, icon = "laptop", color = "green")
        root("cat-business", "Negocio", CategoryKind.INCOME, icon = "storefront", color = "green")
        root("cat-investments", "Inversiones", CategoryKind.INCOME, icon = "chart-line-up", color = "green")
        root("cat-gifts", "Regalos", CategoryKind.INCOME, icon = "gift", color = "green")
        root("cat-other-income", "Otros ingresos", CategoryKind.INCOME, icon = "money", color = "green")

        return roots + children
    }
}
