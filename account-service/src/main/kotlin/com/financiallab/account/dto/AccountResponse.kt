package com.financiallab.account.dto

import com.financiallab.account.entity.Account
import com.financiallab.account.entity.AccountStatus
import java.time.Instant
import java.util.UUID

data class AccountResponse(
    val id: UUID,
    val userId: UUID,
    val status: AccountStatus,
    val currency: String,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        fun from(account: Account) = AccountResponse(
            id = account.id,
            userId = account.userId,
            status = account.status,
            currency = account.currency,
            createdAt = account.createdAt,
            updatedAt = account.updatedAt,
        )
    }
}
