package me.gogradually.tosspaymentssample.payment.application

import me.gogradually.tosspaymentssample.payment.application.port.CheckoutConfigurationPort
import me.gogradually.tosspaymentssample.payment.application.port.OrderPaymentSnapshotPort
import me.gogradually.tosspaymentssample.payment.application.port.TossPaymentPort
import me.gogradually.tosspaymentssample.payment.application.usecase.ConfirmPaymentCommand
import me.gogradually.tosspaymentssample.payment.application.usecase.ConfirmPaymentUseCase
import me.gogradually.tosspaymentssample.payment.application.usecase.HandlePaymentFailureUseCase
import me.gogradually.tosspaymentssample.payment.application.usecase.RecordPaymentFailureCommand
import me.gogradually.tosspaymentssample.payment.application.usecase.StartPaymentCommand
import me.gogradually.tosspaymentssample.payment.application.usecase.StartPaymentUseCase
import me.gogradually.tosspaymentssample.payment.domain.CustomerKey
import me.gogradually.tosspaymentssample.payment.domain.Money
import me.gogradually.tosspaymentssample.payment.domain.PaymentConfirmation
import me.gogradually.tosspaymentssample.payment.domain.PaymentOrderSnapshot
import me.gogradually.tosspaymentssample.payment.domain.PaymentSession
import me.gogradually.tosspaymentssample.payment.domain.PaymentSessionStatus
import me.gogradually.tosspaymentssample.payment.domain.repository.PaymentSessionRepository
import me.gogradually.tosspaymentssample.payment.domain.error.ExternalPaymentConfirmationException
import me.gogradually.tosspaymentssample.payment.domain.service.PaymentConsistencyPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

class PaymentUseCasesTest {
    private val snapshotPort = FakeOrderPaymentSnapshotPort()
    private val paymentSessionRepository = InMemoryPaymentSessionRepository()
    private val clock = Clock.fixed(Instant.parse("2026-03-13T11:00:00Z"), ZoneOffset.UTC)

    @Test
    fun `starts payment session from order snapshot`() {
        val useCase = StartPaymentUseCase(
            orderPaymentSnapshotPort = snapshotPort,
            paymentSessionRepository = paymentSessionRepository,
            checkoutConfigurationPort = FakeCheckoutConfigurationPort(),
            clock = clock,
        )

        val result = useCase.start(StartPaymentCommand(orderId = "order-book-1001"))

        assertEquals("Payments Handbook", result.orderName)
        assertEquals(CustomerKey.fromCustomerId("customer.hong").value, result.customerKey)
        assertEquals(42_000, result.amount)
        assertEquals(PaymentSessionStatus.READY, paymentSessionRepository.findByOrderId("order-book-1001")?.status)
    }

    @Test
    fun `confirms payment session`() {
        paymentSessionRepository.save(PaymentSession.start(snapshotPort.snapshot("order-book-1001"), OffsetDateTime.now(clock)))
        val useCase = ConfirmPaymentUseCase(
            orderPaymentSnapshotPort = snapshotPort,
            paymentSessionRepository = paymentSessionRepository,
            tossPaymentPort = object : TossPaymentPort {
                override fun confirm(paymentKey: String, orderId: String, amount: Money): PaymentConfirmation =
                    PaymentConfirmation(
                        paymentKey = paymentKey,
                        orderId = orderId,
                        totalAmount = amount,
                        method = "카드",
                        approvedAt = OffsetDateTime.parse("2026-03-13T12:30:00Z"),
                        rawStatus = "DONE",
                    )
            },
            paymentConsistencyPolicy = PaymentConsistencyPolicy(),
            clock = clock,
        )

        val result = useCase.confirm(ConfirmPaymentCommand("payment-key", "order-book-1001", 42_000))

        assertEquals("CONFIRMED", result.paymentStatus)
        assertEquals("payment-key", result.paymentKey)
    }

    @Test
    fun `records failure when toss confirm fails`() {
        paymentSessionRepository.save(PaymentSession.start(snapshotPort.snapshot("order-book-1001"), OffsetDateTime.now(clock)))
        val useCase = ConfirmPaymentUseCase(
            orderPaymentSnapshotPort = snapshotPort,
            paymentSessionRepository = paymentSessionRepository,
            tossPaymentPort = object : TossPaymentPort {
                override fun confirm(paymentKey: String, orderId: String, amount: Money): PaymentConfirmation {
                    throw ExternalPaymentConfirmationException("INVALID_CARD", "카드 인증에 실패했습니다.")
                }
            },
            paymentConsistencyPolicy = PaymentConsistencyPolicy(),
            clock = clock,
        )

        assertFailsWith<ExternalPaymentConfirmationException> {
            useCase.confirm(ConfirmPaymentCommand("payment-key", "order-book-1001", 42_000))
        }

        assertEquals(PaymentSessionStatus.FAILED, paymentSessionRepository.findByOrderId("order-book-1001")?.status)
    }

    @Test
    fun `handles fail redirect`() {
        paymentSessionRepository.save(PaymentSession.start(snapshotPort.snapshot("order-book-1001"), OffsetDateTime.now(clock)))
        val useCase = HandlePaymentFailureUseCase(
            orderPaymentSnapshotPort = snapshotPort,
            paymentSessionRepository = paymentSessionRepository,
            clock = clock,
        )

        val result = useCase.handle(RecordPaymentFailureCommand("order-book-1001", "USER_CANCEL", "사용자 취소"))

        assertEquals("FAILED", result.paymentStatus)
        assertEquals("USER_CANCEL", result.failure?.code)
    }
}

private class FakeOrderPaymentSnapshotPort : OrderPaymentSnapshotPort {
    private val snapshots = listOf(
        PaymentOrderSnapshot(
            orderId = "order-book-1001",
            orderName = "Payments Handbook",
            customerId = "customer.hong",
            customerName = "홍길동",
            payableAmount = Money.won(42_000),
            paymentAllowed = true,
        ),
    )

    override fun findPayableOrders(): List<PaymentOrderSnapshot> = snapshots

    override fun findPayableOrder(orderId: String): PaymentOrderSnapshot? =
        snapshots.firstOrNull { it.orderId == orderId }

    fun snapshot(orderId: String): PaymentOrderSnapshot = findPayableOrder(orderId)!!
}

private class InMemoryPaymentSessionRepository : PaymentSessionRepository {
    private val store = linkedMapOf<String, PaymentSession>()

    override fun save(paymentSession: PaymentSession): PaymentSession {
        store[paymentSession.orderId] = paymentSession
        return paymentSession
    }

    override fun findByOrderId(orderId: String): PaymentSession? = store[orderId]
}

private class FakeCheckoutConfigurationPort : CheckoutConfigurationPort {
    override fun clientKey(): String = "client-key"
    override fun successUrl(): String = "http://localhost:5173/success"
    override fun failUrl(): String = "http://localhost:5173/fail"
    override fun allowedOrigin(): String = "http://localhost:5173"
}
