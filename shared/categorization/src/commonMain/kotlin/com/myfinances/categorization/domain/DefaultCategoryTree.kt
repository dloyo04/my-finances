package com.myfinances.categorization.domain

/**
 * The stock category tree offered to every new user.
 *
 * Two levels deep (root + child), well within the tree's max depth, so users can nest
 * further under any of these without hitting the limit right away. Ids are stable and
 * human-readable so they can be referenced safely across app versions.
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

        root("cat-housing", "Housing", CategoryKind.EXPENSE)
        child("cat-housing-rent", "Rent", "cat-housing", CategoryKind.EXPENSE)
        child("cat-housing-utilities", "Utilities", "cat-housing", CategoryKind.EXPENSE)

        root("cat-food", "Food", CategoryKind.EXPENSE)
        child("cat-food-groceries", "Groceries", "cat-food", CategoryKind.EXPENSE)
        child("cat-food-restaurants", "Restaurants", "cat-food", CategoryKind.EXPENSE)

        root("cat-transportation", "Transportation", CategoryKind.EXPENSE)
        child("cat-transportation-fuel", "Fuel", "cat-transportation", CategoryKind.EXPENSE)
        child("cat-transportation-public-transit", "Public Transit", "cat-transportation", CategoryKind.EXPENSE)

        root("cat-health", "Health", CategoryKind.EXPENSE)
        child("cat-health-medical", "Medical", "cat-health", CategoryKind.EXPENSE)
        child("cat-health-pharmacy", "Pharmacy", "cat-health", CategoryKind.EXPENSE)

        root("cat-shopping", "Shopping", CategoryKind.EXPENSE)
        child("cat-shopping-clothing", "Clothing", "cat-shopping", CategoryKind.EXPENSE)
        child("cat-shopping-electronics", "Electronics", "cat-shopping", CategoryKind.EXPENSE)

        root("cat-entertainment", "Entertainment", CategoryKind.EXPENSE)
        root("cat-education", "Education", CategoryKind.EXPENSE)
        root("cat-fees-charges", "Fees & Charges", CategoryKind.EXPENSE)

        root("cat-salary", "Salary", CategoryKind.INCOME)
        root("cat-freelance", "Freelance", CategoryKind.INCOME)
        root("cat-business", "Business", CategoryKind.INCOME)
        root("cat-investments", "Investments", CategoryKind.INCOME)
        root("cat-gifts", "Gifts", CategoryKind.INCOME)
        root("cat-other-income", "Other Income", CategoryKind.INCOME)

        return roots + children
    }
}
