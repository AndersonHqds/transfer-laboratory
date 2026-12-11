package com.financiallab.transfer.controller

import com.financiallab.transfer.helpers.AccessTokenDecoder
import com.financiallab.transfer.model.TransferRequest
import com.financiallab.transfer.model.TransferResponse
import com.financiallab.transfer.service.TransferService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/v1/transfer")
class TransferController(
    private val transferService: TransferService,
    private val accessTokenDecoder: AccessTokenDecoder
) {

    @PostMapping
    fun transfer(
        @RequestHeader("Authorization") authorization: String,
        @RequestHeader("Idempotency-Key") idempotencyKey: UUID,
        @RequestBody request: TransferRequest): ResponseEntity<TransferResponse> {
        val token = authorization.removePrefix("Bearer ").trim()
        val user = accessTokenDecoder.decode(token)
        return ResponseEntity.ok(transferService.transfer(request.destinationAccount, user, request.amountInCents, idempotencyKey))
    }
}