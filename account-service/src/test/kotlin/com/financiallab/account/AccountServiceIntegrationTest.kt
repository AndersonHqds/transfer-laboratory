package com.financiallab.account

import com.financiallab.account.dto.AccountResponse
import com.financiallab.account.dto.ApiError
import com.financiallab.account.dto.CreateAccountRequest
import com.financiallab.account.entity.AccountStatus
import com.financiallab.account.repository.AccountRepository
import org.assertj.core.api.Assertions.assertThat
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class AccountServiceIntegrationTest {

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @Autowired
    private lateinit var accountRepository: AccountRepository

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var flyway: Flyway

    @BeforeEach
    fun cleanDatabase() {
        accountRepository.deleteAll()
    }

    @Test
    fun `creates an active BRL account`() {
        val userId = UUID.randomUUID()

        val response = restTemplate.postForEntity(
            "/v1/accounts",
            CreateAccountRequest(userId),
            AccountResponse::class.java,
        )

        assertThat(response.statusCode).isEqualTo(HttpStatus.CREATED)
        assertThat(response.headers.location).hasPath("/v1/accounts/${response.body!!.id}")
        assertThat(response.body!!.userId).isEqualTo(userId)
        assertThat(response.body!!.status).isEqualTo(AccountStatus.ACTIVE)
        assertThat(response.body!!.currency).isEqualTo("BRL")
        assertThat(response.body!!.createdAt).isEqualTo(response.body!!.updatedAt)
    }

    @Test
    fun `finds an account by id`() {
        val created = createAccount()

        val response = restTemplate.getForEntity(
            "/v1/accounts/${created.id}",
            AccountResponse::class.java,
        )

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isEqualTo(created)
    }

    @Test
    fun `finds an account by user id`() {
        val userId = UUID.randomUUID()
        val created = createAccount(userId)

        val response = restTemplate.getForEntity(
            "/v1/accounts/users/$userId",
            AccountResponse::class.java,
        )

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isEqualTo(created)
    }

    @Test
    fun `returns not found for unknown account and user`() {
        val accountResponse = restTemplate.getForEntity(
            "/v1/accounts/${UUID.randomUUID()}",
            ApiError::class.java,
        )
        val userResponse = restTemplate.getForEntity(
            "/v1/accounts/users/${UUID.randomUUID()}",
            ApiError::class.java,
        )

        assertThat(accountResponse.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(accountResponse.body!!.code).isEqualTo("ACCOUNT_NOT_FOUND")
        assertThat(userResponse.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(userResponse.body!!.code).isEqualTo("ACCOUNT_NOT_FOUND")
    }

    @Test
    fun `rejects a duplicate account for the same user`() {
        val userId = UUID.randomUUID()
        createAccount(userId)

        val response = restTemplate.postForEntity(
            "/v1/accounts",
            CreateAccountRequest(userId),
            ApiError::class.java,
        )

        assertThat(response.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(response.body!!.code).isEqualTo("ACCOUNT_ALREADY_EXISTS")
        assertThat(accountRepository.count()).isEqualTo(1)
    }

    @Test
    fun `allows only one concurrent account creation for the same user`() {
        val userId = UUID.randomUUID()
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)

        try {
            val requests = List(2) {
                executor.submit<Int> {
                    ready.countDown()
                    start.await(10, TimeUnit.SECONDS)
                    restTemplate.postForEntity(
                        "/v1/accounts",
                        CreateAccountRequest(userId),
                        String::class.java,
                    ).statusCode.value()
                }
            }

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue()
            start.countDown()

            val statuses = requests.map { it.get(20, TimeUnit.SECONDS) }
            assertThat(statuses).containsExactlyInAnyOrder(201, 409)
            assertThat(accountRepository.count()).isEqualTo(1)
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `blocks and unblocks an account`() {
        val created = createAccount()

        val blocked = postTransition(created.id, "block")
        val unblocked = postTransition(created.id, "unblock")

        assertThat(blocked.status).isEqualTo(AccountStatus.BLOCKED)
        assertThat(blocked.updatedAt).isAfterOrEqualTo(created.updatedAt)
        assertThat(unblocked.status).isEqualTo(AccountStatus.ACTIVE)
        assertThat(unblocked.updatedAt).isAfterOrEqualTo(blocked.updatedAt)
    }

    @Test
    fun `closes active and blocked accounts`() {
        val active = createAccount()
        val blocked = createAccount()
        postTransition(blocked.id, "block")

        val closedFromActive = postTransition(active.id, "close")
        val closedFromBlocked = postTransition(blocked.id, "close")

        assertThat(closedFromActive.status).isEqualTo(AccountStatus.CLOSED)
        assertThat(closedFromBlocked.status).isEqualTo(AccountStatus.CLOSED)
    }

    @Test
    fun `does not reactivate a closed account`() {
        val created = createAccount()
        postTransition(created.id, "close")

        val response = restTemplate.postForEntity(
            "/v1/accounts/${created.id}/unblock",
            HttpEntity.EMPTY,
            ApiError::class.java,
        )

        assertThat(response.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(response.body!!.code).isEqualTo("INVALID_ACCOUNT_STATE")
        assertThat(accountRepository.findById(created.id).orElseThrow().status).isEqualTo(AccountStatus.CLOSED)
    }

    @Test
    fun `rejects invalid state transitions`() {
        val active = createAccount()
        val blocked = createAccount()
        postTransition(blocked.id, "block")
        val closed = createAccount()
        postTransition(closed.id, "close")

        val unblockActive = transitionError(active.id, "unblock")
        val blockBlocked = transitionError(blocked.id, "block")
        val closeClosed = transitionError(closed.id, "close")

        assertThat(unblockActive.code).isEqualTo("INVALID_ACCOUNT_STATE")
        assertThat(blockBlocked.code).isEqualTo("INVALID_ACCOUNT_STATE")
        assertThat(closeClosed.code).isEqualTo("INVALID_ACCOUNT_STATE")
    }

    @Test
    fun `validates missing and malformed user ids`() {
        val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }

        val missing = restTemplate.postForEntity(
            "/v1/accounts",
            HttpEntity("{}", headers),
            ApiError::class.java,
        )
        val malformed = restTemplate.postForEntity(
            "/v1/accounts",
            HttpEntity("{\"userId\":\"not-a-uuid\"}", headers),
            ApiError::class.java,
        )

        assertThat(missing.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(missing.body!!.code).isEqualTo("INVALID_REQUEST")
        assertThat(malformed.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(malformed.body!!.code).isEqualTo("INVALID_REQUEST")
    }

    @Test
    fun `connects to PostgreSQL and applies the account migration`() {
        val databaseName = jdbcTemplate.queryForObject("select current_database()", String::class.java)

        assertThat(databaseName).isEqualTo("account_test_db")
        assertThat(flyway.info().current()?.version?.version).isEqualTo("1")
        assertThat(tableExists("accounts")).isTrue()
    }

    @Test
    fun `exposes an UP health endpoint`() {
        val response = restTemplate.getForEntity("/actuator/health", String::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).contains("\"status\":\"UP\"")
    }

    private fun createAccount(userId: UUID = UUID.randomUUID()): AccountResponse {
        val response = restTemplate.postForEntity(
            "/v1/accounts",
            CreateAccountRequest(userId),
            AccountResponse::class.java,
        )
        assertThat(response.statusCode).isEqualTo(HttpStatus.CREATED)
        return requireNotNull(response.body)
    }

    private fun postTransition(accountId: UUID, transition: String): AccountResponse {
        val response = restTemplate.postForEntity(
            "/v1/accounts/$accountId/$transition",
            HttpEntity.EMPTY,
            AccountResponse::class.java,
        )
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        return requireNotNull(response.body)
    }

    private fun transitionError(accountId: UUID, transition: String): ApiError {
        val response = restTemplate.postForEntity(
            "/v1/accounts/$accountId/$transition",
            HttpEntity.EMPTY,
            ApiError::class.java,
        )
        assertThat(response.statusCode).isEqualTo(HttpStatus.CONFLICT)
        return requireNotNull(response.body)
    }

    private fun tableExists(tableName: String): Boolean =
        jdbcTemplate.queryForObject(
            "select exists (select 1 from information_schema.tables where table_schema = 'public' and table_name = ?)",
            Boolean::class.java,
            tableName,
        ) == true

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = AccountPostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("account_test_db")
    }
}

class AccountPostgreSQLContainer(imageName: String) :
    PostgreSQLContainer<AccountPostgreSQLContainer>(imageName)
