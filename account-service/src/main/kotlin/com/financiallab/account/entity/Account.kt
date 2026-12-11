package com.financiallab.account.entity

import com.financiallab.account.exception.InvalidAccountStateException
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "accounts")
class Account protected constructor(
    @field:Id
    @field:Column(name = "id", nullable = false, updatable = false)
    val id: UUID,

    @field:Column(name = "user_id", nullable = false, updatable = false, unique = true)
    val userId: UUID,

    @field:Enumerated(EnumType.STRING)
    @field:Column(name = "status", nullable = false, length = 16)
    var status: AccountStatus,

    @field:Column(name = "currency", nullable = false, updatable = false, length = 3)
    val currency: String,

    @field:Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant,

    @field:Column(name = "updated_at", nullable = false)
    var updatedAt: Instant,
) {

    fun block(at: Instant) {
        ensureStatus(AccountStatus.ACTIVE, "block")
        status = AccountStatus.BLOCKED
        updatedAt = at
    }

    fun unblock(at: Instant) {
        ensureStatus(AccountStatus.BLOCKED, "unblock")
        status = AccountStatus.ACTIVE
        updatedAt = at
    }

    fun close(at: Instant) {
        if (status == AccountStatus.CLOSED) {
            throw InvalidAccountStateException(id, status, "close")
        }

        status = AccountStatus.CLOSED
        updatedAt = at
    }

    private fun ensureStatus(expected: AccountStatus, operation: String) {
        if (status != expected) {
            throw InvalidAccountStateException(id, status, operation)
        }
    }

    companion object {
        const val BRL = "BRL"

        fun create(
            userId: UUID,
            at: Instant,
            id: UUID = UUID.randomUUID(),
        ) = Account(
            id = id,
            userId = userId,
            status = AccountStatus.ACTIVE,
            currency = BRL,
            createdAt = at,
            updatedAt = at,
        )
    }
}
