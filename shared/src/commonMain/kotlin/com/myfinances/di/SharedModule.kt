package com.myfinances.di

import org.koin.core.module.Module

/**
 * Aggregates all shared Koin modules for injection in platform-specific entry points.
 *
 * In PR-0 this is a placeholder list. Real modules (ledgerModule, categorizationModule,
 * etc.) are registered as their capabilities are implemented in subsequent PRs.
 */
val sharedModules: List<Module> = emptyList()
