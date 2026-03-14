package me.gogradually.tosspaymentssample.payment.application.port

interface CheckoutConfigurationPort {
    fun clientKey(): String
    fun successUrl(): String
    fun failUrl(): String
    fun allowedOrigin(): String
}
