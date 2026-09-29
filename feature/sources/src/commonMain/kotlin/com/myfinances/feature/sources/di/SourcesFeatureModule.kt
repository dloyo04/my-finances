package com.myfinances.feature.sources.di

import com.myfinances.feature.sources.SourcesViewModel
import com.myfinances.sources.repository.IncomeSourceRepository
import com.myfinances.sources.usecase.ArchiveIncomeSourceUseCase
import com.myfinances.sources.usecase.UnarchiveIncomeSourceUseCase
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
        val archive: ArchiveIncomeSourceUseCase = get()
        val unarchive: UnarchiveIncomeSourceUseCase = get()

        SourcesViewModel(
            observeIncomeSources = { repository.getAll() },
            archiveIncomeSource = { id -> archive(id) },
            unarchiveIncomeSource = { id -> unarchive(id) },
        )
    }
}
