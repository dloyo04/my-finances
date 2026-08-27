package com.myfinances.feature.categories.di

import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.categorization.usecase.ArchiveCategoryUseCase
import com.myfinances.categorization.usecase.UnarchiveCategoryUseCase
import com.myfinances.feature.categories.CategoriesViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * This feature's Koin bindings, declared by the feature itself — the same way
 * every `:shared:*` capability and the other feature modules already do.
 *
 * The use cases are adapted to plain function seams HERE rather than injected
 * whole, which is the point of the seams: the state holder needs "archive this
 * id", not a use case with a four-case result it has nothing to say about. If
 * a refusal ever needs surfacing, this is the one line that changes.
 */
fun categoriesFeatureModule(): Module = module {
    viewModel {
        val repository: CategoryRepository = get()
        val archive: ArchiveCategoryUseCase = get()
        val unarchive: UnarchiveCategoryUseCase = get()

        CategoriesViewModel(
            observeCategories = { repository.getAll() },
            archiveCategory = { id -> archive(id) },
            unarchiveCategory = { id -> unarchive(id) },
        )
    }
}
