package com.myfinances.categorization.di

import com.myfinances.categorization.db.CategorizationDatabase
import com.myfinances.categorization.db.RoomCategorizationBackupWriter
import com.myfinances.categorization.db.RoomCategoryRepository
import com.myfinances.categorization.domain.CategoryTreeSeeder
import com.myfinances.categorization.domain.CategoryTreeService
import com.myfinances.categorization.repository.CategorizationBackupWriter
import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.categorization.usecase.ArchiveCategoryUseCase
import com.myfinances.categorization.usecase.CreateCategoryUseCase
import com.myfinances.categorization.usecase.EditCategoryUseCase
import com.myfinances.categorization.usecase.ReorderCategoriesUseCase
import com.myfinances.categorization.usecase.UnarchiveCategoryUseCase
import org.koin.dsl.module

/**
 * Koin module for the categorization capability.
 *
 * Wires the Room-backed repository adapter against the [CategorizationDatabase] singleton,
 * which is provided by the platform-specific factory (see androidMain
 * `categorizationAndroidModule`). Also wires the tree validation service, the default-tree
 * seeder, and the category use cases.
 */
val categorizationModule = module {
    single<CategoryRepository> { RoomCategoryRepository(get<CategorizationDatabase>().categoryDao()) }
    single<CategorizationBackupWriter> {
        RoomCategorizationBackupWriter(get<CategorizationDatabase>().categoryWriteDao())
    }
    single { CategoryTreeService() }
    single { CategoryTreeSeeder(get()) }

    factory { CreateCategoryUseCase(get(), get()) }
    factory { EditCategoryUseCase(get(), get()) }
    factory { ArchiveCategoryUseCase(get()) }
    factory { UnarchiveCategoryUseCase(get()) }
    factory { ReorderCategoriesUseCase(get()) }
}
