package com.financiallab.transfer.repository

import com.financiallab.transfer.model.AccountResponse
import org.springframework.stereotype.Repository
import org.springframework.web.client.RestClient
import java.util.UUID

@Repository
class AccountServiceRepository (
    private val accountRestClient: RestClient
) {

    fun getAccountByUserId(userId: UUID): AccountResponse? {
        return accountRestClient
            .get()
            .uri("/v1/accounts/users/{userId}", userId)
            .retrieve()
            .body(AccountResponse::class.java)
    }
}