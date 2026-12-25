package com.nomoney.budgets.usecase

import com.nomoney.budgets.domain.UnbudgetedCategory
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * Lists every non-archived, expense-side category that has no [com.nomoney.budgets.domain.Budget]
 * assigned for the given month yet, so a screen can offer it as an assignment target.
 *
 * Income-side categories are excluded: budgets only ever assign against spending, never
 * income. `CategoryKind.BOTH` categories are excluded too, matching the same expense-only
 * scope until a mixed-kind category needs its own budgeting rule.
 */
class GetUnbudgetedCategoriesUseCase(
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
) {

    suspend operator fun invoke(month: LocalDate): List<UnbudgetedCategory> {
        val budgetedCategoryIds = budgetRepository.getForMonth(month).first().map { it.categoryId }.toSet()

        return categoryRepository.getActive().first()
            .filter { it.kind == CategoryKind.EXPENSE }
            .filterNot { it.id in budgetedCategoryIds }
            .map { category ->
                UnbudgetedCategory(id = category.id, name = category.name, icon = category.icon, color = category.color)
            }
    }
}
