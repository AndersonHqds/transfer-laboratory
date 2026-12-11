package com.financiallab.transfer.model

import java.util.UUID

data class PerformTransferRequest (
    val transferId: UUID,
    val sourceAccountId: UUID,
    val destinationAccountId: UUID,
    val amount: Long,
)