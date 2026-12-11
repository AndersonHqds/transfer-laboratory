package com.financiallab.account.dto

import java.time.Instant

data class ApiError(
    val code: String,
    val message: String,
    val timestamp: Instant,
)
