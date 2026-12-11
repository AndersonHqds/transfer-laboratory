package com.financiallab.transfer.model

enum class WalletTransferStatus {
    INSUFFICIENT_FUNDS,
    FAILED,
    COMPLETED,
    PENDING
}

data class PerformTransferResponse (
    val status: WalletTransferStatus,
)