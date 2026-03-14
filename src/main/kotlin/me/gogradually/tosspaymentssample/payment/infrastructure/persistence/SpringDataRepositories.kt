package me.gogradually.tosspaymentssample.payment.infrastructure.persistence

import org.springframework.data.jpa.repository.JpaRepository

interface SpringDataPaymentSessionRepository : JpaRepository<PaymentSessionEntity, Long> {
    fun findByOrderId(orderId: String): PaymentSessionEntity?
}

