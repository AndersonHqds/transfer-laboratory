package com.financiallab.wallet.model

import java.util.UUID
import java.time.Instant

data class Wallet (
    val id: UUID,
    val accountId: UUID,
    val balance: Long,
    val blocked: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = createdAt,
    val closedAt: Instant? = null
)
