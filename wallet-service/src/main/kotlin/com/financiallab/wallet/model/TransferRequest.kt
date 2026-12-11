package com.financiallab.wallet.model

import java.util.*

data class TransferRequest (
    val transferId: UUID,
    val sourceAccountId: UUID,
    val destinationAccountId: UUID,
    val amount: Long
)
