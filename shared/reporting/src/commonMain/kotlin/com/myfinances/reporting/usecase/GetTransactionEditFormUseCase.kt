package com.myfinances.reporting.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.reporting.domain.AccountOption
import com.myfinances.reporting.domain.CategoryOption
import com.myfinances.reporting.domain.TransactionEditForm
import kotlinx.coroutines.flow.first

/**
 * Loads the raw record the Edit Transaction screen needs: the entry itself (not a display
 * projection — see [TransactionEditForm]) plus the picker option lists for account and category.
 *
 * The picker lists are active-only, with one addition each: the entry's own account/category is
 * included even when archived, so the picker always has a valid current selection to show. There
 * is no delegate mapping service here (unlike [GetTransactionDetailUseCase]) — assembling the
 * form is filtering, not transformation.
 *
 * Returns `null` if and only if no [com.myfinances.ledger.domain.LedgerEntry] matches [entryId].
 */
class GetTransactionEditFormUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
) {

    suspend operator fun invoke(entryId: String): TransactionEditForm? {
        val entry = ledgerEntryRepository.getById(entryId) ?: return null

        val ownAccountIds = entry.postings.map { it.accountId }.distinct()
        val accountsById = linkedMapOf<String, Account>()
        accountRepository.getActive().first().forEach { accountsById[it.id] = it }
        ownAccountIds.forEach { id ->
            if (!accountsById.containsKey(id)) {
                accountRepository.getById(id)?.let { accountsById[id] = it }
            }
        }

        val ownCategoryIds = buildSet {
            entry.categoryId?.let { add(it) }
            entry.categoryAllocations.forEach { add(it.categoryId) }
        }
        val categoriesById = linkedMapOf<String, Category>()
        categoryRepository.getActive().first().forEach { categoriesById[it.id] = it }
        ownCategoryIds.forEach { id ->
            if (!categoriesById.containsKey(id)) {
                categoryRepository.getById(id)?.let { categoriesById[id] = it }
            }
        }

        return TransactionEditForm(
            entry = entry,
            accounts = accountsById.values.map { it.toOption() },
            categories = categoriesById.values.map { it.toOption() },
        )
    }

    private fun Account.toOption() = AccountOption(
        id = id,
        name = name,
        currency = currency,
        isArchived = archivedAt != null,
    )

    private fun Category.toOption() = CategoryOption(
        id = id,
        name = name,
        icon = icon,
        isArchived = archivedAt != null,
    )
}
