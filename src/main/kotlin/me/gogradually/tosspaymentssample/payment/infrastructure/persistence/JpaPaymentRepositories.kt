package me.gogradually.tosspaymentssample.payment.infrastructure.persistence

import me.gogradually.tosspaymentssample.payment.domain.PaymentSession
import me.gogradually.tosspaymentssample.payment.domain.repository.PaymentSessionRepository
import org.springframework.stereotype.Component

@Component
class JpaPaymentSessionRepository(
    private val springDataPaymentSessionRepository: SpringDataPaymentSessionRepository,
) : PaymentSessionRepository {
    override fun save(paymentSession: PaymentSession): PaymentSession {
        val current = springDataPaymentSessionRepository.findByOrderId(paymentSession.orderId)
        return springDataPaymentSessionRepository
            .save(PaymentSessionEntity.from(paymentSession, current?.id))
            .toDomain()
    }

    override fun findByOrderId(orderId: String): PaymentSession? =
        springDataPaymentSessionRepository.findByOrderId(orderId)?.toDomain()
}
