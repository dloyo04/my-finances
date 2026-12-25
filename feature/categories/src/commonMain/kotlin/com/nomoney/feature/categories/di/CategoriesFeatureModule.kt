package com.nomoney.feature.categories.di

import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.categorization.usecase.ArchiveCategoryUseCase
import com.nomoney.categorization.usecase.CreateCategoryUseCase
import com.nomoney.categorization.usecase.EditCategoryUseCase
import com.nomoney.categorization.usecase.UnarchiveCategoryUseCase
import com.nomoney.feature.categories.CategoriesViewModel
import com.nomoney.feature.categories.CategoryCreationKind
import com.nomoney.feature.categories.CategoryEditViewModel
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
    viewModel { params ->
        val categoryId: String? = params.values.getOrNull(0) as? String
        val creationKind: CategoryCreationKind? = params.values.getOrNull(1) as? CategoryCreationKind
        val repository: CategoryRepository = get()
        val create: CreateCategoryUseCase = get()
        val edit: EditCategoryUseCase = get()

        CategoryEditViewModel(
            categoryId = categoryId,
            creationKind = creationKind,
            observeCategories = { repository.getAll() },
            createCategory = { id, name, parentId, kind, icon, color ->
                create(id = id, name = name, parentId = parentId, kind = kind, icon = icon, color = color)
            },
            editCategory = { categoryEditId, name, parentId, kind, icon, color ->
                edit(
                    categoryId = categoryEditId,
                    name = name,
                    parentId = parentId,
                    kind = kind,
                    icon = icon,
                    color = color,
                )
            },
        )
    }
}
