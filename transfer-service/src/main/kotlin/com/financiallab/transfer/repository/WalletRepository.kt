package com.financiallab.transfer.repository

import com.financiallab.transfer.model.PerformTransferRequest
import com.financiallab.transfer.model.PerformTransferResponse
import com.financiallab.transfer.model.Transfer
import org.springframework.stereotype.Repository
import org.springframework.web.client.RestClient

@Repository
class WalletRepository(
    private val walletRestClient: RestClient,
) {
    fun performTransfer(transfer: Transfer): PerformTransferResponse {
        val request = PerformTransferRequest(
            transferId = transfer.id,
            sourceAccountId = transfer.sourceAccountId,
            destinationAccountId = transfer.destinationAccountId,
            amount = transfer.amountInCents
        )
        return walletRestClient
            .post()
            .uri("/v1/wallets/transfer/book")
            .header("Idempotency-Key", transfer.idempotencyKey.toString())
            .body(request)
            .retrieve()
            .body(PerformTransferResponse::class.java)
            ?: throw IllegalStateException("Wallet returned empty response")
    }
}