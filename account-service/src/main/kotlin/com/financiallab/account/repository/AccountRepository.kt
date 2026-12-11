package com.financiallab.account.repository

import com.financiallab.account.entity.Account
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AccountRepository : JpaRepository<Account, UUID> {
    fun findByUserId(userId: UUID): Account?

    fun existsByUserId(userId: UUID): Boolean
}
