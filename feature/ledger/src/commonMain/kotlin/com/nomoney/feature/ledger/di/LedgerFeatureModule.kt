package com.nomoney.feature.ledger.di

import com.nomoney.feature.ledger.AddEntryMode
import com.nomoney.feature.ledger.AddEntryViewModel
import com.nomoney.feature.ledger.DashboardViewModel
import com.nomoney.feature.ledger.EditTransactionViewModel
import com.nomoney.feature.ledger.TransactionDetailViewModel
import com.nomoney.feature.ledger.TransactionsListViewModel
import com.nomoney.ledger.domain.DebtStatus
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.ledger.usecase.EditTransactionUseCase
import com.nomoney.ledger.usecase.EditTransferUseCase
import com.nomoney.reporting.usecase.GetDashboardHomeUseCase
import com.nomoney.reporting.usecase.GetEntryFormUseCase
import com.nomoney.reporting.usecase.GetTransactionDetailUseCase
import com.nomoney.reporting.usecase.GetTransactionEditFormUseCase
import com.nomoney.reporting.usecase.GetTransactionsListUseCase
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Koin module for the ledger feature (the Dashboard home, TransactionsList and Transaction Detail
 * screens).
 *
 * It lives here rather than in the composition root for the same reason every
 * `:shared:*` capability and `feature/onboarding` own their own `di/`: a
 * module that declares what it needs can be loaded by a second platform
 * without that platform re-deriving the wiring.
 *
 * [GetDashboardHomeUseCase] is adapted to [DashboardViewModel]'s own
 * `LoadDashboardHome` function type at this boundary — same indirection
 * `onboardingFeatureModule` uses for `SetupUseCase`/`RunSetup`, which is why
 * the ViewModel's own tests need no Koin container. [GetTransactionsListUseCase]
 * is adapted to [TransactionsListViewModel]'s `LoadTransactionsList` the same way.
 *
 * [TransactionDetailViewModel] and [EditTransactionViewModel]'s bindings are the module's
 * PARAMETERIZED definitions: the `entryId` a caller passes to `koinViewModel { parametersOf(entryId) }`
 * arrives here as the `factory` definition's own `ParametersHolder`, destructured positionally —
 * Koin's own idiom for a constructor argument no `get()` call can resolve.
 *
 * [EditTransactionViewModel]'s two save seams are adapted from [EditTransactionUseCase] and
 * [EditTransferUseCase] the same way [GetDashboardHomeUseCase] is adapted above — the ViewModel
 * depends on two plain suspend function types, not on either use case's own constructor shape.
 *
 * [AddEntryViewModel] is parameterised the same way, by how the form was opened: callers pass an
 * [AddEntryMode] (`koinViewModel { parametersOf(AddEntryMode.Create) }`) rather than a nullable id,
 * which Koin cannot carry as a parameter without ambiguity. Its two seams adapt
 * [GetEntryFormUseCase] and [CreateTransactionUseCase] exactly as above.
 */
val ledgerFeatureModule = module {
    viewModel {
        val getDashboardHome: GetDashboardHomeUseCase = get()
        DashboardViewModel(
            loadDashboardHome = { from, to -> getDashboardHome(from, to) },
            loadBalanceForecast = getOrNull(),
            loadSubscriptionCount = getOrNull(),
        )
    }
    viewModel {
        val getTransactionsList: GetTransactionsListUseCase = get()
        TransactionsListViewModel(loadTransactionsList = { getTransactionsList() })
    }
    viewModel { (entryId: String) ->
        val getTransactionDetail: GetTransactionDetailUseCase = get()
        val entryRepo: LedgerEntryRepository = get()
        val debtRepo: com.nomoney.ledger.repository.DebtRepository? = getOrNull()
        TransactionDetailViewModel(
            entryId = entryId,
            loadTransactionDetail = { getTransactionDetail(it) },
            toggleDebtSettled = { id ->
                val existing = entryRepo.getById(id) ?: return@TransactionDetailViewModel
                val debt = existing.debtInfo ?: return@TransactionDetailViewModel
                val updatedDebt = if (debt.status == DebtStatus.OPEN) {
                    debt.settle(Clock.System.now())
                } else {
                    debt.reopen()
                }
                entryRepo.update(existing.copy(debtInfo = updatedDebt))
            },
            archiveTransaction = { id ->
                val archivedAsDebt = debtRepo?.archiveByLedgerEntryId(id) == true
                if (!archivedAsDebt) {
                    entryRepo.softDelete(id)
                }
            },
        )
    }
    viewModel { (entryId: String) ->
        val getTransactionEditForm: GetTransactionEditFormUseCase = get()
        val editTransaction: EditTransactionUseCase = get()
        val editTransfer: EditTransferUseCase = get()
        EditTransactionViewModel(
            entryId = entryId,
            loadTransactionEditForm = { getTransactionEditForm(it) },
            saveTransactionEdit = { editTransaction(it) },
            saveTransferEdit = { editTransfer(it) },
        )
    }
    viewModel { (mode: AddEntryMode) ->
        val getEntryForm: GetEntryFormUseCase = get()
        val createTransaction: CreateTransactionUseCase = get()
        AddEntryViewModel(
            mode = mode,
            loadEntryForm = { getEntryForm(it) },
            saveNewTransaction = { createTransaction(it) },
        )
    }
}
