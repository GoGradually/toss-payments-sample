package me.gogradually.tosspaymentssample.payment.infrastructure.persistence

import me.gogradually.tosspaymentssample.payment.domain.Money
import me.gogradually.tosspaymentssample.payment.domain.PaymentFailure
import me.gogradually.tosspaymentssample.payment.domain.PaymentSession
import me.gogradually.tosspaymentssample.payment.domain.PaymentSessionStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.OffsetDateTime

@Entity
@Table(name = "payment_sessions")
class PaymentSessionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false, unique = true, length = 64)
    val orderId: String,
    @Column(nullable = false)
    val orderName: String,
    @Column(nullable = false, length = 100)
    val customerId: String,
    @Column
    val customerName: String?,
    @Column(nullable = false)
    val paymentAmount: Long,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    val status: PaymentSessionStatus,
    @Column
    val paymentKey: String? = null,
    @Column
    val approvedAmount: Long? = null,
    @Column
    val method: String? = null,
    @Column
    val approvedAt: OffsetDateTime? = null,
    @Column
    val failureCode: String? = null,
    @Column(length = 1000)
    val failureMessage: String? = null,
    @Column(nullable = false)
    val updatedAt: OffsetDateTime,
) {
    fun toDomain(): PaymentSession = PaymentSession(
        orderId = orderId,
        orderName = orderName,
        customerId = customerId,
        customerName = customerName,
        paymentAmount = Money.won(paymentAmount),
        status = status,
        paymentKey = paymentKey,
        approvedAmount = approvedAmount?.let(Money::won),
        method = method,
        approvedAt = approvedAt,
        failure = if (failureCode != null && failureMessage != null) {
            PaymentFailure(code = failureCode!!, message = failureMessage!!)
        } else {
            null
        },
        updatedAt = updatedAt,
    )

    companion object {
        fun from(paymentSession: PaymentSession, id: Long? = null): PaymentSessionEntity = PaymentSessionEntity(
            id = id,
            orderId = paymentSession.orderId,
            orderName = paymentSession.orderName,
            customerId = paymentSession.customerId,
            customerName = paymentSession.customerName,
            paymentAmount = paymentSession.paymentAmount.value,
            status = paymentSession.status,
            paymentKey = paymentSession.paymentKey,
            approvedAmount = paymentSession.approvedAmount?.value,
            method = paymentSession.method,
            approvedAt = paymentSession.approvedAt,
            failureCode = paymentSession.failure?.code,
            failureMessage = paymentSession.failure?.message,
            updatedAt = paymentSession.updatedAt,
        )
    }
}
