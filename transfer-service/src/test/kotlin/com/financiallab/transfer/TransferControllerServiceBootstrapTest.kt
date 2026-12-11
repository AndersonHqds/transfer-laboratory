package com.financiallab.transfer

import org.assertj.core.api.Assertions.assertThat
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.ApplicationContext
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = RANDOM_PORT)
class TransferControllerServiceBootstrapTest {

    @Autowired
    private lateinit var applicationContext: ApplicationContext

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var flyway: Flyway

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @Test
    fun `Spring context starts`() {
        assertThat(applicationContext).isNotNull
    }

    @Test
    fun `connects to PostgreSQL and applies Flyway migration`() {
        val databaseName = jdbcTemplate.queryForObject("select current_database()", String::class.java)

        assertThat(databaseName).isEqualTo("transfer_test_db")
        assertThat(flyway.info().current()?.version?.version).isEqualTo("1")
    }

    @Test
    fun `health endpoint is available`() {
        val response = restTemplate.getForEntity("/actuator/health", String::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).contains("\"status\":\"UP\"")
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = KotlinPostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("transfer_test_db")
    }
}

class KotlinPostgreSQLContainer(imageName: String) :
    PostgreSQLContainer<KotlinPostgreSQLContainer>(imageName)
