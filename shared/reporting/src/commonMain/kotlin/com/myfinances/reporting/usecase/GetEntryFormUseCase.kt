package com.myfinances.reporting.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.BalanceService
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.PostingWithArchiveFlag
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryCategoryOption
import com.myfinances.reporting.domain.EntryForm
import com.myfinances.reporting.domain.EntrySourceOption
import com.myfinances.sources.domain.IncomeSource
import com.myfinances.sources.repository.IncomeSourceRepository
import kotlinx.coroutines.flow.first

/**
 * Loads what the add/edit entry form needs: the picker option lists (accounts with their
 * current balance, categories, income sources) and, when [invoke] is given an entry id, the
 * raw entry to edit.
 *
 * Assembling the form is filtering, not transformation, so there is no delegate mapping
 * service (same reasoning as [GetTransactionEditFormUseCase]). Each list is active-only plus
 * the edited entry's own references even when archived — see [EntryForm].
 *
 * Returns `null` if and only if [invoke] is given an entry id and no entry matches it. A
 * `null` id is a request for the create form and always returns a form.
 */
class GetEntryFormUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val incomeSourceRepository: IncomeSourceRepository,
    private val balanceService: BalanceService = BalanceService(),
) {

    suspend operator fun invoke(entryId: String?): EntryForm? {
        val entry = entryId?.let { ledgerEntryRepository.getById(it) ?: return null }

        val ownAccountIds = entry?.postings?.map { it.accountId }.orEmpty().toSet()
        val ownCategoryIds = entry?.let { categoryIdsOf(it) }.orEmpty()
        val ownSourceIds = setOfNotNull(entry?.incomeSourceId)

        val allCategories = categoryRepository.getAll().first()
        val categoryNames = allCategories.associate { it.id to it.name }

        val accounts = accountRepository.getAll().first()
            .filter { it.archivedAt == null || it.id in ownAccountIds }
        val postings = ledgerEntryRepository.getAll().first().flatMap { ledgerEntry ->
            ledgerEntry.postings.map { PostingWithArchiveFlag(it, ledgerEntry.archivedAt != null) }
        }

        return EntryForm(
            entry = entry,
            accounts = accounts.map { it.toOption(postings) },
            categories = allCategories
                .filter { it.archivedAt == null || it.id in ownCategoryIds }
                .map { it.toOption(parentName = it.parentId?.let(categoryNames::get)) },
            sources = incomeSourceRepository.getAll().first()
                .filter { it.archivedAt == null || it.id in ownSourceIds }
                .map { it.toOption() },
        )
    }

    private fun categoryIdsOf(entry: LedgerEntry): Set<String> = buildSet {
        entry.categoryId?.let { add(it) }
        entry.categoryAllocations.forEach { add(it.categoryId) }
    }

    private fun Account.toOption(postings: List<PostingWithArchiveFlag>) = EntryAccountOption(
        id = id,
        name = name,
        currency = currency,
        balance = balanceService.calculateBalance(this, postings),
        isArchived = archivedAt != null,
    )

    private fun Category.toOption(parentName: String?) = EntryCategoryOption(
        id = id,
        name = name,
        parentName = parentName,
        kind = kind,
        icon = icon,
        color = color,
        isArchived = archivedAt != null,
    )

    private fun IncomeSource.toOption() = EntrySourceOption(
        id = id,
        name = name,
        isSeparateContext = isSeparateContext,
        isArchived = archivedAt != null,
    )
}
