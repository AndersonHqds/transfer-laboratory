package com.financiallab.transfer.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient

@Configuration
class AccountClientConfiguration {

    @Bean
    fun accountRestClient(
        builder: RestClient.Builder,
        @Value("\${clients.account.base-url}") baseUrl: String
    ): RestClient {
        return builder
            .baseUrl(baseUrl)
            .build()
    }
}