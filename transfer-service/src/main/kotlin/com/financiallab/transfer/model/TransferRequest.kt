package com.financiallab.transfer.model

import java.util.UUID

data class DestinationAccount(
    val destinationAccountId: UUID,
)

data class TransferRequest (
    val destinationAccount: DestinationAccount,
    val amountInCents: Long
)