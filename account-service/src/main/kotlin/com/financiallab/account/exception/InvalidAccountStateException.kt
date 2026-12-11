package com.financiallab.account.exception

import com.financiallab.account.entity.AccountStatus
import java.util.UUID

class InvalidAccountStateException(
    accountId: UUID,
    status: AccountStatus,
    operation: String,
) : RuntimeException("Cannot $operation account $accountId while its status is $status")
