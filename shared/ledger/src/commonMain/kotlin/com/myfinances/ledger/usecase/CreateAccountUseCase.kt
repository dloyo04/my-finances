package com.myfinances.ledger.usecase

import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.repository.AccountRepository

/**
 * Persists a new account.
 *
 * All construction invariants (non-blank name, non-negative opening balance, derived
 * liquidity) are already enforced by the [Account] entity itself; this use case is a
 * thin pass-through to the repository port.
 */
class CreateAccountUseCase(
    private val accountRepository: AccountRepository,
) {
    suspend operator fun invoke(account: Account) {
        accountRepository.create(account)
    }
}
