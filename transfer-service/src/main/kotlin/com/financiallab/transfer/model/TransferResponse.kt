package com.financiallab.transfer.model

import java.util.UUID

data class TransferResponse (
    val transferId: UUID,
    val status: TransferStatus,
)