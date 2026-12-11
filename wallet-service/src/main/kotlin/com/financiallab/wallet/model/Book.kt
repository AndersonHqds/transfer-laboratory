package com.financiallab.wallet.model

import java.util.UUID

data class Book (
    val amount: Long,
    val sourceAccountId: UUID,
    val operationId: UUID,
)
