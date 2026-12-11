package com.financiallab.transfer.model

import java.util.UUID

enum class TransferStatus {
    COMPLETED,
    PENDING,
    FAILED,
}

data class Transfer(
    val id: UUID,
    val idempotencyKey: UUID,
    val sourceAccountId: UUID,
    val destinationAccountId: UUID,
    val amountInCents: Long,
    val status: TransferStatus
)