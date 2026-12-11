package com.financiallab.wallet.service

import com.financiallab.wallet.model.Book
import com.financiallab.wallet.model.Wallet
import com.financiallab.wallet.repository.WalletBookRepository
import com.financiallab.wallet.repository.WalletRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

@Service
class WalletBookService(
    private val walletRepository: WalletRepository,
    private val walletBookRepository: WalletBookRepository,
) {
    @Transactional
    fun book(input: Book) {
        val accountId = input.sourceAccountId
        require(input.amount > 0) { "O valor da reserva deve ser positivo" }

        val wallet = walletRepository.getByAccountIdForUpdate(input.sourceAccountId)

        checkNotNull(wallet) {
            "Wallet não encontrada para a conta $accountId"
        }

        val existing = walletBookRepository.findByOperationId(input.operationId)
        if (existing != null) {
            require(existing == input) {
                "O operationId já foi usado com outra conta ou valor"
            }
            return
        }

        check(!wallet.blocked && wallet.closedAt == null) {
            "Wallet indisponível para reserva"
        }

        val reserved = walletBookRepository.sumActiveReservation(accountId)
        val available = wallet.balance - reserved

        check(input.amount <= available) { "Saldo insuficiente para reserva" }

        walletBookRepository.book(input)
    }
}