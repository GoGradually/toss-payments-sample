package me.gogradually.tosspaymentssample.payment.domain

import me.gogradually.tosspaymentssample.payment.domain.error.PaymentValidationException
import me.gogradually.tosspaymentssample.payment.domain.service.PaymentConsistencyPolicy
import kotlin.test.Test
import kotlin.test.assertFailsWith
import java.time.OffsetDateTime

class PaymentConsistencyPolicyTest {
    private val policy = PaymentConsistencyPolicy()

    @Test
    fun `accepts matching snapshot session and callback`() {
        policy.validateBeforeConfirmation(
            orderSnapshot = snapshot(),
            paymentSession = PaymentSession.start(snapshot(), OffsetDateTime.parse("2026-03-13T11:00:00Z")),
            callback = PaymentSuccessCallback(
                paymentKey = "payment-key",
                orderId = "order-book-1001",
                amount = Money.won(42_000),
            ),
        )
    }

    @Test
    fun `rejects mismatched callback amount`() {
        assertFailsWith<PaymentValidationException> {
            policy.validateBeforeConfirmation(
                orderSnapshot = snapshot(),
                paymentSession = PaymentSession.start(snapshot(), OffsetDateTime.parse("2026-03-13T11:00:00Z")),
                callback = PaymentSuccessCallback(
                    paymentKey = "payment-key",
                    orderId = "order-book-1001",
                    amount = Money.won(41_000),
                ),
            )
        }
    }

    private fun snapshot(): PaymentOrderSnapshot = PaymentOrderSnapshot(
        orderId = "order-book-1001",
        orderName = "Payments Handbook",
        customerId = "customer.hong",
        customerName = "홍길동",
        payableAmount = Money.won(42_000),
        paymentAllowed = true,
    )
}
