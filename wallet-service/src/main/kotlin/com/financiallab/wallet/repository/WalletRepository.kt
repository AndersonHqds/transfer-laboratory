package com.financiallab.wallet.repository

import com.financiallab.wallet.model.Wallet
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.Types
import java.time.ZoneOffset
import java.util.UUID

@Repository
class WalletRepository(
    private val jdbc: NamedParameterJdbcTemplate
) {
    fun getByAccountId(accountId: UUID): Wallet? {
        val sql = """
            SELECT * FROM wallets WHERE account_id = :accountId; 
        """
        val params = MapSqlParameterSource()
            .addValue("accountId", accountId)

        return jdbc.query(sql, params) {
            rs, _ -> Wallet(
                id = rs.getObject("id", UUID::class.java),
                accountId = rs.getObject("account_id", UUID::class.java),
                balance = rs.getLong("balance"),
                blocked = rs.getBoolean("blocked"),
                createdAt = rs.getTimestamp("created_at").toInstant(),
                updatedAt = rs.getTimestamp("updated_at").toInstant(),
            )
        }.singleOrNull()
    }

    fun getByAccountIdForUpdate(accountId: UUID): Wallet? {
        val sql = """
            SELECT * FROM wallets WHERE account_id = :accountId FOR UPDATE; 
        """
        val params = MapSqlParameterSource()
            .addValue("accountId", accountId)

        return jdbc.query(sql, params) {
                rs, _ -> Wallet(
            id = rs.getObject("id", UUID::class.java),
            accountId = rs.getObject("account_id", UUID::class.java),
            balance = rs.getLong("balance"),
            blocked = rs.getBoolean("blocked"),
            createdAt = rs.getTimestamp("created_at").toInstant(),
            updatedAt = rs.getTimestamp("updated_at").toInstant(),
        )
        }.singleOrNull()
    }

    fun create(wallet: Wallet): UUID {
        val sql = """
        INSERT INTO wallets (
            id, account_id, balance, blocked, created_at, updated_at, closed_at
        )
        VALUES (
            :id, :accountId, :balance, :blocked, :createdAt, :updatedAt, :closedAt
        )
    """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("id", wallet.id)
            .addValue("accountId", wallet.accountId)
            .addValue("balance", wallet.balance)
            .addValue("blocked", wallet.blocked)
            .addValue("createdAt", wallet.createdAt.atOffset(ZoneOffset.UTC))
            .addValue("updatedAt", wallet.updatedAt.atOffset(ZoneOffset.UTC))
            .addValue(
                "closedAt",
                wallet.closedAt?.atOffset(ZoneOffset.UTC),
                Types.TIMESTAMP_WITH_TIMEZONE,
            )

        check(jdbc.update(sql, params) == 1) {
            "A criação da wallet deve inserir exatamente uma linha"
        }

        return wallet.id
    }

    fun createIfAbsent(wallet: Wallet) {
        val sql = """
        INSERT INTO wallets (
            id, account_id, balance, blocked, created_at, updated_at, closed_at
        )
        VALUES (
            :id, :accountId, :balance, :blocked, :createdAt, :updatedAt, :closedAt
        )
        ON CONFLICT (account_id) DO NOTHING
    """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("id", wallet.id)
            .addValue("accountId", wallet.accountId)
            .addValue("balance", wallet.balance)
            .addValue("blocked", wallet.blocked)
            .addValue("createdAt", wallet.createdAt.atOffset(ZoneOffset.UTC))
            .addValue("updatedAt", wallet.updatedAt.atOffset(ZoneOffset.UTC))
            .addValue(
                "closedAt",
                wallet.closedAt?.atOffset(ZoneOffset.UTC),
                Types.TIMESTAMP_WITH_TIMEZONE,
            )

        jdbc.update(sql, params)
    }
}