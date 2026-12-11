package com.financiallab.transfer.repository

import com.financiallab.transfer.model.Transfer
import com.financiallab.transfer.model.TransferStatus
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class TransferRepository (
    private val jdbc: NamedParameterJdbcTemplate
) {
    fun insert(transfer: Transfer): Int {
        val sql = """ 
            INSERT INTO transfers (
                id,
                source_account_id,
                destination_account_id,
                amount_in_cents,
                status,
                idempotency_key
            )
            VALUES (
                :id,
                :source_account_id,
                :destination_account_id,
                :amount_in_cents,
                :status,
                :idempotency_key
            )
            ON CONFLICT (idempotency_key)
            DO NOTHING
        """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("id", transfer.id)
            .addValue("source_account_id", transfer.sourceAccountId)
            .addValue("destination_account_id", transfer.destinationAccountId)
            .addValue("amount_in_cents", transfer.amountInCents)
            .addValue("status", transfer.status.name)
            .addValue("idempotency_key", transfer.idempotencyKey)

        return jdbc.update(sql, params)
    }

    fun updateStatus(transferId: UUID, status: TransferStatus): Int {
        val sql = """ 
            UPDATE transfers 
            SET status = :status
            WHERE id = :transferId
        """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("status", status.name)
            .addValue("transferId", transferId)

        return jdbc.update(sql, params)
    }

    fun findByIdempotencyKey(idempotencyKey: UUID): Transfer? {
        val sql = """
            SELECT * FROM transfers
                WHERE idempotency_key = :idempotencyKey
        """;

        val params = MapSqlParameterSource()
        .addValue("idempotencyKey", idempotencyKey)

        return jdbc.query(sql, params) { rs, _ ->
            Transfer(
                id = rs.getObject("id", UUID::class.java),
                sourceAccountId = rs.getObject("source_account_id", UUID::class.java),
                destinationAccountId = rs.getObject("destination_account_id", UUID::class.java),
                amountInCents = rs.getLong("amount_in_cents"),
                status = TransferStatus.valueOf(rs.getString("status")),
                idempotencyKey = rs.getObject("idempotency_key", UUID::class.java)
            )
        }.firstOrNull()
    }
}