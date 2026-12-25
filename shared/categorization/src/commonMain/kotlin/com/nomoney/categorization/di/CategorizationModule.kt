package com.nomoney.categorization.di

import com.nomoney.categorization.db.CategorizationDatabase
import com.nomoney.categorization.db.RoomCategorizationBackupWriter
import com.nomoney.categorization.db.RoomCategoryRepository
import com.nomoney.categorization.domain.CategoryTreeSeeder
import com.nomoney.categorization.domain.CategoryTreeService
import com.nomoney.categorization.repository.CategorizationBackupWriter
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.categorization.usecase.ArchiveCategoryUseCase
import com.nomoney.categorization.usecase.CreateCategoryUseCase
import com.nomoney.categorization.usecase.EditCategoryUseCase
import com.nomoney.categorization.usecase.ReorderCategoriesUseCase
import com.nomoney.categorization.usecase.UnarchiveCategoryUseCase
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
