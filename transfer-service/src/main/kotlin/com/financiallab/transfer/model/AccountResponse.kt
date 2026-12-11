package com.financiallab.transfer.model

import java.util.UUID

data class AccountResponse(
    val id: UUID,
    val userId: UUID,
    val status: String
)