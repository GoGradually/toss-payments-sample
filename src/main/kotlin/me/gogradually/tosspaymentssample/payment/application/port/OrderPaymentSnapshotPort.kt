package me.gogradually.tosspaymentssample.payment.application.port

import me.gogradually.tosspaymentssample.payment.domain.PaymentOrderSnapshot

interface OrderPaymentSnapshotPort {
    fun findPayableOrders(): List<PaymentOrderSnapshot>
    fun findPayableOrder(orderId: String): PaymentOrderSnapshot?
}

