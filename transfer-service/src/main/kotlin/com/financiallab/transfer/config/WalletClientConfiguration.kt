package com.financiallab.transfer.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient

@Configuration
class WalletClientConfiguration {

    @Bean
    fun walletRestClient(
        builder: RestClient.Builder,
        @Value("\${clients.wallet.base-url}") baseUrl: String
    ): RestClient {
        return builder
            .baseUrl(baseUrl)
            .build()
    }
}
