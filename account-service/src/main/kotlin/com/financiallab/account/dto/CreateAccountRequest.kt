package com.financiallab.account.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreateAccountRequest(
    @field:NotNull(message = "userId is required")
    val userId: UUID?,
)
