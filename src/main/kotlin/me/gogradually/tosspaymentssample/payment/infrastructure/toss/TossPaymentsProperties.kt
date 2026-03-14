package me.gogradually.tosspaymentssample.payment.infrastructure.toss

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("toss.payments")
data class TossPaymentsProperties(
    val clientKey: String,
    val secretKey: String,
    val apiBaseUrl: String = "https://api.tosspayments.com",
    val frontendBaseUrl: String = "http://localhost:5173",
)

