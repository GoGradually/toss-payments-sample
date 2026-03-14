package me.gogradually.tosspaymentssample.payment.domain

import me.gogradually.tosspaymentssample.payment.domain.error.PaymentValidationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import java.time.OffsetDateTime

class PaymentSessionTest {
    private val startedAt = OffsetDateTime.parse("2026-03-13T11:00:00Z")

    @Test
    fun `starts session from payable order snapshot`() {
        val session = PaymentSession.start(payableSnapshot(), startedAt)

        assertEquals("order-book-1001", session.orderId)
        assertEquals("Payments Handbook", session.orderName)
        assertEquals(PaymentSessionStatus.READY, session.status)
    }

    @Test
    fun `confirms ready session`() {
        val session = PaymentSession.start(payableSnapshot(), startedAt)

        val confirmed = session.confirm(
            PaymentConfirmation(
                paymentKey = "payment-key",
                orderId = "order-book-1001",
                totalAmount = Money.won(42_000),
                method = "카드",
                approvedAt = OffsetDateTime.parse("2026-03-13T12:30:00Z"),
                rawStatus = "DONE",
            ),
        )

        assertEquals(PaymentSessionStatus.CONFIRMED, confirmed.status)
        assertEquals("payment-key", confirmed.paymentKey)
    }

    @Test
    fun `blocks duplicate confirmation`() {
        val session = PaymentSession.start(payableSnapshot(), startedAt).copy(status = PaymentSessionStatus.CONFIRMED)

        assertFailsWith<PaymentValidationException> {
            session.confirm(
                PaymentConfirmation(
                    paymentKey = "payment-key",
                    orderId = "order-book-1001",
                    totalAmount = Money.won(42_000),
                    method = "카드",
                    approvedAt = OffsetDateTime.parse("2026-03-13T12:30:00Z"),
                    rawStatus = "DONE",
                ),
            )
        }
    }

    private fun payableSnapshot(): PaymentOrderSnapshot = PaymentOrderSnapshot(
        orderId = "order-book-1001",
        orderName = "Payments Handbook",
        customerId = "customer.hong",
        customerName = "홍길동",
        payableAmount = Money.won(42_000),
        paymentAllowed = true,
    )
}
