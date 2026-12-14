package com.nomoney.reporting.usecase

import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.reporting.domain.AccountOption
import com.nomoney.reporting.domain.CategoryOption
import com.nomoney.reporting.domain.TransactionEditForm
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
 * Returns `null` if and only if no [com.nomoney.ledger.domain.LedgerEntry] matches [entryId].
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
