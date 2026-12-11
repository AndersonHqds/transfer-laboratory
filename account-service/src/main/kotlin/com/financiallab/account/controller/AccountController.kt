package com.financiallab.account.controller

import com.financiallab.account.dto.AccountResponse
import com.financiallab.account.dto.CreateAccountRequest
import com.financiallab.account.service.AccountService
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.util.UUID

@RestController
@RequestMapping("/v1/accounts")
class
AccountController(
    private val accountService: AccountService,
) {

    @PostMapping
    fun create(@Valid @RequestBody request: CreateAccountRequest): ResponseEntity<AccountResponse> {
        val account = accountService.create(requireNotNull(request.userId))
        return ResponseEntity
            .created(URI.create("/v1/accounts/${account.id}"))
            .body(account)
    }

    @GetMapping("/{accountId}")
    fun findById(@PathVariable accountId: UUID): AccountResponse =
        accountService.findById(accountId)

    @GetMapping("/users/{userId}")
    fun findByUserId(@PathVariable userId: UUID): AccountResponse =
        accountService.findByUserId(userId)

    @PostMapping("/{accountId}/block")
    fun block(@PathVariable accountId: UUID): AccountResponse =
        accountService.block(accountId)

    @PostMapping("/{accountId}/unblock")
    fun unblock(@PathVariable accountId: UUID): AccountResponse =
        accountService.unblock(accountId)

    @PostMapping("/{accountId}/close")
    fun close(@PathVariable accountId: UUID): AccountResponse =
        accountService.close(accountId)
}
