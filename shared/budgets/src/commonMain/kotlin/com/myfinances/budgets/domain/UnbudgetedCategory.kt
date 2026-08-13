package com.myfinances.budgets.domain

/**
 * An expense-side category that has no [Budget] assigned for a given month yet, the
 * shape `GetUnbudgetedCategoriesUseCase` returns so a screen can offer it as an
 * assignment target.
 */
data class UnbudgetedCategory(
    val id: String,
    val name: String,
    val icon: String?,
    val color: String?,
)
