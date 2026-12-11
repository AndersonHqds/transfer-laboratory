package com.financiallab.transfer.helpers

import com.financiallab.transfer.model.AuthenticatedUser
import com.nimbusds.jwt.SignedJWT
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class AccessTokenDecoder {
    fun decode(token: String): AuthenticatedUser {
        val jwt = SignedJWT.parse(token)

        val userId = jwt.jwtClaimsSet
            .getStringClaim("userId")

        return AuthenticatedUser(
            userId = UUID.fromString(userId)
        )
    }
}

