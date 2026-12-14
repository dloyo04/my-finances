package com.nomoney.feature.sources.di

import com.nomoney.feature.sources.SourceEditViewModel
import com.nomoney.feature.sources.SourcesViewModel
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.sources.repository.IncomeSourceRepository
import com.nomoney.sources.usecase.ArchiveIncomeSourceUseCase
import com.nomoney.sources.usecase.CreateIncomeSourceUseCase
import com.nomoney.sources.usecase.EditIncomeSourceUseCase
import com.nomoney.sources.usecase.HasIncomeSourceMovementsUseCase
import com.nomoney.sources.usecase.UnarchiveIncomeSourceUseCase
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * This feature's Koin bindings, declared by the feature itself — the same way
 * `categoriesFeatureModule` does for its own module.
 *
 * The use cases are adapted to plain function seams HERE rather than injected
 * whole, same reasoning `CategoriesFeatureModule`'s KDoc gives: the state
 * holder needs "archive this id", not a use case with a two-case result it has
 * nothing to say about.
 */
fun sourcesFeatureModule(): Module = module {
    viewModel {
        val repository: IncomeSourceRepository = get()
        val ledgerRepository: LedgerEntryRepository = get()
        val archive: ArchiveIncomeSourceUseCase = get()
        val unarchive: UnarchiveIncomeSourceUseCase = get()

        SourcesViewModel(
            observeIncomeSources = { repository.getAll() },
            archiveIncomeSource = { id -> archive(id) },
            unarchiveIncomeSource = { id -> unarchive(id) },
            observeLedgerEntries = { ledgerRepository.getAll() },
        )
    }
    viewModel { params ->
        val sourceId: String? = params.values.getOrNull(0) as? String
        val repository: IncomeSourceRepository = get()
        val hasMovements: HasIncomeSourceMovementsUseCase = get()
        val create: CreateIncomeSourceUseCase = get()
        val edit: EditIncomeSourceUseCase = get()

        SourceEditViewModel(
            sourceId = sourceId,
            getIncomeSource = { id -> repository.getById(id) },
            hasIncomeSourceMovements = { id -> hasMovements(id) },
            createIncomeSource = { id, name, isSeparateContext, sortOrder, icon, color ->
                create(
                    id = id,
                    name = name,
                    isSeparateContext = isSeparateContext,
                    sortOrder = sortOrder,
                    icon = icon,
                    color = color,
                )
            },
            editIncomeSource = { incomeSourceId, name, isSeparateContext, icon, color ->
                edit(
                    incomeSourceId = incomeSourceId,
                    name = name,
                    isSeparateContext = isSeparateContext,
                    icon = icon,
                    color = color,
                )
            },
        )
    }
}
