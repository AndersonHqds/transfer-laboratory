package com.financiallab.transfer.service

import com.financiallab.transfer.model.*
import com.financiallab.transfer.repository.AccountServiceRepository
import com.financiallab.transfer.repository.TransferRepository
import com.financiallab.transfer.repository.WalletRepository
import org.springframework.stereotype.Service
import java.util.UUID
import javax.security.auth.login.AccountNotFoundException

@Service
class TransferService(
    private val transferRepository: TransferRepository,
    private val accountServiceRepository: AccountServiceRepository,
    private val walletRepository: WalletRepository,
) {
    fun transfer(destinationAccount: DestinationAccount, authenticatedUser: AuthenticatedUser, amount: Long, idempotencyKey: UUID): TransferResponse {
        val originAccount = accountServiceRepository.getAccountByUserId(authenticatedUser.userId)
            ?: throw AccountNotFoundException()

        val transfer = Transfer(
            id = UUID.randomUUID(),
            status = TransferStatus.PENDING,
            destinationAccountId = destinationAccount.destinationAccountId,
            amountInCents = amount,
            idempotencyKey = idempotencyKey,
            sourceAccountId = originAccount.id
        )

        val inserted = transferRepository.insert(transfer)

        if (inserted == 1) {
            val transferResponse = walletRepository.performTransfer(transfer)

            if (transferResponse.status == WalletTransferStatus.FAILED) {
                transferRepository.updateStatus(transfer.id, TransferStatus.FAILED)
                throw Error("Transfer failed")
            }

            if (transferResponse.status == WalletTransferStatus.INSUFFICIENT_FUNDS) {
                transferRepository.updateStatus(transfer.id, TransferStatus.FAILED)
                throw Error("Insufficient funds")
            }

            transferRepository.updateStatus(transfer.id, TransferStatus.COMPLETED)

            return TransferResponse(
                transferId = transfer.id,
                status = TransferStatus.COMPLETED
            )
        }

        val transferResult =  transferRepository.findByIdempotencyKey(transfer.idempotencyKey)?:
            throw IllegalStateException("Transfer not found")

        return TransferResponse(
            transferId = transferResult.id,
            status = transferResult.status,
        )
    }
}