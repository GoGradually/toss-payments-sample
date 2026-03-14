package me.gogradually.tosspaymentssample.payment.infrastructure.order

import me.gogradually.tosspaymentssample.payment.application.port.OrderPaymentSnapshotPort
import me.gogradually.tosspaymentssample.payment.domain.Money
import me.gogradually.tosspaymentssample.payment.domain.PaymentOrderSnapshot
import org.springframework.stereotype.Component

@Component
class InMemoryOrderPaymentSnapshotAdapter : OrderPaymentSnapshotPort {
    private val orders = listOf(
        PaymentOrderSnapshot(
            orderId = "order-book-1001",
            orderName = "Payments Handbook",
            customerId = "customer.hong",
            customerName = "홍길동",
            payableAmount = Money.won(42_000),
            paymentAllowed = true,
        ),
        PaymentOrderSnapshot(
            orderId = "order-mug-1002",
            orderName = "Checkout Mug",
            customerId = "customer.kim",
            customerName = "김결제",
            payableAmount = Money.won(18_000),
            paymentAllowed = true,
        ),
        PaymentOrderSnapshot(
            orderId = "order-gift-1003",
            orderName = "Signature T-Shirt",
            customerId = "customer.park",
            customerName = "박토스",
            payableAmount = Money.won(29_000),
            paymentAllowed = true,
        ),
    )

    override fun findPayableOrders(): List<PaymentOrderSnapshot> = orders

    override fun findPayableOrder(orderId: String): PaymentOrderSnapshot? =
        orders.firstOrNull { it.orderId == orderId && it.paymentAllowed }
}
