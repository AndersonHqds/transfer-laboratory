package com.financiallab.wallet.repository

import com.financiallab.wallet.model.Book
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class WalletBookRepository(
    private val jdbc: NamedParameterJdbcTemplate
) {
    fun book(input: Book): Book {
        val sql = """
                
        """
    }

    fun sumActiveReservation(accountId: UUID): Long {
        val sql = """
            SELECT COALESCE(SUM(amount_in_cents), 0)::bigint
            FROM wallet_reservations
            WHERE account_reference_id = :accountId
              AND status = 'ACTIVE' 
        """
        val params = MapSqlParameterSource()
            .addValue("accountId", accountId)

        return checkNotNull(
            jdbc.queryForObject(sql, params, Long::class.javaObjectType)
        )
    }

    fun findByOperationId(operationId: UUID): Book? {
        val sql = """
        SELECT amount_in_cents, account_reference_id, operation_id
        FROM wallet_reservations
        WHERE operation_id = :operationId
    """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("operationId", operationId)

        return jdbc.query(sql, params) { rs, _ ->
            Book(
                amount = rs.getLong("amount_in_cents"),
                sourceAccountId = rs.getObject("account_reference_id", UUID::class.java),
                operationId = rs.getObject("operation_id", UUID::class.java),
            )
        }.singleOrNull()
    }
}