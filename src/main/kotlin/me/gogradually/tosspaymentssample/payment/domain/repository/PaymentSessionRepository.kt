package me.gogradually.tosspaymentssample.payment.domain.repository

import me.gogradually.tosspaymentssample.payment.domain.PaymentSession

interface PaymentSessionRepository {
    fun save(paymentSession: PaymentSession): PaymentSession
    fun findByOrderId(orderId: String): PaymentSession?
}

