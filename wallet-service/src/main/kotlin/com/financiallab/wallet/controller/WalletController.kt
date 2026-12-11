package com.financiallab.wallet.controller

import com.financiallab.wallet.model.Book
import com.financiallab.wallet.model.TransferRequest
import com.financiallab.wallet.service.WalletBookService
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.*

@RestController
@RequestMapping("/v1/wallets")
class WalletController(
    private val walletService: WalletBookService,
) {
    @PostMapping("/transfer/book")
    fun transfer(
        @RequestBody request: TransferRequest
    ) {
        walletService.book(Book(
            amount = request.amount,
            sourceAccountId = request.sourceAccountId,
            operationId = request.transferId
        ))
    }
}