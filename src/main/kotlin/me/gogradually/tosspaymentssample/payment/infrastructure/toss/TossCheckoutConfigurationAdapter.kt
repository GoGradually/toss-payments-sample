package me.gogradually.tosspaymentssample.payment.infrastructure.toss

import me.gogradually.tosspaymentssample.payment.application.port.CheckoutConfigurationPort
import org.springframework.stereotype.Component

@Component
class TossCheckoutConfigurationAdapter(
    private val properties: TossPaymentsProperties,
) : CheckoutConfigurationPort {
    override fun clientKey(): String = properties.clientKey

    override fun successUrl(): String = "${properties.frontendBaseUrl.trimEnd('/')}/success"

    override fun failUrl(): String = "${properties.frontendBaseUrl.trimEnd('/')}/fail"

    override fun allowedOrigin(): String = properties.frontendBaseUrl.trimEnd('/')
}

