package com.financiallab.account.config

import com.financiallab.account.entity.Account
import com.financiallab.account.repository.AccountRepository
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import java.time.Clock
import java.time.Instant
import java.util.UUID

@Configuration
@Profile("local")
@ConditionalOnProperty(prefix = "account.seed", name = ["enabled"], havingValue = "true")
class DevelopmentAccountSeedConfiguration {

    @Bean
    fun developmentAccountSeed(
        accountRepository: AccountRepository,
        clock: Clock,
    ) = ApplicationRunner {
        val now = Instant.now(clock)

        DevelopmentAccounts.entries.forEach { seed ->
            if (!accountRepository.existsById(seed.accountId) && !accountRepository.existsByUserId(seed.userId)) {
                accountRepository.saveAndFlush(
                    Account.create(
                        id = seed.accountId,
                        userId = seed.userId,
                        at = now,
                    ),
                )
                logger.info("Created development account {} for user {}", seed.accountId, seed.userId)
            }
        }
    }

    companion object {
        private val logger = LoggerFactory.getLogger(DevelopmentAccountSeedConfiguration::class.java)
    }
}

enum class DevelopmentAccounts(
    val accountId: UUID,
    val userId: UUID,
) {
    ALICE(
        accountId = UUID.fromString("11111111-1111-4111-8111-111111111111"),
        userId = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1"),
    ),
    BOB(
        accountId = UUID.fromString("22222222-2222-4222-8222-222222222222"),
        userId = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb2"),
    ),
    CAROL(
        accountId = UUID.fromString("33333333-3333-4333-8333-333333333333"),
        userId = UUID.fromString("cccccccc-cccc-4ccc-8ccc-ccccccccccc3"),
    ),
}
