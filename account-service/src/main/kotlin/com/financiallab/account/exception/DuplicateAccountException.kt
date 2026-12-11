package com.financiallab.account.exception

import java.util.UUID

class DuplicateAccountException(userId: UUID) :
    RuntimeException("An account already exists for user $userId")
