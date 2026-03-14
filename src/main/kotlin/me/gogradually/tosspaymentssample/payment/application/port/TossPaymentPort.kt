package me.gogradually.tosspaymentssample.payment.application.port

import me.gogradually.tosspaymentssample.payment.domain.Money
import me.gogradually.tosspaymentssample.payment.domain.PaymentConfirmation

interface TossPaymentPort {
    fun confirm(paymentKey: String, orderId: String, amount: Money): PaymentConfirmation
}
