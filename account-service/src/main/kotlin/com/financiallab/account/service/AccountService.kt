package com.financiallab.account.service

import com.financiallab.account.dto.AccountResponse
import com.financiallab.account.entity.Account
import com.financiallab.account.exception.AccountNotFoundException
import com.financiallab.account.exception.DuplicateAccountException
import com.financiallab.account.repository.AccountRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.util.UUID

@Service
@Transactional(readOnly = true)
class AccountService(
    private val accountRepository: AccountRepository,
    private val clock: Clock,
) {

    @Transactional
    fun create(userId: UUID): AccountResponse {
        if (accountRepository.existsByUserId(userId)) {
            throw DuplicateAccountException(userId)
        }

        val account = Account.create(userId = userId, at = Instant.now(clock))

        return try {
            AccountResponse.from(accountRepository.saveAndFlush(account))
        } catch (_: DataIntegrityViolationException) {
            throw DuplicateAccountException(userId)
        }
    }

    fun findById(accountId: UUID): AccountResponse =
        AccountResponse.from(findAccount(accountId))

    fun findByUserId(userId: UUID): AccountResponse =
        accountRepository.findByUserId(userId)
            ?.let(AccountResponse::from)
            ?: throw AccountNotFoundException()

    @Transactional
    fun block(accountId: UUID): AccountResponse =
        update(accountId) { account, now -> account.block(now) }

    @Transactional
    fun unblock(accountId: UUID): AccountResponse =
        update(accountId) { account, now -> account.unblock(now) }

    @Transactional
    fun close(accountId: UUID): AccountResponse =
        update(accountId) { account, now -> account.close(now) }

    private fun update(
        accountId: UUID,
        transition: (Account, Instant) -> Unit,
    ): AccountResponse {
        val account = findAccount(accountId)
        transition(account, Instant.now(clock))
        return AccountResponse.from(accountRepository.saveAndFlush(account))
    }

    private fun findAccount(accountId: UUID): Account =
        accountRepository.findById(accountId).orElseThrow(::AccountNotFoundException)
}
