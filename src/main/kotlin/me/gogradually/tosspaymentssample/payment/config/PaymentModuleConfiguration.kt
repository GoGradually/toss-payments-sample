package me.gogradually.tosspaymentssample.payment.config

import me.gogradually.tosspaymentssample.payment.domain.service.PaymentConsistencyPolicy
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient
import java.time.Clock

@Configuration
class PaymentModuleConfiguration {
    @Bean
    fun systemClock(): Clock = Clock.systemUTC()

    @Bean
    fun restClientBuilder(): RestClient.Builder = RestClient.builder()

    @Bean
    fun paymentConsistencyPolicy(): PaymentConsistencyPolicy = PaymentConsistencyPolicy()
}
